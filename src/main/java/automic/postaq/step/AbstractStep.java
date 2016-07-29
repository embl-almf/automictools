package automic.postaq.step;

import java.io.File;
import java.util.Collection;
import java.util.Date;

import automic.Settings;
import automic.parameters.ParameterCollection;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiser;
import automic.utils.DebugVisualiserSettings;
import ij.ImagePlus;
import ij.gui.Overlay;

public abstract class AbstractStep {
	
	private ParameterCollection parameterCollection;
	
	private TableModel workingTable=null;
	private TableProcessor workingProcessor=null;
	
	private File inputTableFile;
	private File outputTableFile;
	
	private DebugVisualiser debugVisualiser=null;
	boolean debugFlag=false;
	
	protected AbstractStep() {}
	
	public void initialise(File _inputTableFile, File _outputTableFile)throws Exception{
		inputTableFile=_inputTableFile;
		outputTableFile=_outputTableFile;
		workingTable=new TableModel(inputTableFile);
		workingProcessor=new TableProcessor(workingTable);
		
		this.parseInputSettingValues(parameterCollection);
	}
	
	public abstract String getStepName();
	
	/**
	 * add columns to the table where analysis results will be stored
	 * @param _table
	 */
	public abstract void addNewColumnsToTableProcessor()throws Exception;
	
	public abstract void doBeforeIteratingThroughDatasets()throws Exception;
	
	public abstract void doWithEachDataset(int _rowIndex)throws Exception;
	
	public void doAfterIteratingThroughDatasets()throws Exception{};
	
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
	
	//methods for step debugging
	protected abstract DebugVisualiserSettings getDebugVisualiserSettings();
	
	public void setDebug(boolean _debug){
		debugFlag=_debug;
		if (!debugFlag){
			debugVisualiser=null;
			return;
		}
		DebugVisualiserSettings settings=getDebugVisualiserSettings();
		if(settings==null)
			throw new NullPointerException("Trying to debug the step which currently has no defined Debug Visualisation settings");
		debugVisualiser=new DebugVisualiser(settings);
	}
	
	protected void showDebugImage(ImagePlus _image,String _title,boolean _imageCopy,Overlay _overlay){
		if(!debugFlag)return;
		debugVisualiser.addImage(_image, _title, _imageCopy, _overlay);
	}
	
	protected void showDebugMessage(String _message){
		if(!debugFlag)return;
		System.out.println(String.format("%s [Debug message]: %s",Settings.dateFormat.format(new Date()),_message));
	}
	
	public void closeDebugImages(){
		if(!debugFlag)return;
		debugVisualiser.closeAllImages();
	}
	
	
	//methods to work with parameters
	public ParameterCollection getParameterCollection(){
		return parameterCollection;
	}
	
	public Collection<String> getInputSettingKeys(){
		return parameterCollection.getParametersIndetifiers();
	}
	
	public abstract ParameterCollection createParameterCollection();
	
	/**
	 * needed to set parameter in the predefined pipeline (code or script)
	 * @param _key
	 * @param _value
	 * @throws Exception when provided parameter object can not be casted to the expected parameter type
	 */
	public void setInputSettingValue(String _key, Object _value){
		parameterCollection.setParameterValue(_key,_value);
	}
	
	/**
	 * 
	 * @param _key
	 * @param _stringValue
	 * @throws Exception when can not parse _stringValue to the right Object type
	 */
	public void parseInputStringSettingValue(String _key, String _stringValue)throws Exception{
		parameterCollection.setParameterValueFromString(_key,_stringValue);
	}
	
	protected abstract void parseInputSettingValues(ParameterCollection _stepParameterCollection);
	
}
