package automic.postaq.protocols;
//import java.io.File;

import ah.utils.Utils;
import ah.utils.roi.ROIManipulator2D;
import automic.table.ManualControlFrame;
import automic.table.TableModel;
import ij.IJ;
import ij.ImageJ;
import ij.WindowManager;
import ij.plugin.frame.RoiManager;

import java.awt.Window;

public abstract class ProtocolRunner {
	public static boolean hideLogAndRm=true;
	
	
	
	public static void runProtocol(ProtocolInterface _protocol,String[] _input,String _options){
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		Window logWindow=null;
		
		if(hideLogAndRm){
			IJ.log("");
			logWindow=WindowManager.getWindow("Log");
			logWindow.setVisible(false);
			rMan.setVisible(false);
		}
		try{
			//_protocol.parseConsoleInput(_input);
			if((_input!=null)&&(_input.length>0)){//parse input
				_protocol.parseConsoleInput(_input);
			}else{//default hard-coded input
				_protocol.parseDefaultInput();
			}

			_protocol.runProtocol(_options);
		}catch(Exception ex){
			Utils.generErrMsg("Exception raised when running protocol "+_protocol.getClass().getName(), ex);
		}
		
		
		
		if(hideLogAndRm){
			logWindow.setVisible(true);
			rMan.setVisible(true);
		}
	}
	
	public static void main(String[] args)throws Exception{
		new ImageJ();
		
		Process_FRAP_ERES protocolObject=new Process_FRAP_ERES();
		
		
		String stepId="steps-all";
		
		runProtocol(protocolObject, args, stepId);
		
//		File tableFile;
//		switch(stepId){
//			case "step1":tableFile=new File(ProtocolObject.getAnalysisPath(),ProtocolObject.mergeTableName);break;
//			case "step2":tableFile=new File(ProtocolObject.getAnalysisPath(),ProtocolObject.quantTableName);break;
//			case "step3":tableFile=new File(ProtocolObject.getAnalysisPath(),ProtocolObject.finalTableName);break;
//			default:	 tableFile=new File(ProtocolObject.getAnalysisPath(),ProtocolObject.finalTableName);
//		}
		
		try{
			ManualControlFrame frame=new ManualControlFrame(new TableModel(protocolObject.getLastOutputTableFile()));
			frame.setVisible(true);
		}catch(Exception ex){
			Utils.generErrMsg("Result visualisation crashed", ex);
		}
	}
}
