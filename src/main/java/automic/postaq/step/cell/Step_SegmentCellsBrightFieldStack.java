package automic.postaq.step.cell;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpener;
//import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
//import ij.gui.Roi;
import ij.plugin.Duplicator;

public class Step_SegmentCellsBrightFieldStack implements StepFunctions {
	//input parameters
	
	String nucleiRoiTag;
	String brightFieldImageTag;
	String cellsRoiTag;
	String backgroundRoiTag;
	int brightFieldChannelIndex;
	
	//?variables referenced by different functions
	Duplicator duplicator;
	ImageOpener imageOpener;
	
	@Override
	public String getStepInformation(){
		return "Segment cells brightField";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Pre-Segmented Nuclei Roi Tag",	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Cells Roi Tag",		 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Background Roi Tag",	 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bright Field Image Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bright Field Channel Index",	null, null, ParameterType.INT_PARAMETER);
		
		//parameters with default values
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		nucleiRoiTag=			(String)_stepParameterCollection.getParameterValue("Pre-Segmented Nuclei Roi Tag");
		cellsRoiTag=			(String)_stepParameterCollection.getParameterValue("Cells Roi Tag");
		backgroundRoiTag=		(String)_stepParameterCollection.getParameterValue("Background Roi Tag");
		brightFieldImageTag=	(String)_stepParameterCollection.getParameterValue("Bright Field Image Tag");
		brightFieldChannelIndex=(int)	_stepParameterCollection.getParameterValue("Bright Field Channel Index");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(cellsRoiTag, "ROI");
		workingProcessor.addFileColumns(backgroundRoiTag, "ROI");
		
		duplicator=new Duplicator();
		imageOpener=new ImageOpener();
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		if(!workingTable.getBooleanValue(_rowIndex, "Success")) return;
		
		ImagePlus brightImageStack=imageOpener.openImage(workingTable.getFile(_rowIndex, brightFieldImageTag, "IMG"));
		
		if(brightImageStack.getNDimensions()>3)
			brightImageStack=duplicator.run(brightImageStack, brightFieldChannelIndex, brightFieldChannelIndex, 1, brightImageStack.getNSlices(), 1, 1);
			
		IJ.run(brightImageStack, "Grays", "");
		_data.showDebugImage(brightImageStack, "Original image in gray", true, null);

		Roi[] nucRois=ROIManipulator2D.flsToRois(workingTable.getFile(_rowIndex, nucleiRoiTag,"ROI"));
		_data.showDebugImage(brightImageStack, "Original image in gray with nucRois", true, ROIManipulator2D.roisToOverlay(nucRois));
		
		return;
	}

	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-2,10,10,2);
	}
}
