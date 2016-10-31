package flip_anita;

import java.util.ArrayList;
import java.util.List;

import automic.postaq.pipeline.PipelineFactory;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.predefined.PredefinedPipelineSteps;
import automic.postaq.step.RunningStep;
import automic.postaq.step.RunningStepFactory;
import automic.postaq.step.cell.Step_SegmentDapi_Time;
import automic.table.ManualControlFrame;
import automic.table.TableModel;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;

import ij.ImageJ;

class FLIPRPipeline implements PredefinedPipelineSteps {
	
	@Override
	public List<RunningStep> createStepsList()throws Exception{
		
		List<RunningStep> stepList=new ArrayList<RunningStep>();
		RunningStep step;
		
		//extract series for quantification
		step=new RunningStepFactory(Step_ExtractSeries.class).create();
		stepList.add(step);
		
        //segment nuclei
        step=new RunningStepFactory(Step_SegmentDapi_Time.class).create();
        step.setInputSettingValue("Segmented Nuclei Roi Tag", "Nuclei.Roi");
        step.setInputSettingValue("DAPI Image Tag", "Extracted.Series");
        step.setInputSettingValue("Input Channel Index", 1);
        
        step.setInputSettingValue("Minimal nucleus size", 100.0);
        step.setInputSettingValue("Filter Size Nucleus", 5.0);
        step.setInputSettingValue("Nucleus Threshold", 50.0);
        
        stepList.add(step);

		
		return stepList;
	}
}




public abstract class RunFLIPRPipeline {

	
	public static PipelineInput getDefaultInput(){
		PipelineInput protocolInput=new PipelineInput();
		protocolInput.dataPath="D:/tempDat/Data--Anita--TLRC/Analysis--FLIPR--27102016";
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
