package automic.online.jobs;


import java.awt.Polygon;
import java.awt.geom.Point2D;
import java.io.File;



import ah.utils.DebugVisualiserSettings;
import ah.utils.imagefiles.LSMprocessor;
import ah.utils.roi.ROIManipulator2D;
//import ah.utils.roi.ROIManipulator2D;
import automic.online.jobdistributors.ZeissKeys;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
//import ij.gui.ShapeRoi;
import ij.gui.WaitForUserDialog;
import ij.plugin.Duplicator;
//import ij.plugin.RoiEnlarger;
import ij.plugin.ZProjector;
//import ij.process.ImageProcessor;
import process.cellseg.CellDescriptor;
//import process.cellseg.CellSelector;
//import process.cellseg.FRAPCellSegm;

public class Job_GetZoomPoints_EresYfp_VsvgCfp_manual  extends Job_Default{
	int yfpChanelNumber=2;
	int cfpChanelNumber=1;

	
	public static double min_CFP_range=100;
	public static double min_YFP_range=100;
	
	private int numberOfFocusPoints=6;
	
	public static String CFPYFPImageTag="Z1.CFPYFP";
	//public static String NegMaskTag="Z1.A647";
	
	private ImagePlus cfpyfpImg=null;
	//private ImagePlus negImg=null;
	
	Roi[] cellRois=null;
	CellDescriptor selectedCell;
	//CellSelector cellSelector;

	Point2D.Double[] zoomPoints=null;
	private static final double defZPos=1.0;
	private ZProjector MaxProj;
	
	public Job_GetZoomPoints_EresYfp_VsvgCfp_manual(){
		super();
		MaxProj=new ZProjector();
		MaxProj.setMethod(ZProjector.MAX_METHOD);
	}
	
	@Override
	protected void cleanIterOutput(){
		cfpyfpImg=null;
		//negImg=null;
		cellRois=null;
		selectedCell=null;//selCell=null;
		//cellSelector=null;
		zoomPoints=null;
	}

	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		cfpyfpImg=LSMprocessor.OpenLSM(newImgFile);
		//negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
		
		this.setSharedValue("Low zoom pixel size", cfpyfpImg.getCalibration().pixelWidth);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		cfpyfpImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, CFPYFPImageTag, "IMG"));
		//negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
	}

	@Override
	protected boolean runProcessing()throws Exception{
		ImagePlus yfpImg=dupllicateChannelStack(cfpyfpImg, yfpChanelNumber);
		ImagePlus cfpImg=dupllicateChannelStack(cfpyfpImg, cfpChanelNumber);
		
		MaxProj.setImage(yfpImg);
		MaxProj.doProjection();
		ImagePlus yfpImgMax=MaxProj.getProjection();
		
		MaxProj.setImage(cfpImg);
		MaxProj.doProjection();
		ImagePlus cfpImgMax=MaxProj.getProjection();
		
		ImageWindow.setNextLocation(1100,120);
		yfpImgMax.show();
		
		ImageWindow.setNextLocation(500,120);
		cfpImgMax.show();
		
		IJ.run("Synchronize Windows", "");
		IJ.setTool("multipoint");
		
		new WaitForUserDialog ("Select Zoom Points").show();
		
		ImagePlus currentImage=IJ.getImage();
		if (currentImage==null)return false;
		Roi selectedRoi=currentImage.getRoi();
		
		
		yfpImgMax.changes=false;
		yfpImgMax.close();

		cfpImgMax.changes=false;
		cfpImgMax.close();
		
		
		if (selectedRoi==null) return false;
		if(!(selectedRoi instanceof PointRoi))	return false;
		Polygon pointPolygon=selectedRoi.getPolygon();
		
		numberOfFocusPoints=pointPolygon.npoints;
		if (numberOfFocusPoints<1) return false;
		
		
//		showDebug(negImg.duplicate(), "Negative mask raw");
//		showDebug(cfpImg.duplicate(), "VSVG image raw");
//		showDebug(yfpImg.duplicate(), "ERES image raw");
//		
//		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
//		
//		if (cellRois==null) return false;
//		ROIManipulator2D.remSliceInfo(cellRois);
//		cellSelector=new CellSelector(cellRois);
//		showDebug(negImg.duplicate(), "Segmented Cells", cellSelector.getOverlay());
//		
//		cellSelector.selectCellFluorescenceRangeOnMaxProjection(yfpImg, min_YFP_range);
//		showDebug(yfpImg.duplicate(), "Filtered YFP fluorescence", cellSelector.getOverlay());
//		if(cellSelector.getPassedNumber()<1) return false;
//
//		cellSelector.selectCellFluorescenceRangeOnMaxProjection(cfpImg, min_CFP_range);
//		showDebug(cfpImg.duplicate(), "Filtered CFP fluorescence", cellSelector.getOverlay());
//		if(cellSelector.getPassedNumber()<1) return false;
//
//		selectedCell=cellSelector.selectRandomPassedCell();
//
//		zoomPoints=ROIManipulator2D.genRandPoints(selectedCell.getCellRoi(), numberOfFocusPoints);
//		
		selectedCell=new CellDescriptor((Roi)null);
		
		int x,y;
		zoomPoints=new Point2D.Double[numberOfFocusPoints];
		for (int i=0;i<numberOfFocusPoints;i++){
			x=pointPolygon.xpoints[i];
			y=pointPolygon.ypoints[i];
			zoomPoints[i]=new Point2D.Double(x, y);
			selectedCell.addCellObject(new PointRoi(x,y),"ZoomRoi");
		}
		
		//for (Point2D.Double pt:zoomPoints)
		//	selectedCell.addCellObject(new PointRoi(pt.x,pt.y),"ZoomRoi");
		
		return true;
	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings() {
		return new DebugVisualiserSettings(-2,10,10,3);
	};
	
	@Override
	protected void postProcessSuccess()throws Exception{
		//form  comma-separated strings with coordinates
		String xstr="", ystr="", zstr="";
		// submit 3d points in future
		for (int i=0;i<numberOfFocusPoints;i++){
			if (i>0){
				xstr+=";";
				ystr+=";";
				zstr+=";";
			}
			xstr+=zoomPoints[i].x;
			ystr+=zoomPoints[i].y;
			zstr+=defZPos;
		}
		
		ZeissKeys.submitCommandsToMicroscope("trigger1", xstr, ystr, zstr,null,null,null,null,"");
		saveRoisForImage(newImgFile, cellRois);
		this.setSharedValue("Selected Cell Roi", new Roi(0,0,cfpyfpImg.getWidth(),cfpyfpImg.getHeight())/*selectedCell.getCellRoi()*//*selCell*/);
		this.setSharedValue("Zoom Points", zoomPoints);
		this.setSharedValue("Zoom Counter", -1);
	}
	
	@Override
	public void postProcessOffline(){
		this.visualise(1100, 120);
		IJ.run("Synchronize Windows", "");
	}
	

	@Override 
	protected Overlay createOverlay()throws Exception{
		Overlay o=new Overlay();
		if(selectedCell==null) return o;
		ROIManipulator2D.addRoiListToOvl(o, selectedCell.getRoiListCoded(0));
		return o;
		//if (cellSelector==null) return new Overlay();
		//return cellSelector.getOverlay();
	}

	@Override
	public void visualise(int _xvis, int _yvis){
		Overlay o=getOverlay();
		this.visualiseImg(cfpyfpImg, o, _xvis, _yvis);
		//this.visualiseImg(negImg, o, _xvis, _yvis+550);
		
		//make 2 images syncronised?
	}
	
	public int getNumberOfFocusPoints(){
		return numberOfFocusPoints;
	}
	
	public void setNumberOfFocusPoints(int _pointsNumber){
		numberOfFocusPoints=_pointsNumber;
	}
	
	private static ImagePlus dupllicateChannelStack(ImagePlus _hyperstack, int _channel){
		final Duplicator duplicator=new Duplicator();
		return duplicator.run(_hyperstack, _channel, _channel, 1, _hyperstack.getNSlices(), 1, 1);
	}
	
	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		String tblPth="C:/tempDat/VSVG experiments/01042016-AutoFRAP-cargo/living";
		String tblFnm="summary_gr1_.txt";
		Job_GetZoomPoints_EresYfp_VsvgCfp_manual testJob=new Job_GetZoomPoints_EresYfp_VsvgCfp_manual();
		testJob.initialise(null, CFPYFPImageTag, false);
		//testJob.testJobMicTable(1, tblPth, tblFnm);
		testJob.testJobMicTable("gr1_DE_3_W0001_P0001_T0001.lsm", CFPYFPImageTag, new File(tblPth,tblFnm));
	}
}
