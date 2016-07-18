package automic.postaq.pipeline.predefined;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.step.AbstractStep;
import automic.postaq.step.Step_MergeMoveCondition;
import automic.postaq.step.cell.Step_ExtractSlice;
import automic.postaq.step.cell.Step_GetStackMaxProjection;
import automic.postaq.step.cell.Step_SegmentCellsBrightFieldStack;
import automic.postaq.step.cell.Step_SegmentDapi;

public class Process_fixed_YFP_stacks implements PipelineInterface {
	
	@Override
	public AbstractStep[] getStepsArray()throws Exception{
		
		List<AbstractStep> stepList=new ArrayList<AbstractStep>();
		
		//PostAcquisitionAbstractStep[] steps=new PostAcquisitionAbstractStep[4];
		AbstractStep step;
		
		//move and condition table
		step=new Step_MergeMoveCondition();
        step.setInputSettingValue("Well Position File Tag", "AFocus");
        step.setInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
        step.setInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
        step.setInputSettingValue("Experiment Column Tag", "Experiment.Tag");
        step.setInputSettingValue("Well Column Tag", "Well");
		stepList.add(step);
        //steps[0]=step;
		
		//project YFP
        step=new Step_GetStackMaxProjection();
        step.setInputSettingValue("Input Image Tag", "YFP");
        step.setInputSettingValue("Output Image Tag", "YFP.max");
        step.setInputSettingValue("Channel Index", 1);
        step.setInputSettingValue("Time Index", 1);
		stepList.add(step);
        //steps[1]=step;
		
		//project DAPI
        step=new Step_GetStackMaxProjection();
        step.setInputSettingValue("Input Image Tag", "DAPI");
        step.setInputSettingValue("Output Image Tag", "DAPI.max");
        step.setInputSettingValue("Channel Index", 1);
        step.setInputSettingValue("Time Index", 1);
		stepList.add(step);
        //steps[2]=step;
		
		//extract slice from brightfield stack
        step=new Step_ExtractSlice();
        step.setInputSettingValue("Input Image Tag", "DAPI");
        step.setInputSettingValue("Output Image Tag", "BrightField.slice");
        step.setInputSettingValue("Channel Index", 2);
        step.setInputSettingValue("Time Index", 1);
        step.setInputSettingValue("Slice Index", 3);
        stepList.add(step);
        //steps[3]=step;
        
        //segment nuclei
        step=new Step_SegmentDapi();
        step.setInputSettingValue("Segmented Nuclei Roi Tag", "Nuclei.Roi");
        step.setInputSettingValue("DAPI Image Tag", "DAPI.max");
        stepList.add(step);
        //
		
        //segment nuclei
        step=new Step_SegmentCellsBrightFieldStack();
        step.setInputSettingValue("Segmented Nuclei Roi Tag", "Nuclei.Roi");
        step.setInputSettingValue("Segmented Cells Roi Tag", "Cells.Roi");
        step.setInputSettingValue("Bright Field Image Tag", "DAPI");
        step.setInputSettingValue("Bright Field Channel Index", 2);
        stepList.add(step);
        //

        
        
        return stepList.toArray(new AbstractStep[stepList.size()]);
	}
}
