package process.cellseg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

import automic.utils.Utils;
import automic.utils.roi.ROIManipulator2D;
import ij.gui.Roi;

public class CellDescriptor {
	public static String cellRoiTag="cellRoi";
	public static String nucleusRoiTag="nucleusRoi";
	public static String golgiRoiTag="nucleusRoi";
	
	public static final Pattern objectNamePattern=Pattern.compile("([a-zA-Z]+)_+[0-9]+");
	
	private Roi cellRoi=null;
	private Roi	nucleusRoi=null;
	private Map<String,List<Roi>> cellObjectMap;
	//private	List<Roi> golgiRois=null;
	
	private CellDescriptor(){
		cellObjectMap=new HashMap<String,List<Roi>>();
		//golgiRois=new ArrayList<Roi>();
	}
	
	public CellDescriptor (Roi _cellRoi){
		this();
		this.setCellRoi(_cellRoi);
	}
	
	public CellDescriptor (Roi[] _candRois){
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
			if(roiName.startsWith(cellRoiTag)){
				this.setCellRoi(roi);
				continue;
			}
			if(roiName.startsWith(nucleusRoiTag)){
				this.setNucleusRoi(roi);
				continue;
			}
			Matcher matcher=objectNamePattern.matcher(roiName);
			if (matcher.matches()){
				this.addCellObject(roi, matcher.group(1));
			}else{
				Utils.generateErrorMessage("Unexpected behaviour of Cell Rois class", "Rois of Unidentified type are found");
			}
		}
	}
	
	public List<Roi> getRoiListCoded(int _cellIndex){
		List<Roi> exportList=new ArrayList<Roi>();
		if(cellRoi!=null){
			cellRoi.setName(cellRoiTag+String.format("_%1$04d",_cellIndex));
			exportList.add(cellRoi);
		}
		if(nucleusRoi!=null){
			nucleusRoi.setName(nucleusRoiTag+String.format("_%1$04d",_cellIndex));
			exportList.add(nucleusRoi);
		}
		
		Set<String> objectTypes=cellObjectMap.keySet();
		for (String type:objectTypes){
			int counter=0;
			for (Roi roi:cellObjectMap.get(type)){
				counter++;
				roi.setName(type+String.format("_%1$04d_%2$04d", counter,_cellIndex));
				exportList.add(roi);
			}
		}
		return exportList;
	}
	
	public Roi[] getRoiArrayCoded(int _cellIndex){
		List<Roi> exportList=getRoiListCoded(_cellIndex);
		return exportList.toArray(new Roi[exportList.size()]);
	}
	
	
	public static CellDescriptor[] convertCellRois(Roi[] _cellRois){
		if(_cellRois==null) return null;
		int nRois=_cellRois.length;
		CellDescriptor[] resultArray=new CellDescriptor[nRois];
		for (int i=0;i<nRois;i++){
			resultArray[i]=new CellDescriptor(_cellRois[i]);
		}
		return resultArray;
	}
	
	public static CellDescriptor[] convertNucRois(Roi[] _nucRois){
		if(_nucRois==null) return null;
		int nRois=_nucRois.length;
		CellDescriptor[] resultArray=new CellDescriptor[nRois];
		for (int i=0;i<nRois;i++){
			resultArray[i]=new CellDescriptor();
			resultArray[i].setNucleusRoi(_nucRois[i]);
		}
		return resultArray;
	}
}
