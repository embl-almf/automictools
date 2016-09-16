package postacquisition;

import java.io.File;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.xml.PipelineXMLWriter;
import automic.postaq.pipeline.xml.PipelineXmlReader;
import automic.table.ManualControlFrame;
import automic.table.TableModel;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;
import ij.ImageJ;
import automic.postaq.pipeline.predefined.Process_FRAP_ERES;

public class Preprocess_select_FRAP {
	public static final String pipelinePath="C:/tempDat/testPipelineXML";
	public static final String pipelineFileName="PreProcessSelectFrap_pipeline.xml";
	public static final String pipelineFileName_corrected="PreProcessSelectFrap_pipeline_corrected.xml";
	
	public static PipelineInput getPipelineInput(){
		PipelineInput protocolInput=new PipelineInput();
		protocolInput.dataPath="C:/tempDat/AFRAP CHX/12022016-AutoFRAP-Sec23-CHX";
		protocolInput.subPathAnalysis ="Analysis for dataset selection";
		protocolInput.globalExperimentTableName="summary_global_manual.txt";
		protocolInput.startStep=-1;
		protocolInput.endStep=-1;
		protocolInput.startDataset=-1;
		protocolInput.endDataset=-1;
		
		return protocolInput;
	}

	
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
	    pipelineObject=new PipelineXmlReader(new File(pipelinePath,pipelineFileName_corrected).getAbsolutePath()).getPipeline();
	    
	    
	    //run pipeline on the data
	    PipelineRunner	pipelineRunner=new PipelineRunner(pipelineObject, getPipelineInput());
	    pipelineRunner.runPipeline();
	    
	    //visualise results with manual frame
	    ManualControlFrame frame=new ManualControlFrame(new TableModel(pipelineRunner.getLastOutputTableFile()));
		frame.setVisible(true);
	}
}
