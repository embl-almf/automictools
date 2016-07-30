package automic.postaq.step;

import automic.parameters.ParameterCollection;

public class RunningStep {
	StepConfiguration configuration;
	StepFunctions functions;
	ParameterCollection parameters;
	
	public RunningStep(StepFunctions _functions){
		functions=_functions;
		parameters=functions.createParameterCollection();
		configuration=null;
	}
	
	public ParameterCollection getParameterCollection(){
		return parameters;
	}
	
	public String getStepName(){
		return functions.getClass().getSimpleName();
	}
	
	/**
	 * needed to set parameter in the predefined pipeline (code or script)
	 * @param _key
	 * @param _value
	 * @throws Exception when provided parameter object can not be casted to the expected parameter type
	 */
	public void setInputSettingValue(String _key, Object _value){
		parameters.setParameterValue(_key,_value);
	}
	
	/**
	 * 
	 * @param _key
	 * @param _stringValue
	 * @throws Exception when can not parse _stringValue to the right Object type
	 */
	public void parseInputStringSettingValue(String _key, String _stringValue)throws Exception{
		parameters.setParameterValueFromString(_key,_stringValue);
	}

}
