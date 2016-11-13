package automic.postaq.step.cell;

//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.List;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;
//import automic.utils.roi.ROIManipulator2D;
//import fiji.threshold.Auto_Local_Threshold;
import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.filter.MaximumFinder;
import ij.process.ImageProcessor;
//import ij.plugin.filter.ParticleAnalyzer;
//import ij.plugin.frame.RoiManager;
//import mcib3d.image3d.ImageByte;
//import mcib3d.image3d.ImageFloat;
//import mcib3d.image3d.ImageShort;
//import mcib3d.image3d.processing.FastFilters3D;
//import mcib3d.utils.ThreadUtil;
//import process.segment.ParticleSegmentor;

public class Step_SegmentDapi_Time implements StepFunctions {
	//input parameters
	
	String segmentedNucleiRoiTag;
	String segmentedNucleiMasksTag;
	String dapiImageTag;
	int channelIndex;
	
	//non-passed parameters
	double nucMinSize=3000;
	double nucFilterSize=10;
	double nucThresh=10000;
	int radiusOtsu=10;
	String nucIdentTag="Nuclei.Found";
	
	
	//?variables referenced by different functions
	ImagePlus dapiImage=null;
	
	Duplicator duplicator;
	//Auto_Local_Threshold localThresholder;
	MaximumFinder waterSegmentor;
	
	@Override
	public String getStepInformation(){
		return "Segment nuclei in time series";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Segmented Nuclei Roi Tag", null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Segmented Nuclei Mask Tag", null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("DAPI Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Channel Index", 		null, null, ParameterType.INT_PARAMETER);
		
		//parameters with default values
		
		newParameterCollection.addParameter("Minimal nucleus size", 	null, nucMinSize, 	ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Filter Size Nucleus",		null, nucFilterSize,ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Nucleus Threshold",		null, nucThresh,	ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Nuclei Identified Tag",	null, nucIdentTag,	ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		segmentedNucleiRoiTag=		(String)_stepParameterCollection.getParameterValue("Segmented Nuclei Roi Tag");
		segmentedNucleiMasksTag=	(String)_stepParameterCollection.getParameterValue("Segmented Nuclei Mask Tag");
		dapiImageTag=		(String)_stepParameterCollection.getParameterValue("DAPI Image Tag");
		channelIndex=		(Integer)_stepParameterCollection.getParameterValue("Input Channel Index");
			
		nucMinSize=			(Double)_stepParameterCollection.getParameterValue("Minimal nucleus size");
		nucFilterSize=		(Double)_stepParameterCollection.getParameterValue("Filter Size Nucleus");
		nucThresh=			(Double)_stepParameterCollection.getParameterValue("Nucleus Threshold");
		nucIdentTag=		(String)_stepParameterCollection.getParameterValue("Nuclei Identified Tag");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedNucleiRoiTag, "ROI");
		workingProcessor.addFileColumns(segmentedNucleiMasksTag, "IMG");
		workingProcessor.addValueColumn(nucIdentTag, "BOOL");
		
		duplicator=new Duplicator();
		//localThresholder=new Auto_Local_Threshold();
		waterSegmentor=new MaximumFinder();
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		dapiImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, dapiImageTag, "IMG"));
		//dapiImage.show();
		if ((dapiImage.getNChannels()>1)||(channelIndex>1))
			dapiImage=duplicator.run(dapiImage, channelIndex, channelIndex, 1, dapiImage.getNSlices(), 1, dapiImage.getNFrames());
		IJ.run(dapiImage, "32-bit", "");	
		ImagePlus maskImage=segmentNuclei(dapiImage,_data);
		
		String datasetName=String.format("Dataset_%05d",_rowIndex+1);
		
		workingProcessor.saveImageToTable(_rowIndex, maskImage, segmentedNucleiMasksTag, datasetName);
		Roi [] nucleiRoi=ROIManipulator2D.maskToRois(maskImage);
		
		_data.showDebugImage(dapiImage, "DAPI image with ROIs", true, ROIManipulator2D.roisToOverlay(nucleiRoi));
		
		if (ROIManipulator2D.isEmptyRoiArr(nucleiRoi))
			return;
		workingProcessor.saveRoisToTable(_rowIndex, nucleiRoi, segmentedNucleiRoiTag, datasetName);
		

		
//		if (ROIManipulator2D.isEmptyRoiArr(nucRois)){
//			workingTable.setBooleanValue(false, _rowIndex, nucIdentTag);
//		}else{
//			workingTable.setBooleanValue(true, _rowIndex, nucIdentTag);
//			
//			workingProcessor.saveRoisToTable(_rowIndex, nucRois, segmentedNucleiRoiTag, String.format("Dataset_%05d", _rowIndex+1));
//		}
		return;
	}
	
	private ImagePlus/*Roi[]*/ segmentNuclei(ImagePlus _rawDapiImage,StepData _data)throws Exception{
		//List<Roi> roiList=new ArrayList<Roi>();
		
		//RoiManager rMan=ROIManipulator2D.getEmptyRm();
		
		_data.showDebugImage(_rawDapiImage, "Original image", true, null);
		//IJ.run(_rawDapiMaxImage, "Subtract...", "value="+back_DAPIMax);
//		IJ.run(_rawDapiMaxImage, "Median...", String.format("radius=%f stack",nucFilterSize));
//		_data.showDebugImage(_rawDapiMaxImage, "Filtered image", true, null);
//		
//		//int nFrames=_rawDapiMaxImage.getnF
//		
//		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
//		nucSegm.setMinimalThreshold(nucThresh);
//		nucSegm.segstack(_rawDapiMaxImage, null, true, ParticleAnalyzer.SHOW_NONE, "threshold");
//		
//		Roi[] nucRois=rMan.getRoisAsArray();
		
		//int ncpu=ThreadUtil.getNbCpus();
		//ImageFloat HandOrig=new ImageByte(_rawDapiImage/*duplicator.run(_rawDapiImage, 1, 1, 1, 1, _tIndex, _tIndex)*/).convertToFloat(true);
		//ImageFloat HandMedian=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.MEDIAN, (float)nucFilterSize, (float)nucFilterSize, 1, ncpu,false);
		
		//ImagePlus maskImage=HandMedian.getImagePlus();
		//ImagePlus processedImage=_rawDapiImage.duplicate();
		IJ.run(_rawDapiImage, "Median...", String.format("radius=%f stack",nucFilterSize));
		
		
		_data.showDebugImage(_rawDapiImage, "Filtered nuclei image", true, null);
		
		
		
		//IJ.run(processedImage, "Auto Local Threshold", String.format("method=Otsu radius=%d parameter_1=0 parameter_2=0 white stack", radiusOtsu));
		//localThresholder.exec(processedImage, "Otsu", radiusOtsu, 0, 0, true);
		
		
		
		int tSize=_rawDapiImage.getNFrames();
		ImageStack maskStack= new ImageStack(_rawDapiImage.getWidth(), _rawDapiImage.getHeight());
		ImageStack rawStack=_rawDapiImage.getStack();
		ImageProcessor maskProcessor;
		//Roi[] sliceRois;
		for (int tIndex=1;tIndex<=tSize;tIndex++){
			maskProcessor=waterSegmentor.findMaxima(rawStack.getProcessor(tIndex),20,nucThresh,MaximumFinder.SEGMENTED,false,false);
//			sliceRois=segmentNucleiOnSlice(_rawDapiImage, tIndex, _data);
//			if(sliceRois==null)
//				continue;
//			roiList=Arrays.asList(sliceRois);
//			//for (Roi nucRoi:sliceRois)
//			//	roiList.addAll(sliceRois);//.add(nucRoi);
			maskStack.addSlice(maskProcessor);
		}
		
		ImagePlus processedImage=new ImagePlus("Nuclei Masks Image", maskStack);
		_data.showDebugImage(processedImage, "Nuclei masks image", true, null);
		return processedImage;//roiList.toArray(new Roi[roiList.size()]);
		
			
	}
	
//	private Roi[] segmentNucleiOnSlice(ImagePlus _rawDapiImage, int _tIndex,StepData _data)throws Exception{
//		int ncpu=ThreadUtil.getNbCpus();
//		ImageFloat HandOrig=new ImageShort(duplicator.run(_rawDapiImage, 1, 1, 1, 1, _tIndex, _tIndex)).convertToFloat(true);
//		ImageFloat HandMedian=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.MEDIAN, (float)nucFilterSize, (float)nucFilterSize, 1, ncpu,false);
//		
//		ImagePlus maskImage=HandMedian.getImagePlus();
//		
//		localThresholder.exec(maskImage, "Otsu", radiusOtsu, 0, 0, true);
//		
//		
//		return null;
//	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,10,2);
	}
}
