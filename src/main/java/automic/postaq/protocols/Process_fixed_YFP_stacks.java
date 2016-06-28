package automic.postaq.protocols;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.steps.cells.Step_ExtractSlice;
import automic.postaq.steps.cells.Step_GetStackMaxProjection;
import automic.postaq.steps.cells.Step_SegmentCellsBrightFieldStack;
import automic.postaq.steps.cells.Step_SegmentDapi;
import automic.postaq.steps.frap.PostAcquisitionAbstractStep;
import automic.postaq.steps.frap.Step_MergeMoveCondition;

public class Process_fixed_YFP_stacks implements ProtocolInterface {
	
	@Override
	public PostAcquisitionAbstractStep[] getStepsArray()throws Exception{
		
		List<PostAcquisitionAbstractStep> stepList=new ArrayList<PostAcquisitionAbstractStep>();
		
		//PostAcquisitionAbstractStep[] steps=new PostAcquisitionAbstractStep[4];
		PostAcquisitionAbstractStep step;
		
		//move and condition table
		step=new Step_MergeMoveCondition();
        step.parseInputSettingValue("Well Position File Tag", "AFocus");
        step.parseInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
        step.parseInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
        step.parseInputSettingValue("Experiment Column Tag", "Experiment.Tag");
        step.parseInputSettingValue("Well Column Tag", "Well");
		stepList.add(step);
        //steps[0]=step;
		
		//project YFP
        step=new Step_GetStackMaxProjection();
        step.parseInputSettingValue("Input Image Tag", "YFP");
        step.parseInputSettingValue("Output Image Tag", "YFP.max");
        step.parseInputSettingValue("Channel Index", 1);
        step.parseInputSettingValue("Time Index", 1);
		stepList.add(step);
        //steps[1]=step;
		
		//project DAPI
        step=new Step_GetStackMaxProjection();
        step.parseInputSettingValue("Input Image Tag", "DAPI");
        step.parseInputSettingValue("Output Image Tag", "DAPI.max");
        step.parseInputSettingValue("Channel Index", 1);
        step.parseInputSettingValue("Time Index", 1);
		stepList.add(step);
        //steps[2]=step;
		
		//extract slice from brightfield stack
        step=new Step_ExtractSlice();
        step.parseInputSettingValue("Input Image Tag", "DAPI");
        step.parseInputSettingValue("Output Image Tag", "BrightField.slice");
        step.parseInputSettingValue("Channel Index", 2);
        step.parseInputSettingValue("Time Index", 1);
        step.parseInputSettingValue("Slice Index", 3);
        stepList.add(step);
        //steps[3]=step;
        
        //segment nuclei
        step=new Step_SegmentDapi();
        step.parseInputSettingValue("Segmented Nuclei Roi Tag", "Nuclei.Roi");
        step.parseInputSettingValue("DAPI Image Tag", "DAPI.max");
        stepList.add(step);
        //
		
        //segment nuclei
        step=new Step_SegmentCellsBrightFieldStack();
        step.parseInputSettingValue("Segmented Nuclei Roi Tag", "Nuclei.Roi");
        step.parseInputSettingValue("Segmented Cells Roi Tag", "Cells.Roi");
        step.parseInputSettingValue("Bright Field Image Tag", "DAPI");
        step.parseInputSettingValue("Bright Field Channel Index", 2);
        stepList.add(step);
        //

        
        
        return stepList.toArray(new PostAcquisitionAbstractStep[stepList.size()]);
	}
}
