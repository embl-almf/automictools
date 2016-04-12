package automic.postaq.steps;

import java.util.Map;

import ah.utils.FileUtils;
import automic.table.TableModel;

public abstract class PostAcquisitionStepRunner{
	public static void run(TableModel _table,PostAcquisitionStepInterface _step, Map<String,Object> _inputSettings, String _outputTableName,int _saveoutputTableIterations)throws Exception{
		_step.parseInputSettingValues(getInputValues(_inputSettings,_step.getInputSettingKeys()));
		FileUtils.createCleanFolders(_table.getRootPath(),  _step.getOutputFolderNames());
		
		_step.addNewColumnsToTheTable(_table);
		
		int counter=0;
		int nData=_table.getRowCount();
		for(int i=0;i<nData;i++){
			_step.doWithDataset(_table, i);
			if(_outputTableName!=null){
				counter++;
				if(counter>=_saveoutputTableIterations){
					_table.writeNewFile(_outputTableName, true);
					counter=0;
				}
			}
		}
		if(_outputTableName!=null){
			_table.writeNewFile(_outputTableName, true);
		}
	}
	
	public static Object[] getInputValues(Map<String,Object> _inputSettings,String[] _keys) throws Exception{
		if(_keys==null) return null;
		int nInputs=_keys.length;
		
		Object[] inputValues=new Object[nInputs];
		
		for (int i=0;i<nInputs;i++){
			String key=_keys[i];
			if(key==null)
				throw new Exception("Argument key can not be null");
			Object value=_inputSettings.get(key);
			if (value==null)
				throw new Exception("Setting value for the key "+key+" is not defined");
			inputValues[i]=value;
		}
		
		return inputValues;
	}
	
}
