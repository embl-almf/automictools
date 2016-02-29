package automic.online.jobs;



import ah.utils.LSMprocessor;
import ah.utils.ROIManipulator;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.Roi;
import process.cellseg.FRAPCellSegm;

public class Job_GetCellYfp  extends AbstractJob{
	public static String YFPTag="Z1.A647";
	public static String NegMaskTag="Z1.YFP";
	
	private ImagePlus yfpImg=null;
	private ImagePlus negImg=null;
	
	Roi[] cellRois=null;
	Roi selCell;
	
	@Override
	protected void getInput(int _dind)throws Exception{
		yfpImg=LSMprocessor.OpenLSM(curTbl.getFile(_dind, YFPTag, "IMG"));
		negImg=LSMprocessor.OpenLSM(curTbl.getFile(_dind, NegMaskTag, "IMG"));
	}
	
	@Override
	protected void runProcessing()throws Exception{
		cellRois=FRAPCellSegm.SegmCellsRed_Stack(negImg, 1);
		if (cellRois==null) return;
	}
	
	@Override
	protected void writeOutput(int _dind)throws Exception{
		super.writeOutput(_dind);
	}

	@Override
	public void visualise(int _xvis, int _yvis)throws Exception{
		Overlay o=ROIManipulator.roisToOverlay(cellRois);
		ImageWindow.setNextLocation(_xvis,_yvis);
		yfpImg.setOverlay(o);
		yfpImg.show();
		ImageWindow.setNextLocation(_xvis,_yvis+550);
		negImg.setOverlay(o);
		negImg.show();
		
		//make 2 images syncronised

	}
	
	@Override
	public void submitCommands(){
		
	}

}
