package automic.postaq.protocols;

import automic.postaq.steps.PostAcquisitionStepRunner;
import automic.table.ManualControlFrame;
import automic.table.TableModel;
import automic.utils.Utils;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.WindowManager;
import ij.plugin.frame.RoiManager;
import ij.text.TextPanel;
import ij.text.TextWindow;

import java.awt.Window;
import java.text.SimpleDateFormat;
import java.util.Date;

public abstract class ProtocolRunner {
	public static boolean hideLogAndRm=true;
	static TextPanel outputTextPanel=null;
	static ProtocolCombiner protocolCombiner;

	
	public static void runProtocol(ProtocolInterface _protocol,String[] _input,String _options)throws Exception{
		protocolCombiner=new ProtocolCombiner(_protocol.getStepsArray());
		
		final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
		
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		Window logWindow=null;
		
		long startTime,endTime;
		startTime=System.currentTimeMillis();
		
		if (outputTextPanel==null)
			outputTextPanel=new TextWindow("AutoMic analysis log","",400,300).getTextPanel();
		PostAcquisitionStepRunner.setTextPanel(outputTextPanel);
		
		outputTextPanel.append("Protocol start at "+dateTimeFormat.format(new Date(startTime)));
		
		if(hideLogAndRm){
			IJ.log("");
			logWindow=WindowManager.getWindow("Log");
			logWindow.setVisible(false);
			rMan.setVisible(false);
		}
		try{
			if((_input!=null)&&(_input.length>0)){//parse input
				protocolCombiner.parseProtocolInput(new ProtocolInput(_input));
			}else{//default hard-coded input
				protocolCombiner.parseProtocolInput(getDefaultInput());
			}
			
			protocolCombiner.runProtocol();
			//_protocol.runProtocol(_options);
		}catch(Exception ex){
			Utils.generErrMsg("Exception raised when running protocol "+_protocol.getClass().getName(), ex);
		}
		
		if(hideLogAndRm){
			logWindow.setVisible(true);
			rMan.setVisible(true);
		}
		endTime=System.currentTimeMillis();
		outputTextPanel.append("Protocol end at "+dateTimeFormat.format(new Date(endTime)));
		outputTextPanel.append("Execution time: "+Utils.getTimeString(endTime-startTime));
	
	}
	
	public static ProtocolInput getDefaultInput(){
		ProtocolInput protocolInput=new ProtocolInput();
		protocolInput.dataPath="C:/tempDat/VSVG experiments/14052016--AutoFRAP--Sec23--Cargo";//"C:/tempDat/VSVG experiments/12042016--AutoFRAP--cargo";
		protocolInput.subPathAnalysis ="Analysis-22062016-2";
		protocolInput.globalExperimentTableName="summary_global_manual.txt";
		//protocolInput.startStep=2;
		//protocolInput.endStep=3;
		//protocolInput.startDataset=6;
		//protocolInput.endDataset=6;
		
		return protocolInput;
	}
	
	public static void main(String[] args)throws Exception{
		new ImageJ();
		
		ProtocolInterface protocolObject=new Process_FRAP_ERES_TrackMate_NoRef();
		
		//String stepId="step1";
		runProtocol(protocolObject, args, null);
		try{
			ManualControlFrame frame=new ManualControlFrame(new TableModel(protocolCombiner.getLastOutputTableFile()));
			frame.setVisible(true);
		}catch(Exception ex){
			Utils.generErrMsg("Result visualisation crashed", ex);
		}
	}
}
