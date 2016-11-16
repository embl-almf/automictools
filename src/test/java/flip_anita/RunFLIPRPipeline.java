package flip_anita;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;

import automic.table.ManualControlFrame;
import automic.table.TableModel;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;

import ij.ImageJ;

public abstract class RunFLIPRPipeline {
	
	public static PipelineInput getDefaultInput(){
		PipelineInput protocolInput=new PipelineInput();
		protocolInput.dataPath="C:/tempDat/Data--Anita--TLRC/Analysis--FLIPR--27102016";
		protocolInput.subPathAnalysis ="Test_1";
		protocolInput.globalExperimentTableName="Manual_summary_file.txt";
		protocolInput.startStep=-1;
		protocolInput.endStep=-1;
		protocolInput.startDataset=-1;
		protocolInput.endDataset=-1;
		
		return protocolInput;
	}
	
	public static void main(String[] args) {

		// start ImageJ
		new ImageJ();

		//create logger and set it as application logger
		Logger logger=new TextWindowLogger("Run Predefined pipeline test");
		ApplicationLogger.setLogger(logger);
		
		// create pipeline and pipelineRunner objects
		PipelineInterface	pipelineObject;
		PipelineRunner		pipelineRunner;
		try{
			pipelineObject=new PipelineFactory(new FLIPRPipeline()).getPipeline();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
			pipelineRunner=new PipelineRunner(pipelineObject, getDefaultInput());
		}catch (Exception ex){
			logger.sendExceptionMessage("Pipeline initialisation crashed", ex);
			return;
		}
		
		//run pipeline
		try{
			pipelineRunner.runPipeline();
		}
		catch (Exception ex){
			logger.sendExceptionMessage("Pipeline execution crashed", ex);
			return;
		}
		
		//visualise results
		try{
			ManualControlFrame frame=new ManualControlFrame(new TableModel(pipelineRunner.getLastOutputTableFile()));
			frame.setVisible(true);
		}catch(Exception ex){
			logger.sendExceptionMessage("Result visualisation crashed", ex);
			return;
		}
	}
}
