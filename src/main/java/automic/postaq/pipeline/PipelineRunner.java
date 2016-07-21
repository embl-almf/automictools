package automic.postaq.pipeline;

import automic.Settings;
import automic.postaq.step.AbstractStep;
import automic.postaq.step.StepRunner;
import automic.utils.FileUtils;
import automic.utils.IndexRange;
import automic.utils.Utils;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.WindowManager;
import ij.plugin.frame.RoiManager;
import ij.text.TextPanel;
import ij.text.TextWindow;

import java.awt.Window;
import java.io.File;
import java.nio.file.Paths;
import java.text.DateFormat;
import java.util.Date;

public class PipelineRunner {
	public static boolean hideLogAndRm=true;
	static TextPanel outputTextPanel=null;
	//public PipelineFactory pipelineFactory;
	
	private	PipelineInterface	pipeline=null;		//pipeline to run
	private AbstractStep[]		pipelineSteps=null;
	
	private PipelineInput 		pipelineInput=null;	//settings to run the pipeline
	private String 				analysisPath;
	private IndexRange 			stepLoopRange;
	
	public PipelineRunner(PipelineInterface _pipelineToRun){
		setPipeline(_pipelineToRun);
	}
	
	public PipelineRunner(PipelineInterface _pipelineToRun, PipelineInput _pipelineInput){
		setPipeline(_pipelineToRun);
		this.setPipelineInput(_pipelineInput);
	}
	
	public void setPipeline(PipelineInterface _pipelineToRun){
		pipeline=_pipelineToRun;
		try{
			pipelineSteps=pipeline.getStepsArray();
		}catch (Exception ex){
			throw new RuntimeException("Unable to identify pipelien steps in PipelineRunner");
		}
	}
	
	public void setPipelineInput(PipelineInput _pipelineInput){
		pipelineInput=_pipelineInput;
		analysisPath=Paths.get(_pipelineInput.dataPath, _pipelineInput.subPathAnalysis).toString();
	}
	
	public void runPipeline()throws Exception{
		if (pipeline==null)
			throw new Exception("Pipeline is not defined");
		if (pipelineInput==null)
			throw new Exception("Pipeline input is not defined");

		
		final DateFormat dateTimeFormat = Settings.dateFormat;
		stepLoopRange=new IndexRange(pipelineInput.startStep, pipelineInput.endStep, pipelineSteps.length);
		if(stepLoopRange.start==0)	FileUtils.createCleanFolder(new File(analysisPath));
		
		
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		Window logWindow=null;
		
		long startTime,endTime;
		startTime=System.currentTimeMillis();
		
		if (outputTextPanel==null)
			outputTextPanel=new TextWindow("AutoMic analysis log","",400,300).getTextPanel();
		StepRunner.setTextPanel(outputTextPanel);
		
		outputTextPanel.append("Protocol start at "+dateTimeFormat.format(new Date(startTime)));
		
		if(hideLogAndRm){
			IJ.log("");
			logWindow=WindowManager.getWindow("Log");
			logWindow.setVisible(false);
			rMan.setVisible(false);
		}
		try{
			for (int stepIndex=stepLoopRange.start;stepIndex<stepLoopRange.end;stepIndex++){
				StepRunner.run(pipelineSteps[stepIndex], getStepInputFile(stepIndex), getStepOutputFile(stepIndex), -1,pipelineInput.startDataset, pipelineInput.endDataset);
			}
		}catch(Exception ex){
			Utils.generateErrorMessage("Exception raised when running protocol "+pipeline.getClass().getName(), ex);
		}
		
		if(hideLogAndRm){
			logWindow.setVisible(true);
			rMan.setVisible(true);
		}
		endTime=System.currentTimeMillis();
		outputTextPanel.append("Protocol end at "+dateTimeFormat.format(new Date(endTime)));
		outputTextPanel.append("Execution time: "+Utils.getTimeString(endTime-startTime));
	}
	
	private File getStepOutputFile(int _stepIndex){
		String fileName=String.format("analysisSummary_%s_step%d",pipelineSteps[_stepIndex].getStepName(),_stepIndex);
		if(_stepIndex==(pipelineSteps.length-1))
			fileName+="_final";
		return new File(analysisPath,fileName+".txt");
	}
	
	private File getStepInputFile(int _stepIndex){
		if(_stepIndex==0)
			return new File(pipelineInput.dataPath,pipelineInput.globalExperimentTableName);
		return getStepOutputFile(_stepIndex-1);
	}
	
	public File getLastOutputTableFile(){
		return getStepOutputFile(stepLoopRange.end-1);
	}
	

	
}
