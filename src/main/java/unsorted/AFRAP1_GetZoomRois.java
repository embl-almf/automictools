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
import java.lang.Exception;

import automic.table.TableModel;
import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class AFRAP1_GetZoomRois implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	
	private static String sumpth;
	
	private String ZoomRoiDir="ZoomRois";
	private String BleachRoiDir="BleachRois";
	private String EPosRoiDir="EPosRoi";
	
	private static String inSummNm;
	private static String outSummNm;
	
	TableModel tbl=null;
	
	
	class RoiRecord{
		public String dirNm;
		public String dirApth;
		public File dirFl;
		public String PathColNm;
		public String FileColNm;
		
		public RoiRecord(String _dirName){
			dirNm=_dirName;
			dirFl=new File(sumpth,dirNm);
			dirApth=dirFl.getAbsolutePath();
			PathColNm="PathName_"+dirNm+"_ROI";
			FileColNm="FileName_"+dirNm+"_ROI";
		}
		
		public void CreateFldIfNew(){
			if (dirFl.exists())return;
			dirFl.mkdir();
		}
	};
	
	RoiRecord ZoomRec,BleachRec,EPosRec;
	
	@Override
	public void run(String arg) {
		//perform quantifications
		try{
			ProcessData();
		}catch (Exception ex){
			Utils.generateErrorMessage("AFRAP_GetCellRois:Data Processing Raised an expression", ex);
		}
		IJ.log("Plugin finished");
	}
	
	private void ProcessData() throws Exception{//expects that all initialisations are done
		tbl= new TableModel(new File(sumpth,inSummNm));
		
		ZoomRec=new RoiRecord(ZoomRoiDir);
		BleachRec=new RoiRecord(BleachRoiDir);
		EPosRec=new RoiRecord(EPosRoiDir);
		
		ZoomRec.CreateFldIfNew();
		BleachRec.CreateFldIfNew();
		EPosRec.CreateFldIfNew();
		
//		List<String> AdditCols=new ArrayList<String>();
//		AdditCols.add(ZoomRec.PathColNm);
//		AdditCols.add(ZoomRec.FileColNm);
//		AdditCols.add(BleachRec.PathColNm);
//		AdditCols.add(BleachRec.FileColNm);
//		AdditCols.add(EPosRec.PathColNm);
//		AdditCols.add(EPosRec.FileColNm);
//		AdditCols.add("ELzoom_X_NUM");
//		AdditCols.add("ELzoom_Y_NUM");
//		tbl.AddCols(AdditCols.toArray(new String[AdditCols.size()]));
		
		tbl.addFileColumns(ZoomRec.dirNm, "ROI");
		tbl.addFileColumns(BleachRec.dirNm, "ROI");
		tbl.addFileColumns(EPosRec.dirNm, "ROI");
		tbl.addValueColumn("ELzoom_X", "NUM");
		tbl.addValueColumn("ELzoom_Y", "NUM");
		
		int ndat=tbl.getRowCount();
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			getCellRoi(i);
		}
		tbl.writeNewFile(outSummNm,true);
	}
	
	private void getCellRoi(int _ind)throws Exception{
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
		
		lZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, "AL", "IMG"));
		hZImg=ImageOpenerWithBioformats.openImage(tbl.getFile(_ind, "TR2", "IMG"), true, false);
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
//		Rectangle blBounds=blRoi.getBounds();
//		eLZoom_X=blBounds.x+blBounds.width/2;
//		eLZoom_Y=blBounds.y+blBounds.height/2;
//		eLZoom_X=eLZoom_X-ZWidth/2+eLZoom_X/pixRatio;
//		eLZoom_Y=eLZoom_Y-ZHeight/2+eLZoom_Y/pixRatio;
		eLZoomRoi=new PointRoi(eresLPos.x,eresLPos.y);
		eLZoomRoi.setStrokeColor(Color.red);
		eLZoomRoi.setStrokeWidth(2);

		this.svRoiTbl(_ind, blRoi, BleachRec,frapNm);
		this.svRoiTbl(_ind, eLZoomRoi, EPosRec,frapNm);
		this.svRoiTbl(_ind, zoomRoi, ZoomRec,frapNm);
		tbl.setNumericValue(eresLPos.x, _ind, "ELzoom_X");
		tbl.setNumericValue(eresLPos.y, _ind, "ELzoom_Y");
		
	}
	
	private void svRoiTbl(int _dind, Roi _r,RoiRecord _rRec, String _fnmNoExt)throws Exception{
		if(_r==null)return;
		Roi[] RoiSv=new Roi[1];
		RoiSv[0]=_r;
		this.svRoisTbl(_dind, RoiSv, _rRec,_fnmNoExt);
	}
	
	private void svRoisTbl(int _dind, Roi[] _rs,RoiRecord _rRec, String _fnmNoExt)throws Exception{
		if (_rs==null) return;
		ROIManipulator2D.saveRoisToFile(_rRec.dirApth, _fnmNoExt, _rs);
//		//Add record to the table
		tbl.setFileAbsolutePath(new File(_rRec.dirFl,_fnmNoExt+".zip"), _dind, _rRec.dirNm, "ROI");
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
		Class<?> clazz = AFRAP1_GetZoomRois.class;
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
		sumpth="D:\\tempDat\\2colExp\\Latest WT\\23012015__AutoFRAP__Sec23 Golgi A1 low\\Analysis_November_2015";
		inSummNm="summary_tst8_form.txt";
		outSummNm="summary_tst8_form_PostZmRois.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
