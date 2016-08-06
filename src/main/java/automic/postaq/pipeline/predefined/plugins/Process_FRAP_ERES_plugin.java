package automic.postaq.pipeline.predefined.plugins;
import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.predefined.Process_FRAP_ERES;
import automic.utils.Utils;
import ij.IJ;
//import ij.ImageJ;
import ij.io.*;
import ij.plugin.PlugIn;
import ij.gui.GenericDialog;


public class Process_FRAP_ERES_plugin implements PlugIn {
	PipelineInterface EresFRAPPipeline=null;
	
	String rootPath;
	String analysisFolderName="Analysis1";
	String inputTableFileName;
	
	@Override
	public void run(String arg) {
		
		if (!arg.equals("no dialog")){
			try{
				EresFRAPPipeline=new PipelineFactory(new Process_FRAP_ERES()).getPipeline();
			}catch (Exception ex){
				Utils.generateErrorMessage("Can not initialise pipeline", ex);
			}
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose summary file for analysis", null);
			rootPath=dlo.getDirectory();
			inputTableFileName=dlo.getFileName();
			if (inputTableFileName==null){
				return; //stop if input file was not selected 
			}
			
			//create new generic dialog and fill-in settings
			GenericDialog gd_in=new GenericDialog("Input parameters for quantifying FRAP at ERES");
			gd_in.addStringField("Analysis folder name: ", analysisFolderName);

			gd_in.showDialog();
			if (gd_in.wasCanceled()){
				IJ.log("Plugin is aborted by user.");
				return;
			}
	    
			analysisFolderName=gd_in.getNextString();
		}
		try{
			String[] consInput=new String[]{rootPath,analysisFolderName,inputTableFileName,"-1"};
			//PipelineRunner.hideLogAndRm=true;
			PipelineRunner pipelineRunner=new PipelineRunner(EresFRAPPipeline,new PipelineInput(consInput));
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
//	public static void main(String[] args) {
//		// set the plugins.dir property to make the plugin appear in the Plugins menu
//		Class<?> clazz = Process_FRAP_ERES_plugin.class;
//		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
//		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
//		System.setProperty("plugins.dir", pluginsDir);
//
//		// start ImageJ
//		new ImageJ();
//		//DEBUG=true;
//		//Debug.run(plugin, parameters);
//		//new WaitForUserDialog("test Maven project").show();
//		
//		// open the Clown sample
//		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
//		//image.show();
//		
//		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
//		//this.ProcessData();
//		IJ.runPlugIn(clazz.getName(), "");
//
//	}

}
