package automic.postaq.step.frap;

import java.io.File;
//import java.util.HashMap;
import java.util.Map;

import automic.parameters.ParameterType;
import automic.postaq.step.AbstractStep;
import automic.table.TableModel;
import automic.table.TableProcessor;
//import automic.table.TableTools;

public class Step_PrepareFilesForFrapAnalyser_noRef extends AbstractStep {
	
	//input parameters
	String frapFileTag;
	String frapColumnTag;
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
	}
	
	@Override
	public void specifyParameters() {
		//parameters without default values
		super.addParameter("Input FRAP File Tag", 	null, null, ParameterType.STRING_PARAMETER);
		super.addParameter("Input FRAP Column Tag", null, null, ParameterType.STRING_PARAMETER);
		super.addParameter("Condition Factor Tag", 	null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		super.addParameter("Output File Tag", 		null, outFrapTableTag, ParameterType.STRING_PARAMETER);
	}

	
	@Override
	public void parseInputSettingValue(String _key, Object _value){
		switch(_key){
			case "FRAP File Tag":	frapFileTag=	(String)_value;	break;
			case "FRAP Column Tag":	frapColumnTag=	(String)_value;	break;
			case "Factor Tag":		factTag=		(String)_value;	break;
			case "Output File Tag":	outFrapTableTag=(String)_value;	break;
			default: 				throw new RuntimeException("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableProcessor workingProcessor=getWorkingProcessor();
		
		File frapTableFile=workingProcessor.getFile(_rowIndex, frapFileTag, "TXT");
		if (frapTableFile==null) return;
		
		TableModel frapTable=new TableModel(frapTableFile);
		int nData=frapTable.getRowCount();
		String factorValue=(String)workingProcessor.getValue(_rowIndex, this.factTag, "FACT");
		for (int i=nData-1;i>=0;i--)
			if(Double.isNaN(frapTable.getNumericValue(i, frapColumnTag)))
				frapTable.removeRow(i);
		
		String name=String.format("%s-DS%04d", factorValue,_rowIndex+1);
		workingProcessor.saveTableToTable(_rowIndex, frapTable, outFrapTableTag, name);
	}
}
