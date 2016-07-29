package postacquisition;

import java.io.File;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.predefined.Process_fixed_YFP_stacks_steps;
import automic.postaq.pipeline.xml.PipelineXMLWriter;
import automic.utils.Utils;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.TextWindowLogger;
import ij.ImageJ;

public class WritePipelineToTheFile {
	static String filePath="C:/tempDat/testPipelineXML";
	static String fileName="Pipeline.xml";
	
	
	public static void main(String[] args) {
		ApplicationLogger.setLogger(new TextWindowLogger("Writing pipelineToXML Log"));
		
		// start ImageJ
		new ImageJ();
		
		PipelineInterface	pipelineObject=new PipelineFactory(new Process_fixed_YFP_stacks_steps()).getPipeline();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
		
		try{
			new PipelineXMLWriter().writePipelineToFile(pipelineObject, new File(filePath,fileName));
		}
		catch (Exception ex){
			Utils.generateErrorMessage("Pipeline storage to the file crashed", ex);
		}
	}
}
