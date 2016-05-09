package automic.postaq.protocols;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

import ah.utils.FileUtils;
import ah.utils.Utils;
import automic.table.TableTools;
import automic.table.TableValidator;
import ij.IJ;
import ij.ImageJ;
import automic.postaq.steps.PostAcquisitionStepInterface;
import automic.postaq.steps.PostAcquisitionStepRunner;
import automic.postaq.steps.Step_GetZoomRois;
import automic.postaq.steps.Step_SegmentTrackQuantifyFrap;
import automic.table.ManualControlFrame;
import automic.table.TableModel;

public class Process_FRAP_ERES implements ProtocolInterface {
	public String dataPath;
	public String subPathAnalysis;
	public String globalExperimentTableName;
	public String mergeTableName;
	public String tempTableName;
	

	@Override
	public void runProtocol()throws Exception{
		
		Path analysisPath=Paths.get(dataPath, subPathAnalysis);
		FileUtils.createCleanFolder(analysisPath.toFile());
		
		TableModel mergedTable=TableTools.mergeTables(new TableModel(new File(dataPath,globalExperimentTableName)), dataPath, "TableTag", "summary_%s.txt", analysisPath.toString());
		
		mergedTable.writeNewFile(mergeTableName,true);
		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);

		//temporary cleaning of repeated FRAP file records because records were not cleaned properly on the fly
		//TableTools.removeDuplicatedFiles(mergedTable, "FRAP.YFP", "IMG");
		mergedTable.writeNewFile(mergeTableName,true);
		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);
		
		//TableTools.tableTimeDelayInHours(mergedTable, "Date.Time.Infection", "Date.Time.Release", "Time.Incubation");
		//TableTools.tableTimeDelayInMinutes(mergedTable, "Date.Time.Release","Date.Time", "Time.Release");
		
		//getting zoom Rois
		PostAcquisitionStepInterface step1=new Step_GetZoomRois();
		step1.parseInputSettingValue("Low Zoom Image Tag", "Z1.CFPYFP");
		step1.parseInputSettingValue("High Zoom Image Tag", "HZ.CFPYFP");
		step1.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step1.parseInputSettingValue("Zoom X tag", "Zoom.X");
		step1.parseInputSettingValue("Zoom Y tag", "Zoom.Y");
		PostAcquisitionStepRunner.run(step1,mergedTable, null/*tempTableName*/, 1);
		
		//segment, track and quantify bleached ERES
		PostAcquisitionStepInterface step2=new Step_SegmentTrackQuantifyFrap();
		step2.parseInputSettingValue("FRAP Image Tag", "FRAP.YFP");
		step2.parseInputSettingValue("Bleach ROI tag", "Bleach.Roi");
		step2.parseInputSettingValue("Number of prebleach images", 10);
		PostAcquisitionStepRunner.run(step2,mergedTable, null/*tempTableName*/, 1);
		
		//segment, track and quantify reference curves
		
		//make reference curve per condition and per experiment
		
		//combine FRAP curves with normalised reference curves
		
		mergedTable.writeNewFile(mergeTableName,true);
		ManualControlFrame frame=new ManualControlFrame(mergedTable);
		frame.setVisible(true);
		
		//new ImageJ();
	}

	@Override
	public void parseConsoleInput(String[] _args){
		//TODO check if implementation works
		dataPath=_args[0];
		subPathAnalysis=_args[1];
		globalExperimentTableName=_args[2];
		mergeTableName=_args[3];
		
	}
	@Override
	public void parseDefaultInput(){
		dataPath="C:/tempDat/VSVG experiments/15042016--AutoFRAP--cargo";
		subPathAnalysis ="Process1";
		globalExperimentTableName="summary_global_manual.txt";
		mergeTableName="summary_Processed.txt";
		tempTableName="summary_Processed_temp.txt";
	}


	public static void main(String[] args){
		new ImageJ();
		IJ.log("Protocol start");
		Process_FRAP_ERES ProtocolObject=new Process_FRAP_ERES();
		
		if((args!=null)&&(args.length>0)){//parse input
			ProtocolObject.parseConsoleInput(args);
		}else{//default hard-coded input
			ProtocolObject.parseDefaultInput();
		}
		
		try{
			ProtocolObject.runProtocol();
		}catch(Exception ex){
			Utils.generErrMsg("Protocol running exception", ex);
		}
		
		IJ.log("Protocol end");
	}
}
