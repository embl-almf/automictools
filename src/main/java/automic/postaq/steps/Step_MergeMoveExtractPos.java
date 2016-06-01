package automic.postaq.steps;

import java.io.File;

import automic.table.TableProcessor;

public class Step_MergeMoveExtractPos implements PostAcquisitionStepInterface {
	//private final String[] outputRoiTags={"Zoom.Roi","Bleach.Roi","Eres.LZ.Position"}; 
	
	//input parameters
	String analysisSubPath;
	String wellPositionFileTag;
	String wellPositionRegularExpression;
	String wellColumnName;
	String positionColumnName;
	
	public String getStepName(){
		return "Marge and move table";
	}

	@Override
	public void addNewColumnsToTableProcessor(TableProcessor _tableProcessor)throws Exception{
		
		_tableProcessor.addValueColumn(wellColumnName, "NUM");
		_tableProcessor.addValueColumn(positionColumnName, "NUM");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(TableProcessor _tableProcessor){
		
	}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"Analysis sub path",
			"Well Position File Tag",
			"Well Position Regular Expression",
			"Well Column Name",
			"Position Column Name",
		};
	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value)throws Exception{
		switch(_key){
			case "Analysis sub path":				analysisSubPath=(String)_value;		break;
			case "Well Position File Tag":			wellPositionFileTag=(String)_value;	break;
			case "Well Position Regular Expression":wellPositionRegularExpression=(String)_value;	break;
			case "Well Column Name":				wellColumnName=(String)_value;		break;
			case "Position Column Name":			positionColumnName=(String)_value;	break;
			default: throw new Exception("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithEachDataset(TableProcessor _tableProcessor, int _rowIndex)throws Exception{

	}
}
