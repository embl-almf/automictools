package automic.postaq.steps;



import ah.utils.roi.ROIManipulator2D;
import automic.table.TableModel;
import automic.table.TableProcessor;
import ij.plugin.frame.RoiManager;

public abstract class PostAcquisitionStepRunner{
	
	public static void run(PostAcquisitionStepInterface _step,TableModel _table, String _outputTableName,int _saveoutputTableIterations)throws Exception{
		RoiManager roiManager= ROIManipulator2D.getEmptyRm();
		roiManager.setVisible(false);
		
		TableProcessor tableProcessor=new TableProcessor(_table);
		
		_step.addNewColumnsToTableProcessor(tableProcessor);
		
		int counter=0;
		int nData=_table.getRowCount();
		for(int i=0;i<nData;i++){
			System.out.println(String.format("Processing dataset %d out of %d",i+1,nData));
			_step.doWithDataset(tableProcessor, i);
			if(_outputTableName!=null){
				counter++;
				if(counter>=_saveoutputTableIterations){
					_table.writeNewFile(_outputTableName, true);
					counter=0;
				}
			}
		}
		if(_outputTableName!=null)
			_table.writeNewFile(_outputTableName, true);
		
		roiManager.setVisible(true);
	}
	
	public static void printInputKeysToConsole(PostAcquisitionStepInterface _step){
		String[] inputKeys=_step.getInputSettingKeys();
		if (inputKeys==null) return;
		for(String key:inputKeys)
			System.out.println(key);
	}
	

	
}
