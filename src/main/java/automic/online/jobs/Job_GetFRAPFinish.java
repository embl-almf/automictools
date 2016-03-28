package automic.online.jobs;

import ah.utils.Utils;
import ah.utils.imagefiles.LSMprocessor;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Roi;
import ij.plugin.frame.RoiManager;

public class Job_GetFRAPFinish  extends Job_Default{
	
	@Override
	public void visualise(int _xvis, int _yvis){
		ImagePlus img=null;
		try{	
			img=LSMprocessor.OpenLSM(newImgFile, true, false);
			ImageWindow.setNextLocation(_xvis, _yvis);
			img.show();
			Roi bRoi=RoiManager.getInstance().getRoi(0);
			bRoi.setPosition(0);
			bRoi.setPosition( 0, 0, 0);
		}catch(Exception ex){
			Utils.generErrMsg("Can not visualise FRAP", ex);
		}
		
	}
	
	@Override
	public void postProcessSuccess()throws Exception{
		this.recordSummaryDataset(true);
		//sharData.clear();
	}
}
