package automic.postaq.pipeline;

import automic.postaq.step.StepInterface;

public class PipelineReader{
	PipelineInterface pipeline;
	
	public PipelineReader(PipelineInterface _pipeline) {
		pipeline=_pipeline;
	}
	
	public String[] getStepNames(){
		StepInterface[] steps=pipeline.getStepsArray();
		int nSteps=steps.length;
		String[] stepNames=new String[nSteps];
		for (int i=0;i<steps.length;i++)
			stepNames[i]=steps[i].getStepName();
		
		return stepNames;
	}
}
