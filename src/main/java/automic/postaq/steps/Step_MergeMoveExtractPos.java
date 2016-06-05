package automic.postaq.steps;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.table.TableTools;

public class Step_MergeMoveExtractPos implements PostAcquisitionStepInterface {
	//private final String[] outputRoiTags={"Zoom.Roi","Bleach.Roi","Eres.LZ.Position"}; 
	
	//input parameters
	String analysisSubPath;
	String wellPositionImageTag;
	String wellPositionRegularExpression;
	String experimentTableSubPathTemplate;
	String experimentColumnTag;
	String wellColumnTag;
	String positionColumnTag;
	
	Pattern fileNamePattern;
	Map<String, Map<Integer,Integer>> manualTableIndexMap;
	TableModel manualTable;
	
	public String getStepName(){
		return "Marge and move table";
	}

	@Override
	public void addNewColumnsToTableProcessor(TableProcessor _tableProcessor)throws Exception{
		
		_tableProcessor.addValueColumn(wellColumnTag, "NUM");
		_tableProcessor.addValueColumn(positionColumnTag, "NUM");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(TableProcessor _tableProcessor)throws Exception{
		manualTable=_tableProcessor.getTableModel();
		String rootPath=manualTable.getRootPath();

		manualTableIndexMap=new HashMap<String, Map<Integer,Integer>>();
		int manualTableRowCount=manualTable.getRowCount();
		String expTag;
		int well;
		Map<Integer,Integer> expMap;
		for (int i=0;i<manualTableRowCount;i++){
			expTag=manualTable.getFactorValue(i, experimentColumnTag);
			
			if (manualTableIndexMap.containsKey(expTag)){
				expMap=manualTableIndexMap.get(expTag);
			}else{
				expMap=new HashMap<Integer,Integer>();
				manualTableIndexMap.put(expTag, expMap);
			}
			well=(int)manualTable.getNumericValue(i, wellColumnTag);
			if(expMap.containsKey(well))
				throw new Exception("Repeated Experiment-well pair in manual table");
			expMap.put(well, i);
			
		}

		int expCount=0;
		TableModel mergedTable=null, addTable=null;
		for (Map.Entry<String, Map<Integer,Integer>> entry:manualTableIndexMap.entrySet()){
			expTag=entry.getKey();
			expMap=entry.getValue();
			addTable=new TableModel(new File(rootPath,String.format(experimentTableSubPathTemplate, expTag)));
			if(expCount==0){
				mergedTable=addTable;
			}else{
				TableTools.copyAllRows(mergedTable, addTable);
			}
			expCount++;
		}
		
		fileNamePattern=Pattern.compile(wellPositionRegularExpression);
	}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"Analysis sub path",
			"Well Position File Tag",
			"Well Position Regular Expression",
			"Experiment Table SubPath Template",
			"Experiment Column Name",
			"Well Column Name",
			"Position Column Name",
		};
	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value)throws Exception{
		switch(_key){
			case "Analysis sub path":				analysisSubPath=(String)_value;		break;
			case "Well Position File Tag":			wellPositionImageTag=(String)_value;break;
			case "Well Position Regular Expression":wellPositionRegularExpression=(String)_value;	break;
			case "Experiment Table SubPath Template": experimentTableSubPathTemplate=(String)_value;	break;
			case "Experiment Column Name":			experimentColumnTag=(String)_value;	break;
			case "Well Column Name":				wellColumnTag=(String)_value;		break;
			case "Position Column Name":			positionColumnTag=(String)_value;	break;
			default: throw new Exception("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithEachDataset(TableProcessor _tableProcessor, int _rowIndex)throws Exception{
		String fileName=_tableProcessor.getFile(_rowIndex, wellPositionImageTag, "IMG").getName();
		if(fileName==null) return;
		Matcher matcher=fileNamePattern.matcher(fileName);
		if(!matcher.matches())
			throw new Exception("No match to the file name");
		int well=Integer.parseInt(matcher.group(wellColumnTag));
		int position=Integer.parseInt(matcher.group(positionColumnTag));
		_tableProcessor.setValue(well, _rowIndex, wellColumnTag, "NUM");
		_tableProcessor.setValue(position, _rowIndex, positionColumnTag, "NUM");
	}
}
