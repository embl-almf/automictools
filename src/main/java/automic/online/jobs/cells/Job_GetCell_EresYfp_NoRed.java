package automic.online.jobs.cells;


import java.awt.Color;
import java.awt.geom.Point2D;

import automic.online.jobdistributors.ZeissKeys;
import automic.online.jobs.Job_Default;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import process.cellseg.CellFlFilt;
import process.cellseg.FRAPCellSegm;

public class Job_GetCell_EresYfp_NoRed  extends Job_Default{
	private int numberOfFocusPoints=2;
	
	public static String YFPTag="Z1.YFP";
	
	private ImagePlus yfpImg=null;
	
	Roi[] cellRois=null;
	Roi selCell=null;

	Point2D.Double[] zoomPts=null;
	private static final double defZPos=1.0;
	
	@Override
	protected void cleanIterOutput(){
		yfpImg=null;
		cellRois=null;
		selCell=null;
		zoomPts=null;
	}

	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		yfpImg=ImageOpenerWithBioformats.openImage(newImgFile);
		//pnum=(Integer)this.getSharedValue("Number of zoom points");
		this.setSharedValue("Low zoom pixel size", yfpImg.getCalibration().pixelWidth);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		yfpImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, YFPTag, "IMG"));
	}

	@Override
	protected boolean runProcessing()throws Exception{
		ImagePlus yfpImg1=new Duplicator().run(yfpImg,1,1,1,yfpImg.getNSlices(),1,1);
		
		cellRois=FRAPCellSegm.SegmCellsYfp_Stack(yfpImg1, 1);

		
		if (cellRois==null) return false;
		cellRois=CellFlFilt.SelectCellFluorMaxPr(yfpImg1, cellRois,1,100.0);
		if ((cellRois==null)||(cellRois.length<1)) return false;
		selCell=ROIManipulator2D.getRandRoi(cellRois);

		zoomPts=(selCell!=null)?ROIManipulator2D.genRandPoints(selCell, numberOfFocusPoints):null;
		
		//prepare for visualisation
		ROIManipulator2D.removeSliceInfo(cellRois);
		for (Roi rcell:cellRois){
			rcell.setStrokeColor((rcell.equals(selCell))?Color.yellow:Color.cyan);
		}
		
		return true;
	}
	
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
			xstr+=zoomPts[i].x;
			ystr+=zoomPts[i].y;
			zstr+=defZPos;
		}
		
		ZeissKeys.submitCommandsToMicroscope("trigger1", xstr, ystr, zstr,null,null,null,null,"");
		saveRoisForImage(newImgFile, cellRois);
		this.setSharedValue("Selected Cell Roi", selCell);
		this.setSharedValue("Zoom Points", zoomPts);
		this.setSharedValue("Zoom Counter", -1);
	}

	@Override 
	protected Overlay createOverlay(){
		Overlay o=ROIManipulator2D.roisToOverlay(cellRois);
		if (zoomPts!=null){
			for (Point2D.Double pt:zoomPts)
				o.add(new PointRoi(pt.x,pt.y));
		}

		return o;
	}

	@Override
	public void visualise(int _xvis, int _yvis){
		Overlay o=getOverlay();
		this.visualiseImg(yfpImg, o, _xvis, _yvis);
		
		//make 2 images syncronised?
	}
	
	public int getNumberOfFocusPoints(){
		return numberOfFocusPoints;
	}
	
	public void setNumberOfFocusPoints(int _pointsNumber){
		numberOfFocusPoints=_pointsNumber;
	}
	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		String tblPth="C:/tempDat/2colExp/22122015-AutoFRAP-2col-siRNA";
		String tblFnm="summary_gr1_.txt";
		Job_GetCell_EresYfp_NoRed testJob=new Job_GetCell_EresYfp_NoRed();
		testJob.initialise(null, YFPTag, false);
		testJob.testJobMicTable(7, tblPth, tblFnm);
	}
}
