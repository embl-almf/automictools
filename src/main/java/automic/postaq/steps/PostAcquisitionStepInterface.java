package automic.postaq.steps;


//import automic.table.TableModel;
import automic.table.TableProcessor;

public interface PostAcquisitionStepInterface {
	
	public abstract String getStepName();
	
	/**
	 * add columns to the table where analysis results will be stored
	 * @param _table
	 */
	public abstract void addNewColumnsToTableProcessor(TableProcessor _tableProcessor)throws Exception;
	
//	public abstract String[] getOutputFolderNames();
	
	public abstract String[] getInputSettingKeys();
	
	
	
	public abstract void parseInputSettingValue(String _key, Object _value)throws Exception;
	
	public abstract void doBeforeIteratingThroughDatasets(TableProcessor _tableProcessor)throws Exception;
	
	public abstract void doWithEachDataset(TableProcessor _tableProcessor, int _rowIndex)throws Exception;
	
	
}
