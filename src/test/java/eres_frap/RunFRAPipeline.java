package eres_frap;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.predefined.Process_FRAP_ERES;
//import automic.postaq.pipeline.predefined.Process_FRAP_ERES_TrackMate_NoRef;
import automic.table.ManualControlFrame;
import automic.table.TableModel;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;

import ij.ImageJ;

public abstract class RunFRAPipeline {
	
	public static PipelineInput getDefaultInput(){
		PipelineInput protocolInput=new PipelineInput();
		protocolInput.dataPath="D:/tempDat/AFRAP CHX/26012016-AutoFRAP-Sec23-CHX";
		protocolInput.subPathAnalysis ="Analysis-20170123";
		protocolInput.globalExperimentTableName="summary_global_manual.txt";
		protocolInput.startStep=4;
		protocolInput.endStep=4;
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
			pipelineObject=new PipelineFactory(new Process_FRAP_ERES()).getPipeline();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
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
