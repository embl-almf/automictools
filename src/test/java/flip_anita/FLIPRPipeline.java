package flip_anita;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.pipeline.predefined.PredefinedPipelineSteps;
import automic.postaq.step.RunningStep;
import automic.postaq.step.RunningStepFactory;
import automic.postaq.step.cell.Step_SegmentCellWatershed_Time_immob;
import automic.postaq.step.cell.Step_SegmentDapi_Time_immob;
import automic.postaq.step.flipr.Step_AlignTime;
import automic.postaq.step.flipr.Step_DeleteFrames;
import automic.postaq.step.flipr.Step_ExtractSeries;
import automic.postaq.step.flipr.Step_FilterCells;
import automic.postaq.step.flipr.Step_QuantifyCells;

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
		
		//align time points
		step=new RunningStepFactory(Step_AlignTime.class).create();
		step.setInputSettingValue("Reference Channel Index", 1);
		step.setInputSettingValue("Rejection Roi Tag", "Rejection.Roi");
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
        step.setInputSettingValue("Input Channel Index", 2);
        step.setInputSettingValue("Nuclei Masks Image Tag", "Nuclei.Mask");
        
        step.setInputSettingValue("Minimal cell size", 500.0);
        //step.setInputSettingValue("Filter Size Cells", 5.0);
        step.setInputSettingValue("Cells Threshold", 30.0);
        
        stepList.add(step);

        //filter cells
        step=new RunningStepFactory(Step_FilterCells.class).create();
        step.setInputSettingValue("Cells Roi Tag", "Cells.Roi");
        step.setInputSettingValue("Input Image Tag", "Aligned.Series");
        step.setInputSettingValue("DAPI Channel Index", 1);
        step.setInputSettingValue("FLIPR Channel Index", 2);
        step.setInputSettingValue("Filtered Cells Roi Tag", "Filtered.Cells.Roi");
        step.setInputSettingValue("Rejection Roi Tag", "Rejection.Roi");
        
        step.setInputSettingValue("Median filter radius", 	1.0);
        step.setInputSettingValue("Minimal cell size", 		400.0);
        step.setInputSettingValue("Maximal cell size", 		10000.0);
        step.setInputSettingValue("Maximal DAPI intensity", 255.0);
        step.setInputSettingValue("Maximal FLIPR intensity", 254.0);
        
        step.setInputSettingValue("Cells Identified Tag", "Cells.Found");
        
        stepList.add(step);
        
        //quantify cells
        step=new RunningStepFactory(Step_QuantifyCells.class).create();
        step.setInputSettingValue("Cells Roi Tag", "Filtered.Cells.Roi");
        step.setInputSettingValue("Input Image Tag", "Aligned.Series");
        step.setInputSettingValue("Input Channel Index", 2);
        step.setInputSettingValue("Mean Intensity Table Tag", "Mean.Intensity.Tables");
        step.setInputSettingValue("Integrated Intensity Table Tag", "Integrated.Intensity.Tables");

        
        step.setInputSettingValue("Cells Identified Tag", "Cells.Found");
        
        stepList.add(step);
        
		return stepList;
	}
}

