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
//import ij.ImageStack;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.ZProjector;
import ij.plugin.filter.MaximumFinder;
import ij.process.ImageProcessor;


public class Step_SegmentDapi_Time_immob implements StepFunctions {
	//input parameters
	
	String segmentedNucleiRoiTag;
	String segmentedNucleiMasksTag;
	String dapiImageTag;
	int channelIndex;
	
	//non-passed parameters
	double nucMinSize=3000;
	double nucFilterSize=10;
	double nucThresh=10000;
	double watershedTolerance=500;
	//int radiusOtsu=10;
	int    nProjectSlices=0;
	String nucIdentTag="Nuclei.Found";
	
	Duplicator duplicator;
	//Auto_Local_Threshold localThresholder;
	MaximumFinder waterSegmentor;
	ZProjector medianProjector;
	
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
		
		newParameterCollection.addParameter("Minimal nucleus size", 	null, nucMinSize, 			ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Filter Size Nucleus",		null, nucFilterSize,		ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Nucleus Threshold",		null, nucThresh,			ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Watershed Tolerance",		null, watershedTolerance,	ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Slices to Project",		null, nProjectSlices,		ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Nuclei Identified Tag",	null, nucIdentTag,			ParameterType.STRING_PARAMETER);
		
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
		watershedTolerance=	(Double)_stepParameterCollection.getParameterValue("Watershed Tolerance");
		nProjectSlices=		(Integer)_stepParameterCollection.getParameterValue("Slices to Project");
		nucIdentTag=		(String)_stepParameterCollection.getParameterValue("Nuclei Identified Tag");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedNucleiRoiTag, "ROI");
		workingProcessor.addFileColumns(segmentedNucleiMasksTag, "IMG");
		workingProcessor.addValueColumn(nucIdentTag, "BOOL");
		
		duplicator=new Duplicator();
		waterSegmentor=new MaximumFinder();
		medianProjector=new ZProjector();
		medianProjector.setMethod(ZProjector.MEDIAN_METHOD);
		
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		ImagePlus dapiImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, dapiImageTag, "IMG"));
		//dapiImage.show();
		if ((dapiImage.getNChannels()>1)||(channelIndex>1))
			dapiImage=duplicator.run(dapiImage, channelIndex, channelIndex, 1, dapiImage.getNSlices(), 1, dapiImage.getNFrames());
		IJ.run(dapiImage, "32-bit", "");	
		ImagePlus maskImage=segmentNuclei(dapiImage,_data);
		
		String datasetName=String.format("Dataset_%05d",_rowIndex+1);
		
		workingProcessor.saveImageToTable(_rowIndex, maskImage, segmentedNucleiMasksTag, datasetName);
		Roi [] nucleiRoi=ROIManipulator2D.maskToRois(maskImage);
		ROIManipulator2D.paintRoisStroke(nucleiRoi, Color.BLUE);
		
		_data.showDebugImage(dapiImage, "DAPI image with ROIs", true, nucleiRoi);
		
		if (ROIManipulator2D.isEmptyRoiArr(nucleiRoi)){
			workingProcessor.setValue(false, _rowIndex, nucIdentTag, "BOOL");
		}
		else{
			workingProcessor.setValue(true, _rowIndex, nucIdentTag, "BOOL");
			workingProcessor.saveRoisToTable(_rowIndex, nucleiRoi, segmentedNucleiRoiTag, datasetName);
		}
		
		return;
	}
	
	private ImagePlus segmentNuclei(ImagePlus _rawDapiImage,StepData _data)throws Exception{
		
		_data.showDebugImage(_rawDapiImage, "Original image", true);

		IJ.run(_rawDapiImage, "Median...", String.format("radius=%f stack",nucFilterSize));
		
		_data.showDebugImage(_rawDapiImage, "Filtered nuclei image", true);
		
		medianProjector.setImage(_rawDapiImage);
		medianProjector.setStartSlice(1);
		medianProjector.setStopSlice((nProjectSlices==0)?_rawDapiImage.getStackSize():nProjectSlices);
		medianProjector.doProjection();
		ImagePlus projectedNucleiImage=medianProjector.getProjection();
		
		_data.showDebugImage(projectedNucleiImage, "Projected nuclei image", true);
		
		//int tSize=_rawDapiImage.getNFrames();

		ImageProcessor maskProcessor=waterSegmentor.findMaxima(projectedNucleiImage.getProcessor(),watershedTolerance,nucThresh,MaximumFinder.SEGMENTED,false,false);
		
		ImagePlus processedImage=new ImagePlus("Nuclei Masks Image", maskProcessor);
		_data.showDebugImage(processedImage, "Nuclei masks image", true);
		return processedImage;
	}
	
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,10,2);
	}
}
