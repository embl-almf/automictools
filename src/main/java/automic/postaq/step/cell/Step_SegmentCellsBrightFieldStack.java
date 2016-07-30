package automic.postaq.step.cell;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepConfiguration;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.Duplicator;

public class Step_SegmentCellsBrightFieldStack implements StepFunctions {
	//input parameters
	
	String segmentedNucleiTag;
	String brightFieldImageTag;
	String segmentedCellsTag;
	int brightFieldChannelIndex;
	
	//?variables referenced by different functions
	ImagePlus brightImageStack=null;
	Roi [] nucRois=null;
	Duplicator duplicator;
	
	@Override
	public String getStepInformation(){
		return "Segment cells brightField";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Segmented Nuclei Roi Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Segmented Cells Roi Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bright Field Image Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bright Field Channel Index",	null, null, ParameterType.INT_PARAMETER);
		
		//parameters with default values
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		segmentedNucleiTag=		(String)_stepParameterCollection.getParameterValue("Segmented Nuclei Roi Tag");
		segmentedCellsTag=		(String)_stepParameterCollection.getParameterValue("Segmented Cells Roi Tag");
		brightFieldImageTag=	(String)_stepParameterCollection.getParameterValue("Bright Field Image Tag");
		brightFieldChannelIndex=(int)	_stepParameterCollection.getParameterValue("Bright Field Channel Index");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		TableProcessor workingProcessor=_configuration.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedCellsTag, "ROI");
		
		duplicator=new Duplicator();
	}
	
	@Override
	public void doWithEachDataset(StepConfiguration _configuration,int _rowIndex)throws Exception{
		TableModel workingTable=_configuration.getWorkingTable();
		//TableProcessor workingProcessor=this.getWorkingProcessor();
		
		if(!workingTable.getBooleanValue(_rowIndex, "Success")) return;
		
		brightImageStack=ImageOpenerWithBioformats.openImage(workingTable.getFile(_rowIndex, brightFieldImageTag, "IMG"));
		if(brightImageStack.getNDimensions()>3)
			brightImageStack=duplicator.run(brightImageStack, brightFieldChannelIndex, brightFieldChannelIndex, 1, brightImageStack.getNSlices(), 1, 1);
			
		IJ.run(brightImageStack, "Grays", "");
		_configuration.showDebugImage(brightImageStack, "Original image in gray", true, null);
		
		_configuration.showDebugImage(brightImageStack, "Original image in gray with nucRois", true, ROIManipulator2D.roisToOverlay(nucRois));
		
		return;
	}

	@Override
	public void doAfterIteratingThroughDatasets(StepConfiguration _configuration) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-2,10,10,2);
	}
}
