package automic.postaq.step;

import automic.parameters.ParameterCollection;
import automic.utils.DebugVisualiserSettings;

public interface StepFunctions {

	String getStepInformation();

	ParameterCollection createParameterCollection();
	
	void parseInputSettingValues(ParameterCollection _stepParameterCollection);

	
	/**
	 *  Perfore before iterating through datasets.
	 *  For example, add columns to the table where analysis results will be stored.
	 * @param _configuration is configuration of the step
	 */
	void doBeforeIteratingThroughDatasets(StepConfiguration _configuration) throws Exception;

	void doWithEachDataset(StepConfiguration _configuration,int _rowIndex) throws Exception;

	void doAfterIteratingThroughDatasets(StepConfiguration _configuration) throws Exception;

	DebugVisualiserSettings getDebugVisualiserSettings();
}