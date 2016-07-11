package automic.postaq.protocols;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.steps.cargo.Step_GetStackFilterColor;
import automic.postaq.steps.cargo.Step_GetStackMaxProjection2Col;
//import automic.postaq.steps.cells.Step_GetStackMaxProjection;
import automic.postaq.steps.frap.PostAcquisitionAbstractStep;
import automic.postaq.steps.frap.Step_GetZoomRois;
import automic.postaq.steps.frap.Step_MergeMoveCondition;
//import automic.postaq.steps.frap.Step_PrepareFilesForFrapAnalyser_noRef;
//import automic.postaq.steps.frap.Step_SegmentTrackQuantifyFrap_TrackMate;
public class Process_FRAP_ERES_Cargo implements ProtocolInterface {
	
	@Override
	public PostAcquisitionAbstractStep[] getStepsArray()throws Exception{
		
		List<PostAcquisitionAbstractStep> stepList=new ArrayList<PostAcquisitionAbstractStep>();

		//PostAcquisitionAbstractStep[] steps=new PostAcquisitionAbstractStep[4];
		PostAcquisitionAbstractStep step;
		
		step=new Step_MergeMoveCondition();
		//step.parseInputSettingValue("Analysis path", protocolCombiner.analysisPath);
		step.parseInputSettingValue("Well Position File Tag", "AFocus");
		step.parseInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
		step.parseInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
		step.parseInputSettingValue("Experiment Column Tag", "Experiment.Tag");
		step.parseInputSettingValue("Well Column Tag", "Well");
		stepList.add(step);//steps[0]=step;
		
		step=new Step_GetZoomRois();
		step.parseInputSettingValue("Low Zoom Image Tag", "Z1.CFPYFP");
		step.parseInputSettingValue("High Zoom Image Tag", "HZ.CFPYFP");
		step.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.parseInputSettingValue("Zoom X tag", "Zoom.X");
		step.parseInputSettingValue("Zoom Y tag", "Zoom.Y");
		stepList.add(step);//steps[1]=step;
		
		//project low zoom images
        step=new Step_GetStackMaxProjection2Col();
        step.parseInputSettingValue("Input Image Tag", "Z1.CFPYFP");
        step.parseInputSettingValue("Output Image Tag", "Z1.CFPYFP.max");
        step.parseInputSettingValue("Filter radius", 1.0);
		stepList.add(step);
		
		//project low high images
        step=new Step_GetStackMaxProjection2Col();
        step.parseInputSettingValue("Input Image Tag", "HZ.CFPYFP");
        step.parseInputSettingValue("Output Image Tag", "HZ.CFPYFP.max");
        step.parseInputSettingValue("Filter radius", 0.5);
		stepList.add(step);
		
		//color low zoom stack
        step=new Step_GetStackFilterColor();
        step.parseInputSettingValue("Input Image Tag", "Z1.CFPYFP");
        step.parseInputSettingValue("Output Image Tag", "Z1.CFPYFP.col");
        step.parseInputSettingValue("Filter radius", 1.0);
		stepList.add(step);

		//color high zoom stack
        step=new Step_GetStackFilterColor();
        step.parseInputSettingValue("Input Image Tag", "HZ.CFPYFP");
        step.parseInputSettingValue("Output Image Tag", "HZ.CFPYFP.col");
        step.parseInputSettingValue("Filter radius", 0.5);
		stepList.add(step);
		

		
//		step=new Step_SegmentTrackQuantifyFrap_TrackMate();//new Step_SegmentTrackQuantifyFrap_upd();//new Step_SegmentTrackQuantifyFrap();
//		step.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
//		step.parseInputSettingValue("Bleach ROI tag", "Bleach.Roi");
//		step.parseInputSettingValue("Number of prebleach images", 10);
//		steps[2]=step;
//		
//		step=new Step_PrepareFilesForFrapAnalyser_noRef();
//		step.parseInputSettingValue("FRAP File Tag", "Quant.FRAP.Table");
//		step.parseInputSettingValue("Ref File Tag", "Quant.Ref.Table");
//		step.parseInputSettingValue("FRAP Column Tag", "FRAP");
//		step.parseInputSettingValue("Ref Column Tag", "Ref");
//		step.parseInputSettingValue("Factor Tag", "Experiment.Tag");
//		steps[3]=step;
		
		//return steps;
		return stepList.toArray(new PostAcquisitionAbstractStep[stepList.size()]);
	}
}
