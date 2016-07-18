package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.io.OpenDialog;
import ij.plugin.PlugIn;
import ij.plugin.filter.EDM;
import ij.plugin.frame.RoiManager;
import ij.process.ByteProcessor;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.cellseg.GolgiSegm;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.lang.Exception;

import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;



public class AFrapAn_GolgiDist implements PlugIn {

	private static final String exp_roi_dnm="exp_rois";
	private static final String post_roi_dnm="post_rois";

	
	private static final String delim="\t";

	private String rootApth;
	private String in_Apth=null;
	private String expRoiAPth=null;
	private String postRoiAPth=null;
	private String golgiCalcFnm="golgiCalc.txt";
	private File golgiCalcFl=null;
	
	
	
	class GolgiStat{
		public int n_fragm;
		public double bigSz;
		public double bigDist;
		public double closeSz;
		public double closeDist;

		public GolgiStat(){
			this.n_fragm=0;
			this.bigSz=-1;
			this.bigDist=-1;
			this.closeSz=-1;
			this.closeDist=-1;
		}
		
		private void createGFl(File _sumfl) throws Exception{

			_sumfl.createNewFile();
			BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));

			bufsumfl.write("FileName_TR2");
			bufsumfl.write(delim);
			bufsumfl.write("G_frag_num");
			bufsumfl.write(delim);

			bufsumfl.write("Biggest_sz");
			bufsumfl.write(delim);
			bufsumfl.write("Biggest_dist");
			bufsumfl.write(delim);

			bufsumfl.write("Closest_sz");
			bufsumfl.write(delim);
			bufsumfl.write("Closest_dist");

			bufsumfl.close();
			
		}
		
		public void addRecordToGFl(File _fl,String _fnm)throws Exception{
		    _fl.setReadable(true);
		    _fl.setWritable(true);
		    if(!_fl.exists())
		    	createGFl(_fl);
		    BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl,true));
			bufsumfl.newLine();

			bufsumfl.write(_fnm);
			bufsumfl.write(delim);
			bufsumfl.write(Integer.valueOf(n_fragm).toString());
			bufsumfl.write(delim);

			bufsumfl.write(Double.valueOf(bigSz).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(bigDist).toString());
			bufsumfl.write(delim);

			bufsumfl.write(Double.valueOf(closeSz).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(closeDist).toString());
			
			bufsumfl.close();
		}
	}
	
	public static boolean Debug=false;
	
	private static final EDM Edm=new EDM();

	
	@Override
	public void run(String arg){
		if (arg!=""){//test mode
			in_Apth=arg;
		}else{//normal mode
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose text file with experiment summary", null);
			in_Apth=dlo.getPath();
			if (in_Apth==null) return;
		}
		//frame.pack();
		try{
			ProcessGolgi();
		}catch (Exception ex){
			String msg=ex.getMessage();
			if (msg==null) msg="null";
			IJ.error("AFrapAn_GolgiDist: exception raised", msg);
		}
	
	}
	

	public void ProcessGolgi() throws Exception{
		AutoFRAPTableModel InTbl=null;
		File InFl=new File(in_Apth);
		int proc_count=0;
		int n_in_dat;
		double xZm,yZm;
		Roi [] InCells=null;
		Roi targCell=null;
		ImagePlus img_AL=null;
		Roi [] gFragms=null; //Golgi fragments
		GolgiStat gst=null;
		
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);

		
		
		// initialise required paths
		if (!InFl.isFile()){
			IJ.error("ProcessGolgi: can not find input file");
			return;
		}
		rootApth=InFl.getParent();
		File expRoiFl=new File(rootApth,exp_roi_dnm);
		if (!expRoiFl.isDirectory()){
			IJ.error("ProcessGolgi: no directory with experimental Rois");
			return;
		}
		expRoiAPth=expRoiFl.getAbsolutePath();
		File postRoiFl=new File(rootApth,post_roi_dnm);
		if (postRoiFl.exists()){
			IJ.error("ProcessGolgi: post Rois folder already exists");
			return;
		}
		postRoiFl.mkdir();
		postRoiAPth=postRoiFl.getAbsolutePath();
		golgiCalcFl=new File(postRoiFl,golgiCalcFnm);
		
		
		try{
			InTbl=new AutoFRAPTableModel(InFl);
		}catch (Exception ex){
			IJ.error("ProcessGolgi: can not load input data Table");
			return;
		}
		n_in_dat=InTbl.getRowCount();
		Point2D.Double eres_pos;
		String fnm_TR2;

		IJ.log("Golgi quantifications started");
		
		for (int i=0;i<n_in_dat;i++){
			IJ.log("i="+i);
			if (InTbl.getSuccess(i)<1)
				continue;
			fnm_TR2=InTbl.getFileName(i, "TR2");
			// read experimental cell ROIs
			InCells=ROIManipulator2D.flsToRois(expRoiAPth, FileUtils.cutExtension(InTbl.getFileName(i, "AQ")));
			if(InCells==null)
				continue;
			
			xZm=InTbl.getZoomX(i);
			yZm=InTbl.getZoomY(i);
			targCell=null;
			
			for (int j=0;j<InCells.length;j++){
				if (InCells[j].contains((int)Math.round(xZm), (int)Math.round(yZm))){
					targCell=InCells[j];
					break;
				}
			}
			if(targCell==null)
				continue;
			try{
				img_AL=ImageOpenerWithBioformats.openImage(InTbl.getFile(i, "AL"));
			}catch (Exception ex){
				continue;
			}
			eres_pos=this.calcERESPos(xZm, yZm, img_AL, InTbl.getFile(i, "TR2"));   //AH_ROIManipulator.calcERESPos(xZm, yZm, AH_LSMprocessor.getLSMRois(InTbl.getFileAPth(i, "TR2"))[0]);
			IJ.run(img_AL, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration

			gFragms=GolgiSegm.SegGolgi(img_AL, targCell, 2, 1);// segGolgi(img_AL,2,1,targCell);
			if (gFragms==null){
				img_AL.changes=false;
				img_AL.close();
				continue;
			}
			
			gst=analGolgi(img_AL, eres_pos.x, eres_pos.y, gFragms);//ERES position is considered
			gst.addRecordToGFl(golgiCalcFl, fnm_TR2);
			ROIManipulator2D.saveRoisToFile(postRoiAPth, FileUtils.cutExtension(fnm_TR2), gFragms);

			img_AL.changes=false;
			img_AL.close();
			proc_count++;
		}
		IJ.log("Golgi quantifications finished. "+proc_count+" datasets");
	}
	
	private Point2D.Double calcERESPos(double _xZoom,double _yZoom,ImagePlus _lZoomImg, File _frapFile)throws Exception{
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		ImagePlus frapImg=ImageOpenerWithBioformats.openImage(_frapFile, true, false);
		
		double pixRatio=_lZoomImg.getCalibration().pixelWidth/frapImg.getCalibration().pixelWidth;
		double ZWidth=_lZoomImg.getWidth()/pixRatio;
		double ZHeight=frapImg.getWidth()/pixRatio;

		return ROIManipulator2D.calcERESPos(_xZoom, _yZoom, rm.getRoi(1), ZWidth, ZHeight, pixRatio);
	}
	

	private GolgiStat analGolgi(ImagePlus _img, double _px, double _py, Roi [] _fragm) throws Exception{
		if (_img==null)
			throw new Exception("AFrapAn_GolgiDist.analGolgi: no image is specisied");
		
		GolgiStat stg=new GolgiStat();
		if (_fragm==null) return stg;
		int n_fr=_fragm.length;
		if (n_fr==0) return stg;
		
		ImageProcessor pr_mask=new ByteProcessor(_img.getWidth(),_img.getHeight());
//		ImagePlus im_mask=new ImagePlus ("Mask", pr_mask);
		pr_mask.setColor(Color.WHITE);
		pr_mask.drawDot((int)Math.round(_px), (int)Math.round(_py));
		pr_mask.resetRoi();
		pr_mask.invert();//#IJ.run(im_mask, "Invert", "");
		Edm.toEDM(pr_mask);
		
		double biggestSz=0;
		double closestDist=1e30;
		Roi closestRoi=null;
		Roi biggestRoi=null;
		double dist, sz;
		ImageStatistics stat;
		for (int i=0;i<n_fr;i++){
			_fragm[i].setStrokeColor(Color.RED);
			pr_mask.setRoi(_fragm[i]);
			stat=pr_mask.getStatistics();
			dist=stat.min;
			sz=stat.area;
			
			if (dist<closestDist){
				closestDist=dist;
				closestRoi=_fragm[i];
			}
			if (sz>biggestSz){
				biggestSz=sz;
				biggestRoi=_fragm[i];
			}
		}
		closestRoi.setStrokeColor(Color.PINK);
		biggestRoi.setStrokeWidth(2);
		
		stg.n_fragm=n_fr;
		stg.closeDist=closestDist;
		pr_mask.setRoi(closestRoi);
		stg.closeSz=pr_mask.getStatistics().area;
		stg.bigSz=biggestSz;
		pr_mask.setRoi(biggestRoi);
		stg.bigDist=pr_mask.getStatistics().min;
		
//		im_mask.changes=false;
//		im_mask.close();
		
		return stg;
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
		Class<?> clazz = AFrapAn_GolgiDist.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		
		//if (DEBUG)
		//	ImageWindow.setNextLocation((int)Toolkit.getDefaultToolkit().getScreenSize().getWidth()-600,120);

		// path to the test image
		//String in_pth="C:\\Halavatyi_Work\\temp_data\\28112014__AutoFRAP__different Sec23 Golgi cell lines\\";
		//String sum_fnm="summary_tst2_merge.txt";
		
		IJ.runPlugIn(clazz.getName(),""/*in_pth+sum_fnm*/);
	}
}
