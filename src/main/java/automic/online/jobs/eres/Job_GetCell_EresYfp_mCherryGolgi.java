package automic.online.jobs.eres;


import java.awt.geom.Point2D;
import java.io.File;

import automic.online.jobdistributors.ZeissKeys;
import automic.online.jobs.Job_Default;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.plugin.RoiEnlarger;
import ij.process.ImageProcessor;
import process.cellseg.CellDescriptor;
import process.cellseg.CellSelector;
import process.cellseg.FRAPCellSegm;

public class Job_GetCell_EresYfp_mCherryGolgi  extends Job_Default{
	public static final String golgiRarticleTag="Golgi";
	
	public static double min_YFP_range=100;
	public static int max_n_Gfragm=7;
	public static double min_Gld_range=30;
	public static double min_Gld_ratio=0.01;
	public static double max_Gld_ratio=0.5;
	public static int enlargeBigGolgi=10;
	
	private int numberOfFocusPoints=6;
	private boolean inOut=true;
	
	public static String YFPTag="Z1.YFP";
	public static String NegMaskTag="Z1.A647";
	public static String GolgiImageTag="Z1.mCherry";
	
	private ImagePlus yfpImg=null;
	private ImagePlus negImg=null;
	private ImagePlus gldImg=null;
	
	Roi[] cellRois=null;
	Roi[] golgiRois=null;
	//Roi selCell=null;
	CellDescriptor selectedCell;
	CellSelector cellSelector;

	Point2D.Double[] zoomPoints=null;
	private static final double defZPos=1.0;
	
	@Override
	protected void cleanIterOutput(){
		yfpImg=null;
		negImg=null;
		gldImg=null;
		cellRois=null;
		selectedCell=null;//selCell=null;
		cellSelector=null;
		zoomPoints=null;
		golgiRois=null;
	}

	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		yfpImg=ImageOpenerWithBioformats.openImage(newImgFile);
		negImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, NegMaskTag, "IMG"));
		gldImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, GolgiImageTag, "IMG"));

		
		this.setSharedValue("Low zoom pixel size", yfpImg.getCalibration().pixelWidth);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		yfpImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, YFPTag, "IMG"));
		negImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, NegMaskTag, "IMG"));
		gldImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, GolgiImageTag, "IMG"));
	}

	@Override
	protected boolean runProcessing()throws Exception{
		showDebug(negImg, "Negative mask raw",true);
		showDebug(yfpImg, "ERES image raw",true);
		showDebug(gldImg, "Golgi image raw",true);
		
		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
		
		if (cellRois==null) return false;
		ROIManipulator2D.removeSliceInfo(cellRois);
		cellSelector=new CellSelector(cellRois);
		showDebug(negImg, "Segmented Cells",true, cellSelector.getOverlay());
		
		cellSelector.selectCellFluorescenceRangeOnMaxProjection(yfpImg, min_YFP_range);
		showDebug(yfpImg, "Filtered YFP fluorescence",true, cellSelector.getOverlay());
		if(cellSelector.getPassedNumber()<1) return false;
		
		ImagePlus golgiMaxProjection=cellSelector.segmentGolgies(gldImg, golgiRarticleTag);
		ImageProcessor golgiMaxProcessor=golgiMaxProjection.getProcessor();
		showDebug(golgiMaxProjection, "Golgi segmented",false, cellSelector.getOverlay());
		if(cellSelector.getPassedNumber()<1) return false;
		
		cellSelector.selectCellFluorescenceRange(golgiMaxProcessor, min_Gld_range);
		cellSelector.selectParticleNumber(golgiRarticleTag, 1, max_n_Gfragm);
		cellSelector.selectParticleAreaFraction(golgiRarticleTag, golgiMaxProcessor, min_Gld_ratio, max_Gld_ratio);
		showDebug(golgiMaxProjection, "Golgi filtered",true, cellSelector.getOverlay());
		if(cellSelector.getPassedNumber()<1) return false;
		
		selectedCell=cellSelector.selectRandomPassedCell();

		
		Roi[] golgiRois=selectedCell.getObjectRoiArray(golgiRarticleTag);
		Roi bigGld=ROIManipulator2D.selBiggestRoi( golgiMaxProjection, golgiRois);
		bigGld.setStrokeWidth(2);
		
		ShapeRoi shapeGld=new ShapeRoi(RoiEnlarger.enlarge(bigGld, 10));
		ShapeRoi zoneA=new ShapeRoi(selectedCell.getCellRoi());
		zoneA.and(shapeGld);
		ShapeRoi zoneB=new ShapeRoi(selectedCell.getCellRoi());
		zoneB.not(zoneA);
		
		if(ROIManipulator2D.isEmptyRoi(zoneA)||ROIManipulator2D.isEmptyRoi(zoneB)) return false;
		
		Point2D.Double [] ptsA,ptsB;
		ptsA=ROIManipulator2D.genRandPoints(zoneA, numberOfFocusPoints/2);
		ptsB=ROIManipulator2D.genRandPoints(zoneB, numberOfFocusPoints/2);
		
		zoomPoints=new Point2D.Double[numberOfFocusPoints];
		for (int ij=0;ij<numberOfFocusPoints/2;ij++){
			zoomPoints[2*ij]=ptsA[ij];
			zoomPoints[2*ij+1]=ptsB[ij];
		}
		
		for (Point2D.Double pt:zoomPoints)
			selectedCell.addCellObject(new PointRoi(pt.x,pt.y),"ZoomRoi");
		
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
		this.setSharedValue("Selected Cell Roi", selectedCell.getCellRoi()/*selCell*/);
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
		if (cellSelector==null) return new Overlay();
		return cellSelector.getOverlay();
	}

	@Override
	public void visualise(int _xvis, int _yvis){
		Overlay o=getOverlay();
		this.visualiseImg(yfpImg, o, _xvis, _yvis);
		this.visualiseImg(negImg, o, _xvis, _yvis+550);
		this.visualiseImg(gldImg, o, _xvis-550, _yvis);
		
		//make 2 images syncronised?
	}
	
	public int getNumberOfFocusPoints(){
		return numberOfFocusPoints;
	}
	
	public void setNumberOfFocusPoints(int _pointsNumber){
		numberOfFocusPoints=_pointsNumber;
	}
	
	public boolean getInOut(){
		return inOut;
	}
	
	public void setInOut(boolean _inOut){
		inOut=_inOut;
	}
	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		String tblPth="C:/tempDat/2colExp/30032016-AutoFRAP-2col-newProtocolTest-toDelete";
		String tblFnm="summary_1p1_.txt";
		Job_GetCell_EresYfp_mCherryGolgi testJob=new Job_GetCell_EresYfp_mCherryGolgi();
		testJob.initialise(null, YFPTag, false);
		//testJob.testJobMicTable(1, tblPth, tblFnm);
		testJob.testJobMicTable("1p1_DE_4_W0001_P0001_T0001.lsm", YFPTag, new File(tblPth,tblFnm));
	}
}
