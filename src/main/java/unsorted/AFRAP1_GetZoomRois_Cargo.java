package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.Concatenator;
import ij.plugin.HyperStackConverter;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.gui.PointRoi;
import ij.gui.Roi;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class AFRAP1_GetZoomRois_Cargo extends AFRAP_AbstractPlugin implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
//	private static ZProjector MaxProj=new ZProjector();
	private static Concatenator Conc=new Concatenator();

	private static final String[] AdImages={
		"Z1.Merge",
		"HZ.Merge"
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
		Conc.setIm5D(false);
//		MaxProj.setMethod(ZProjector.MAX_METHOD);
		this.AdditImages=AdImages;
		this.AdditRois=AdRois;
		this.AdditNums=AdNums;
	}

	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		getZoomRois(_dind);
		getMergeImgs(_dind);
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
		
		lZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, "Z1.YFP", "IMG"));
		File hZImgFl=tbl.getFile(_ind, "FRAP.YFP", "IMG");
		if(hZImgFl==null)
			return;
		hZImg=ImageOpenerWithBioformats.openImage(hZImgFl, true, false);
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
	
	private void getMergeImgs(int _ind)throws Exception{
		final String cellNm="Cell"+(_ind+1);
		ImagePlus rawImg1,rawImg2,mergeImg;
		File imgFl1,imgFl2;
		
		imgFl1=tbl.getFile(_ind, "Z1.CFP", "IMG");
		imgFl2=tbl.getFile(_ind, "Z1.YFP", "IMG");
		if((imgFl1==null)||(imgFl1==null)) return;
		if((!imgFl1.isFile())||(!imgFl1.isFile())) return;
		rawImg1=ImageOpenerWithBioformats.openImage(imgFl1);
		rawImg2=ImageOpenerWithBioformats.openImage(imgFl2);
		mergeImg=getMergeImg(rawImg1,rawImg2);
		tbl.svImgTbl(_ind, mergeImg, "Z1.Merge", cellNm);
		imgFl1=tbl.getFile(_ind, "HZ.CFP", "IMG");
		imgFl2=tbl.getFile(_ind, "HZ.YFP", "IMG");
		
		if((imgFl1==null)||(imgFl1==null)) return;
		if((!imgFl1.isFile())||(!imgFl1.isFile())) return;
		rawImg1=ImageOpenerWithBioformats.openImage(imgFl1);
		rawImg2=ImageOpenerWithBioformats.openImage(imgFl2);
		mergeImg=getMergeImg(rawImg1,rawImg2);
		tbl.svImgTbl(_ind, mergeImg, "HZ.Merge", cellNm);
		
	}
	
	public static ImagePlus getMergeImg(ImagePlus _img1, ImagePlus _img2){
		ImagePlus img=Conc.concatenate(_img1, _img2, true);
		IJ.run(img, "Hyperstack to Stack", "");
		ImagePlus img2=HyperStackConverter.toHyperStack(img, 2, img.getStackSize()/2, 1, "xyztc", "Composite");
		img2.setC(1);
		IJ.run(img2, "Magenta", "");
		img2.setC(2);
		IJ.run(img2, "Green", "");
		return img2;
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
		Class<?> clazz = AFRAP1_GetZoomRois_Cargo.class;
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
		sumpth="D:\\tempDat\\cargo\\21112015--AutoFRAP--cargo\\Analysis November 2015";
		inSummNm="summary_all_form.txt";
		outSummNm="summary_all_form_PostRois.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
