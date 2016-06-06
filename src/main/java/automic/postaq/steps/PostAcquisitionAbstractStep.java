package automic.postaq.steps;


import automic.table.TableModel;
//import automic.table.TableModel;
import automic.table.TableProcessor;

public abstract class PostAcquisitionAbstractStep {
	 private TableModel workingTable=null;
	 private TableProcessor workingProcessor=null;
	
	
	public abstract String getStepName();
	
	/**
	 * add columns to the table where analysis results will be stored
	 * @param _table
	 */
	public abstract void addNewColumnsToTableProcessor()throws Exception;
	
//	public abstract String[] getOutputFolderNames();
	
	public abstract String[] getInputSettingKeys();
	
	
	
	public abstract void parseInputSettingValue(String _key, Object _value)throws Exception;
	
	public abstract void doBeforeIteratingThroughDatasets()throws Exception;
	
	public abstract void doWithEachDataset(int _rowIndex)throws Exception;
	
	
	public TableModel getWorkingTable(){
		return workingTable;
	}

	public TableProcessor getWorkingProcessor(){
		return workingProcessor;
	}

	
	public void setWorkingTable(TableModel _table){
		workingTable=_table;
		workingProcessor=new TableProcessor(workingTable);
	}
	
}
