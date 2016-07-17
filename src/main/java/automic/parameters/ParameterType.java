package automic.parameters;

/**
 * 
 * Abstract class that defines types of possible parameters in two representations: strings and integers
 * It specifies conversions between these two types and and corresponding conversions of the values. 
 *
 */
public abstract class ParameterType{
	public static final int UNCLASSIFIED_PARAMETER	=0x00000000;
	public static final int STRING_PARAMETER		=0x00000001;	//"STRING"
	public static final int INT_PARAMETER			=0x00000010;	//"DOUBLE"
	public static final int DOUBLE_PARAMETER		=0x00000100;	//"INT"
	public static final int BOOL_PARAMETER			=0x00001000;	//"BOOL"
	
	public static String convertTypeIntToString(int _intType){
		switch(_intType){
			case STRING_PARAMETER:	return "STRING";
			case INT_PARAMETER:		return "INT";
			case DOUBLE_PARAMETER:	return "DOUBLE";
			case BOOL_PARAMETER:	return "BOOL";
			default: 				return null;
		}
	}

	public static int convertTypeStringToInt(String _stringType){
		switch(_stringType){
			case "STRING":	return STRING_PARAMETER;
			case "INT":		return INT_PARAMETER;
			case "DOUBLE":	return DOUBLE_PARAMETER;
			case "BOOL":	return BOOL_PARAMETER;
			default: 		return UNCLASSIFIED_PARAMETER;
		}
	}
	
	public static String convertToString(Object _value,int _type){
		//TODO: implement
		return null;
	}
	
	public static String convertToString(Object _value,String _type){
		return convertToString(_value, convertTypeStringToInt(_type));
	}
	
	public static Object parseToObject(String _stringValue,int _type){
		//TODO: implement
		return null;
	}
	
	public static Object parseToObject(String _stringValue,String _type){
		return parseToObject(_stringValue, convertTypeStringToInt(_type));
	}
	
	public static boolean isTypeMatching(Object _value,int _type){
		//TODO: implement
		return false;
	}
	
	public static boolean isTypeMatching(Object _value,String _type){
		return isTypeMatching(_value, convertTypeStringToInt(_type));
	}

	
}
