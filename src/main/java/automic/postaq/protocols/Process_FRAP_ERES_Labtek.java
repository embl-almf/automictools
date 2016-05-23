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
import automic.postaq.steps.PostAcquisitionStepInterface;
import automic.postaq.steps.PostAcquisitionStepRunner;
import automic.postaq.steps.Step_GetZoomRois;
import automic.postaq.steps.Step_PrepareFilesForFrapAnalyser;
import automic.postaq.steps.Step_SegmentTrackQuantifyFrap_upd;
import automic.table.TableModel;

public class Process_FRAP_ERES_Labtek extends Process_FRAP_ERES implements ProtocolInterface {
	private String[] wellConditions={"Ctrl","CHX","Ctrl","CHX","Ctrl","CHX","Ctrl","CHX"};
	
	@Override
	public void runStep1()throws Exception{
		String analysisPath=this.getAnalysisPath();
		FileUtils.createCleanFolder(new File(analysisPath));
		
		TableModel dataTable=new TableModel(new File(dataPath, globalExperimentTableName));
		dataTable.setRootPathDeep(analysisPath);
		
		dataTable.writeNewFile(mergeTableName,true);
		//TableValidator.validateAll(analysisPath.toString(), mergeTableName, dataPath);

		//temporary cleaning of repeated FRAP file records because records were not cleaned properly on the fly
		TableTools.removeDuplicatedFileInfo(dataTable, "FRAP.YFP", "IMG");
		dataTable.writeNewFile(mergeTableName,true);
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
		PostAcquisitionStepRunner.run(step1,dataTable, null/*tempTableName*/, 1,processDatasets);
		
		dataTable.writeNewFile(mergeTableName,true);
		this.setLastOutputTableFile(new File(analysisPath,mergeTableName)); 
	}
}
