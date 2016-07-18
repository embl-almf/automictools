package automic.postaq.pipeline.predefined;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.step.AbstractStep;
import automic.postaq.step.Step_GetZoomRois;
import automic.postaq.step.Step_MergeMoveCondition;
import automic.postaq.step.cargo.Step_GetStackFilterColor;
import automic.postaq.step.cargo.Step_GetStackMaxProjection2Col;
//import automic.postaq.steps.frap.Step_PrepareFilesForFrapAnalyser_noRef;
//import automic.postaq.steps.frap.Step_SegmentTrackQuantifyFrap_TrackMate;
public class Process_FRAP_ERES_Cargo implements PipelineInterface {
	
	@Override
	public AbstractStep[] getStepsArray()throws Exception{
		
		List<AbstractStep> stepList=new ArrayList<AbstractStep>();

		//PostAcquisitionAbstractStep[] steps=new PostAcquisitionAbstractStep[4];
		AbstractStep step;
		
		step=new Step_MergeMoveCondition();
		//step.parseInputSettingValue("Analysis path", protocolCombiner.analysisPath);
		step.setInputSettingValue("Well Position File Tag", "AFocus");
		step.setInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
		step.setInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
		step.setInputSettingValue("Experiment Column Tag", "Experiment.Tag");
		step.setInputSettingValue("Well Column Tag", "Well");
		stepList.add(step);//steps[0]=step;
		
		step=new Step_GetZoomRois();
		step.setInputSettingValue("Low Zoom Image Tag", "Z1.CFPYFP");
		step.setInputSettingValue("High Zoom Image Tag", "HZ.CFPYFP");
		step.setInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.setInputSettingValue("Zoom X tag", "Zoom.X");
		step.setInputSettingValue("Zoom Y tag", "Zoom.Y");
		stepList.add(step);//steps[1]=step;
		
		//project low zoom images
        step=new Step_GetStackMaxProjection2Col();
        step.setInputSettingValue("Input Image Tag", "Z1.CFPYFP");
        step.setInputSettingValue("Output Image Tag", "Z1.CFPYFP.max");
        step.setInputSettingValue("Filter radius", 1.0);
		stepList.add(step);
		
		//project low high images
        step=new Step_GetStackMaxProjection2Col();
        step.setInputSettingValue("Input Image Tag", "HZ.CFPYFP");
        step.setInputSettingValue("Output Image Tag", "HZ.CFPYFP.max");
        step.setInputSettingValue("Filter radius", 0.5);
		stepList.add(step);
		
		//color low zoom stack
        step=new Step_GetStackFilterColor();
        step.setInputSettingValue("Input Image Tag", "Z1.CFPYFP");
        step.setInputSettingValue("Output Image Tag", "Z1.CFPYFP.col");
        step.setInputSettingValue("Filter radius", 1.0);
		stepList.add(step);

		//color high zoom stack
        step=new Step_GetStackFilterColor();
        step.setInputSettingValue("Input Image Tag", "HZ.CFPYFP");
        step.setInputSettingValue("Output Image Tag", "HZ.CFPYFP.col");
        step.setInputSettingValue("Filter radius", 0.5);
		stepList.add(step);
		

		
//		step=new Step_SegmentTrackQuantifyFrap_TrackMate();//new Step_SegmentTrackQuantifyFrap_upd();//new Step_SegmentTrackQuantifyFrap();
//		step.setInputSettingValue("FRAP Image Tag", "FRAP.YFP");
//		step.setInputSettingValue("Bleach ROI tag", "Bleach.Roi");
//		step.setInputSettingValue("Number of prebleach images", 10);
//		steps[2]=step;
//		
//		step=new Step_PrepareFilesForFrapAnalyser_noRef();
//		step.setInputSettingValue("FRAP File Tag", "Quant.FRAP.Table");
//		step.setInputSettingValue("Ref File Tag", "Quant.Ref.Table");
//		step.setInputSettingValue("FRAP Column Tag", "FRAP");
//		step.setInputSettingValue("Ref Column Tag", "Ref");
//		step.setInputSettingValue("Factor Tag", "Experiment.Tag");
//		steps[3]=step;
		
		//return steps;
		return stepList.toArray(new AbstractStep[stepList.size()]);
	}
}
