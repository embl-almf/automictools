package automic.online.jobs.cells;


import java.awt.Color;
import java.awt.geom.Point2D;

import automic.online.jobdistributors.ZeissKeys;
import automic.online.jobs.Job_Default;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.plugin.Duplicator;
import process.cellseg.CellFlFilt;
import process.cellseg.FRAPCellSegm;

public class Job_GetCell_EresYfp  extends Job_Default{
	private int numberOfFocusPoints=2;
	
	public static String YFPTag="Z1.YFP";
	public static String NegMaskTag="Z1.A647";
	
	private ImagePlus yfpImg=null;
	private ImagePlus negImg=null;
	
	Roi[] cellRois=null;
	Roi selCell=null;

	Point2D.Double[] zoomPts=null;
	private static final double defZPos=1.0;
	
	@Override
	protected void cleanIterOutput(){
		yfpImg=null;
		negImg=null;
		cellRois=null;
		selCell=null;
		zoomPts=null;
	}

	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		yfpImg=ImageOpenerWithBioformats.openImage(newImgFile);
		negImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, NegMaskTag, "IMG"));
		//pnum=(Integer)this.getSharedValue("Number of zoom points");
		this.setSharedValue("Low zoom pixel size", yfpImg.getCalibration().pixelWidth);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		yfpImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, YFPTag, "IMG"));
		negImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, NegMaskTag, "IMG"));
	}

	@Override
	protected boolean runProcessing()throws Exception{
		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
		if (cellRois==null) return false;
		cellRois=CellFlFilt.SelectCellFluorMaxPr(yfpImg, cellRois,1,100.0);
		if ((cellRois==null)||(cellRois.length<1)) return false;
		selCell=ROIManipulator2D.getRandRoi(cellRois);

		ImagePlus sliceImage=new Duplicator().run(yfpImg, 1, 1, 2, 2, 1, 1);
		IJ.run(sliceImage,"Gaussian Blur...", "sigma="+5);
		IJ.setThreshold(sliceImage,15, 255);
		IJ.run(sliceImage, "Create Selection", "");
		ShapeRoi posSelection=new ShapeRoi(sliceImage.getRoi());
		posSelection=posSelection.and(new ShapeRoi(selCell));
		
		zoomPts=(selCell!=null)?ROIManipulator2D.genRandPoints(posSelection, numberOfFocusPoints):null;
		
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
		this.visualiseImg(negImg, o, _xvis, _yvis+550);
		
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
		
		String tblPth="C:/tempDat/STC1_project_(FV)/FRAP/20180130__AutoFRAP__Sec31__siRNA";
		String tblFnm="summary_gr3_.txt";
		Job_GetCell_EresYfp testJob=new Job_GetCell_EresYfp();
		testJob.initialise(null, YFPTag, false);
		testJob.testJobMicTable(3, tblPth, tblFnm);
	}
}
