package automic.parameters;

/**
 * Class representing values of the parameters and their types
 * Currently supposed 
 * @author Alex
 *
 */

public class Parameter {
	Object value=null;
	Object defaultValue=null;
	int type=ParameterType.UNCLASSIFIED_PARAMETER;
	
	/**
	 * create parameter by setting both actual and default values, both can be null 
	 * @param _value
	 * @param _defaultValue
	 * @param _type
	 */
	public Parameter (Object _value, Object _defaultValue, int _type){
		
		//TODO:check if actual and default values can be treated as the specified path
	}
	
	public Object getDefaultValue(){
		return defaultValue;
	}
	
	public Object getValue(){
		return value;
	}
	
	public void setValue(Object _newValue){
		value=_newValue;
		//TODO: check if new value can be treated as the specified path
	}

	public void setValueFromString(String _newValue){
		//value=_newValue;
		
		//TODO: implement parsing to the right type
		//TODO: check if new value can be treated as the specified path
	}

	
	public boolean isDefined(){
		return value!=null;
	}

	public boolean hasDefault(){
		return defaultValue!=null;
	}
	
	public void setUnderfinedValueFromDefault(){
		if((!isDefined())&&(hasDefault()))
			value=defaultValue;
	}
}
