package automic.postaq.protocols;

import java.io.File;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

import ah.utils.FileUtils;
import ah.utils.Utils;
import automic.table.TableTools;
import ij.text.TextPanel;
import ij.text.TextWindow;
import automic.postaq.steps.PostAcquisitionAbstractStep;
import automic.postaq.steps.PostAcquisitionStepRunner;
import automic.postaq.steps.Step_GetZoomRois;
import automic.postaq.steps.Step_MergeMoveCondition;
import automic.postaq.steps.Step_PrepareFilesForFrapAnalyser;
import automic.postaq.steps.Step_SegmentTrackQuantifyFrap_upd;
import automic.table.TableModel;

public class Process_FRAP_ERES implements ProtocolInterface {
	private static final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	//private static final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss:SSS");
	
	static TextPanel outputTextPanel=null;
	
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
	
	private File lastOutputTableFile=null;

	@Override
	public void runProtocol(String _options)throws Exception{
		lastOutputTableFile=null;
		long startTime,endTime;
		startTime=System.currentTimeMillis();
		
		if (outputTextPanel==null)
			outputTextPanel=new TextWindow("AutoMic analysis log","",400,300).getTextPanel();
		PostAcquisitionStepRunner.setTextPanel(outputTextPanel);
		
		outputTextPanel.append("Protocol start at "+dateTimeFormat.format(new Date(startTime)));
		switch(_options){
			case "step0":this.runStep0();break;
			case "step1":this.runStep1();break;
			case "step2":this.runStep2();break;
			case "step3":this.runStep3();break;
			default:
				this.runStep0();
				this.runStep1();
				this.runStep2();
				this.runStep3();
		}
		
		endTime=System.currentTimeMillis();
		outputTextPanel.append("Protocol end at "+dateTimeFormat.format(new Date(endTime)));
		outputTextPanel.append("Execution time: "+Utils.getTimeString(endTime-startTime));
	}
	
	public void runStep0()throws Exception{

		PostAcquisitionAbstractStep step0=new Step_MergeMoveCondition();
		step0.parseInputSettingValue("Analysis sub path", getAnalysisPath());
		step0.parseInputSettingValue("Well Position File Tag", "AFocus");
		step0.parseInputSettingValue("Well Position Regular Expression", "[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm");
		step0.parseInputSettingValue("Experiment Table SubPath Template", "summary_%s.txt");
		step0.parseInputSettingValue("Experiment Column Tag", "Experiment.Tag");
		step0.parseInputSettingValue("Well Column Name", "Well");
		step0.parseInputSettingValue("Position Column Name", "Position");
		PostAcquisitionStepRunner.run(step0,new File(getAnalysisPath(),this.mergeTableName), zoomRoiTableName, tempStepsWrite,processDatasets);
		
		this.setLastOutputTableFile(new File(getAnalysisPath(),zoomRoiTableName)); 
		
		String analysisPath=getAnalysisPath();
		FileUtils.createCleanFolder(new File(analysisPath));
		
		TableModel mergedTable=TableTools.mergeTables(new TableModel(new File(dataPath,globalExperimentTableName)), dataPath, "Experiment.Tag_FACT", "summary_%s.txt", analysisPath);
		
		mergedTable.writeNewFile(mergeTableName,true);
		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);

		//temporary cleaning of repeated FRAP file records because records were not cleaned properly on the fly
		TableTools.removeDuplicatedFileInfo(mergedTable, "FRAP.YFP", "IMG");
		mergedTable.writeNewFile(mergeTableName,true);
		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);
		
		//TableTools.tableTimeDelayInHours(mergedTable, "Date.Time.Infection", "Date.Time.Release", "Time.Incubation");
		//TableTools.tableTimeDelayInMinutes(mergedTable, "Date.Time.Release","Date.Time", "Time.Release");
		
	}
	
	public void runStep1()throws Exception{
		
		//getting zoom Rois
		PostAcquisitionAbstractStep step1=new Step_GetZoomRois();
		step1.parseInputSettingValue("Low Zoom Image Tag", "Z1.CFPYFP");
		step1.parseInputSettingValue("High Zoom Image Tag", "HZ.CFPYFP");
		step1.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step1.parseInputSettingValue("Zoom X tag", "Zoom.X");
		step1.parseInputSettingValue("Zoom Y tag", "Zoom.Y");
		PostAcquisitionStepRunner.run(step1,new File(getAnalysisPath(),this.mergeTableName), zoomRoiTableName, tempStepsWrite,processDatasets);
		
		this.setLastOutputTableFile(new File(getAnalysisPath(),zoomRoiTableName)); 
	}

	public void runStep2()throws Exception{
		
		//segment, track and quantify bleached ERES
		PostAcquisitionAbstractStep step2=new Step_SegmentTrackQuantifyFrap_upd();//new Step_SegmentTrackQuantifyFrap();
		step2.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step2.parseInputSettingValue("Bleach ROI tag", "Bleach.Roi");
		step2.parseInputSettingValue("Number of prebleach images", 10);
		PostAcquisitionStepRunner.run(step2,new File(getAnalysisPath(),this.zoomRoiTableName), this.quantTableName, tempStepsWrite,processDatasets);

		this.setLastOutputTableFile(new File(this.getAnalysisPath(),quantTableName));
	}
	
	public String getAnalysisPath(){
		return Paths.get(dataPath, subPathAnalysis).toString();
	}

	public void runStep3()throws Exception{
		
		PostAcquisitionAbstractStep step3=new Step_PrepareFilesForFrapAnalyser();
		step3.parseInputSettingValue("FRAP File Tag", "Quant.FRAP.Table");
		step3.parseInputSettingValue("Ref File Tag", "Quant.Ref.Table");
		step3.parseInputSettingValue("Ref Column Tag", "Ref");
		step3.parseInputSettingValue("Factor Tag", "Experiment.Tag");

		PostAcquisitionStepRunner.run(step3,new File(getAnalysisPath(),this.quantTableName), finalTableName, tempStepsWrite,processDatasets);

		this.setLastOutputTableFile(new File(this.getAnalysisPath(),finalTableName));
	}

	
	@Override
	public void parseConsoleInput(String[] _args){
		//TODO check if implementation works
		dataPath=_args[0];
		subPathAnalysis=_args[1];
		globalExperimentTableName=_args[2];
		processDatasets=Integer.parseInt(_args[3]);
	}
	@Override
	public void parseDefaultInput(){
		dataPath="C:/tempDat/VSVG experiments/14052016--AutoFRAP--Sec23--Cargo";
		subPathAnalysis ="Analysis-22052016";
		globalExperimentTableName="summary_global_manual.txt";
		processDatasets=-1;
	}

	@Override
	public File getLastOutputTableFile(){
		return lastOutputTableFile;
	}
	
	protected void setLastOutputTableFile(File _file){
		lastOutputTableFile=_file;
	}
}
