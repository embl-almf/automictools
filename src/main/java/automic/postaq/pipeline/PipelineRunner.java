package automic.postaq.pipeline;

import automic.Settings;
import automic.parameters.Parameter;
import automic.parameters.ParameterCollection;
import automic.postaq.step.AbstractStep;
import automic.postaq.step.StepRunner;
import automic.utils.FileUtils;
import automic.utils.IndexRange;
import automic.utils.Utils;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.WindowManager;
import ij.plugin.frame.RoiManager;

import java.awt.Window;
import java.io.File;
import java.nio.file.Paths;
import java.text.DateFormat;
import java.util.Date;
import java.util.Set;

public class PipelineRunner {
	public static boolean hideLogAndRm=true;
	
	//public PipelineFactory pipelineFactory;
	
	private	PipelineInterface	pipeline=null;		//pipeline to run
	private int pipelineLength;
	
	private PipelineInput 		pipelineInput=null;	//settings to run the pipeline
	private String 				analysisPath;
	private IndexRange 			stepLoopRange;
	
	private Logger				logger;
	
	public PipelineRunner(PipelineInterface _pipelineToRun){
		setPipeline(_pipelineToRun);
		logger=new TextWindowLogger("AutoMic analysis log");
	}
	
	public PipelineRunner(PipelineInterface _pipelineToRun, PipelineInput _pipelineInput){
		setPipeline(_pipelineToRun);
		this.setPipelineInput(_pipelineInput);
	}
	
	public void setPipeline(PipelineInterface _pipelineToRun){
		pipeline=_pipelineToRun;
		fillWithDefaultAndValidateSettings();
		pipelineLength=pipeline.getStepsArray().length;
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
		
		
		AbstractStep[] pipelineSteps=pipeline.getStepsArray();
		
		
		
		final DateFormat dateTimeFormat = Settings.dateFormat;
		stepLoopRange=new IndexRange(pipelineInput.startStep, pipelineInput.endStep, pipelineSteps.length);
		if(stepLoopRange.start==0)	FileUtils.createCleanFolder(new File(analysisPath));
		
		
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		Window logWindow=null;
		
		long startTime,endTime;
		startTime=System.currentTimeMillis();
		
		
		
		logger.sendMessage("Protocol start at "+dateTimeFormat.format(new Date(startTime)));
		
		if(hideLogAndRm){
			IJ.log("");
			logWindow=WindowManager.getWindow("Log");
			logWindow.setVisible(false);
			rMan.setVisible(false);
		}
		
		StepRunner stepRunner=StepRunner.getInstance();
		stepRunner.setLogger(logger);
		try{
			for (int stepIndex=stepLoopRange.start;stepIndex<stepLoopRange.end;stepIndex++){
				stepRunner.run(pipelineSteps[stepIndex], getStepInputFile(stepIndex), getStepOutputFile(stepIndex), -1,pipelineInput.startDataset, pipelineInput.endDataset);
			}
		}catch(Exception ex){
			Utils.generateErrorMessage("Exception raised when running protocol "+pipeline.getClass().getName(), ex);
		}
		
		if(hideLogAndRm){
			logWindow.setVisible(true);
			rMan.setVisible(true);
		}
		endTime=System.currentTimeMillis();
		logger.sendMessage("Protocol end at "+dateTimeFormat.format(new Date(endTime)));
		logger.sendMessage("Execution time: "+Utils.getTimeString(endTime-startTime));
	}
	
	private File getStepOutputFile(int _stepIndex){
		String fileName=String.format("analysisSummary_%s_step%d",getPipelineStep(_stepIndex).getStepName(),_stepIndex);
		if(_stepIndex==(pipelineLength-1))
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
	
	private AbstractStep getPipelineStep(int _stepIndex){
		return pipeline.getStepsArray()[_stepIndex];
	}
	
	public void fillWithDefaultAndValidateSettings(){
		ParameterCollection parameters;
		Set<String> parameterKeys;
		Parameter parameter;
		
		
		for (AbstractStep step:pipeline.getStepsArray()){
			parameters=step.getParameterCollection();
			parameterKeys=parameters.getParametersIndetifiers();
			for (String key:parameterKeys){
				parameter=parameters.getParameterObject(key);
				if(parameter.isDefined()) continue;
				if(parameter.hasDefault()){
					parameter.setUnderfinedValueFromDefault();
					logger.sendWarningMessage(String.format("Parameter %s of the step %s is set by its default value %s", key,step.getStepName(),parameter.getStringValue()));
				}else{
					logger.sendErrorMessage(String.format("Parameter %s of the step %s is not specified and has not default value. Processing willl be aborted", key,step.getStepName()));
					throw new IllegalStateException("Problem with pipeline consistency");
				}
				
			}
		}
	}
}
