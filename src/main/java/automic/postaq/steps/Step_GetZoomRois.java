package automic.postaq.steps;

import automic.table.TableModel;

public class Step_GetZoomRois implements PostAcquisitionStepInterface {
	private final String[] outputRoiTags={"Zoom.Roi","Bleach.Roi","Eres.LZ.Position"}; 
	
	//input parameters
	String lowZoomImgTag;
	String frapImgTag;
	
	
	@Override
	public void addNewColumnsToTheTable(TableModel _table)throws Exception{
		for (String tag:outputRoiTags)
			_table.addFileColumns(tag, "ROI");

		_table.addValueColumn("Eres.LowZoom.X", "NUM");
		_table.addValueColumn("Eres.LowZoom.Y", "NUM");
	}
	
	@Override
	public String[] getOutputFolderNames(){
		return outputRoiTags;
	}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"Low Zoom Image Tag",
			"FRAP Image Tag"
		};
	}
	
	@Override
	public void parseInputSettingValues(Object[] _values){
		lowZoomImgTag=(String)_values[0];
		frapImgTag=(String)_values[1];
	}
	
	@Override
	public void doWithDataset(TableModel _table, int _rowIndex)throws Exception{
		
	}

}
