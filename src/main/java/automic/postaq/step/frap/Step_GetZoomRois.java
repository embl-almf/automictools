package automic.postaq.step.frap;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.File;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepConfiguration;
import automic.postaq.step.StepFunctions;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.ImagePlus;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.plugin.frame.RoiManager;

public class Step_GetZoomRois implements StepFunctions {
	//default parameters values
	private final String DEFAULT_ZOOM_ROI_TAG=	"Zoom.Roi";
	private final String DEFAULT_BLEACH_ROI_TAG="Bleach.Roi";
	private final String DEFAULT_LZERES_ROI_TAG="Eres.LZ.Position";
	private final String DEFAULT_LZERES_X_TAG="Eres.LowZoom.X";
	private final String DEFAULT_LZERES_Y_TAG="Eres.LowZoom.Y";
	
	//input parameters
	String lowZoomImageTag;
	String highZoomImageTag;
	String frapImageTag;
	String zoomXTag;
	String zoomYTag;
	
	String zoomRoiTag;
	String bleachRoiTag;
	String lzEresRoiTag;
	String lzEresXTag;
	String lzEresYTag;
	
	@Override
	public String getStepInformation(){
		return "Get Zoom Rois";
	}
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		//parameters without default values
		newParameterCollection.addParameter("Low Zoom Image Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("High Zoom Image Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("FRAP Image Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Zoom X tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Zoom Y tag", 			null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		newParameterCollection.addParameter("Zoom Roi Tag", 		null, DEFAULT_ZOOM_ROI_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bleach Roi Tag",		null, DEFAULT_BLEACH_ROI_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("LZ ERES ROI Tag", 		null, DEFAULT_LZERES_ROI_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("LZ ERES X Tag", 		null, DEFAULT_LZERES_X_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("LZ ERES Y Tag", 		null, DEFAULT_LZERES_Y_TAG, 	ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		
		lowZoomImageTag=	(String)_stepParameterCollection.getParameterValue("Low Zoom Image Tag");
		highZoomImageTag=	(String)_stepParameterCollection.getParameterValue("High Zoom Image Tag");
		frapImageTag=		(String)_stepParameterCollection.getParameterValue("FRAP Image Tag");
		zoomXTag=			(String)_stepParameterCollection.getParameterValue("Zoom X tag");
		zoomYTag=			(String)_stepParameterCollection.getParameterValue("Zoom Y tag");
	
		zoomRoiTag=			(String)_stepParameterCollection.getParameterValue("Zoom Roi Tag");
		bleachRoiTag=		(String)_stepParameterCollection.getParameterValue("Bleach Roi Tag");
		lzEresRoiTag=		(String)_stepParameterCollection.getParameterValue("LZ ERES ROI Tag");
		lzEresXTag=			(String)_stepParameterCollection.getParameterValue("LZ ERES X Tag");
		lzEresYTag=			(String)_stepParameterCollection.getParameterValue("LZ ERES Y Tag");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		TableProcessor tableProcessor=_configuration.getWorkingProcessor();
		
		tableProcessor.addFileColumns(zoomRoiTag, "ROI");
		tableProcessor.addFileColumns(bleachRoiTag, "ROI");
		tableProcessor.addFileColumns(lzEresRoiTag, "ROI");

		tableProcessor.addValueColumn(lzEresXTag, "NUM");
		tableProcessor.addValueColumn(lzEresYTag, "NUM");
	}

	@Override
	public void doWithEachDataset(StepConfiguration _configuration,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_configuration.getWorkingProcessor();
		
		File highZoomImageFile,frapImageFile;
		ImagePlus lowZoomImage,highZoomImage;
		double zoomWidth,zoomHeight,pixelRatio;
		double zoomPositionX,zoomPositionY;
		Roi bleachRoi,eresLowZoomPoint, zoomRoi;
		Point2D.Double eresLowZoomPosition;

		
		final String fileName=String.format("Regions %05d", _rowIndex+1);
		RoiManager roiManager=ROIManipulator2D.getEmptyRm();
		
		lowZoomImage=ImageOpenerWithBioformats.openImage(workingProcessor.getFile(_rowIndex, lowZoomImageTag, "IMG"));

		//getting Zoom Roi
		highZoomImageFile=workingProcessor.getFile(_rowIndex, highZoomImageTag, "IMG");
		if (highZoomImageFile==null) return;
		
		zoomPositionX=(Double)workingProcessor.getValue(_rowIndex, zoomXTag, "NUM");
		zoomPositionY=(Double)workingProcessor.getValue(_rowIndex, zoomYTag, "NUM");
		
		highZoomImage=ImageOpenerWithBioformats.openImage(highZoomImageFile);
		
		pixelRatio=lowZoomImage.getCalibration().pixelWidth/highZoomImage.getCalibration().pixelWidth;
		zoomWidth=highZoomImage.getWidth()/pixelRatio;
		zoomHeight=highZoomImage.getWidth()/pixelRatio;
		
		zoomRoi=ROIManipulator2D.getZoomRoi(zoomPositionX, zoomPositionY, zoomWidth, zoomHeight);
		workingProcessor.saveRoiToTable(_rowIndex, zoomRoi, zoomRoiTag, fileName);
		
		//getting bleach Roi
		roiManager=ROIManipulator2D.getEmptyRm();
		frapImageFile=workingProcessor.getFile(_rowIndex, frapImageTag, "IMG");
		if (frapImageFile==null) return;
		ImageOpenerWithBioformats.openImage(frapImageFile,true, false);
		bleachRoi=roiManager.getRoisAsArray()[0];//.getRoi(1);
		ROIManipulator2D.removeSliceInfo(bleachRoi);
		bleachRoi.setPosition(0);
		workingProcessor.saveRoiToTable(_rowIndex, bleachRoi, bleachRoiTag, fileName);
		
		//getting point Roi for position of bleached ERES on low zoom image
		eresLowZoomPosition=ROIManipulator2D.calcERESPos(zoomPositionX, zoomPositionY, bleachRoi, zoomWidth, zoomHeight, pixelRatio);
		eresLowZoomPoint=new PointRoi(eresLowZoomPosition.x,eresLowZoomPosition.y);
		eresLowZoomPoint.setStrokeColor(Color.red);
		eresLowZoomPoint.setStrokeWidth(2);
		workingProcessor.saveRoiToTable(_rowIndex, eresLowZoomPoint, lzEresRoiTag, fileName);
		workingProcessor.setValue(eresLowZoomPosition.x, _rowIndex, lzEresXTag, "NUM");
		workingProcessor.setValue(eresLowZoomPosition.y, _rowIndex, lzEresYTag, "NUM");
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepConfiguration _configuration) throws Exception{}

	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
