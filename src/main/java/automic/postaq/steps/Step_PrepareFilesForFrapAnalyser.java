package automic.postaq.steps;


import java.io.File;
import java.util.HashMap;
import java.util.Map;

import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.table.TableTools;


public class Step_PrepareFilesForFrapAnalyser implements PostAcquisitionStepInterface {
	
	//input parameters
	String frapFileTag;
	String refFileTag;
	String refColumnTag;
	String factTag;

	//output parameters

	String outFrapTableTag="Output.FRAP.Tables";

	Map<String,double[]> refColumnsMap=null;
	
	public String getStepName(){
		return "Segment track quantify FRAP";
	}

	@Override
	public void addNewColumnsToTableProcessor(TableProcessor _tableProcessor)throws Exception{
		_tableProcessor.addFileColumns(this.outFrapTableTag, "TXT");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(TableProcessor _tableProcessor)throws Exception{
		refColumnsMap=new HashMap<String,double[]>();
		String[] uniqueFactorValues=_tableProcessor.getUniqueFactorValues(factTag);
		for(String factorValue:uniqueFactorValues){
			refColumnsMap.put(factorValue, TableTools.getAverageNumArray(_tableProcessor.getTableModel(), refFileTag, refColumnTag,factTag, factorValue));
		}
	}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"FRAP File Tag",
			"Ref File Tag",
			"Ref Column Tag",
			"Factor Tag"
		};
	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value)throws Exception{
		switch(_key){
			case "FRAP File Tag":		this.frapFileTag=(String)_value;	break;
			case "Ref File Tag":		this.refFileTag=(String)_value;	break;
			case "Ref Column Tag":		this.refColumnTag=(String)_value;	break;
			case "Factor Tag":			this.factTag=(String)_value;	break;
			default: throw new Exception("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithEachDataset(TableProcessor _tableProcessor, int _rowIndex)throws Exception{
		File frapTableFile=_tableProcessor.getFile(_rowIndex, frapFileTag, "TXT");
		if (frapTableFile==null) return;
		
		TableModel frapTable=new TableModel(frapTableFile);
		frapTable.addValueColumn(refColumnTag, "NUM");
		int nData=frapTable.getRowCount();
		String factorValue=(String)_tableProcessor.getValue(_rowIndex, this.factTag, "FACT");
		double[] refValues=refColumnsMap.get(factorValue);
		if (refValues==null) return;
		for (int i=0;i<nData;i++)
			frapTable.setNumericValue(refValues[i], i, refColumnTag);
		String name=String.format("%s-DS%04d", factorValue,_rowIndex+1);
		_tableProcessor.saveTableToTable(_rowIndex, frapTable, outFrapTableTag, name);
	}
	
}
