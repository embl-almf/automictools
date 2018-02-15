package automic.online.jobs.cells;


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
import ij.plugin.Duplicator;
import process.cellseg.CellDescriptor;
import process.cellseg.CellSelector;
import process.cellseg.FRAPCellSegm;

public class Job_GetCell_EresYfp_VsvgCfp  extends Job_Default{
	int yfpChanelNumber=2;
	int cfpChanelNumber=1;

	
	public static double min_CFP_range=100;
	public static double min_YFP_range=100;
	
	private int numberOfFocusPoints=6;
	
	public static String CFPYFPImageTag="Z1.CFPYFP";
	public static String NegMaskTag="Z1.A647";
	
	private ImagePlus cfpyfpImg=null;
	private ImagePlus negImg=null;
	
	Roi[] cellRois=null;
	CellDescriptor selectedCell;
	CellSelector cellSelector;

	Point2D.Double[] zoomPoints=null;
	private static final double defZPos=1.0;
	
	@Override
	protected void cleanIterOutput(){
		cfpyfpImg=null;
		negImg=null;
		cellRois=null;
		selectedCell=null;//selCell=null;
		cellSelector=null;
		zoomPoints=null;
	}

	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		cfpyfpImg=ImageOpenerWithBioformats.openImage(newImgFile);
		negImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, NegMaskTag, "IMG"));
		
		this.setSharedValue("Low zoom pixel size", cfpyfpImg.getCalibration().pixelWidth);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		cfpyfpImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, CFPYFPImageTag, "IMG"));
		negImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, NegMaskTag, "IMG"));
	}

	@Override
	protected boolean runProcessing()throws Exception{
		ImagePlus yfpImg=dupllicateChannelStack(cfpyfpImg, yfpChanelNumber);
		ImagePlus cfpImg=dupllicateChannelStack(cfpyfpImg, cfpChanelNumber);
		
		showDebug(negImg, "Negative mask raw",true);
		showDebug(cfpImg, "VSVG image raw",true);
		showDebug(yfpImg, "ERES image raw",true);
		
		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
		
		if (cellRois==null) return false;
		ROIManipulator2D.removeSliceInfo(cellRois);
		cellSelector=new CellSelector(cellRois);
		showDebug(negImg, "Segmented Cells",true, cellSelector.getOverlay());
		
		cellSelector.selectCellFluorescenceRangeOnMaxProjection(yfpImg, min_YFP_range);
		showDebug(yfpImg, "Filtered YFP fluorescence",true, cellSelector.getOverlay());
		if(cellSelector.getPassedNumber()<1) return false;

		cellSelector.selectCellFluorescenceRangeOnMaxProjection(cfpImg, min_CFP_range);
		showDebug(cfpImg, "Filtered CFP fluorescence",true, cellSelector.getOverlay());
		if(cellSelector.getPassedNumber()<1) return false;

		selectedCell=cellSelector.selectRandomPassedCell();

		zoomPoints=ROIManipulator2D.genRandPoints(selectedCell.getCellRoi(), numberOfFocusPoints);
		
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
		this.visualiseImg(cfpyfpImg, o, _xvis, _yvis);
		this.visualiseImg(negImg, o, _xvis, _yvis+550);
		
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
		
		String tblPth="C:/tempDat/2colExp/30032016-AutoFRAP-2col-newProtocolTest-toDelete";
		String tblFnm="summary_1p1_.txt";
		Job_GetCell_EresYfp_VsvgCfp testJob=new Job_GetCell_EresYfp_VsvgCfp();
		testJob.initialise(null, CFPYFPImageTag, false);
		//testJob.testJobMicTable(1, tblPth, tblFnm);
		testJob.testJobMicTable("1p1_DE_4_W0001_P0001_T0001.lsm", CFPYFPImageTag, new File(tblPth,tblFnm));
	}
}
