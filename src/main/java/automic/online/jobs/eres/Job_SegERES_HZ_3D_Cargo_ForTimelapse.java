package automic.online.jobs.eres;

import java.awt.geom.Point2D;
import java.io.File;

import automic.online.jobdistributors.ZeissKeys;
import automic.online.jobs.Job_Default;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator3D;
import automic.utils.roi.RoiSelector3D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;

import ij.gui.Overlay;
import ij.measure.Calibration;
import ij.plugin.Duplicator;
import mcib3d.geom.Point3D;
import mcib3d.image3d.ImageHandler;
import mcib3d.geom.Objects3DPopulation;
import process.spotseg.ERESSegm_3D;

public class Job_SegERES_HZ_3D_Cargo_ForTimelapse extends Job_Default{
	public static final String INPUT_IMG_TAG="HZ.CFPYFP";
	public static String TIME_IMG_TAG="Time.CFPYFP";
	
	int eresChanelNumber=2;
	int vsvgChanelNumber=1;
	
	double integrIntensMin=1000;
	double integrIntensMax=15000;
	double peakIntensMin=50;
	int minBorderXY=15;
	int minEresDist=5;
	double maxDistanceCarrier=4;
	
	private static int locThrCargo=0;
	private static int seedThrCargo=40;
	private static int vMinCargo=10;
	private static int vMaxCargo=2000;
	private static int maxRadCargo=10;//10;
	private static double sdCargo=1;
	
	private ImagePlus inputImage;
//	private ImagePlus eresImage;
//	private ImagePlus vsvgImage;
	
	Objects3DPopulation segmentedEresPopulation=null; //population of segmented objects
	Objects3DPopulation segmentedVsvgPopulation=null; //population of segmented objects

	boolean[] filtInds=null;		 //flags for objects that pass filters
	
	private ERESSegm_3D segmentorERES=null;
	private ERESSegm_3D segmentorVSVG=null;

	private RoiSelector3D EresSelector=null;
	private RoiSelector3D VsvgSelector=null;
	
	
	private Duplicator duplicator; 
	
	Point3D selPoint;
	int zoomIndex=-1;
	
	Double pixRatio=null;
	
	
	/**
	 * initialise all service classes and structures
	 */
	public	Job_SegERES_HZ_3D_Cargo_ForTimelapse(){
		super();


		duplicator=new Duplicator();
	}
	
	@Override
	protected void cleanIterOutput(){
		segmentedEresPopulation=null;
		segmentedVsvgPopulation=null;
		filtInds=null;
		selPoint=null;
//		eresImage=null;
//		vsvgImage=null;
	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings() {
		return new DebugVisualiserSettings(3,10,10,2);
	};
	
	@Override
	protected void preProcessOnline()throws Exception{
		this.cleanHZRecord();
		inputImage=ImageOpenerWithBioformats.openImage(newImgFile);
		
		zoomIndex=(Integer)getSharedValue("Zoom Counter");
		zoomIndex++;
		setSharedValue("Zoom Counter",zoomIndex);
		pixRatio=(Double)getSharedValue("Low zoom pixel size")/inputImage.getCalibration().pixelWidth;
		//TO DO: put zoom coordinates to the table
		Point2D.Double[] zoompts=(Point2D.Double[])this.getSharedValue("Zoom Points");
		currentTable.setNumericValue(zoompts[zoomIndex].getX(), curDInd, "Zoom.X");
		currentTable.setNumericValue(zoompts[zoomIndex].getY(), curDInd, "Zoom.Y");
		
		super.preProcessOnline();
		
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		if(newImgFile==null){
			inputImage=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, INPUT_IMG_TAG, "IMG"));
		}else{
			inputImage=ImageOpenerWithBioformats.openImage(newImgFile);
		}
	}

	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	@Override
	protected boolean runProcessing()throws Exception{
		segmentorERES=new ERESSegm_3D();
		segmentorERES.setFiltParams(1,1,10.0,4.0,3.0,2.0);
		segmentorERES.setSegLocalGauss();

		segmentorVSVG=new ERESSegm_3D();
		segmentorVSVG.setFiltParams(1,1,10.0,4.0,3.0,2.0);
		segmentorVSVG.setSegLocalGauss(maxRadCargo, sdCargo, vMinCargo, vMaxCargo, seedThrCargo, locThrCargo);//.setSegLocalGauss();
		
		
		ImagePlus eresInputImage=duplicator.run(inputImage, eresChanelNumber, eresChanelNumber, 1, inputImage.getNSlices(), 1, 1);
		ImagePlus vsvgInputImage=duplicator.run(inputImage, vsvgChanelNumber, vsvgChanelNumber, 1, inputImage.getNSlices(), 1, 1);
		
		ImageHandler cleanEresHandler=null;
		ImageHandler cleanVsvgHandler=null;
		
		//segment ERES 3D
		segmentedEresPopulation=segmentorERES.segment3D(eresInputImage);
		cleanEresHandler=segmentorERES.getCleanedImageHandler();
		
		//segment VSVG 3D
		segmentedVsvgPopulation=segmentorVSVG.segment3D(vsvgInputImage);
		cleanVsvgHandler=segmentorVSVG.getCleanedImageHandler();
		
		
		this.showDebug(eresInputImage, "ERES Original",true);
		this.showDebug(vsvgInputImage, "VSVG Original",true);
		
		showDebug(cleanEresHandler.getImagePlus(), "ERES Smoothed and back subtr",false);
		showDebug(cleanVsvgHandler.getImagePlus(), "VSVG Smoothed and back subtr",false);

		EresSelector=new RoiSelector3D(segmentedEresPopulation);
		VsvgSelector=new RoiSelector3D(segmentedVsvgPopulation);
		
		showDebug(eresInputImage, "Segmented ERES",true,EresSelector);
		showDebug(vsvgInputImage, "Segmented VSVG",true,VsvgSelector);

		//if Debug show mask ERES and VSVG images
		if(Debug){
			showDebug(segmentorERES.getMaskImage(),"ERES mask", true);
			showDebug(segmentorVSVG.getMaskImage(),"VSVG mask", true);
		}

		
		if(segmentedEresPopulation.getNbObjects()<1)	return false;
		if(segmentedVsvgPopulation.getNbObjects()<1)	return false;
		
		
		//filter peak intensity on original image
		EresSelector.setImagePlus(eresInputImage);
		EresSelector.filterThr(RoiSelector3D.MAX, peakIntensMin, 254, true);
		showDebug(eresInputImage, "Peak ERES filter on original image",true,EresSelector);
		
		//filter peak intensity on cleaned and filtered image
		EresSelector.setImageHandler(cleanEresHandler);
		EresSelector.filterThr(RoiSelector3D.MAX, peakIntensMin, 254, true);
		showDebug(eresInputImage, "Peak ERES on filtered amd cleaned image",true,EresSelector);
		
		
		//filter  ERES 3D by integr intensity
		//EresSelector.setImageHandler(cleanEresHandler);
		EresSelector.filterThr(RoiSelector3D.INTEGRATED, integrIntensMin, integrIntensMax, true);
		showDebug(eresInputImage, "Integrated intensity filter",true,EresSelector);

		
		//filter ERES 3D by position relative to XY borders
		EresSelector.filterThr(RoiSelector3D.BORDER_IMG_XY, this.minBorderXY, Double.POSITIVE_INFINITY, true);
		showDebug(eresInputImage, "BorderFilter",true,EresSelector);

		//filter ERES to be within defined cell area(implement later)
		EresSelector.filterThr(RoiSelector3D.BORDER_OBJ, this.minEresDist, Double.POSITIVE_INFINITY, true);
		showDebug(eresInputImage, "InterERES distance filter",true,EresSelector);
		
		
		//first selection without considering VSVG
		if(EresSelector.getNPassed()<1) return false;
		EresSelector.selectRandomObjects(1);
		Point3D preSelectedPoint=EresSelector.getSelectedObject(0).getCenterAsPoint();
		
		//filter ERES 3D by being in focus within the stack

		
		//filter ERES by finding VSVG carrier in its vicinity
		EresSelector.filterDistanceRefPopulation(segmentedVsvgPopulation, 0, maxDistanceCarrier, true);
		showDebug(eresInputImage, "ERES-to carrier distance filter",true,EresSelector);
		
		//select random ERES from remaining structures
		if(EresSelector.getNPassed()<1){
			selPoint=preSelectedPoint;// false;
			return true;
		}else{
			selPoint=null;
			return false;
			//EresSelector.selectRandomObjects(1);
		
			//calculate focus point in 3D
			//currently center of mass of the selected particle
			//selPoint=EresSelector.getSelectedObject(0).getCenterAsPoint();
		}
	}
	
	
	@Override
	protected Overlay createOverlay(){
		if(segmentedEresPopulation.getNbObjects()<1)return new Overlay();
		return ROIManipulator3D.selectorToOverlay(EresSelector);
	}
	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		this.visualiseImg(inputImage, getOverlay(), _xvis, _yvis);

		if (selPoint==null) return;
		int sliceNum=selPoint.getRoundZ()+1;
		if(sliceNum<1) sliceNum=1;
		if(sliceNum>inputImage.getZ()) sliceNum=inputImage.getZ();
		inputImage.setZ(selPoint.getRoundZ()+1);
	}
	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess()throws Exception{
//		double x=selPoint.x;
//		double y=selPoint.y;
//		String xroi=""+x+", "+(x+6);
//		String yroi=""+y+", "+(y+6);
		ZeissKeys.submitCommandsToMicroscope("trigger2",Double.toString(selPoint.x),Double.toString(selPoint.y),Double.toString(selPoint.z),"","", "", "","");
		save3DRoisForImage(newImgFile, EresSelector);
	}

	@Override
	public void postProcessFail()throws Exception{
		super.postProcessFail();
		if((EresSelector!=null)&&(EresSelector.getNObjects()>0))
			save3DRoisForImage(newImgFile, EresSelector);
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
		
		inputImage.setCalibration(new Calibration());
		
		this.visualise(1300, 120);
	}
	
	
//	public void setInputImg(ImagePlus _img){
//		inImg=_img;
//	}
//	
	
	private void cleanHZRecord()throws Exception{
		currentTable.cleanFileRecord(0, INPUT_IMG_TAG, "IMG");
		currentTable.cleanFileRecord(0, TIME_IMG_TAG, "IMG");
		currentTable.cleanRecordField(0, "Zoom.X_NUM");
		currentTable.cleanRecordField(0, "Zoom.Y_NUM");
		currentTable.cleanRecordField(0, "Success_BOOL");
	}

	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();

		final String tblAPth="C:/tempDat/VSVG experiments/15042016--AutoFRAP--cargo/summary_gr2_.txt";
		final String imgFnm="gr2_TR1_1_W0001_P0001_T0001.lsm";
		Job_SegERES_HZ_3D_Cargo_ForTimelapse testJob=new Job_SegERES_HZ_3D_Cargo_ForTimelapse();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(imgFnm, INPUT_IMG_TAG, new File(tblAPth));
		
		
//		final String imagePath="C:/tempDat/VSVG experiments/14032016--newImgJobsForFRAPCargo/high zoom tests 1803";
//		final String imageFileName="2 chan no aver 7 slices.lsm";
//		Job_SegERES_HZ_3D_Cargo testJob=new Job_SegERES_HZ_3D_Cargo();
//		testJob.initialise(null, INPUT_IMG_TAG, false);
//		testJob.testImageFile(new File(imagePath,imageFileName));
		
	}

}
