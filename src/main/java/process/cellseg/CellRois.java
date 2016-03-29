package process.cellseg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.Matcher;


import ah.utils.Utils;
import ah.utils.roi.ROIManipulator2D;
import ij.gui.Roi;

public class CellRois {
	public static String cellRoiTag="cellRoi";
	public static String nucleusRoiTag="nucleusRoi";
	public static String golgiRoiTag="nucleusRoi";
	
	public static final Pattern objectNamePattern=Pattern.compile("([a-zA-Z]+)_+[0-9]+");
	
	private Roi cellRoi=null;
	private Roi	nucleusRoi=null;
	private Map<String,List<Roi>> cellObjectMap;
	//private	List<Roi> golgiRois=null;
	
	private CellRois(){
		cellObjectMap=new HashMap<String,List<Roi>>();
		//golgiRois=new ArrayList<Roi>();
	}
	
	public CellRois (Roi _cellRoi){
		this();
		this.setCellRoi(_cellRoi);
	}
	
	public CellRois (Roi[] _candRois){
		this();
		this.sortRoiArray(_candRois);
	}
	
	public void setCellRoi(Roi _cellRoi){
		cellRoi=_cellRoi;//(Roi)_cellRoi.clone();
	}
	
	public void setNucleusRoi(Roi _nucleusRoi){
		nucleusRoi=_nucleusRoi;//(Roi)_nucleusRoi.clone();
	}
	
	public void setObjectRois(Roi[] _objectRois,String _objectType){
		if (ROIManipulator2D.isEmptyRoiArr(_objectRois)) return;
		List<Roi> newRoiList=new ArrayList<Roi>();
		for (Roi r:_objectRois){
			newRoiList.add(r/*(Roi)r.clone()*/);
		}
		cellObjectMap.put(_objectType, newRoiList);
	}
	
	public Roi getCellRoi(){
		return cellRoi;
	}
	
	public Roi getNucleusRoi(){
		return nucleusRoi;
	}
	
	public List<Roi> getObjectRoiList(String _objectType){
		return cellObjectMap.get(_objectType);
	}
	
	public Roi[] getObjectRoiArray(String _objectType){
		List<Roi> roiList=this.getObjectRoiList(_objectType);
		return (roiList!=null)?roiList.toArray(new Roi[roiList.size()]):null;
	}
	
	public void addCellObject(Roi _object, String _type){
		List<Roi> targetList=cellObjectMap.get(_type);
		if (targetList==null){
			targetList=new ArrayList<Roi>();
			cellObjectMap.put(_type, targetList);
		}
		targetList.add(_object/*(Roi)_object.clone()*/);
	}
	
	private void sortRoiArray(Roi[] _roisToSort){
		if(_roisToSort==null) return;
		
		for(Roi roi:_roisToSort){
			String roiName=roi.getName();
			if(roiName.equals(cellRoiTag)){
				this.setCellRoi(roi);
				continue;
			}
			if(roiName.equals(nucleusRoiTag)){
				this.setNucleusRoi(roi);
				continue;
			}
			Matcher matcher=objectNamePattern.matcher(roiName);
			if (matcher.matches()){
				this.addCellObject(roi, matcher.group(1));
			}else{
				Utils.generErrMsg("Unexpected behaviour of Cell Rois class", "Rois of Unidentified type are found");
			}
		}
	}
	
	public List<Roi> getRoiListCoded(){
		List<Roi> exportList=new ArrayList<Roi>();
		if(cellRoi!=null){
			cellRoi.setName(cellRoiTag);
			exportList.add(cellRoi);
		}
		if(nucleusRoi!=null){
			nucleusRoi.setName(nucleusRoiTag);
			exportList.add(nucleusRoi);
		}
		
		Set<String> objectTypes=cellObjectMap.keySet();
		for (String type:objectTypes){
			int counter=0;
			for (Roi roi:cellObjectMap.get(type)){
				counter++;
				roi.setName(type+String.format("_%1$04d", counter));
				exportList.add(roi);
			}
		}
		return exportList;
	}
}
