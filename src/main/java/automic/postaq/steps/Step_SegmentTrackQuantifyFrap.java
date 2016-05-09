package automic.postaq.steps;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.File;

import ah.utils.imagefiles.LSMprocessor;
import ah.utils.roi.ROIManipulator2D;
import automic.table.TableProcessor;
import ij.ImagePlus;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.plugin.frame.RoiManager;

public class Step_SegmentTrackQuantifyFrap implements PostAcquisitionStepInterface {
	
	//input parameters
	String frapImageTag;
	String bleachRoiTag;
	int nPrebleach;

	//output parameters
	String eresTrackRoiTag="Bleached.Eres.Track";
	String quantFrapTableTag="Quant.FRAP.Table";
	
	public String getStepName(){
		return "Segment track quantify FRAP";
	}

	@Override
	public void addNewColumnsToTableProcessor(TableProcessor _tableProcessor)throws Exception{
		_tableProcessor.addFileColumns(eresTrackRoiTag, "ROI");
		_tableProcessor.addFileColumns(quantFrapTableTag, "TXT");
	}
	
	@Override
	public String[] getInputSettingKeys(){
		return new String []{
			"FRAP Image Tag",
			"Bleach ROI tag",
			"Number of prebleach images"
		};
	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value)throws Exception{
		switch(_key){
			case "FRAP Image Tag":		frapImageTag=(String)_value;	break;
			case "Bleach ROI tag":		bleachRoiTag=(String)_value;	break;
			case "Number of prebleach images":	nPrebleach=(int)_value;	break;
			default: throw new Exception("Parameter with unknown key");
		}
	}
	
	@Override
	public void doWithDataset(TableProcessor _tableProcessor, int _rowIndex)throws Exception{
//		File highZoomImageFile,frapImageFile;
//		ImagePlus lowZoomImage,highZoomImage;
//		double zoomWidth,zoomHeight,pixelRatio;
//		double zoomPositionX,zoomPositionY;
//		Roi bleachRoi,eresLowZoomPoint, zoomRoi;
//		Point2D.Double eresLowZoomPosition;
//
//		
//		final String fileName=String.format("Regions %05d", _rowIndex+1);
//		RoiManager roiManager=ROIManipulator2D.getEmptyRm();
//		
//		lowZoomImage=LSMprocessor.OpenLSM(_tableProcessor.getFile(_rowIndex, lowZoomImageTag, "IMG"));
//
//		//getting Zoom Roi
//		highZoomImageFile=_tableProcessor.getFile(_rowIndex, highZoomImageTag, "IMG");
//		if (highZoomImageFile==null) return;
//		
//		zoomPositionX=(Double)_tableProcessor.getValue(_rowIndex, zoomXTag, "NUM");
//		zoomPositionY=(Double)_tableProcessor.getValue(_rowIndex, zoomYTag, "NUM");
//		
//		highZoomImage=LSMprocessor.OpenLSM(highZoomImageFile);
//		
//		pixelRatio=lowZoomImage.getCalibration().pixelWidth/highZoomImage.getCalibration().pixelWidth;
//		zoomWidth=highZoomImage.getWidth()/pixelRatio;
//		zoomHeight=highZoomImage.getWidth()/pixelRatio;
//		
//		zoomRoi=ROIManipulator2D.getZoomRoi(zoomPositionX, zoomPositionY, zoomWidth, zoomHeight);
//		_tableProcessor.saveRoiToTable(_rowIndex, zoomRoi, "Zoom.Roi", fileName);
//		
//		//getting bleach Roi
//		frapImageFile=_tableProcessor.getFile(_rowIndex, frapImageTag, "IMG");
//		if (frapImageFile==null) return;
//		LSMprocessor.OpenLSM(frapImageFile,true, false);
//		bleachRoi=roiManager.getRoi(1);
//		_tableProcessor.saveRoiToTable(_rowIndex, bleachRoi, "Bleach.Roi", fileName);
//		
//		//getting point Roi for position of bleached ERES on low zoom image
//		eresLowZoomPosition=ROIManipulator2D.calcERESPos(zoomPositionX, zoomPositionY, bleachRoi, zoomWidth, zoomHeight, pixelRatio);
//		eresLowZoomPoint=new PointRoi(eresLowZoomPosition.x,eresLowZoomPosition.y);
//		eresLowZoomPoint.setStrokeColor(Color.red);
//		eresLowZoomPoint.setStrokeWidth(2);
//		_tableProcessor.saveRoiToTable(_rowIndex, eresLowZoomPoint, "Eres.LZ.Position", fileName);
//		_tableProcessor.setValue(eresLowZoomPosition.x, _rowIndex, "Eres.LowZoom.X", "NUM");
//		_tableProcessor.setValue(eresLowZoomPosition.y, _rowIndex, "Eres.LowZoom.Y", "NUM");

	}
}
