package automic.postaq.step.frap;

import java.io.File;
//import java.util.HashMap;
import java.util.Map;

import automic.postaq.step.PostAcquisitionAbstractStep;
import automic.table.TableModel;
import automic.table.TableProcessor;
//import automic.table.TableTools;

public class Step_PrepareFilesForFrapAnalyser_noRef extends PostAcquisitionAbstractStep {
	
	//input parameters
	String frapFileTag;
	String refFileTag;
	String frapColumnTag;
	String refColumnTag;
	String factTag;

	//output parameters

	String outFrapTableTag="Output.FRAP.Tables";

	Map<String,double[]> refColumnsMap=null;
	
	public String getStepName(){
		return "Prepare files for FRAPAnalyser Time-FRAP(2 columns)";
	}

	@Override
	public void addNewColumnsToTableProcessor()throws Exception{
		TableProcessor tableProcessor=getWorkingProcessor();
		tableProcessor.addFileColumns(this.outFrapTableTag, "TXT");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets()throws Exception{
//		refColumnsMap=new HashMap<String,double[]>();
//		String[] uniqueFactorValues=getWorkingTable().getUniqueFactorValues(factTag);
//		for(String factorValue:uniqueFactorValues){
//			refColumnsMap.put(factorValue, TableTools.getAverageNumArray(getWorkingTable(), refFileTag, refColumnTag,factTag, factorValue));
//		}
	}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"FRAP File Tag",
			"Ref File Tag",
			"FRAP Column Tag",
			"Ref Column Tag",
			"Factor Tag"
		};
	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value)throws Exception{
		switch(_key){
			case "FRAP File Tag":		this.frapFileTag=(String)_value;	break;
			case "Ref File Tag":		this.refFileTag=(String)_value;	break;
			case "FRAP Column Tag":		this.frapColumnTag=(String)_value;	break;
			case "Ref Column Tag":		this.refColumnTag=(String)_value;	break;
			case "Factor Tag":			this.factTag=(String)_value;	break;
			default: throw new Exception("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableProcessor workingProcessor=getWorkingProcessor();
		
		File frapTableFile=workingProcessor.getFile(_rowIndex, frapFileTag, "TXT");
		if (frapTableFile==null) return;
		
		TableModel frapTable=new TableModel(frapTableFile);
		//frapTable.addValueColumn(refColumnTag, "NUM");
		int nData=frapTable.getRowCount();
		String factorValue=(String)workingProcessor.getValue(_rowIndex, this.factTag, "FACT");
//		double[] refValues=refColumnsMap.get(factorValue);
//		if (refValues==null) return;
//		for (int i=0;i<nData;i++)
//			frapTable.setNumericValue(refValues[i], i, refColumnTag);
		for (int i=nData-1;i>=0;i--)
			if(Double.isNaN(frapTable.getNumericValue(i, frapColumnTag)))
				frapTable.removeRow(i);
		
		String name=String.format("%s-DS%04d", factorValue,_rowIndex+1);
		workingProcessor.saveTableToTable(_rowIndex, frapTable, outFrapTableTag, name);
	}
}
