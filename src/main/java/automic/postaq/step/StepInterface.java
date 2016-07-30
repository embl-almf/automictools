package automic.postaq.step;

import automic.parameters.ParameterCollection;

public interface StepInterface {

	String getStepName();

	ParameterCollection createParameterCollection();
	
	void parseInputSettingValues(ParameterCollection _stepParameterCollection);

	
	/**
	 * add columns to the table where analysis results will be stored
	 * @param _table
	 */
	void addNewColumnsToTableProcessor() throws Exception;

	void doBeforeIteratingThroughDatasets() throws Exception;

	void doWithEachDataset(int _rowIndex) throws Exception;

	void doAfterIteratingThroughDatasets() throws Exception;


}