package automic.online.jobs.frap;

import java.awt.Color;
import java.awt.Polygon;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.File;
import java.util.concurrent.TimeUnit;

import automic.online.jobs.Job_Default;
import automic.online.microscope.ZeissKeys;
import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.ImageCanvas;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.gui.Toolbar;
import ij.measure.Calibration;
import mcib3d.geom.Point3D;

public class Job_GetManualBleachRoi extends Job_Default{
	public static final String INPUT_IMG_TAG="Selection";
	public static String FRAP_IMG_TAG="FRAP";
	
	private boolean selectionMade=false;
	
	public static final String KEY_LOCATION_X="Window location X";
	public static final String KEY_LOCATION_Y="Window location Y";
	public static final String KEY_BLEACH_RADIUS="Bleach radius";
	
	private ImagePlus inImg;
	
	Roi selectedPoint;
	Point3D selPoint;
	
	private int initialLocationX;
	private int initialLocationY;
	private int bleachRadius;
	
	double selectedXPosition;
	double selectedYPosition;

	
	class SelectionListener implements MouseListener{

		@Override
		public void mouseClicked(MouseEvent e) {
			selectionMade=true;
			//IJ.showMessage("Mouse clicked");
		}
		
		@Override
		public void mousePressed(MouseEvent e) {}
		
		@Override
		public void mouseReleased(MouseEvent e) {}

		@Override
		public void mouseEntered(MouseEvent e) {}

		@Override
		public void mouseExited(MouseEvent e) {}

	}
	
	/**
	 * initialise all service classes and structures
	 */
	public	Job_GetManualBleachRoi(){
		super();
	}
	
	@Override
	protected void cleanIterOutput(){
		selPoint=null;
		selectionMade=false;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		inImg=ImageOpenerWithBioformats.openImage(newImgFile);
		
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
		
		ImageWindow.setNextLocation(initialLocationX,initialLocationY);
		//img=new Duplicator().run(img, 3, 4, 1, img.getNSlices(), 1, 1);
		

		
		inImg.show();
		
		IJ.setTool(Toolbar.POINT);
		
		SelectionListener selectionListener=new SelectionListener();
		
		
		ImageCanvas imgCanvas=inImg.getCanvas();
		imgCanvas.addMouseListener(selectionListener);

		
		
		while(!selectionMade){
			TimeUnit.MILLISECONDS.sleep(50);
		}
		
		imgCanvas.removeMouseListener(selectionListener);
		
		//new WaitForUserDialog ("Select Shift Point").show();

		selectedPoint=inImg.getRoi();
		if ( selectedPoint==null) return false;
		if(!(selectedPoint instanceof PointRoi))	return false;
		selectedPoint.setStrokeColor(Color.yellow);
		
		//invert zPosition if required
		
		Polygon pointPolygon=selectedPoint.getPolygon();
		selectedXPosition=pointPolygon.xpoints[0];
		selectedYPosition=pointPolygon.ypoints[0];
		
		inImg.hide();
		
		return true;
		
		
		

	}
	
	
	@Override
	protected Overlay createOverlay(){
		return new Overlay();
	}
	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		this.visualiseImg(inImg, getOverlay(), _xvis, _yvis);

		if (selPoint==null) return;
	}
	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess()throws Exception{
		String xroi=""+selectedXPosition+", "+(selectedXPosition+bleachRadius);
		String yroi=""+selectedYPosition+", "+(selectedYPosition+bleachRadius);
		ZeissKeys.submitCommandsToMicroscope("trigger1",""+(inImg.getWidth()/2.0-1),""+(inImg.getHeight()/2.0-1),"0","circle","bleachAnalyse", xroi, yroi,"");
	}
	
	@Override
	public void postProcessFail()throws Exception{
		super.postProcessFail();
	}

	@Override
	public void postProcessOffline(){
		IJ.run("Synchronize Windows", "");
//		if(selPoint!=null){
//			System.out.println("Selected point: ");
//			System.out.println("x="+selPoint.getX());
//			System.out.println("y="+selPoint.getY());
//			System.out.println("z="+selPoint.getZ());
//		}else{
//			System.out.println("No point was selected for FRAP");
//		}
//		
//		inImg.setCalibration(new Calibration());
		
		this.visualise(1000, 120);
	}
	
	public ParameterCollection createJobParameters(){
		ParameterCollection jobCollection=new ParameterCollection();
		
		jobCollection.addParameter(KEY_LOCATION_X, null, 1800, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_LOCATION_Y, null, 120, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_BLEACH_RADIUS, null, 10, ParameterType.INT_PARAMETER);
		
		return jobCollection;
	}

	@Override
	public void parseInputParameterValues(ParameterCollection _jobParameterCollection){
		this.initialLocationX=(Integer)_jobParameterCollection.getParameterValue(KEY_LOCATION_X);
		this.initialLocationY=(Integer)_jobParameterCollection.getParameterValue(KEY_LOCATION_Y);
		this.bleachRadius=(Integer)_jobParameterCollection.getParameterValue(KEY_BLEACH_RADIUS);
	}

	
//	private void cleanHZRecord()throws Exception{
//		currentTable.cleanFileRecord(0, INPUT_IMG_TAG, "IMG");
//		currentTable.cleanFileRecord(0, FRAP_IMG_TAG, "IMG");
//		currentTable.cleanRecordField(0, "Zoom.X_NUM");
//		currentTable.cleanRecordField(0, "Zoom.Y_NUM");
//		currentTable.cleanRecordField(0, "Success_BOOL");
//	}
	
	
//	public void setInputImg(ImagePlus _img){
//		inImg=_img;
//	}
//	
	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		final String tblAPth="Z:/halavaty/STC1_project_(FV)/FRAP/20180301__AutoFRAP__Sar1__siRNA/summary_gr1_.txt";
		final String imgFnm="gr1_TR1_1_W0001_P0578_T0001.lsm";
		Job_GetManualBleachRoi testJob=new Job_GetManualBleachRoi();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(imgFnm, INPUT_IMG_TAG, new File(tblAPth));
	}

}
