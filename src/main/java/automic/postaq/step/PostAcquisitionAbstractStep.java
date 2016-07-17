package automic.postaq.step;


import java.io.File;

import automic.table.TableModel;
import automic.table.TableProcessor;

public abstract class PostAcquisitionAbstractStep {
			
	protected PostAcquisitionAbstractStep() {
		this.parameterContainer = this.getParameterContainer();
	}
	
	private ParameterContainer parameterContainer;
	
	private TableModel workingTable=null;
	private TableProcessor workingProcessor=null;
	
	private File inputTableFile;
	private File outputTableFile;
	
	public void initialise(File _inputTableFile, File _outputTableFile)throws Exception{
		inputTableFile=_inputTableFile;
		outputTableFile=_outputTableFile;
		workingTable=new TableModel(inputTableFile);
		workingProcessor=new TableProcessor(workingTable);
	}
	
	public abstract String getStepName();
	
	/**
	 * add columns to the table where analysis results will be stored
	 * @param _table
	 */
	public abstract void addNewColumnsToTableProcessor()throws Exception;
	
	public abstract ParameterContainer getParameterContainer();
	
	public abstract String[] getInputSettingKeys();
	
	public abstract void parseInputSettingValue(String _key, Object _value)throws Exception;
	
	public abstract void doBeforeIteratingThroughDatasets()throws Exception;
	
	public abstract void doWithEachDataset(int _rowIndex)throws Exception;
	
	public void doAfterIteratingThroughDatasets()throws Exception{};
	
	public void showDebug()throws Exception{};
	
	public void setWorkingTable(TableModel _table){
		workingTable=_table;
		workingProcessor=new TableProcessor(workingTable);
	}
	
	public TableModel getWorkingTable(){
		return workingTable;
	}

	public TableProcessor getWorkingProcessor(){
		return workingProcessor;
	}

	public String getAnalysisPath(){
		return (outputTableFile!=null)?outputTableFile.getParent():null;
	}
	
	public void saveTableOutput()throws Exception{
		if (outputTableFile==null)
			throw new Exception("Output Table file is not defined");
		
		if(!workingTable.isRootPath(outputTableFile.getParent()))
			workingTable.setRootPathDeep(outputTableFile.getParent());
		
		workingTable.writeNewFile(outputTableFile.getName(), true);
		
	}
}
