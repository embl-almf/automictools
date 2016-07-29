package automic.postaq.step;

import java.io.File;
import java.util.Collection;

import automic.utils.IndexRange;
import automic.utils.logger.Logger;
import automic.utils.roi.ROIManipulator2D;
import ij.gui.WaitForUserDialog;

public class StepRunner{
	Logger logger=null;
	private boolean debugRun=false;
	
	
	private static StepRunner stepRunnerInstance=new StepRunner();
	
	public static StepRunner getInstance(){
		return stepRunnerInstance;
	}
	
	private StepRunner(){}
	
	public void run(AbstractStep _step,File _inputTableFile, File _outputTableFile,int _saveoutputTableIterations,int _startDatasetIndex,int _endDatasetIndex)throws Exception{
		logger.sendMessage("Running step: "+_step.getStepName());
		ROIManipulator2D.getEmptyRm();
		
		_step.initialise(_inputTableFile, _outputTableFile);
		
		_step.doBeforeIteratingThroughDatasets();
		_step.addNewColumnsToTableProcessor();
		
		int counter=0;
		int nData=_step.getWorkingTable().getRowCount();
		
		IndexRange loopRange=new IndexRange(_startDatasetIndex, _endDatasetIndex, nData);

		if((loopRange.start>0)||(loopRange.end<nData))
			logger.sendWarningMessage(String.format("Only %d datasets from %d datasets will be processed", loopRange.end-loopRange.start,nData));

		logger.sendMessage("");
		
		_step.setDebug(debugRun);
		for(int i=loopRange.start;i<loopRange.end;i++){
			logger.sendUpdatedMessage(String.format("Processing dataset %d out of %d",i+1,nData));//IJ.log(String.format("\\Update: Processing dataset %d out of %d",i+1,nData));

			_step.closeDebugImages();
			_step.doWithEachDataset(i);
			
			if (debugRun)
				new WaitForUserDialog("Check Step output", "Check step output").show();
			
			if(_outputTableFile!=null){
				counter++;
				if(counter>=_saveoutputTableIterations){
					_step.saveTableOutput();
					counter=0;
				}
			}
		}
		
		_step.doAfterIteratingThroughDatasets();
		
		if(_outputTableFile!=null)
			_step.saveTableOutput();

		logger.sendUpdatedMessage("Step DONE!");
	}
	
	public void run(AbstractStep _step,File _inputTableFile, File _outputTableFile,int _saveoutputTableIterations)throws Exception{
		run(_step,_inputTableFile,_outputTableFile,_saveoutputTableIterations,-1,-1);
	}
	
	public void setLogger(Logger _logger){
		logger=_logger;
	}
	
	public void inputKeysToLogger(AbstractStep _step){
		Collection<String> inputKeys=_step.getInputSettingKeys();
		if (inputKeys==null) return;
		for(String key:inputKeys)
			logger.sendMessage(key);
	}
	
	public void setDebugRun(boolean _debugRun){
		debugRun=_debugRun;
	}
}
