package automic.postaq.protocols;

import automic.postaq.steps.PostAcquisitionAbstractStep;
import automic.postaq.steps.Step_GetZoomRois;
import automic.postaq.steps.Step_MergeMoveCondition;
import automic.postaq.steps.Step_PrepareFilesForFrapAnalyser;
import automic.postaq.steps.Step_SegmentTrackQuantifyFrap_upd;

public class Process_FRAP_ERES implements ProtocolInterface {
	
	public String dataPath;
	public String subPathAnalysis;
	public String globalExperimentTableName;
	public String mergeTableName="summary_Merged_step0.txt";
	public String zoomRoiTableName="summary_ZoomRois_step1.txt";
	public String quantTableName="summary_Quantified_step2.txt";
	public String finalTableName="summary_Final_step3.txt";//"summary_Final_step3.txt";
	public String tempTableName="Summary_temp.txt";
	
	public int processDatasets=-1;
	public int tempStepsWrite=-1;
	
	//private File lastOutputTableFile=null;
	
	//ProtocolCombiner protocolCombiner;
	

	@Override
	public PostAcquisitionAbstractStep[] getStepsArray()throws Exception{
		

		PostAcquisitionAbstractStep[] steps=new PostAcquisitionAbstractStep[4];
		PostAcquisitionAbstractStep step;
		
		step=new Step_MergeMoveCondition();
		//step.parseInputSettingValue("Analysis path", protocolCombiner.analysisPath);
		step.parseInputSettingValue("Well Position File Tag", "AFocus");
		step.parseInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
		step.parseInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
		step.parseInputSettingValue("Experiment Column Tag", "Experiment.Tag");
		step.parseInputSettingValue("Well Column Tag", "Well");
		steps[0]=step;
		
		step=new Step_GetZoomRois();
		step.parseInputSettingValue("Low Zoom Image Tag", "Z1.YFP");
		step.parseInputSettingValue("High Zoom Image Tag", "HZ.YFP");
		step.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.parseInputSettingValue("Zoom X tag", "Zoom.X");
		step.parseInputSettingValue("Zoom Y tag", "Zoom.Y");
		steps[1]=step;
		
		step=new Step_SegmentTrackQuantifyFrap_upd();//new Step_SegmentTrackQuantifyFrap();
		step.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step.parseInputSettingValue("Bleach ROI tag", "Bleach.Roi");
		step.parseInputSettingValue("Number of prebleach images", 10);
		steps[2]=step;
		
		step=new Step_PrepareFilesForFrapAnalyser();
		step.parseInputSettingValue("FRAP File Tag", "Quant.FRAP.Table");
		step.parseInputSettingValue("Ref File Tag", "Quant.Ref.Table");
		step.parseInputSettingValue("Ref Column Tag", "Ref");
		step.parseInputSettingValue("Factor Tag", "Experiment.Tag");
		steps[3]=step;
		
		return steps;
	}
	
	//@Override
//	public void runProtocol(String _options)throws Exception{
		//lastOutputTableFile=null;
//		protocolInput=new ProtocolInput(_options);
//		protocolCombiner.parseProtocolInput(protocolInput);
//		protocolCombiner.runProtocol();
		
//		switch(_options){
//			case "step0":this.runStep0();break;
//			case "step1":this.runStep1();break;
//			case "step2":this.runStep2();break;
//			case "step3":this.runStep3();break;
//			default:
//				this.runStep0();
//				this.runStep1();
//				this.runStep2();
//				this.runStep3();
//		}
//		

//	}
	
//	public void runStep0()throws Exception{
//
//		String analysisPath=getAnalysisPath();
//		FileUtils.createCleanFolder(new File(analysisPath));
//		
//		PostAcquisitionAbstractStep step0=new Step_MergeMoveCondition();
//		step0.parseInputSettingValue("Analysis path", getAnalysisPath());
//		step0.parseInputSettingValue("Well Position File Tag", "AFocus");
//		step0.parseInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
//		step0.parseInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
//		step0.parseInputSettingValue("Experiment Column Tag", "Experiment.Tag");
//		step0.parseInputSettingValue("Well Column Tag", "Well");
//		PostAcquisitionStepRunner.run(step0,new File(dataPath,globalExperimentTableName), mergeTableName, tempStepsWrite,0,processDatasets);
//		
//		this.setLastOutputTableFile(new File(getAnalysisPath(),mergeTableName)); 
//		
//		
//		
//		//TableModel mergedTable=TableTools.mergeTables(new TableModel(new File(dataPath,globalExperimentTableName)), dataPath, "Experiment.Tag_FACT", "summary_%s.txt", analysisPath);
//		
//		//mergedTable.writeNewFile(mergeTableName,true);
//		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);
//
//		//temporary cleaning of repeated FRAP file records because records were not cleaned properly on the fly
//		//TableTools.removeDuplicatedFileInfo(mergedTable, "FRAP.YFP", "IMG");
//		//mergedTable.writeNewFile(mergeTableName,true);
//		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);
//		
//		//TableTools.tableTimeDelayInHours(mergedTable, "Date.Time.Infection", "Date.Time.Release", "Time.Incubation");
//		//TableTools.tableTimeDelayInMinutes(mergedTable, "Date.Time.Release","Date.Time", "Time.Release");
//		
//	}
//	
//	public void runStep1()throws Exception{
//		
//		//getting zoom Rois
//		PostAcquisitionAbstractStep step1=new Step_GetZoomRois();
//		step1.parseInputSettingValue("Low Zoom Image Tag", "Z1.YFP");
//		step1.parseInputSettingValue("High Zoom Image Tag", "HZ.YFP");
//		step1.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
//		step1.parseInputSettingValue("Zoom X tag", "Zoom.X");
//		step1.parseInputSettingValue("Zoom Y tag", "Zoom.Y");
//		PostAcquisitionStepRunner.run(step1,new File(getAnalysisPath(),this.mergeTableName), zoomRoiTableName, tempStepsWrite,0,processDatasets);
//		
//		this.setLastOutputTableFile(new File(getAnalysisPath(),zoomRoiTableName)); 
//	}
//
//	public void runStep2()throws Exception{
//		
//		//segment, track and quantify bleached ERES
//		PostAcquisitionAbstractStep step2=new Step_SegmentTrackQuantifyFrap_upd();//new Step_SegmentTrackQuantifyFrap();
//		step2.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
//		step2.parseInputSettingValue("Bleach ROI tag", "Bleach.Roi");
//		step2.parseInputSettingValue("Number of prebleach images", 10);
//		PostAcquisitionStepRunner.run(step2,new File(getAnalysisPath(),this.zoomRoiTableName), this.quantTableName, tempStepsWrite,0,processDatasets);
//
//		this.setLastOutputTableFile(new File(this.getAnalysisPath(),quantTableName));
//	}
//	
//	public String getAnalysisPath(){
//		return Paths.get(dataPath, subPathAnalysis).toString();
//	}
//
//	public void runStep3()throws Exception{
//		
//		PostAcquisitionAbstractStep step3=new Step_PrepareFilesForFrapAnalyser();
//		step3.parseInputSettingValue("FRAP File Tag", "Quant.FRAP.Table");
//		step3.parseInputSettingValue("Ref File Tag", "Quant.Ref.Table");
//		step3.parseInputSettingValue("Ref Column Tag", "Ref");
//		step3.parseInputSettingValue("Factor Tag", "Experiment.Tag");
//
//		PostAcquisitionStepRunner.run(step3,new File(getAnalysisPath(),this.quantTableName), finalTableName, tempStepsWrite,0,processDatasets);
//
//		this.setLastOutputTableFile(new File(this.getAnalysisPath(),finalTableName));
//	}

	


//	@Override
//	public File getLastOutputTableFile(){
//		return lastOutputTableFile;
//	}
//	
//	protected void setLastOutputTableFile(File _file){
//		lastOutputTableFile=_file;
//	}
}
