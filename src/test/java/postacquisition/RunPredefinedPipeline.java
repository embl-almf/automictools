package postacquisition;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.predefined.Process_fixed_YFP_stacks_steps;
import automic.table.ManualControlFrame;
import automic.table.TableModel;
import automic.utils.Utils;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.TextWindowLogger;
import ij.ImageJ;

public abstract class RunPredefinedPipeline {

	
	public static PipelineInput getDefaultInput(){
		PipelineInput protocolInput=new PipelineInput();
		protocolInput.dataPath="C:/tempDat/Cell_stacks_drug_Fatima_Summer2016/08072016--Sec23 stacks--fixed--siRNA";
		protocolInput.subPathAnalysis ="Analysis1-21072016_gr1";
		protocolInput.globalExperimentTableName="summary_global_manual_gr1.txt";
		protocolInput.startStep=-1;
		protocolInput.endStep=-1;
		protocolInput.startDataset=0;
		protocolInput.endDataset=3;
		
		return protocolInput;
	}
	
	public static void main(String[] args) {

		// start ImageJ
		new ImageJ();
		
		ApplicationLogger.setLogger(new TextWindowLogger("Run Predefined pipeline test"));
		
		PipelineInterface	pipelineObject=new PipelineFactory(new Process_fixed_YFP_stacks_steps()).getPipeline();//new Process_fixed_YFP_stacks();//new Process_FRAP_ERES_Cargo();//
		PipelineRunner		pipelineRunner=new PipelineRunner(pipelineObject, getDefaultInput());
		
		try{
			pipelineRunner.runPipeline();
		}
		catch (Exception ex){
			Utils.generateErrorMessage("Pipeline crashed", ex);
		}
		try{
			ManualControlFrame frame=new ManualControlFrame(new TableModel(pipelineRunner.getLastOutputTableFile()));
			frame.setVisible(true);
		}catch(Exception ex){
			Utils.generateErrorMessage("Result visualisation crashed", ex);
		}
	}
}
