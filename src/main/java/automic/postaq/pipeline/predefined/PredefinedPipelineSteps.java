package automic.postaq.pipeline.predefined;

import java.util.List;

import automic.postaq.step.AbstractStep;

public interface PredefinedPipelineSteps{
	
	public abstract List<AbstractStep> createStepsList();
}
