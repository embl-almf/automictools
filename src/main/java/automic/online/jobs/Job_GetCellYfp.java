package automic.online.jobs;



import java.awt.Color;
import java.awt.geom.Point2D;

import ah.utils.ROIManipulator;
import ah.utils.imagefiles.LSMprocessor;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import process.cellseg.CellFlFilt;
import process.cellseg.FRAPCellSegm;

public class Job_GetCellYfp  extends Job_Default{
	public static int pnum=5;
	
	public static String YFPTag="Z1.A647";
	public static String NegMaskTag="Z1.YFP";
	
	private ImagePlus yfpImg=null;
	private ImagePlus negImg=null;
	
	Roi[] cellRois=null;
	Roi selCell=null;
	Point2D.Double[] zoomPts=null;


	@Override
	protected void preProcessOnline()throws Exception{
		yfpImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, YFPTag, "IMG"));
		negImg=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, NegMaskTag, "IMG"));
		
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		this.preProcessOnline();
		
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
	public void visualise(int _xvis, int _yvis){
		Overlay o=ROIManipulator.roisToOverlay(cellRois);
		if (zoomPts!=null){
			for (Point2D.Double pt:zoomPts)
				o.add(new PointRoi(pt.x,pt.y));
		}
		ImageWindow.setNextLocation(_xvis,_yvis);
		yfpImg.setOverlay(o);
		yfpImg.show();
		ImageWindow.setNextLocation(_xvis,_yvis+550);
		negImg.setOverlay(o);
		negImg.show();
		
		//make 2 images syncronised?

	}
}
