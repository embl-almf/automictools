package automic.postaq.step.flipr;

import java.awt.Color;
import java.io.File;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ParticleFilterer;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.plugin.Duplicator;
import ij.plugin.RoiEnlarger;
import ij.plugin.ZProjector;

public class Step_FilterCells implements StepFunctions {
	//input parameters
	
	String	cellsRoiTag;
	String	filteredCellsRoiTag;
	String	inputImageTag;
	int		dapiChannelIndex;
	int		fliprChannelIndex;
	String 	rejectionRoiTag;
	
	double medianFilterRadius;
	double	cellSizeMin;
	double	cellSizeMax;
	double 	dapiIntensMax;
	double 	fliprIntensMax;
	
	
	//non-passed parameters
	String cellIdentTag="Cells.Found";
	
	
	Duplicator duplicator;
	ZProjector maxProjector;
	
	@Override
	public String getStepInformation(){
		return "Quantify cells in time series";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Cells Roi Tag",			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("DAPI Channel Index", 		null, null, ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("FLIPR Channel Index", 		null, null, ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Filtered Cells Roi Tag",	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Rejection Roi Tag", 		null, null, ParameterType.STRING_PARAMETER);
		
		
		newParameterCollection.addParameter("Median filter radius",		null, null, ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Minimal cell size",		null, null, ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Maximal cell size",		null, null, ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Maximal DAPI intensity",	null, null, ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Maximal FLIPR intensity",	null, null, ParameterType.DOUBLE_PARAMETER);

		//parameters with default values
		
		newParameterCollection.addParameter("Cells Identified Tag",		null, cellIdentTag,	ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		cellsRoiTag=		(String)_stepParameterCollection.getParameterValue("Cells Roi Tag");
		filteredCellsRoiTag=(String)_stepParameterCollection.getParameterValue("Filtered Cells Roi Tag");
		inputImageTag=		(String)_stepParameterCollection.getParameterValue("Input Image Tag");
		dapiChannelIndex=	(Integer)_stepParameterCollection.getParameterValue("DAPI Channel Index");
		fliprChannelIndex=	(Integer)_stepParameterCollection.getParameterValue("FLIPR Channel Index");
		rejectionRoiTag=	(String)_stepParameterCollection.getParameterStringValue("Rejection Roi Tag");
		
		medianFilterRadius=	(double)_stepParameterCollection.getParameterValue("Median filter radius");
		cellSizeMin=		(double)_stepParameterCollection.getParameterValue("Minimal cell size");
		cellSizeMax=		(double)_stepParameterCollection.getParameterValue("Maximal cell size");
		dapiIntensMax=		(double)_stepParameterCollection.getParameterValue("Maximal DAPI intensity");
		fliprIntensMax=		(double)_stepParameterCollection.getParameterValue("Maximal FLIPR intensity");
		
		cellIdentTag=		(String)_stepParameterCollection.getParameterValue("Cells Identified Tag");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(filteredCellsRoiTag, "ROI");
		
		duplicator=new Duplicator();
		maxProjector=new ZProjector();
		maxProjector.setMethod(ZProjector.MAX_METHOD);
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		if(!workingTable.getBooleanValue(_rowIndex, cellIdentTag))return;
		
		ImagePlus cellImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, inputImageTag, "IMG"));
		//int nTimePoints=cellImage.getNFrames();

		
		ImagePlus dapiImage=duplicator.run(cellImage, dapiChannelIndex, dapiChannelIndex, 1, cellImage.getNSlices(), 1, cellImage.getNFrames());
		IJ.run(dapiImage, "Median...", String.format("radius%f stack", medianFilterRadius));
		
		ImagePlus fliprImage=duplicator.run(cellImage, fliprChannelIndex, fliprChannelIndex, 1, cellImage.getNSlices(), 1, cellImage.getNFrames());	
		IJ.run(fliprImage, "Median...", String.format("radius%f stack", medianFilterRadius));
		
		maxProjector.setImage(dapiImage);
		maxProjector.doProjection();
		ImagePlus dapiImageMax=maxProjector.getProjection();		

		maxProjector.setImage(fliprImage);
		maxProjector.doProjection();
		ImagePlus fliprImageMax=maxProjector.getProjection();
		
		
		
		Roi[] cellRois=ROIManipulator2D.flsToRois(workingTable.getFile(_rowIndex, cellsRoiTag, "ROI"));
		_data.showDebugImage(fliprImageMax, "Non-filtered cells", true, cellRois);
		
		ParticleFilterer roiFilter=new ParticleFilterer(fliprImageMax.getProcessor(), cellRois);
		roiFilter.filterThr(ParticleFilterer.AREA, cellSizeMin, cellSizeMax);
		_data.showDebugImage(fliprImageMax, "Filter by size", true, roiFilter.getPassedRois());
		roiFilter.filterThr(ParticleFilterer.MAX, 0, fliprIntensMax);
		_data.showDebugImage(fliprImageMax, "Filter by FLIPR intensity", true, roiFilter.getPassedRois());
		
		//filter to be not in or touching rejection ROI
		ShapeRoi frameRoi=ROIManipulator2D.getFrameRoi(cellImage, 1);
		File rejectionRoiFile=workingTable.getFile(_rowIndex, rejectionRoiTag, "ROI");
		if (rejectionRoiFile.exists()){
			Roi rejectionRoi=ROIManipulator2D.flsToRois(rejectionRoiFile)[0];
			rejectionRoi=RoiEnlarger.enlarge(ROIManipulator2D.flsToRois(rejectionRoiFile)[0],1);
			_data.showDebugImage(fliprImageMax, "Max FLIPR image with rejection ROI from file", true, rejectionRoi);
			frameRoi=frameRoi.or(new ShapeRoi(RoiEnlarger.enlarge(rejectionRoi,1)));
		}else
			_data.showDebugMessage("Rejection ROI is not defined");

		_data.showDebugImage(fliprImageMax, "Max FLIPR image with rejection ROI enlarged", true, frameRoi);
		roiFilter.filterNotInRoi(frameRoi);
		_data.showDebugImage(fliprImageMax, "Filter by position", true, roiFilter.getPassedRois());
		
		//filter for maximal DAPI intensity
		roiFilter.setProcessor(dapiImageMax.getProcessor());
		roiFilter.filterThr(ParticleFilterer.MAX, 0, dapiIntensMax);
		
		
		Roi[] filteredCellRois=roiFilter.getPassedRois();
		ROIManipulator2D.paintRoisStroke(filteredCellRois, Color.cyan);
		_data.showDebugImage(fliprImageMax, "Filter by DAPI intensity", true, filteredCellRois);

		
		if (filteredCellRois==null){
			workingTable.setBooleanValue(false, _rowIndex, cellIdentTag);
			return;
		}
		
		String datasetName=String.format("Dataset_%05d",_rowIndex+1);
		workingProcessor.saveRoisToTable(_rowIndex, filteredCellRois, filteredCellsRoiTag, datasetName);
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,10,2);
	}
}
