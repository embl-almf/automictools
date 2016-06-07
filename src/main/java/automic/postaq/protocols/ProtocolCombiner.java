package automic.postaq.protocols;

import java.io.File;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import ah.utils.FileUtils;
import ah.utils.IndexRange;
import automic.postaq.steps.PostAcquisitionAbstractStep;
import automic.postaq.steps.PostAcquisitionStepRunner;

public class ProtocolCombiner{
	List<PostAcquisitionAbstractStep> processingSteps;
	
	ProtocolInput input;
	String analysisPath;
	IndexRange loopRange;
	
	
	public ProtocolCombiner(){
		processingSteps=new ArrayList<PostAcquisitionAbstractStep>();
	}
	
	public ProtocolCombiner(PostAcquisitionAbstractStep[] _analysisSteps){
		this();
		for (PostAcquisitionAbstractStep step:_analysisSteps)
			this.addStep(step);
	}
	
	public void addStep(PostAcquisitionAbstractStep _analysisStep){
		processingSteps.add(_analysisStep);
	}
	
	public void parseProtocolInput(ProtocolInput _input){
		input=_input;
		analysisPath=Paths.get(input.dataPath, input.subPathAnalysis).toString();
		loopRange=new IndexRange(input.startStep, input.endStep, processingSteps.size());
	}
	
	public void runProtocol()throws Exception{
		
		if(loopRange.start==0)
			FileUtils.createCleanFolder(new File(analysisPath));
		
		for (int stepIndex=loopRange.start;stepIndex<loopRange.end;stepIndex++){
			PostAcquisitionStepRunner.run(processingSteps.get(stepIndex), getStepInputFile(stepIndex), getStepOutputFileName(stepIndex), -1,input.startDataset, input.endDataset);
		}
	}
	
	private String getStepOutputFileName(int _stepIndex){
		String fileName=String.format("analysisSummary_%s_step%d",processingSteps.get(_stepIndex),_stepIndex);
		if(_stepIndex==(processingSteps.size()-1))
			fileName+="_final";
		return fileName+".txt";
	}
	
	private File getStepInputFile(int _stepIndex){
		if(_stepIndex==0)
			return new File(input.dataPath,input.globalExperimentTableName);
		return new File(analysisPath,getStepOutputFileName(_stepIndex-1));
	}
	
	public File getLastOutputTableFile(){
		return new File(analysisPath,getStepOutputFileName(loopRange.end-1));
	}
	
}
