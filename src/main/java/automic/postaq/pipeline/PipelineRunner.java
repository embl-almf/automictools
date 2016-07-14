package automic.postaq.pipeline;

import automic.postaq.pipeline.predefined.Process_fixed_YFP_stacks;
import automic.postaq.step.PostAcquisitionStepRunner;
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

public abstract class PipelineRunner {
	public static boolean hideLogAndRm=true;
	static TextPanel outputTextPanel=null;
	public static PipelineCombiner protocolCombiner;

	
	public static void runProtocol(PipelineInterface _protocol,String[] _input)throws Exception{
		protocolCombiner=new PipelineCombiner(_protocol.getStepsArray());
		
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
				protocolCombiner.parseProtocolInput(new PipelineInput(_input));
			}else{//default hard-coded input
				protocolCombiner.parseProtocolInput(getDefaultInput());
			}
			
			protocolCombiner.runProtocol();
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
	
	public static PipelineInput getDefaultInput(){
		PipelineInput protocolInput=new PipelineInput();
		protocolInput.dataPath="C:/tempDat/Cell_stacks_drug_Fatima_Summer2016/08072016--Sec23 stacks--fixed--siRNA";
		protocolInput.subPathAnalysis ="Analysis1-12072016_gr1";
		protocolInput.globalExperimentTableName="summary_global_manual_gr1.txt";
		protocolInput.startStep=0;
		protocolInput.endStep=3;
		//protocolInput.startDataset=3;
		//protocolInput.endDataset=3;
		
		return protocolInput;
	}
	
	public static void main(String[] args)throws Exception{
		new ImageJ();
		
		PipelineInterface protocolObject=new Process_fixed_YFP_stacks();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
		
		//String stepId="step1";
		runProtocol(protocolObject, args);
		try{
			ManualControlFrame frame=new ManualControlFrame(new TableModel(protocolCombiner.getLastOutputTableFile()));
			frame.setVisible(true);
		}catch(Exception ex){
			Utils.generErrMsg("Result visualisation crashed", ex);
		}
	}
}
