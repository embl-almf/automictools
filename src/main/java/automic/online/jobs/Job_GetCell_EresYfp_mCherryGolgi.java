package automic.online.jobs;


import java.awt.Color;
import java.awt.geom.Point2D;

import ah.utils.Utils;
import ah.utils.imagefiles.LSMprocessor;
import ah.utils.roi.ROIManipulator2D;
import automic.online.jobdistributors.ZeissKeys;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import process.cellseg.CellFlFilt;
import process.cellseg.FRAPCellSegm;

public class Job_GetCell_EresYfp_mCherryGolgi  extends Job_Default{
	private int numberOfFocusPoints=2;
	private boolean inOut=true;
	
	public static String YFPTag="Z1.YFP";
	public static String NegMaskTag="Z1.A647";
	public static String GolgiTag="Z1.mCherry";
	
	private ImagePlus yfpImg=null;
	private ImagePlus negImg=null;
	private ImagePlus gldImg=null;
	
	Roi[] cellRois=null;
	Roi[] golgiRois=null;
	Roi selCell=null;

	Point2D.Double[] zoomPts=null;
	private static final double defZPos=1.0;
	
	@Override
	protected void cleanIterOutput(){
		yfpImg=null;
		negImg=null;
		gldImg=null;
		cellRois=null;
		selCell=null;
		zoomPts=null;
		golgiRois=null;
	}

	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		yfpImg=LSMprocessor.OpenLSM(newImgFile);
		negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
		gldImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, GolgiTag, "IMG"));

		
		this.setSharedValue("Low zoom pixel size", yfpImg.getCalibration().pixelWidth);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		yfpImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, YFPTag, "IMG"));
		negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
		gldImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, GolgiTag, "IMG"));
	}

	@Override
	protected boolean runProcessing()throws Exception{
		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
		if (cellRois==null) return false;
		
		cellRois=CellFlFilt.SelectCellGld(gldImg, cellRois,1);
		golgiRois=CellFlFilt.getGolgiRois();
		if ((cellRois==null)||(cellRois.length<1)) return false;
		
		cellRois=CellFlFilt.SelectCellFluorMaxPr(yfpImg, cellRois,1,100.0);
		if ((cellRois==null)||(cellRois.length<1)) return false;
		selCell=ROIManipulator2D.getRandRoi(cellRois);

		//ParticleFilterer
		
		
		
		zoomPts=(selCell!=null)?ROIManipulator2D.genRandPoints(selCell, numberOfFocusPoints):null;
		

		
		
		
		//prepare for visualisation
		ROIManipulator2D.remSliceInfo(cellRois);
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
		Overlay overlay=ROIManipulator2D.roisToOverlay(cellRois);
		if (golgiRois!=null){
			try{
				ROIManipulator2D.addRoisToOvl(overlay, golgiRois);
			}catch (Exception ex){
				Utils.generErrMsg("Can not merge overlays", ex);
			}
		}
		if (zoomPts!=null){
			for (Point2D.Double pt:zoomPts)
				overlay.add(new PointRoi(pt.x,pt.y));
		}

		return overlay;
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
		
		String tblPth="C:/tempDat/2colExp/22122015-AutoFRAP-2col-siRNA";
		String tblFnm="summary_gr1_.txt";
		Job_GetCell_EresYfp_mCherryGolgi testJob=new Job_GetCell_EresYfp_mCherryGolgi();
		testJob.initialise(null, YFPTag, false);
		testJob.testJobMicTable(7, tblPth, tblFnm);
	}
}
