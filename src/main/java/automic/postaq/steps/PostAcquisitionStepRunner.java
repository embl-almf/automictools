package automic.postaq.steps;

import java.io.File;

import ah.utils.roi.ROIManipulator2D;
import automic.table.TableModel;
import automic.table.TableProcessor;
import ij.text.TextPanel;

public abstract class PostAcquisitionStepRunner{
	static TextPanel outputTextPanel=null;
	
	
	public static void run(PostAcquisitionStepInterface _step,File _inputTableFile, String _outputTableName,int _saveoutputTableIterations,int _processDatasets)throws Exception{
		outputTextPanel.append("Running step: "+_step.getClass().getSimpleName());
		ROIManipulator2D.getEmptyRm();
		
		TableModel table=new TableModel(_inputTableFile);
		TableProcessor tableProcessor=new TableProcessor(table);
		_step.doBeforeIteratingThroughDatasets(tableProcessor);
		_step.addNewColumnsToTableProcessor(tableProcessor);
		
		int counter=0;
		int nData=table.getRowCount();
		if((_processDatasets>0)&&(_processDatasets<nData)){
			outputTextPanel.append(String.format("[WARNING]: Only first %d datasets from %d datasets will be processed", _processDatasets,nData));
			nData=_processDatasets;
		}
		outputTextPanel.append("");
		int outputLineIndex=outputTextPanel.getLineCount()-1;
		
		for(int i=0;i<nData;i++){
			outputTextPanel.setLine(outputLineIndex, String.format("Processing dataset %d out of %d",i+1,nData));//IJ.log(String.format("\\Update: Processing dataset %d out of %d",i+1,nData));
			_step.doWithEachDataset(tableProcessor, i);
			if(_outputTableName!=null){
				counter++;
				if(counter>=_saveoutputTableIterations){
					table.writeNewFile(_outputTableName, true);
					counter=0;
				}
			}
		}
		
		if(_outputTableName!=null)
			table.writeNewFile(_outputTableName, true);

		outputTextPanel.setLine(outputLineIndex, "DONE!");//IJ.log("\\Update: DONE!");
		
	}
	
	public static void run(PostAcquisitionStepInterface _step,File _inputTableFile, String _outputTableName,int _saveoutputTableIterations)throws Exception{
		run(_step,_inputTableFile,_outputTableName,_saveoutputTableIterations,-1);
	}
	
	public static void setTextPanel(TextPanel _textPanel){
		outputTextPanel=_textPanel;
	}
	
	public static void printInputKeysToConsole(PostAcquisitionStepInterface _step){
		String[] inputKeys=_step.getInputSettingKeys();
		if (inputKeys==null) return;
		for(String key:inputKeys)
			System.out.println(key);
	}
	

	
}
