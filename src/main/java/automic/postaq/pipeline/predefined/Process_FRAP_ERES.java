package automic.postaq.pipeline.predefined;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.step.RunningStep;
import automic.postaq.step.RunningStepFactory;
import automic.postaq.step.frap.Step_GetZoomRois;
import automic.postaq.step.frap.Step_PrepareFilesForFrapAnalyser;
import automic.postaq.step.frap.Step_SegmentTrackQuantifyFrap_TrackMate;
import automic.postaq.step.frap.Step_GetFRAPBoundRatio;
import automic.postaq.step.table.Step_MergeMoveCondition;

public class Process_FRAP_ERES implements PredefinedPipelineSteps {
	
	@Override
	public List<RunningStep> createStepsList()throws Exception{
		
		List<RunningStep> stepList=new ArrayList<RunningStep>();
		RunningStep step;
		
		step=new RunningStepFactory(Step_MergeMoveCondition.class).create();
		//step.setInputSettingValue("Analysis path", protocolCombiner.analysisPath);
		step.setInputSettingValue("Well Position File Tag", "AFocus");
		step.setInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
		step.setInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
		step.setInputSettingValue("Experiment Column Tag", "Experiment.Tag");
		step.setInputSettingValue("Well Column Tag", "Well");
		stepList.add(step);
		
		step=new RunningStepFactory(Step_GetZoomRois.class).create();
		step.setInputSettingValue("Low Zoom Image Tag", "Z1.YFP");
		step.setInputSettingValue("High Zoom Image Tag", "HZ.YFP");
		step.setInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.setInputSettingValue("Zoom X tag", "Zoom.X");
		step.setInputSettingValue("Zoom Y tag", "Zoom.Y");
		stepList.add(step);
		
		step=new RunningStepFactory(Step_SegmentTrackQuantifyFrap_TrackMate.class).create();//Step_SegmentTrackQuantifyFrap_upd//Step_SegmentTrackQuantifyFrap
		step.setInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.setInputSettingValue("Bleach ROI tag", "Bleach.Roi");
		step.setInputSettingValue("Number of prebleach images", 10);
		stepList.add(step);
		
		step=new RunningStepFactory(Step_PrepareFilesForFrapAnalyser.class).create();
		step.setInputSettingValue("Input FRAP File Tag", "Quant.FRAP.Table");
		step.setInputSettingValue("Input Reference File Tag", "Quant.Ref.Table");
		step.setInputSettingValue("Input FRAP Column Tag", "FRAP");
		step.setInputSettingValue("Input Reference Column Tag", "Ref");
		step.setInputSettingValue("Condition Factor Tag", "Experiment.Tag");
		stepList.add(step);

		step=new RunningStepFactory(Step_GetFRAPBoundRatio.class).create();
		step.setInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.setInputSettingValue("Number of prebleach images", 10);
		stepList.add(step);

		
		return stepList;
	}
}
