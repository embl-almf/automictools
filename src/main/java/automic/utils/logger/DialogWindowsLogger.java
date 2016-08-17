package automic.utils.logger;

import ij.IJ;
import ij.gui.WaitForUserDialog;
import ij.text.TextPanel;

public class DialogWindowsLogger implements Logger{
	TextPanel outputTextPanel=null;
	
	public DialogWindowsLogger() {}
	
	@Override
	public void sendMessage(String _message){
		IJ.showMessage("Message", _message);
		new WaitForUserDialog(_message).show();
	}

	@Override
	public void sendErrorMessage(String _message){
		IJ.error("Error", _message);
	}


	@Override
	public void sendWarningMessage(String _message){
		IJ.showMessage("Warning", _message);
	}

	@Override
	public void sendInfoMessage(String _message){
		IJ.showMessage("Info", _message);
	}
	
	
	@Override
	public void sendUpdatedMessage(String _message){
		throw new UnsupportedOperationException("DialogWindow Logger can not update strings");
	}

	@Override
	public void sendExceptionMessage(String _message,Exception _ex){
		String exceptionString=(_ex==null)?"null":_ex.getMessage();
		sendErrorMessage(String.format("Exception raised %s. Program message %s", exceptionString,_message));
	}
}
