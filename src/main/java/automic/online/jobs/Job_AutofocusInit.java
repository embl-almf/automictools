package automic.online.jobs;

import java.awt.Color;

import ah.utils.LSMprocessor;
import automic.online.jobdistributors.ZeissKeys;
import automic.table.TableModel;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Line;
import ij.gui.Overlay;
import ij.gui.ProfilePlot;
import ij.gui.Roi;

public class Job_AutofocusInit  extends AbstractJob{
	private ImagePlus img=null;
	int maxind=-1;
	Roi ln=null;
	
	
	@Override
	protected void getInput(int _dind)throws Exception{
		img=LSMprocessor.OpenLSM(curTbl.getFile(_dind, this.getNewImgTag(), "IMG"));
	}
	
	@Override
	protected void runProcessing()throws Exception{
		//find focus and send to the microscope macro
		img.setRoi(0,0,img.getWidth(), img.getHeight());
		double [] vals=new ProfilePlot(img,true).getProfile();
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
		
	}
	
	@Override
	protected void writeOutput(int _dind)throws Exception{
		super.writeOutput(_dind);
		svRoiForImg(newImgFile,ln);
	}

	@Override
	public void visualise(int _xvis, int _yvis)throws Exception{
		ImageWindow.setNextLocation(_xvis, _yvis);
		img.show();
		img.setOverlay(new Overlay(ln));
	}
	
	@Override
	public void submitCommands(){
		ZeissKeys.submitCommandsToMicroscope("focus", ""+(img.getWidth()-1)/2.0,"0",""+maxind,"","","","","");
	}
	
	@Override
	public void cleanTbl(int _dind, TableModel _tbl){
		_tbl.cleanRec(0);
	}
}
