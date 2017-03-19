package automic.postaq.step.flipr;

import java.io.File;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.GroupOpenerWithBioformats;
import ij.ImagePlus;
import ij.plugin.Concatenator;

public class Step_CombineHyperStacks implements StepFunctions {
	//default parameters values
	private final String DEFAULT_OUTPUT_IMAGE_TAG="Combined.Hyperstack";
	
	//input parameters
	
	String 	dataPathBaseline;
	String 	dataPathNFA;
	String 	wellColumnTag;
	
	int 	numberOfPositions;
	String 	outputImageTag;
	String outputPositionIndexTag;
	
	
	String baselineFolderName;
	String nfaFolderName;
	

	TableModel outputTable;
	TableProcessor outputTableProcessor;

	
	Concatenator concatenator;
	
	@Override
	public String getStepInformation(){
		return "Combine Hyperstacks";
	}
	
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		//parameters without default values
		
		//parameters with default values
		newParameterCollection.addParameter("Data path baseline",	null, null,		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Data path NFA",		null, null,		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Well column tag",		null, null,		ParameterType.STRING_PARAMETER);
		
		newParameterCollection.addParameter("Number of positions",			null, null,		ParameterType.INT_PARAMETER);


		newParameterCollection.addParameter("Output position index tag",	null, null,		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Output Image Tag", 	null, DEFAULT_OUTPUT_IMAGE_TAG, 	ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		
		dataPathBaseline=	(String)_stepParameterCollection.getParameterValue("Data path baseline");
		dataPathNFA=		(String)_stepParameterCollection.getParameterValue("Data path NFA");
		wellColumnTag=		(String)_stepParameterCollection.getParameterValue("Well column tag");

		numberOfPositions=	(int)	_stepParameterCollection.getParameterValue("Number of positions");
		outputPositionIndexTag=	(String)	_stepParameterCollection.getParameterValue("Output position index tag");
		
		outputImageTag=		(String)_stepParameterCollection.getParameterValue("Output Image Tag");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableModel inputTable=_data.getWorkingTable();
		
		outputTable=new TableModel(_data.getAnalysisPath());
		outputTable.addColumns(inputTable.getColumnNames());
		
		outputTableProcessor=new TableProcessor (outputTable);
		outputTableProcessor.addValueColumn(outputPositionIndexTag, "NUM");
		outputTableProcessor.addFileColumns(outputImageTag, "IMG");
		
		
		baselineFolderName=new File(dataPathBaseline).getName();
		nfaFolderName=new File(dataPathNFA).getName();
		
		concatenator=new Concatenator();
	}

	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel inputTable=_data.getWorkingTable();
		
		for (int positionIndex=1;positionIndex<=numberOfPositions;positionIndex++){
			int outputRowIndex=copyOldValues(inputTable, outputTable, _rowIndex);
			String wellTag=inputTable.getStringValue(_rowIndex, wellColumnTag);
			String positionTag=String.format("P%03d", positionIndex);
			String wellTagNum=String.format("W%04d", ((int)wellTag.charAt(0)-(int)'A')*12+Character.getNumericValue(wellTag.charAt(1)));
			String baselineSubPath=String.format("%s--%s--%s/%s--%s--%s/%s--%s--%s--%s--%s--T00001--Z001--C01.ome.tif",wellTagNum,wellTag,wellTag,positionTag,wellTag,wellTag,baselineFolderName,wellTag,wellTag,wellTagNum,positionTag);
			String nfaSubPath=String.format("%s--%s--%s/%s--%s--%s/%s--%s--%s--%s--%s--T00001--Z001--C01.ome.tif",wellTagNum,wellTag,wellTag,positionTag,wellTag,wellTag,nfaFolderName,wellTag,wellTag,wellTagNum,positionTag);
			
			ImagePlus img_before=GroupOpenerWithBioformats.openImage(new File(dataPathBaseline,baselineSubPath));

			ImagePlus img_after=null,img_concatenated=null;
			if(dataPathNFA.equals(""))
				img_concatenated=img_before;
			else{
				img_after=GroupOpenerWithBioformats.openImage(new File(dataPathNFA,nfaSubPath));
				img_concatenated=new Concatenator().concatenateHyperstacks(new ImagePlus[]{img_before,img_after}, "Concatenated", false);
			}			
			outputTableProcessor.saveImageToTable(outputRowIndex, img_concatenated, outputImageTag, String.format("%s--%s",wellTag,positionTag));
			outputTableProcessor.setValue(positionIndex, outputRowIndex, outputPositionIndexTag, "NUM");
		}
	}
	
	private int copyOldValues(TableModel _fromTable, TableModel _toTable, int _fromTableRow){
		int toTableRow=_toTable.getRowCount();
		_toTable.addRow();
		
		String[] columnNames=_fromTable.getColumnNames();

		for (String columnName:columnNames)
			_toTable.setValueAt(_fromTable.getValueAt(_fromTableRow, _fromTable.getColumnIndex(columnName)), toTableRow, _toTable.getColumnIndex(columnName));
		
		return toTableRow;
	}

	
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{
		_data.setWorkingTable(outputTable);
	}

	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
