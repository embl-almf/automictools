package automic.postaq.pipeline;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.pipeline.predefined.PredefinedPipelineSteps;
import automic.postaq.step.AbstractStep;

class PipelineBuilder implements PipelineInterface{
	AbstractStep[] processingSteps;
	
	public PipelineBuilder(AbstractStep[] _stepArray){
		processingSteps=_stepArray;
	}
	
	public PipelineBuilder(List<AbstractStep> _stepList) {
		processingSteps=_stepList.toArray(new AbstractStep[_stepList.size()]) ;
	}
	
	@Override
	public AbstractStep[] getStepsArray(){
		return processingSteps;
	}
}

public class PipelineFactory{
	List<AbstractStep> processingSteps;
	
	public PipelineFactory(){
		processingSteps=new ArrayList<AbstractStep>();
	}
	
	public PipelineFactory(AbstractStep[] _analysisSteps){
		this();
		for (AbstractStep step:_analysisSteps)
			this.addStep(step);
	}
	
	public PipelineFactory(List<AbstractStep> _analysisSteps){
		processingSteps=_analysisSteps;
	}
	
	public PipelineFactory(PredefinedPipelineSteps _predefinedSteps){
		this(_predefinedSteps.createStepsList());
	}
	
	public void addStep(AbstractStep _analysisStep){
		processingSteps.add(_analysisStep);
	}
	
	public PipelineInterface getPipeline(){
		return new PipelineBuilder(processingSteps);
	}
}
