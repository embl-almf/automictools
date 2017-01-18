package flip_anita;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.pipeline.predefined.PredefinedPipelineSteps;
import automic.postaq.step.RunningStep;
import automic.postaq.step.RunningStepFactory;
import automic.postaq.step.cell.Step_SegmentCellWatershed_Time_immob;
import automic.postaq.step.cell.Step_SegmentDapi_Time_immob;

public class FLIPRPipeline implements PredefinedPipelineSteps {
	
	@Override
	public List<RunningStep> createStepsList()throws Exception{
		
		List<RunningStep> stepList=new ArrayList<RunningStep>();
		RunningStep step;
		
		//extract series for quantification
		step=new RunningStepFactory(Step_ExtractSeries.class).create();
		stepList.add(step);
		
		//remove empty slices
		step=new RunningStepFactory(Step_DeleteFrames.class).create();
		step.setInputSettingValue("Channel Index", 1);
		stepList.add(step);
		
		//remove empty slices
		step=new RunningStepFactory(Step_AlignTime.class).create();
		step.setInputSettingValue("Reference Channel Index", 1);
		stepList.add(step);
		
		//segment nuclei
        step=new RunningStepFactory(Step_SegmentDapi_Time_immob.class).create();
        step.setInputSettingValue("Segmented Nuclei Roi Tag", "Nuclei.Roi");
        step.setInputSettingValue("Segmented Nuclei Mask Tag", "Nuclei.Mask");
        step.setInputSettingValue("DAPI Image Tag", "Aligned.Series");
        step.setInputSettingValue("Input Channel Index", 1);
        
        step.setInputSettingValue("Minimal nucleus size", 100.0);
        step.setInputSettingValue("Filter Size Nucleus", 3.0);
        step.setInputSettingValue("Nucleus Threshold", 30.0);
        
        stepList.add(step);

        //segment cells
        step=new RunningStepFactory(Step_SegmentCellWatershed_Time_immob.class).create();
        step.setInputSettingValue("Segmented Cells Roi Tag", "Cells.Roi");
        step.setInputSettingValue("Segmented Cells Mask Tag","Cells.Mask");
        step.setInputSettingValue("Input Image Tag", "Aligned.Series");
        step.setInputSettingValue("Input Channel Index", 3);
        step.setInputSettingValue("Nuclei Masks Image Tag", "Nuclei.Mask");
        
        step.setInputSettingValue("Minimal cell size", 500.0);
        //step.setInputSettingValue("Filter Size Cells", 5.0);
        step.setInputSettingValue("Cells Threshold", 30.0);
        
        stepList.add(step);

        
		return stepList;
	}
}

