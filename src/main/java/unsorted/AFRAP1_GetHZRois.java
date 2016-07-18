package unsorted;


import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.gui.PointRoi;
import ij.gui.Roi;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.File;
import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

public class AFRAP1_GetHZRois extends AFRAP_AbstractPlugin implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	private static final String z1EexpTag="Z1.YFP";
	private static final String hzEexpTag="HZ.YFP";
	private static final String frapEexpTag="FRAP.YFP";
	
	private static final String[] AdRois={
		"Zoom.Roi",
		"Bleach.Roi",
		"EPos.Roi"
	};
	private static final String[] AdNums={
		"ELzoom.X",
		"ELzoom.Y"
	};
	
	@Override
	protected void InitialiseAnalysis(){
		this.AdditRois=AdRois;
		this.AdditNums=AdNums;
	}

	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		getZoomRois(_dind);
	}
	
	private void getZoomRois(int _ind)throws Exception{
		ImagePlus lZImg,hZImg;
		double ZWidth,ZHeight;
		double zoomPosX,zoomPosY;
		Point2D.Double eresLPos;
		double pixRatio;
		RoiManager rm;
		Roi blRoi,eLZoomRoi, zoomRoi;
		
		
		File hzFile=tbl.getFile(_ind, hzEexpTag, "IMG");
		
		if (hzFile==null/*!tbl.getBoolVal(_ind, "Success")*/) return;
		final String frapNm="FRAP"+(_ind+1);

		
		lZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, z1EexpTag, "IMG"));
		hZImg=ImageOpenerWithBioformats.openImage(hzFile);
		
		zoomPosX=tbl.getNumericValue(_ind, "Zoom.X");
		zoomPosY=tbl.getNumericValue(_ind, "Zoom.Y");
		
		pixRatio=lZImg.getCalibration().pixelWidth/hZImg.getCalibration().pixelWidth;
		ZWidth=hZImg.getWidth()/pixRatio;
		ZHeight=hZImg.getWidth()/pixRatio;
		
		zoomRoi=ROIManipulator2D.getZoomRoi(zoomPosX, zoomPosY, ZWidth, ZHeight);
		tbl.svRoiTbl(_ind, zoomRoi, "Zoom.Roi",frapNm);
		
		if (!tbl.getBooleanValue(_ind, "Success")) return;

		rm=ROIManipulator2D.getEmptyRm();
		hZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, frapEexpTag, "IMG"), true, false);
		blRoi=rm.getRoi(1);
		
		if (blRoi==null)
			throw new Exception("AFRAP_ExtractZoomRois.getCellRoi: bleach ROI not identidied");
		
		//calculate bleach position on low zoom image 
		eresLPos=ROIManipulator2D.calcERESPos(zoomPosX, zoomPosY, blRoi, ZWidth, ZHeight, pixRatio);
		eLZoomRoi=new PointRoi(eresLPos.x,eresLPos.y);
		eLZoomRoi.setStrokeColor(Color.red);
		eLZoomRoi.setStrokeWidth(2);

		tbl.svRoiTbl(_ind, blRoi, "Bleach.Roi",frapNm);
		tbl.svRoiTbl(_ind, eLZoomRoi, "EPos.Roi",frapNm);
		tbl.setNumericValue(eresLPos.x, _ind, "ELzoom.X");
		tbl.setNumericValue(eresLPos.y, _ind, "ELzoom.Y");
		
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
		Class<?> clazz = AFRAP1_GetHZRois.class;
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
		sumpth="C:/tempDat/2colExp/Jan-Feb2016/22012016-AutoFRAP-2col-siRNA/Analysis Jan2016";
		inSummNm="summary_gr1_mov_cond.txt";
		outSummNm="summary_gr1_mov_HZRois.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
