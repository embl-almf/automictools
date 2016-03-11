package automic.online.jobs;

import java.awt.Color;

import ah.utils.ROIManipulator3D;
import ah.utils.imagefiles.LSMprocessor;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import mcib3d.geom.Point3D;
//import mcib3d.geom.Object3D;
import mcib3d.geom.Objects3DPopulation;
import process.spotseg.ERESSegm_3D;

public class Job_SegERES_HZ_3D extends Job_Default{
	public static final String INPUT_IMG_TAG="HZ.YFP";
	
	public static final Color SEL_COLOR=Color.YELLOW;
	public static final Color FILT_COLOR=Color.CYAN;
	public static final Color NONFILT_COLOR=Color.RED;
	
	private ImagePlus inImg;
	
	Objects3DPopulation segPop=null; //population of segmented objects
	boolean[] filtInds=null;		 //flags for objects that pass filters
	int selInd;						 //index of the object selected for FRAP
	
	ERESSegm_3D Segm=null;
	
	Point3D selPoint;
	
	@Override
	protected void cleanIterOutput(){
		segPop=null;
		filtInds=null;
		selInd=-1;
		selPoint=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		inImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, INPUT_IMG_TAG, "IMG"));
	}
	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	@Override
	protected boolean runProcessing()throws Exception{
		//segment ERES 3D
		this.ShowDebug(inImg, "Original");
		if (Segm==null)
			Segm=new ERESSegm_3D();
		Segm.SetFiltParams(1,1,10.0,4.0,3.0,2.0);
		segPop=Segm.Seg3D(inImg);
		this.ShowDebug(inImg.duplicate(), "Sehgmented");
		
		
		
		
		return true;
		
		//filter  ERES 3D by intensity
		//filter ERES 3D by position relative to XY borders
		//filter ERES to be within defined area
		//filter ERES 3D by being in focus
		//select random ERES from remaining structures
		//calculate focus point in 3D 
	}
	
//	@Override
//	protected void writeOutput (int _dind)throws Exception{
//		super.writeOutput(_dind);
//		if (segPop==null) return;
//	}
	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		ImageWindow.setNextLocation(_xvis,_yvis);
		Overlay ovl=new Overlay();
		int nObj;
		if (segPop==null)
			nObj=0;
		else
			nObj=segPop.getNbObjects();
//		if (nObj>0)
//			if (filtInds.length!=nObj)
//				throw new Exception("Job_GetERESFRAP:visualise()");
		//convert objects to overlay with specified colours
		for (int i=0;i<nObj;i++){
			if (i==selInd)
				ROIManipulator3D.addObjToOvl(segPop.getObject(i), ovl, SEL_COLOR);
			else if (filtInds[i])
				ROIManipulator3D.addObjToOvl(segPop.getObject(i), ovl, FILT_COLOR);
			else
				ROIManipulator3D.addObjToOvl(segPop.getObject(i), ovl, NONFILT_COLOR);
		}
			
		//put overlay to the input image and show it
		inImg.setOverlay(ovl);
		inImg.show();
		
		//?set stack index equal to the center of selected particle (if any)
		if (selPoint!=null)
			inImg.setZ((int)Math.round(selPoint.getZ()));
	}
	

	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess(){
		
	}
	
//	public void setInputImg(ImagePlus _img){
//		inImg=_img;
//	}
//	
	public void set3DSegmentor(){
		
	}
	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		final String tblAPth="C:/tempDat/2colExp/22122015-AutoFRAP-2col-siRNA/Analysis Dec2015/summary_gr1_mov_HZRois.txt";
		final String tblFnm="gr1_TR1_1_W0001_P0001_T0001.lsm";
		Job_SegERES_HZ_3D testJob=new Job_SegERES_HZ_3D();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(2, tblAPth, tblFnm);

	}

}
