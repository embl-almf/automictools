package automic.postaq.steps;


import automic.table.TableModel;

public interface PostAcquisitionStepInterface {
	
	/**
	 * add columns to the table where analysis results will be stored
	 * @param _table
	 */
	public abstract void addNewColumnsToTheTable(TableModel _table)throws Exception;
	
	public abstract String[] getOutputFolderNames();
	
	public abstract String[] getInputSettingKeys();
	
	public abstract void parseInputSettingValues(Object[] _values);
	
	public abstract void doWithDataset(TableModel _table, int _rowIndex)throws Exception;
	
	
}
