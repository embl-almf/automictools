package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.plugin.ZProjector;
import ij.plugin.frame.RoiManager;
import ij.gui.PointRoi;
import ij.gui.Roi;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class AFRAP1_GetZoomRois_CHX extends AFRAP_AbstractPlugin implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static ZProjector MaxProj=new ZProjector();
	

	private static final String[] AdImages={
		"YFPz1-Max",
		"SState-Max"
	};

	
	private static final String[] AdRois={
		"ZoomRois",
		"BleachRois",
		"EPosRoi"
	};
	private static final String[] AdNums={
		"ELzoom_X",
		"ELzoom_Y"
	};
	
	@Override
	protected void InitialiseAnalysis(){
		MaxProj.setMethod(ZProjector.MAX_METHOD);
		this.AdditImages=AdImages;
		this.AdditRois=AdRois;
		this.AdditNums=AdNums;
	}

	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		getZoomRois(_dind);
		getMaxProjs(_dind);
	}
	
	private void getZoomRois(int _ind)throws Exception{
		if (!tbl.getBooleanValue(_ind, "Success")) return;
		
		ImagePlus lZImg,hZImg;
		double ZWidth,ZHeight;
		double zoomPosX,zoomPosY;
//		double eLZoom_X,eLZoom_Y;
		Point2D.Double eresLPos;
		double pixRatio;
		RoiManager rm;
		Roi blRoi,eLZoomRoi, zoomRoi;
		final String frapNm="FRAP"+(_ind+1);

		rm=ROIManipulator2D.getEmptyRm();
		
		lZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, "YFPz1", "IMG"));
		hZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, "FRAP", "IMG"), true, false);
		blRoi=rm.getRoi(1);
		
		if (blRoi==null)
			throw new Exception("AFRAP_ExtractZoomRois.getCellRoi: bleach ROI not identidied");
		
		zoomPosX=tbl.getNumericValue(_ind, "Zoom_X");
		zoomPosY=tbl.getNumericValue(_ind, "Zoom_Y");
		
		pixRatio=lZImg.getCalibration().pixelWidth/hZImg.getCalibration().pixelWidth;
		ZWidth=hZImg.getWidth()/pixRatio;
		ZHeight=hZImg.getWidth()/pixRatio;
		
		zoomRoi=ROIManipulator2D.getZoomRoi(zoomPosX, zoomPosY, ZWidth, ZHeight);
		
		//calculate bleach position on low zoom image 
		eresLPos=ROIManipulator2D.calcERESPos(zoomPosX, zoomPosY, blRoi, ZWidth, ZHeight, pixRatio);
		eLZoomRoi=new PointRoi(eresLPos.x,eresLPos.y);
		eLZoomRoi.setStrokeColor(Color.red);
		eLZoomRoi.setStrokeWidth(2);

		tbl.svRoiTbl(_ind, blRoi, "BleachRois",frapNm);
		tbl.svRoiTbl(_ind, zoomRoi, "ZoomRois",frapNm);
		tbl.svRoiTbl(_ind, eLZoomRoi, "EPosRoi",frapNm);
		tbl.setNumericValue(eresLPos.x, _ind, "ELzoom_X");
		tbl.setNumericValue(eresLPos.y, _ind, "ELzoom_Y");
		
	}
	
	private void getMaxProjs(int _ind)throws Exception{
		final String cellNm="Cell"+(_ind+1);
		ImagePlus rawImg, maxImg;
		File imgFl;
		
		imgFl=tbl.getFile(_ind, "YFPz1", "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;
		rawImg=ImageOpenerWithBioformats.openImage(imgFl);
		maxImg=getMaxImgProj(rawImg);
		tbl.svImgTbl(_ind, maxImg, "YFPz1-Max", cellNm);

		imgFl=tbl.getFile(_ind, "SState", "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;
		rawImg=ImageOpenerWithBioformats.openImage(imgFl);
		maxImg=getMaxImgProj(rawImg);
		tbl.svImgTbl(_ind, maxImg, "SState-Max", cellNm);
		
	}
	
	private ImagePlus getMaxImgProj(ImagePlus _inImg)throws Exception{
		MaxProj.setImage(_inImg);
		MaxProj.doProjection();
		return MaxProj.getProjection();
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
		Class<?> clazz = AFRAP1_GetZoomRois_CHX.class;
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
		sumpth="C:\\tempDat\\AFRAP CHX\\20112015--AutoFRAP--+-CHX\\Analysis November 2015";
		inSummNm="summary_gr1_Form3.txt";
		outSummNm="summary_gr1_Form3_PostRois.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
