package automic.postaq.step.flipr;

import java.io.File;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.ImagePlus;

public class Step_ExtractSeries implements StepFunctions {
	//default parameters values
	private final String DEFAULT_RAW_IMAGE_TAG=	"Raw.Data";
	private final String DEFAULT_SERIES_NUMBER_TAG="Series";
	private final String DEFAULT_EXTRACTED_SERIES_TAG="Extracted.Series";
	
	//input parameters
	
	String rawImageTag;
	String seriesNumberTag;
	String extractedSeriesTag;
	
	@Override
	public String getStepInformation(){
		return "Extract Series";
	}
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		//parameters without default values
		
		//parameters with default values
		newParameterCollection.addParameter("Raw File Tag", 		null, DEFAULT_RAW_IMAGE_TAG, 		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Series Number Tag",	null, DEFAULT_SERIES_NUMBER_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Extracted Series Tag", null, DEFAULT_EXTRACTED_SERIES_TAG, ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		
		rawImageTag=		(String)_stepParameterCollection.getParameterValue("Raw File Tag");
		seriesNumberTag=	(String)_stepParameterCollection.getParameterValue("Series Number Tag");
		extractedSeriesTag=	(String)_stepParameterCollection.getParameterValue("Extracted Series Tag");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		_data.getWorkingTable().setRootPathDeep(_data.getAnalysisPath());
		
		TableProcessor tableProcessor=_data.getWorkingProcessor();
		
		tableProcessor.addFileColumns(extractedSeriesTag, "IMG");
	}

	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		TableModel workingTable=_data.getWorkingTable();
		
		final String outputFileName=String.format("Dataset %05d", _rowIndex+1);
		
		File inputFile=workingProcessor.getFile(_rowIndex, rawImageTag, "IMGS");
		
		ImagePlus[] allSeries=ImageOpenerWithBioformats.openImageSeries(inputFile);
		
		ImagePlus targetSeries=allSeries[(int)workingTable.getNumericValue(_rowIndex, seriesNumberTag)-1];
		
		workingProcessor.saveImageToTable(_rowIndex, targetSeries, extractedSeriesTag, outputFileName);
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}

	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
