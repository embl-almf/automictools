package automic.online.jobs;

import java.awt.Color;

import ah.utils.imagefiles.LSMprocessor;
import automic.online.jobdistributors.ZeissKeys;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Line;
import ij.gui.Overlay;
import ij.gui.ProfilePlot;
import ij.gui.Roi;

public class Job_AutofocusInit  extends Job_Default{
	//private static final Roi nullRoi=null;
	private ImagePlus img=null;
	int maxind=-1;
	Roi ln=null;
	
	
	@Override
	protected void preProcessOnline()throws Exception{
		super.preProcessOnline();
		img=LSMprocessor.OpenLSM(newImgFile);
		curTbl.cleanRec(curDInd);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		img=LSMprocessor.OpenLSM(curTbl.getFile(curDInd, imgColumnNm, "IMG"));
	}
	
	
	@Override
	protected boolean runProcessing()throws Exception{
		//find focus and send to the microscope macro
		img.setRoi(0,0,img.getWidth(), img.getHeight());
		double [] vals=new ProfilePlot(img,true).getProfile();
		img.setRoi((Roi)null);
		int npoints=vals.length;
		double maxv=0;
		maxind=-1;
		for (int i=0;i<npoints;i++){
			if (vals[i]>maxv){
				maxind=i;
				maxv=vals[i];
			}
		}
		
		ln=new Line(0,maxind,img.getWidth(),maxind);
		ln.setStrokeColor(Color.ORANGE);
		
		return true;
		
	}
	
//	@Override
//	protected void writeOutput(int _dind)throws Exception{
//		super.writeOutput(_dind);
//		svRoiForImg(newImgFile,ln);
//	}

//	@Override
//	public void visualise(int _xvis, int _yvis){
//		ImageWindow.setNextLocation(_xvis, _yvis);
//		img.show();
//		img.setOverlay(new Overlay(ln));
//	}
	
	@Override
	protected Overlay createOverlay(){
		return (ln!=null)?new Overlay(ln):new Overlay();
	}
	
	@Override 
	public void visualise(int _xvis, int _yvis){
		this.visualiseImg(img, getOverlay(), _xvis, _yvis);
	}
	
	
	@Override
	public void  postProcessSuccess()throws Exception{
		ZeissKeys.submitCommandsToMicroscope("focus", ""+(img.getWidth()-1)/2.0,"0",""+maxind,"","","","","");
		svRoiForImg(newImgFile,ln);
	}
	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		String tblPth="C:/tempDat/2colExp/01122015-2colCellLines siRNA fixed";
		String tblFnm="summary_gr1_.txt";
		Job_AutofocusInit testJob=new Job_AutofocusInit();
		testJob.initialise(null, "AFocus", false);
		testJob.testJobMicTable(0, tblPth, tblFnm);
	}
	
}
