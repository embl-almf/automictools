package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.gui.Roi;

import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

public class AFRAP1_GetBlRois extends AFRAP_AbstractPlugin implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	


	
	private static final String[] AdRois={
		"Bleach.Roi",
	};
	
	@Override
	protected void InitialiseAnalysis(){
		this.AdditRois=AdRois;
	}

	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		getBlRoi(_dind, "FRAP");
	}
	
	private void getBlRoi(int _ind,String frImgTag)throws Exception{
		if (!tbl.getBooleanValue(_ind, "Success")) return;
		
		RoiManager rm;
		Roi blRoi;
		final String frapNm="FRAP"+(_ind+1);

		rm=ROIManipulator2D.getEmptyRm();
		
		ImagePlus frImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, frImgTag, "IMG"), true, false);
		frImg.close();
		blRoi=rm.getRoi(0);
		
		if (blRoi==null)
			throw new Exception("AFRAP1_GetBlRois.getBlRoi: bleach ROI not identidied");

		tbl.svRoiTbl(_ind, blRoi, "Bleach.Roi",frapNm);
	}
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = AFRAP1_GetBlRois.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		
		// run the plugin
		sumpth="C:/tempDat/FRAP tests for book chapter 2015/11092015--FRAP--tests--book--chapter/ARF1 GFP live NLO/Processing 18012016";
		inSummNm="summary.txt";
		outSummNm="summary_BlRois.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
