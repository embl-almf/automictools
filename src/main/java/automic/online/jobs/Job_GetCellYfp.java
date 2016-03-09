package automic.online.jobs;


import java.awt.Color;
import java.awt.geom.Point2D;

import ah.utils.ROIManipulator;
import ah.utils.imagefiles.LSMprocessor;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import process.cellseg.CellFlFilt;
import process.cellseg.FRAPCellSegm;

public class Job_GetCellYfp  extends Job_Default{
	public static int pnum=5;
	
	public static String YFPTag="Z1.YFP";
	public static String NegMaskTag="Z1.A647";
	
	private ImagePlus yfpImg=null;
	private ImagePlus negImg=null;
	
	Roi[] cellRois=null;
	Roi selCell=null;
	Point2D.Double[] zoomPts=null;


	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		yfpImg=LSMprocessor.OpenLSM(newImgFile);
		negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
		
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		yfpImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, YFPTag, "IMG"));
		negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
	}

	
	@Override
	protected boolean runProcessing()throws Exception{
		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
		if (cellRois==null) return false;
		cellRois=CellFlFilt.SelectCellFluorMaxPr(yfpImg, cellRois,1,100.0);
		if ((cellRois==null)||(cellRois.length<1)) return false;
		selCell=ROIManipulator.getRandRoi(cellRois);

		zoomPts=(selCell!=null)?ROIManipulator.genRandPoints(selCell, pnum):null;
		
		//prepare for visualisation
		ROIManipulator.remSliceInfo(cellRois);
		for (Roi rcell:cellRois){
			rcell.setStrokeColor((rcell.equals(selCell))?Color.yellow:Color.cyan);
		}
		
		return true;
	}
	
	@Override
	protected void postProcessSuccess()throws Exception{
		svRoisForImg(newImgFile, cellRois);
	}

	@Override 
	protected Overlay createOverlay(){
		Overlay o=ROIManipulator.roisToOverlay(cellRois);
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
	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		String tblPth="C:/tempDat/2colExp/22122015-AutoFRAP-2col-siRNA";
		String tblFnm="summary_gr1_.txt";
		Job_GetCellYfp testJob=new Job_GetCellYfp();
		testJob.initialise(null, YFPTag, false);
		testJob.testJobMicTable(0, tblPth, tblFnm);
	}
}
