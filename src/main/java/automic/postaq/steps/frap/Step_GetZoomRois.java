package automic.postaq.steps.frap;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.File;

import automic.table.TableProcessor;
import automic.utils.imagefiles.LSMprocessor;
import automic.utils.roi.ROIManipulator2D;
import ij.ImagePlus;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.plugin.frame.RoiManager;

public class Step_GetZoomRois extends PostAcquisitionAbstractStep {
	private final String[] outputRoiTags={"Zoom.Roi","Bleach.Roi","Eres.LZ.Position"}; 
	
	//input parameters
	String lowZoomImageTag;
	String highZoomImageTag;
	String frapImageTag;
	String zoomXTag;
	String zoomYTag;
	
	public String getStepName(){
		return "Get Zoom Rois";
	}

	@Override
	public void addNewColumnsToTableProcessor()throws Exception{
		TableProcessor tableProcessor=getWorkingProcessor();
		
		for (String tag:outputRoiTags)
			tableProcessor.addFileColumns(tag, "ROI");

		tableProcessor.addValueColumn("Eres.LowZoom.X", "NUM");
		tableProcessor.addValueColumn("Eres.LowZoom.Y", "NUM");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(){}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"Low Zoom Image Tag",
			"High Zoom Image Tag",
			"FRAP Image Tag",
			"Zoom X tag",
			"Zoom Y tag",
		};
	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value)throws Exception{
		switch(_key){
			case "Low Zoom Image Tag":	lowZoomImageTag=(String)_value;	break;
			case "High Zoom Image Tag":	highZoomImageTag=(String)_value;break;
			case "FRAP Image Tag":		frapImageTag=(String)_value;	break;
			case "Zoom X tag":			zoomXTag=(String)_value;		break;
			case "Zoom Y tag":			zoomYTag=(String)_value;		break;
			default: throw new Exception("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableProcessor workingProcessor=getWorkingProcessor();
		
		File highZoomImageFile,frapImageFile;
		ImagePlus lowZoomImage,highZoomImage;
		double zoomWidth,zoomHeight,pixelRatio;
		double zoomPositionX,zoomPositionY;
		Roi bleachRoi,eresLowZoomPoint, zoomRoi;
		Point2D.Double eresLowZoomPosition;

		
		final String fileName=String.format("Regions %05d", _rowIndex+1);
		RoiManager roiManager=ROIManipulator2D.getEmptyRm();
		
		lowZoomImage=LSMprocessor.openLSM(workingProcessor.getFile(_rowIndex, lowZoomImageTag, "IMG"));

		//getting Zoom Roi
		highZoomImageFile=workingProcessor.getFile(_rowIndex, highZoomImageTag, "IMG");
		if (highZoomImageFile==null) return;
		
		zoomPositionX=(Double)workingProcessor.getValue(_rowIndex, zoomXTag, "NUM");
		zoomPositionY=(Double)workingProcessor.getValue(_rowIndex, zoomYTag, "NUM");
		
		highZoomImage=LSMprocessor.openLSM(highZoomImageFile);
		
		pixelRatio=lowZoomImage.getCalibration().pixelWidth/highZoomImage.getCalibration().pixelWidth;
		zoomWidth=highZoomImage.getWidth()/pixelRatio;
		zoomHeight=highZoomImage.getWidth()/pixelRatio;
		
		zoomRoi=ROIManipulator2D.getZoomRoi(zoomPositionX, zoomPositionY, zoomWidth, zoomHeight);
		workingProcessor.saveRoiToTable(_rowIndex, zoomRoi, "Zoom.Roi", fileName);
		
		//getting bleach Roi
		roiManager=ROIManipulator2D.getEmptyRm();
		frapImageFile=workingProcessor.getFile(_rowIndex, frapImageTag, "IMG");
		if (frapImageFile==null) return;
		LSMprocessor.openLSM(frapImageFile,true, false);
		bleachRoi=roiManager.getRoisAsArray()[0];//.getRoi(1);
		ROIManipulator2D.removeSliceInfo(bleachRoi);
		bleachRoi.setPosition(0);
		workingProcessor.saveRoiToTable(_rowIndex, bleachRoi, "Bleach.Roi", fileName);
		
		//getting point Roi for position of bleached ERES on low zoom image
		eresLowZoomPosition=ROIManipulator2D.calcERESPos(zoomPositionX, zoomPositionY, bleachRoi, zoomWidth, zoomHeight, pixelRatio);
		eresLowZoomPoint=new PointRoi(eresLowZoomPosition.x,eresLowZoomPosition.y);
		eresLowZoomPoint.setStrokeColor(Color.red);
		eresLowZoomPoint.setStrokeWidth(2);
		workingProcessor.saveRoiToTable(_rowIndex, eresLowZoomPoint, "Eres.LZ.Position", fileName);
		workingProcessor.setValue(eresLowZoomPosition.x, _rowIndex, "Eres.LowZoom.X", "NUM");
		workingProcessor.setValue(eresLowZoomPosition.y, _rowIndex, "Eres.LowZoom.Y", "NUM");

	}
}
