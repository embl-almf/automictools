package automic.online.jobs.frap;

import java.awt.Color;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.Timer;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import automic.online.jobs.Job_Default;
import automic.online.microscope.ZeissKeys;
import automic.online.microscope.ZeissLSM800;
import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ParticleFilterer;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.ImageCanvas;
import ij.gui.ImageWindow;
import ij.gui.OvalRoi;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.Toolbar;
import ij.plugin.ImageCalculator;
import ij.plugin.Thresholder;
import ij.plugin.ZProjector;
import ij.plugin.filter.MaximumFinder;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import mcib3d.geom.Point3D;
import process.segment.ParticleSegmentor;

public class Job_GetMultipleBleachRois_ZenBlue extends Job_Default{
	public static final String INPUT_IMG_TAG="Select";
	public static String FRAP_IMG_TAG="FRAP";
	
	private boolean selectionMade=false;
	

	public static final String KEY_CHANNEL_INDEX="Channel index";
	public static final String KEY_FILTER_RADIUS="Filter radius";
	public static final String KEY_THRESHOLD="Threshold";
	
	public static final String KEY_MIN_SIZE="Min size";
	public static final String KEY_MAX_SIZE="Max size";
	public static final String KEY_REGION_RADIUS="Region radius";
	
	
	
	private ImagePlus inImg;
	

	private int chanelIndex=1;
	private int filterRadius=4;
	private double threshold=1;
	private int minSize=50;
	private int maxSize=2000;
	private int regionRadius=10;
	
	Roi[] identifiedRois;
	double[] xPositions;
	double[] yPositions;
	double[] radiusValues;

	
	
	/**
	 * initialise all service classes and structures
	 */
	public	Job_GetMultipleBleachRois_ZenBlue(){
		super();
	}
	
	@Override
	protected void cleanIterOutput(){
		selectionMade=false;
		identifiedRois=null;
		xPositions=null;
		yPositions=null;
		radiusValues=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		super.clearSharedData();
		currentTable.cleanRecord(curDInd);

		
		inImg=ImageOpenerWithBioformats.openSingleChannel(newImgFile,0,chanelIndex,false);
		//selectedRoiManager= new SelectionManadgement();
		
		String Exper_nm=newImgFile.getName();
		Exper_nm=Exper_nm.substring(0, Exper_nm.indexOf(fileTag));
		this.setSharedValue("Experiment Name", Exper_nm);
		super.preProcessOnline();
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		inImg=ImageOpenerWithBioformats.openSingleChannel(currentTable.getFile(curDInd, INPUT_IMG_TAG, "IMG"),0,chanelIndex,false);
		//selectedRoiManager= new SelectionManadgement();
	}

	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	@Override
	protected boolean runProcessing()throws Exception{
		IJ.run(inImg, "Set Scale...", "distance=0");

		showDebug(inImg, "OriginalImage", true);

		IJ.run(inImg, "Gaussian Blur...", String.format("radius=%d stack", filterRadius));
		showDebug(inImg, "Filtered Image", true);

		ZProjector projector=new ZProjector();
		projector.setMethod(ZProjector.MAX_METHOD);
		projector.setImage(inImg.duplicate());
		projector.doProjection();
		ImagePlus maxProjectedImage = projector.getProjection();
		
		showDebug(maxProjectedImage, "Max Projected Image", false);

		IJ.run(maxProjectedImage, "32-bit", "");
		IJ.run(maxProjectedImage, "Add...", "value=1");
		IJ.run(maxProjectedImage, "Log", "");
		showDebug(maxProjectedImage, "Log Image", false);
		
		MaximumFinder maxFinder=new MaximumFinder();
		ImageProcessor segmentedProcessor=maxFinder.findMaxima(maxProjectedImage.getProcessor(), 1.2, threshold, MaximumFinder.SEGMENTED, true, false);
		ImagePlus maskImage=new ImagePlus("",segmentedProcessor);
		showDebug(maskImage, "mask Image", false);
		
		
//		ImagePlus minMaxImage=maxProjectedImage.duplicate();
//		IJ.run(minMaxImage, "Minimum...", "radius=30");
//		IJ.run(minMaxImage, "Maximum...", "radius=30");
//		showDebug(minMaxImage, "MinMax image", true);
//
//		
//		
//		IJ.setThreshold(maxProjectedImage, 10, 255);
//		ImagePlus inImgMask=new ImagePlus("",Thresholder.createMask(maxProjectedImage));
//		IJ.resetThreshold(maxProjectedImage);
//		showDebug(inImgMask, "Original Mask", true);
//		
//		
//
//		IJ.setThreshold(minMaxImage, 2, 255);
//		ImagePlus minMaxMask=new ImagePlus("",Thresholder.createMask(minMaxImage));
//		IJ.resetThreshold(minMaxImage);
//		showDebug(minMaxMask, "MinMax Mask", true);
//
//		
//
//		ImageCalculator ic = new ImageCalculator();
//		ImagePlus diffMask = ic.run("Subtract create", inImgMask, minMaxMask);
//		showDebug(diffMask, "Diff Mask", true);

		
		RoiManager rm = ROIManipulator2D.getEmptyRm();
		
		//ParticleSegmentor pSegmentor=new ParticleSegmentor(minSize);
		//pSegmentor.SegSliceThreshold(diffMask, ParticleAnalyzer.SHOW_NONE, true, 127);
		IJ.run(maskImage, "Options...", "iterations=1 count=1 black do=Nothing");
		segmentedProcessor.setThreshold(127, 255, segmentedProcessor.getLutUpdateMode());;
		IJ.setThreshold(maskImage, 127, 255);
		int part_opt=ParticleAnalyzer.SHOW_NONE|ParticleAnalyzer.INCLUDE_HOLES|ParticleAnalyzer.EXCLUDE_EDGE_PARTICLES|ParticleAnalyzer.ADD_TO_MANAGER;
		ParticleAnalyzer PartAn=new ParticleAnalyzer(part_opt,0,null,minSize,maxSize,0,1);
		PartAn.setHideOutputImage(true);
		PartAn.analyze(maskImage,segmentedProcessor);

		//Job_GetMultipleBleachRois_ZenBlusegmentedProcessor.resetThreshold();
		

		Roi[] segmentedRois= rm.getRoisAsArray();
		rm.runCommand("Reset");

		showDebug(maxProjectedImage, "Segmented regions", true,ROIManipulator2D.roisToOverlay(segmentedRois));

		ParticleFilterer pFilterer=new ParticleFilterer(maxProjectedImage.getProcessor(), segmentedRois);
		//pFilterer.filterThr(ParticleFilterer.AREA, minSize, maxSize);
		
		//pFilterer.filterThr(ParticleFilterer.BORDER, 20, Double.MAX_VALUE);
		//pFilterer.filterThr(ParticleFilterer.MEAN, 15, Double.MAX_VALUE);
		Roi[] filteredRois= pFilterer.getPassedRois();
		
		showDebug(maxProjectedImage, "Filtered regions", true,ROIManipulator2D.roisToOverlay(filteredRois));
		
		if(ROIManipulator2D.isEmptyRoiArr(filteredRois))
			return false;
		selectionMade=true;
		identifiedRois=filteredRois;
		
		int nRoi=filteredRois.length;
		xPositions=new double[nRoi];
		yPositions=new double[nRoi];
		radiusValues=new double[nRoi];
		for (int roiIndex=0;roiIndex<nRoi;roiIndex++) {
			Roi r=filteredRois[roiIndex];
			xPositions[roiIndex]=r.getXBase()+r.getFloatWidth()/2;
			yPositions[roiIndex]=r.getYBase()+r.getFloatHeight()/2;
			radiusValues[roiIndex]=regionRadius;
		}
		
		return true;
	}
	
	
	@Override
	protected Overlay createOverlay(){
		Overlay o=new Overlay();
		if(!ROIManipulator2D.isEmptyRoiArr(identifiedRois))
			for (Roi r:identifiedRois)
				o.add(r);
		
		
		
		
		return o;
	}
	

	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		this.visualiseImg(inImg, getOverlay(), _xvis, _yvis);

		//if (selPoint==null) return;
	}
	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", null, null, null,xPositions,yPositions,radiusValues);
		
		/*
		selectedRoiManager.updateCommandStrings();
		ZeissKeys.submitCommandsToMicroscope("trigger1",""+(inImg.getWidth()/2.0-1),""+(inImg.getHeight()/2.0-1),"0",selectedRoiManager.roiTypeCommandString,selectedRoiManager.roiAimCommandString, selectedRoiManager.xCommandString, selectedRoiManager.yCommandString,"");
		IJ.log(String.format("Launcing photomanipulation imaging job with %d selected regions", this.selectedRoiManager.selectedRegions.size()));
		
		int nRois=selectedRoiManager.selectedRegions.size();
		if (nRois>0) {
			Roi[] selectedRegionsArray=selectedRoiManager.selectedRegions.toArray(new Roi[nRois]);
		
			saveRoisForImage(newImgFile, selectedRegionsArray);
		}
		*/
		
		
	}
	
	@Override
	public void postProcessFail()throws Exception{
		//super.postProcessFail();
		ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", null, null, null,xPositions,yPositions,radiusValues);

		IJ.log("No region was selected. Continue with selection imaging job");

	}

	@Override
	public void postProcessOffline(){
		//ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", null, null, null,xPositions,yPositions);

		IJ.log("Selection made "+selectionMade);
		//if (selectionMade)
		//	IJ.log("Number of selected ROIs " + this.selectedRoiManager.selectedRegions.size());
		
		this.visualise(1000, 120);
	}
	
	public ParameterCollection createJobParameters(){
		ParameterCollection jobCollection=new ParameterCollection();
		
		jobCollection.addParameter(KEY_CHANNEL_INDEX, null, chanelIndex, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_FILTER_RADIUS, null, filterRadius, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_THRESHOLD, null, threshold, ParameterType.DOUBLE_PARAMETER);
		jobCollection.addParameter(KEY_MIN_SIZE, null, minSize, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_MAX_SIZE, null, maxSize, ParameterType.INT_PARAMETER);

		jobCollection.addParameter(KEY_REGION_RADIUS, null, regionRadius, ParameterType.INT_PARAMETER);

		
		return jobCollection;
	}

	@Override
	public void parseInputParameterValues(ParameterCollection _jobParameterCollection){
		this.chanelIndex=(Integer)_jobParameterCollection.getParameterValue(KEY_CHANNEL_INDEX);
		this.filterRadius=(Integer)_jobParameterCollection.getParameterValue(KEY_FILTER_RADIUS);
		this.threshold=(Double)_jobParameterCollection.getParameterValue(KEY_THRESHOLD);
		this.minSize=(Integer)_jobParameterCollection.getParameterValue(KEY_MIN_SIZE);
		this.maxSize=(Integer)_jobParameterCollection.getParameterValue(KEY_MAX_SIZE);

		this.regionRadius=(Integer)_jobParameterCollection.getParameterValue(KEY_REGION_RADIUS);

	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		 return new DebugVisualiserSettings(-2, 10,10,2);
	}

	
	
	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		final String tblAPth="X:\\group\\ALMFstuff\\Aliaksandr\\User_data\\Marco_Cosenza\\test-micronuclei-identification\\summary_manual.txt";
		final String imgFnm="Confocal-01(1).czi";
		Job_GetMultipleBleachRois_ZenBlue testJob=new Job_GetMultipleBleachRois_ZenBlue();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(imgFnm, INPUT_IMG_TAG, new File(tblAPth));
	}

}
