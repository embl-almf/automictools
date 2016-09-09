package postacquisition;

import java.io.File;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.xml.PipelineXMLWriter;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;
import ij.ImageJ;
import automic.postaq.pipeline.predefined.Process_FRAP_ERES;

public class Preprocess_select_FRAP {
	public static final String pipelinePath="C:/tempDat/testPipelineXML";
	public static final String pipelineFileName="PreProcessSelectFrap_pipeline.xml";
	public static final String pipelineFileName_corrected="PreProcessSelectFrap_pipeline_corrected.xml";
	
	
	
	public static void main(String[] args)throws Exception{

		// start ImageJ
		new ImageJ();
		
		//create logger and set it as application logger
		Logger logger=new TextWindowLogger("Run Preprocess Select FRAP test");
		ApplicationLogger.setLogger(logger);

	    //load pipeline and save it into a file
		PipelineInterface pipelineObject=new PipelineFactory(new Process_FRAP_ERES()).getPipeline();
	    new PipelineXMLWriter().writePipelineToFile(pipelineObject,new File(pipelinePath,pipelineFileName));
	    
	    //modify pipeline manually
	    
	    
	    //load modified pipeline from the file
	    
	    
	    //run pipeline on the data
	    
	    
	    //visualise results with manual frame
		
	}
}
