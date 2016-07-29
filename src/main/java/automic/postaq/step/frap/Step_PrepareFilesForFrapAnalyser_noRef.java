package automic.postaq.step.frap;

import java.io.File;
//import java.util.HashMap;
import java.util.Map;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.AbstractStep;
import automic.table.TableModel;
import automic.table.TableProcessor;
//import automic.table.TableTools;
import automic.utils.DebugVisualiserSettings;

public class Step_PrepareFilesForFrapAnalyser_noRef extends AbstractStep {
	
	//input parameters
	String frapFileTag;
	String frapColumnTag;
	String factorTag;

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
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Input FRAP File Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input FRAP Column Tag",null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Condition Factor Tag", null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		newParameterCollection.addParameter("Output File Tag", 		null, outFrapTableTag, ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		frapFileTag=	(String)_stepParameterCollection.getParameterValue("Input FRAP File Tag");
		frapColumnTag=	(String)_stepParameterCollection.getParameterValue("Input FRAP Column Tag");
		factorTag=		(String)_stepParameterCollection.getParameterValue("Condition Factor Tag");
		
		outFrapTableTag=(String)_stepParameterCollection.getParameterValue("Output File Tag");
	}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableProcessor workingProcessor=getWorkingProcessor();
		
		File frapTableFile=workingProcessor.getFile(_rowIndex, frapFileTag, "TXT");
		if (frapTableFile==null) return;
		
		TableModel frapTable=new TableModel(frapTableFile);
		int nData=frapTable.getRowCount();
		String factorValue=(String)workingProcessor.getValue(_rowIndex, factorTag, "FACT");
		for (int i=nData-1;i>=0;i--)
			if(Double.isNaN(frapTable.getNumericValue(i, frapColumnTag)))
				frapTable.removeRow(i);
		
		String name=String.format("%s-DS%04d", factorValue,_rowIndex+1);
		workingProcessor.saveTableToTable(_rowIndex, frapTable, outFrapTableTag, name);
	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
