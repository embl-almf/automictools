package postacquisition;

import java.io.File;

import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.predefined.Process_fixed_YFP_stacks;
import automic.postaq.pipeline.xml.PipelineXMLWriter;
import automic.utils.Utils;
import ij.ImageJ;

public class WritePipelineToTheFile {
	static String filePath="C:/tempDat/testPipelineXML";
	static String fileName="Pipeline.xml";
	
	
	public static void main(String[] args) {

		// start ImageJ
		new ImageJ();
		
		PipelineInterface	pipelineObject=new Process_fixed_YFP_stacks();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
		
		try{
			new PipelineXMLWriter().writePipelineToFile(pipelineObject, new File(filePath,fileName));
		}
		catch (Exception ex){
			Utils.generateErrorMessage("Pipeline storage to the file crashed", ex);
		}
	}
}
