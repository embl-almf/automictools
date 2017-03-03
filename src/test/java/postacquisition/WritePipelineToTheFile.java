package postacquisition;

import java.io.File;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.predefined.Process_FRAP_ERES;
//import automic.postaq.pipeline.predefined.Process_fixed_YFP_stacks_3D;
import automic.postaq.pipeline.xml.PipelineXMLWriter;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;
import flip_anita.FLIPRPipeline;
import flip_anita.FLIPRPipeline_MD;
import ij.ImageJ;

public class WritePipelineToTheFile {
	static String filePath="C:/tempDat/TLRC/Anita--FLIPR/Analysis_MD_data_20170301";
	static String fileName="Pipeline_FLIPR_MD_20170302.xml";
	
	public static void main(String[] args) {
		// start ImageJ
		new ImageJ();

		//create logger and set it as application logger
		Logger logger=new TextWindowLogger("Writing pipelineToXML Log");
		ApplicationLogger.setLogger(logger);
		
		// create pipeline object
		PipelineInterface	pipelineObject;
		try{
			pipelineObject=new PipelineFactory(new FLIPRPipeline_MD()).getPipeline();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
		}catch (Exception ex){
			logger.sendExceptionMessage("Pipeline initialisation crashed", ex);
			return;
		}
		
		//write pipeline to file
		try{
			new PipelineXMLWriter().writePipelineToFile(pipelineObject, new File(filePath,fileName));
		}
		catch (Exception ex){
			logger.sendExceptionMessage("Pipeline storage to the file crashed", ex);
			return;
		}
	}
}
