package automic.postaq.step;

import java.io.File;
import java.util.Date;

import automic.Settings;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiser;
import automic.utils.DebugVisualiserSettings;
import ij.ImagePlus;
import ij.gui.Overlay;

public class StepConfiguration {
	
	//private ParameterCollection parameterCollection;
	
	private TableModel workingTable=null;
	private TableProcessor workingProcessor=null;
	
	private File inputTableFile=null;
	private File outputTableFile=null;
	
	private DebugVisualiser debugVisualiser=null;
	boolean debugFlag=false;
	
	protected StepConfiguration() {}
	
	public void initialise(File _inputTableFile, File _outputTableFile)throws Exception{
		inputTableFile=_inputTableFile;
		outputTableFile=_outputTableFile;
		workingTable=new TableModel(inputTableFile);
		workingProcessor=new TableProcessor(workingTable);
	}
	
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

	//methods to work with debug
	public void setDebug(boolean _debug, DebugVisualiserSettings _settings){
		debugFlag=_debug;
		if (!debugFlag){
			debugVisualiser=null;
			return;
		}
		if(_settings==null)
			throw new NullPointerException("Trying to debug the step which currently has no defined Debug Visualisation settings");
		debugVisualiser=new DebugVisualiser(_settings);
	}
	
	public void showDebugImage(ImagePlus _image,String _title,boolean _imageCopy,Overlay _overlay){
		if(!debugFlag)return;
		debugVisualiser.addImage(_image, _title, _imageCopy, _overlay);
	}
	
	public void showDebugMessage(String _message){
		if(!debugFlag)return;
		System.out.println(String.format("%s [Debug message]: %s",Settings.dateFormat.format(new Date()),_message));
	}
	
	public void closeDebugImages(){
		if(!debugFlag)return;
		debugVisualiser.closeAllImages();
	}
	
//	//methods to work with parameters
//	public ParameterCollection getParameterCollection(){
//		return parameterCollection;
//	}
//	
//	public Parameter
//	
//	public Collection<String> getInputSettingKeys(){
//		return parameterCollection.getParametersIndetifiers();
//	}
//	
//	/**
//	 * needed to set parameter in the predefined pipeline (code or script)
//	 * @param _key
//	 * @param _value
//	 * @throws Exception when provided parameter object can not be casted to the expected parameter type
//	 */
//	public void setInputSettingValue(String _key, Object _value){
//		parameterCollection.setParameterValue(_key,_value);
//	}
//	
//	/**
//	 * 
//	 * @param _key
//	 * @param _stringValue
//	 * @throws Exception when can not parse _stringValue to the right Object type
//	 */
//	public void parseInputStringSettingValue(String _key, String _stringValue)throws Exception{
//		parameterCollection.setParameterValueFromString(_key,_stringValue);
//	}
}
