package automic.table.browser;

//import java.awt.AWTEvent;
//import java.awt.Event;
import java.util.EventObject;

@SuppressWarnings("serial")
public class DatasetEvent extends EventObject{
	
	int datasetIndex;
	
	DatasetEvent(Object _source,int _datasetIndex){
		super(_source);
		datasetIndex=_datasetIndex;
	}
	
	int getDatasetIndex(){
		return datasetIndex;
	}
}
