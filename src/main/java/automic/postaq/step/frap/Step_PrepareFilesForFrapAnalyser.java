package automic.postaq.step.frap;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepConfiguration;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.table.TableTools;
import automic.utils.DebugVisualiserSettings;

public class Step_PrepareFilesForFrapAnalyser implements StepFunctions {
	
	//input parameters
	String frapFileTag;
	String referenceFileTag;
	String frapColumnTag;
	String referenceColumnTag;
	String factorTag;

	//output parameters

	String outFrapTableTag="Output.FRAP.Tables";
	Map<String,double[]> refColumnsMap=null;
	
	@Override
	public String getStepInformation(){
		return "Prepare files for FRAPAnalyser Time-FRAP-Reference(3 columns)";
	}
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Input FRAP File Tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Reference File Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input FRAP Column Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Reference Column Tag",	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Condition Factor Tag", 		null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		newParameterCollection.addParameter("Output File Tag", 				null, outFrapTableTag, ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		frapFileTag=		(String)_stepParameterCollection.getParameterValue("Input FRAP File Tag");
		referenceFileTag=	(String)_stepParameterCollection.getParameterValue("Input Reference File Tag");
		frapColumnTag=		(String)_stepParameterCollection.getParameterValue("Input FRAP Column Tag");
		referenceColumnTag=	(String)_stepParameterCollection.getParameterValue("Input Reference Column Tag");
		factorTag=			(String)_stepParameterCollection.getParameterValue("Condition Factor Tag");
		
		outFrapTableTag=(String)_stepParameterCollection.getParameterValue("Output File Tag");
	}	

	@Override
	public void doBeforeIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		TableProcessor tableProcessor=_configuration.getWorkingProcessor();
		tableProcessor.addFileColumns(this.outFrapTableTag, "TXT");

		TableModel table=_configuration.getWorkingTable();
		refColumnsMap=new HashMap<String,double[]>();
		String[] uniqueFactorValues=table.getUniqueFactorValues(factorTag);
		for(String factorValue:uniqueFactorValues){
			refColumnsMap.put(factorValue, TableTools.getAverageNumArray(table, referenceFileTag, referenceColumnTag,factorTag, factorValue));
		}
	}
	
	@Override
	public void doWithEachDataset(StepConfiguration _configuration,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_configuration.getWorkingProcessor();
		
		File frapTableFile=workingProcessor.getFile(_rowIndex, frapFileTag, "TXT");
		if (frapTableFile==null) return;
		
		TableModel frapTable=new TableModel(frapTableFile);
		frapTable.addValueColumn(referenceColumnTag, "NUM");
		int nData=frapTable.getRowCount();
		String factorValue=(String)workingProcessor.getValue(_rowIndex, this.factorTag, "FACT");
		double[] refValues=refColumnsMap.get(factorValue);
		if (refValues==null) return;
		for (int i=0;i<nData;i++)
			frapTable.setNumericValue(refValues[i], i, referenceColumnTag);
		for (int i=nData-1;i>=0;i--)
			if(Double.isNaN(frapTable.getNumericValue(i, frapColumnTag)))
				frapTable.removeRow(i);
		
		String name=String.format("%s-DS%04d", factorValue,_rowIndex+1);
		workingProcessor.saveTableToTable(_rowIndex, frapTable, outFrapTableTag, name);
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepConfiguration _configuration) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
