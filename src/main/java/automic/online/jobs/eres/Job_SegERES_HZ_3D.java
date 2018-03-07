package automic.online.jobs.eres;

import java.awt.geom.Point2D;
import java.io.File;

import automic.online.jobdistributors.ZeissKeys;
import automic.online.jobs.Job_Default;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator3D;
import automic.utils.roi.RoiSelector3D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;

import ij.gui.Overlay;
import ij.measure.Calibration;
import mcib3d.geom.Point3D;
import mcib3d.image3d.ImageHandler;
import mcib3d.geom.Objects3DPopulation;
import process.spotseg.ERESSegm_3D;

public class Job_SegERES_HZ_3D extends Job_Default{
	public static final String INPUT_IMG_TAG="HZ.YFP";
	public static String FRAP_IMG_TAG="FRAP.YFP";
	
	double integrIntensMin=0;
	double integrIntensMax=50000000;
	double peakIntensMin=50;
	int minBorderXY=15;
	int minEresDist=5;
	
	private ImagePlus inImg;
	
	Objects3DPopulation segPop=null; //population of segmented objects
	boolean[] filtInds=null;		 //flags for objects that pass filters
	
	private ERESSegm_3D Segm=null;
	private RoiSelector3D PSelector=null;
	
	Point3D selPoint;
	int zoomIndex=-1;
	
	Double pixRatio=null;
	
	
	/**
	 * initialise all service classes and structures
	 */
	public	Job_SegERES_HZ_3D(){
		super();
	}
	
	@Override
	protected void cleanIterOutput(){
		segPop=null;
		filtInds=null;
		selPoint=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		this.cleanHZRecord();
		inImg=ImageOpenerWithBioformats.openImage(newImgFile);
		
		zoomIndex=(Integer)getSharedValue("Zoom Counter");
		zoomIndex++;
		setSharedValue("Zoom Counter",zoomIndex);
		pixRatio=(Double)getSharedValue("Low zoom pixel size")/inImg.getCalibration().pixelWidth;
		//TO DO: put zoom coordinates to the table
		Point2D.Double[] zoompts=(Point2D.Double[])this.getSharedValue("Zoom Points");
		currentTable.setNumericValue(zoompts[zoomIndex].getX(), curDInd, "Zoom.X");
		currentTable.setNumericValue(zoompts[zoomIndex].getY(), curDInd, "Zoom.Y");
		
		super.preProcessOnline();
		
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		inImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, INPUT_IMG_TAG, "IMG"));
	}

	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	@Override
	protected boolean runProcessing()throws Exception{
		Segm=new ERESSegm_3D();
		Segm.setFiltParams(1,1,10.0,4.0,3.0,2.0);
		Segm.setSegLocalGauss();

		
		ImageHandler cleanHand=null;
		
		//segment ERES 3D
		this.showDebug(inImg, "Original",true);
		segPop=Segm.segment3D(inImg);
		cleanHand=Segm.getCleanedImageHandler();
		showDebug(cleanHand.getImagePlus(), "Smoothed and back subtr",false);
		
		if(segPop.getNbObjects()<1)	return false;
		PSelector=new RoiSelector3D(segPop);
		showDebug(inImg, "Segmented",true,PSelector);
		
		//filter peak intensity on original image
		PSelector.setImagePlus(inImg);
		PSelector.filterThr(RoiSelector3D.MAX, peakIntensMin, 254, true);
		showDebug(inImg, "Peak filter on original image",true,PSelector);
		
		//filter peak intensity on cleaned and filtered image
		PSelector.setImageHandler(cleanHand);
		PSelector.filterThr(RoiSelector3D.MAX, peakIntensMin, 254, true);
		showDebug(inImg, "Peak filter on filtered amd cleaned image",true,PSelector);
		
		//filter  ERES 3D by integr intensity
		//PSelector.setImageHandler(cleanHand);
		//PSelector.filterThr(RoiSelector3D.INTEGRATED, integrIntensMin, integrIntensMax, true);
		//showDebug(inImg, "Integrated intensity filter",true,PSelector);

		
		//filter ERES 3D by position relative to XY borders
		PSelector.filterThr(RoiSelector3D.BORDER_IMG_XY, this.minBorderXY, 10*inImg.getWidth(), true);
		showDebug(inImg, "BorderFilter",true,PSelector);

		//filter ERES to be within defined cell area(implement later)
		PSelector.filterThr(RoiSelector3D.BORDER_OBJ, this.minEresDist, 10*inImg.getWidth(), true);
		showDebug(inImg, "InterERES distance filter",true,PSelector);
		
		
		//filter ERES 3D by being in focus within the stack

		
		//select random ERES from remaining structures
		if(PSelector.getNPassed()<1) return false;
		PSelector.selectRandomObjects(1);
		
		//calculate focus point in 3D
		//currently center of mass of the selected particle
		selPoint=PSelector.getSelectedObject(0).getCenterAsPoint();
		
		//if(Debug){
		//	//Overlay ovl=this.createOverlay();
		//	//this.visualiseImg(inImg, ovl, 1000, 120);
		//	this.visualise(1000, 120);
		//}
		return true;
	}
	
	
	@Override
	protected Overlay createOverlay(){
		if(segPop.getNbObjects()<1)return new Overlay();
		return ROIManipulator3D.selectorToOverlay(PSelector);
	}
	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		this.visualiseImg(inImg, getOverlay(), _xvis, _yvis);

		if (selPoint==null) return;
		int sliceNum=selPoint.getRoundZ()+1;
		if(sliceNum<1) sliceNum=1;
		if(sliceNum>inImg.getZ()) sliceNum=inImg.getZ();
		inImg.setZ(selPoint.getRoundZ()+1);
	}
	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess()throws Exception{
		double x=selPoint.x;
		double y=selPoint.y;
		String xroi=""+x+", "+(x+6);
		String yroi=""+y+", "+(y+6);
		ZeissKeys.submitCommandsToMicroscope("trigger2","63.5","63.5",Double.toString(selPoint.z),"circle","bleachAnalyse", xroi, yroi,"");
		save3DRoisForImage(newImgFile, PSelector);
	}
	
	@Override
	public void postProcessFail()throws Exception{
		super.postProcessFail();
		if((PSelector!=null)&&(PSelector.getNObjects()>0))
			save3DRoisForImage(newImgFile, PSelector);
	}

	@Override
	public void postProcessOffline(){
		IJ.run("Synchronize Windows", "");
		if(selPoint!=null){
			System.out.println("Selected point: ");
			System.out.println("x="+selPoint.getX());
			System.out.println("y="+selPoint.getY());
			System.out.println("z="+selPoint.getZ());
		}else{
			System.out.println("No point was selected for FRAP");
		}
		
		inImg.setCalibration(new Calibration());
		
		this.visualise(1000, 120);
	}
	
	private void cleanHZRecord()throws Exception{
		currentTable.cleanFileRecord(0, INPUT_IMG_TAG, "IMG");
		currentTable.cleanFileRecord(0, FRAP_IMG_TAG, "IMG");
		currentTable.cleanRecordField(0, "Zoom.X_NUM");
		currentTable.cleanRecordField(0, "Zoom.Y_NUM");
		currentTable.cleanRecordField(0, "Success_BOOL");
	}
	
	
//	public void setInputImg(ImagePlus _img){
//		inImg=_img;
//	}
//	
	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		final String tblAPth="Z:/halavaty/STC1_project_(FV)/FRAP/20180301__AutoFRAP__Sar1__siRNA/summary_gr1_.txt";
		final String imgFnm="gr1_TR1_1_W0001_P0578_T0001.lsm";
		Job_SegERES_HZ_3D testJob=new Job_SegERES_HZ_3D();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(imgFnm, INPUT_IMG_TAG, new File(tblAPth));
	}

}
