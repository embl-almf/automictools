package automic.utils.logger;

import ij.text.TextPanel;
import ij.text.TextWindow;

public class TextWindowLogger implements Logger{
	TextPanel outputTextPanel=null;
	
	public TextWindowLogger(String _windowName) {
		outputTextPanel=new TextWindow(_windowName,"",400,300).getTextPanel();
	}
	
	@Override
	public void sendMessage(String _message){
		outputTextPanel.append(_message);
	}

	@Override
	public void sendErrorMessage(String _message){
		outputTextPanel.append(String.format("[ERROR]: %s", _message));
	}


	@Override
	public void sendWarningMessage(String _message){
		outputTextPanel.append(String.format("[WARNING]: %s", _message));
	}

	@Override
	public void sendInfoMessage(String _message){
		outputTextPanel.append(String.format("[INFO]: %s", _message));
		
	}
	
	
	@Override
	public void sendUpdatedMessage(String _message){
		
		int outputLineIndex=outputTextPanel.getLineCount()-1;
		outputTextPanel.setLine(outputLineIndex, _message);
	}
	
	@Override
	public void sendExceptionMessage(String _message,Exception _ex){
		String exceptionString=(_ex==null)?"null":_ex.getMessage();
		sendErrorMessage(String.format("Exception raised: \"%s\". Program message: \"%s\"", exceptionString,_message));
	}
}
