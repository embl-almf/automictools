package automic.postaq.pipeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import automic.parameters.Parameter;
import automic.parameters.ParameterCollection;
import automic.postaq.pipeline.predefined.PredefinedPipelineSteps;
import automic.postaq.step.AbstractStep;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;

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
		PipelineInterface pipeline=new PipelineBuilder(processingSteps);
		this.fillWithDefaultAndValidateSettings(pipeline);
		return pipeline;
	}
	
	private void fillWithDefaultAndValidateSettings(PipelineInterface _pipeline){
		ParameterCollection parameters;
		Set<String> parameterKeys;
		Parameter parameter;
		
		Logger logger=ApplicationLogger.getLogger();
		
		for (AbstractStep step:_pipeline.getStepsArray()){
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
