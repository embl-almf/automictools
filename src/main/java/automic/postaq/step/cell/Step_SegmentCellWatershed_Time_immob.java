package automic.postaq.step.cell;

import java.awt.Color;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.ImageCalculator;
import ij.plugin.ZProjector;
import ij.plugin.filter.MaximumFinder;
//import ij.process.ByteProcessor;
import ij.process.ImageProcessor;

public class Step_SegmentCellWatershed_Time_immob implements StepFunctions {
	//input parameters
	
	String	segmentedCellsRoiTag;
	String	segmentedCellsMasksTag;
	String	inputImageTag;
	int		channelIndex;
	String	nucleiMasksImageTag;
	
	//non-passed parameters
	double cellMinSize=3000;
	//double cellFilterSize=5;
	double cellThresh=10000;
	int    nProjectSlices=0;
	String cellIdentTag="Cells.Found";
	
	
	Duplicator duplicator;
	//Auto_Local_Threshold localThresholder;
	MaximumFinder waterSegmentor;
	ImageCalculator imageCalculator;
	ZProjector medianProjector;
	
	@Override
	public String getStepInformation(){
		return "Segment cells watershed in time series";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Segmented Cells Roi Tag",	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Segmented Cells Mask Tag", null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Channel Index", 		null, null, ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Nuclei Masks Image Tag",	null, null, ParameterType.STRING_PARAMETER);
		
		
		//parameters with default values
		
		newParameterCollection.addParameter("Minimal cell size",	 	null, cellMinSize, 	ParameterType.DOUBLE_PARAMETER);
		//newParameterCollection.addParameter("Filter Size Cells",		null, cellFilterSize,ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Cells Threshold",			null, cellThresh,	ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Slices to Project",		null, nProjectSlices,ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Cells Identified Tag",		null, cellIdentTag,	ParameterType.STRING_PARAMETER);
		
		
		return newParameterCollection;
	}
	
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		segmentedCellsRoiTag=	(String)_stepParameterCollection.getParameterValue("Segmented Cells Roi Tag");
		segmentedCellsMasksTag=	(String)_stepParameterCollection.getParameterValue("Segmented Cells Mask Tag");
		inputImageTag=			(String)_stepParameterCollection.getParameterValue("Input Image Tag");
		channelIndex=			(Integer)_stepParameterCollection.getParameterValue("Input Channel Index");
		nucleiMasksImageTag=	(String)_stepParameterCollection.getParameterValue("Nuclei Masks Image Tag");
		
		cellMinSize=			(Double)_stepParameterCollection.getParameterValue("Minimal cell size");
		//cellFilterSize=			(Double)_stepParameterCollection.getParameterValue("Filter Size Cells");
		cellThresh=				(Double)_stepParameterCollection.getParameterValue("Cells Threshold");
		nProjectSlices=			(Integer)_stepParameterCollection.getParameterValue("Slices to Project");
		cellIdentTag=			(String)_stepParameterCollection.getParameterValue("Cells Identified Tag");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedCellsRoiTag, "ROI");
		workingProcessor.addFileColumns(segmentedCellsMasksTag, "IMG");
		workingProcessor.addValueColumn(cellIdentTag, "BOOL");
		
		duplicator=new Duplicator();
		waterSegmentor=new MaximumFinder();
		medianProjector=new ZProjector();
		medianProjector.setMethod(ZProjector.MEDIAN_METHOD);
		imageCalculator=new ImageCalculator();
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		ImagePlus cellImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, inputImageTag, "IMG"));

		if ((cellImage.getNChannels()>1)||(channelIndex>1))
			cellImage=duplicator.run(cellImage, channelIndex, channelIndex, 1, cellImage.getNSlices(), 1, cellImage.getNFrames());
			
		
		ImagePlus nucleiMasksImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, nucleiMasksImageTag, "IMG"));
		
		
		ImagePlus maskImage=segmentCells(cellImage,nucleiMasksImage,_data);
		
		String datasetName=String.format("Dataset_%05d",_rowIndex+1);
		
		workingProcessor.saveImageToTable(_rowIndex, maskImage, segmentedCellsMasksTag, datasetName);

		Roi [] cellsRoi=ROIManipulator2D.maskToRois(maskImage);
		
		_data.showDebugImage(cellImage, "Cell image image with ROIs", true, cellsRoi);
		
		if (ROIManipulator2D.isEmptyRoiArr(cellsRoi)){
			workingProcessor.setValue(false, _rowIndex, cellIdentTag, "BOOL");
			return;
		}
		ROIManipulator2D.paintRoisStroke(cellsRoi, Color.yellow);
		
		int nCells=cellsRoi.length;
		for (int i=0;i<nCells;i++)
			cellsRoi[i].setName(String.format("C%04d", i+1));
		
		workingProcessor.setValue(true, _rowIndex, cellIdentTag, "BOOL");
		workingProcessor.saveRoisToTable(_rowIndex, cellsRoi, segmentedCellsRoiTag, datasetName);
		
	}
	
	private ImagePlus segmentCells(ImagePlus _rawCellsImage,ImagePlus _nucleiMasksImage,StepData _data)throws Exception{
		_data.showDebugImage(_rawCellsImage, "Original image", true);
		_data.showDebugImage(_nucleiMasksImage, "Cell Masks image", true);
		
		IJ.run(_rawCellsImage, "32-bit", "");
		IJ.run(_nucleiMasksImage, "32-bit", "");
		
		double maxValue=_rawCellsImage.getStatistics().max;
		
		_nucleiMasksImage.getProcessor().multiply(maxValue*3/255);

		medianProjector.setImage(_rawCellsImage);
		medianProjector.setStartSlice(1);
		medianProjector.setStopSlice((nProjectSlices==0)?_rawCellsImage.getStackSize():nProjectSlices);
		medianProjector.doProjection();
		ImagePlus projectedCellsImage=medianProjector.getProjection();
		
		_data.showDebugImage(projectedCellsImage, "Projected image", true);
		
		ImagePlus sumImage = imageCalculator.run("Add create 32-bit", projectedCellsImage, _nucleiMasksImage);
		_data.showDebugImage(sumImage, "Summ image", true);
		

		ImageProcessor maskProcessor=waterSegmentor.findMaxima(sumImage.getProcessor(),2*maxValue,cellThresh,MaximumFinder.SEGMENTED,false,false);
		
		ImagePlus processedImage=new ImagePlus("Cell Masks Image", maskProcessor);
		_data.showDebugImage(processedImage, "Cell Masks Image", true);
		
		
		return processedImage;//new ImagePlus("test",new ByteProcessor(_rawCellsImage.getWidth(),_rawCellsImage.getHeight()));
	}
	
//	private ImagePlus/*Roi[]*/ segmentNuclei(ImagePlus _rawDapiImage,StepData _data)throws Exception{
//		//List<Roi> roiList=new ArrayList<Roi>();
//		
//		//RoiManager rMan=ROIManipulator2D.getEmptyRm();
//		
//		_data.showDebugImage(_rawDapiImage, "Original image", true, null);
//		//IJ.run(_rawDapiMaxImage, "Subtract...", "value="+back_DAPIMax);
////		IJ.run(_rawDapiMaxImage, "Median...", String.format("radius=%f stack",nucFilterSize));
////		_data.showDebugImage(_rawDapiMaxImage, "Filtered image", true, null);
////		
////		//int nFrames=_rawDapiMaxImage.getnF
////		
////		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
////		nucSegm.setMinimalThreshold(nucThresh);
////		nucSegm.segstack(_rawDapiMaxImage, null, true, ParticleAnalyzer.SHOW_NONE, "threshold");
////		
////		Roi[] nucRois=rMan.getRoisAsArray();
//		
//		//int ncpu=ThreadUtil.getNbCpus();
//		//ImageFloat HandOrig=new ImageByte(_rawDapiImage/*duplicator.run(_rawDapiImage, 1, 1, 1, 1, _tIndex, _tIndex)*/).convertToFloat(true);
//		//ImageFloat HandMedian=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.MEDIAN, (float)nucFilterSize, (float)nucFilterSize, 1, ncpu,false);
//		
//		//ImagePlus maskImage=HandMedian.getImagePlus();
//		//ImagePlus processedImage=_rawDapiImage.duplicate();
//		IJ.run(_rawDapiImage, "Median...", String.format("radius=%f stack",nucFilterSize));
//		
//		
//		_data.showDebugImage(_rawDapiImage, "Filtered nuclei image", true, null);
//		
//		
//		
//		//IJ.run(processedImage, "Auto Local Threshold", String.format("method=Otsu radius=%d parameter_1=0 parameter_2=0 white stack", radiusOtsu));
//		//localThresholder.exec(processedImage, "Otsu", radiusOtsu, 0, 0, true);
//		
//		
//		
//		int tSize=_rawDapiImage.getNFrames();
//		ImageStack maskStack= new ImageStack(_rawDapiImage.getWidth(), _rawDapiImage.getHeight());
//		ImageStack rawStack=_rawDapiImage.getStack();
//		ImageProcessor maskProcessor;
//		//Roi[] sliceRois;
//		for (int tIndex=1;tIndex<=tSize;tIndex++){
//			maskProcessor=waterSegmentor.findMaxima(rawStack.getProcessor(tIndex),20,nucThresh,MaximumFinder.SEGMENTED,false,false);
////			sliceRois=segmentNucleiOnSlice(_rawDapiImage, tIndex, _data);
////			if(sliceRois==null)
////				continue;
////			roiList=Arrays.asList(sliceRois);
////			//for (Roi nucRoi:sliceRois)
////			//	roiList.addAll(sliceRois);//.add(nucRoi);
//			maskStack.addSlice(maskProcessor);
//		}
//		
//		ImagePlus processedImage=new ImagePlus("Nuclei Masks Image", maskStack);
//		_data.showDebugImage(processedImage, "Nuclei masks image", true, null);
//		return processedImage;//roiList.toArray(new Roi[roiList.size()]);
//		
//			
//	}
	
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
