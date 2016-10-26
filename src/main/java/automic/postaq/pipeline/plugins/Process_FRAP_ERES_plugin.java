package automic.postaq.pipeline.plugins;
import java.io.File;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.predefined.Process_FRAP_ERES;
import automic.utils.Utils;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;
import fiji.util.gui.GenericDialogPlus;
import ij.IJ;
import ij.ImageJ;
import ij.Prefs;
//import ij.io.*;
import ij.plugin.PlugIn;
//import ij.gui.GenericDialog;


public class Process_FRAP_ERES_plugin implements PlugIn {

	private static final String inputPrefsTag="automic.postaq.pipeline.plugins.Process_FRAP_ERES_plugin.inputSummaryPath";
	
	PipelineInterface processingPipeline=null;
	
	String pipelinePath="";
	String inputSummaryPath="";
	String analysisFolderName="Analysis1";
	String inputTableFileName;
	
	int startStep=-1;
	int endStep=-1;
	int startDataset=-1;
	int endDataset=-1;	
	
	PipelineInterface EresFRAPPipeline=null;
	
	
	@Override
	public void run(String arg) {
		Logger logger=new TextWindowLogger("Run XML pipeline");
		ApplicationLogger.setLogger(logger);

		//create new generic dialog and fill-in settings
		GenericDialogPlus gd_in=new GenericDialogPlus("XML pipeline parameters");

		gd_in.addFileField("Input summary path", Prefs.get(inputPrefsTag, ""),30);
		
		gd_in.addStringField("Analysis folder name: ", analysisFolderName,30);
			
		gd_in.addNumericField("Start analysis step (0 based)", 	startStep, 0);
		gd_in.addNumericField("End analysis step (0 based)", 	endStep, 0);
		gd_in.addNumericField("Start dataset (0 based)", 		startDataset, 0);
		gd_in.addNumericField("End dataset (0 based)", 			endDataset, 0);

		gd_in.showDialog();
		if (gd_in.wasCanceled()){
			IJ.log("Plugin is aborted by user.");
			return;
		}
    
		inputSummaryPath=gd_in.getNextString();
		analysisFolderName=gd_in.getNextString();
		startStep=(int)gd_in.getNextNumber();
		endStep=(int)gd_in.getNextNumber();
		startDataset=(int)gd_in.getNextNumber();
		endDataset=(int)gd_in.getNextNumber();
		
		Prefs.set(inputPrefsTag, inputSummaryPath);
		Prefs.savePreferences();
		
//		if (!arg.equals("no dialog")){
			try{
				EresFRAPPipeline=new PipelineFactory(new Process_FRAP_ERES()).getPipeline();
			}catch (Exception ex){
				Utils.generateErrorMessage("Can not initialise pipeline", ex);
			}

			
			
			
//			//select input file and folder
//			OpenDialog dlo = new OpenDialog ("Choose summary file for analysis", null);
//			rootPath=dlo.getDirectory();
//			inputTableFileName=dlo.getFileName();
//			if (inputTableFileName==null){
//				return; //stop if input file was not selected 
//			}
//			
//			//create new generic dialog and fill-in settings
//			GenericDialog gd_in=new GenericDialog("Input parameters for quantifying FRAP at ERES");
//			gd_in.addStringField("Analysis folder name: ", analysisFolderName);
//
//			gd_in.showDialog();
//			if (gd_in.wasCanceled()){
//				IJ.log("Plugin is aborted by user.");
//				return;
//			}
//	    
//			analysisFolderName=gd_in.getNextString();
//		}
			
		//setup pipeline input
		File inputFile=new File(inputSummaryPath);
		PipelineInput pipelineInput=new PipelineInput();
		pipelineInput.dataPath=inputFile.getParent();
		pipelineInput.subPathAnalysis =analysisFolderName;
		pipelineInput.globalExperimentTableName=inputFile.getName();
		pipelineInput.startStep=startStep;
		pipelineInput.endStep=endStep;
		pipelineInput.startDataset=startDataset;
		pipelineInput.endDataset=endDataset;

			
			
		try{
			//String[] consInput=new String[]{rootPath,analysisFolderName,inputTableFileName,"-1"};
			//PipelineRunner.hideLogAndRm=true;
			PipelineRunner pipelineRunner=new PipelineRunner(EresFRAPPipeline,pipelineInput);
			pipelineRunner.runPipeline();
		}catch (Exception e){
			IJ.error("Exception raised when processing data.\nPlugin will stop");
			return;
		}
	}
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = Process_FRAP_ERES_plugin.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		
		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
		//this.ProcessData();
		IJ.runPlugIn(clazz.getName(), "");

	}

}
