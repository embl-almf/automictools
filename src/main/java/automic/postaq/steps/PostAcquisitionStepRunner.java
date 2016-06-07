package automic.postaq.steps;

import java.io.File;

import ah.utils.IndexRange;
import ah.utils.roi.ROIManipulator2D;
import automic.table.TableModel;
import ij.text.TextPanel;

public abstract class PostAcquisitionStepRunner{
	static TextPanel outputTextPanel=null;
	
	
	public static void run(PostAcquisitionAbstractStep _step,File _inputTableFile, String _outputTableName,int _saveoutputTableIterations,int _startDatasetIndex,int _endDatasetIndex)throws Exception{
		outputTextPanel.append("Running step: "+_step.getClass().getSimpleName());
		ROIManipulator2D.getEmptyRm();
		
		
		_step.setWorkingTable(new TableModel(_inputTableFile));
		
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
			if(_outputTableName!=null){
				counter++;
				if(counter>=_saveoutputTableIterations){
					_step.getWorkingTable().writeNewFile(_outputTableName, true);
					counter=0;
				}
			}
		}
		
		if(_outputTableName!=null)
			_step.getWorkingTable().writeNewFile(_outputTableName, true);

		outputTextPanel.setLine(outputLineIndex, "DONE!");//IJ.log("\\Update: DONE!");
	}
	
	public static void run(PostAcquisitionAbstractStep _step,File _inputTableFile, String _outputTableName,int _saveoutputTableIterations)throws Exception{
		run(_step,_inputTableFile,_outputTableName,_saveoutputTableIterations,-1,-1);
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
