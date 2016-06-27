package automic.postaq.steps;

import java.io.File;

import automic.postaq.steps.frap.PostAcquisitionAbstractStep;
import automic.utils.IndexRange;
import automic.utils.roi.ROIManipulator2D;
import ij.gui.WaitForUserDialog;
import ij.text.TextPanel;

import embl.almf.Close_all_forced;

public abstract class PostAcquisitionStepRunner{
	static TextPanel outputTextPanel=null;
	static boolean DebugRun=false;
	
	
	public static void run(PostAcquisitionAbstractStep _step,File _inputTableFile, File _outputTableFile,int _saveoutputTableIterations,int _startDatasetIndex,int _endDatasetIndex)throws Exception{
		outputTextPanel.append("Running step: "+/*_step.getClass().getSimpleName()*/_step.getStepName());
		ROIManipulator2D.getEmptyRm();
		
		
		_step.initialise(_inputTableFile, _outputTableFile);
		
		_step.doBeforeIteratingThroughDatasets();
		_step.addNewColumnsToTableProcessor();
		
		int counter=0;
		int nData=_step.getWorkingTable().getRowCount();
		
		IndexRange loopRange=new IndexRange(_startDatasetIndex, _endDatasetIndex, nData);

		if((loopRange.start>0)||(loopRange.end<nData))
			outputTextPanel.append(String.format("[WARNING]: Only first %d datasets from %d datasets will be processed", loopRange.end-loopRange.start,nData));

		outputTextPanel.append("");
		int outputLineIndex=outputTextPanel.getLineCount()-1;
		
		for(int i=loopRange.start;i<loopRange.end;i++){
			outputTextPanel.setLine(outputLineIndex, String.format("Processing dataset %d out of %d",i+1,nData));//IJ.log(String.format("\\Update: Processing dataset %d out of %d",i+1,nData));
			_step.doWithEachDataset(i);
			if (DebugRun){
				new Close_all_forced().run("");
				_step.showDebug();
				new WaitForUserDialog("Check Step output", "Chack step output").show();
			}
			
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

		outputTextPanel.setLine(outputLineIndex, "DONE!");
	}
	
	public static void run(PostAcquisitionAbstractStep _step,File _inputTableFile, File _outputTableFile,int _saveoutputTableIterations)throws Exception{
		run(_step,_inputTableFile,_outputTableFile,_saveoutputTableIterations,-1,-1);
	}
	
	public static void setTextPanel(TextPanel _textPanel){
		outputTextPanel=_textPanel;
	}
	
	public static void printInputKeysToConsole(PostAcquisitionAbstractStep _step){
		String[] inputKeys=_step.getInputSettingKeys();
		if (inputKeys==null) return;
		for(String key:inputKeys)
			System.out.println(key);
	}
	

	
}
