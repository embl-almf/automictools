import ij.IJ;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


public abstract class AH_Utils {
	public static int getNumTag(String _fnm,char _tag)throws Exception{
		final Pattern patW=Pattern.compile("_W\\d\\d\\d\\d");
		final Pattern patP=Pattern.compile("_P\\d\\d\\d\\d");
		final Pattern patT=Pattern.compile("_T\\d\\d\\d\\d");

		Matcher match;
		if (Character.compare('W', _tag)==0)
			match=patW.matcher(_fnm);
		else if (Character.compare('P', _tag)==0)
			match=patP.matcher(_fnm);
		else if (Character.compare('T', _tag)==0)
			match=patT.matcher(_fnm);
		else
			throw new Exception("No match for the file name");
		if(!match.find())	
			return -1;
		return Integer.parseInt(_fnm.substring(match.start()+2, match.end()));
	}
	
	public static void generErrMsg(String _title, String _msg){
		if (_title==null) _title="null";
		if (_msg==null)   _msg="null";
		IJ.error(_title, _msg);
	}
	
	public static void generErrMsg(String _title, Exception _ex){
		if (_ex==null)
			generErrMsg(_title,"null");
		else
			generErrMsg(_title,_ex.getMessage());
		
	}
	
}
