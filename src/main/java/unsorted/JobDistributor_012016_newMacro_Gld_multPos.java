package unsorted;


import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageStatistics;
import process.cellseg.FRAPCellSegm;
import process.cellseg.GolgiSegm;
import process.cellseg.CellFlFilt;
import ij.io.DirectoryChooser;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.gui.GenericDialog;
import ij.gui.ImageWindow;
import ij.gui.Line;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.ProfilePlot;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.gui.WaitForUserDialog;

import java.awt.Color;
import java.awt.Toolkit;
import java.awt.geom.Point2D;
import java.lang.Exception;
import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;

import automic.online.jobdistributors.ExceptionWriter;
import automic.online.jobdistributors.ZeissKeys;
import automic.table.TableModel;
import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import embl.almf.RunJythonOnMonitoredFiles;
import embl.almf.Close_all_forced;
//import WindowsRegistry;

//modifications in comparison with previous version:
//Additional selection criteria for cells based on Golgi channel: number of Golgi fragments and intensity of Golgi fragments
//focusing step for ERES:
//-TR1 assumed to be a z-stack
//-ERES are segmented on the central slice
//-the best focal plane for each ERES is identified with normalised variance method
//-?re-segment particle in the best focus slice
//-particle rejected if: 1. intensity on the focused slice is not within a range; 2. focused slice is the first or the last in the stack

//modifications 042015
//New macro - new job names
//Possibility for repetitive FRAP
//???Combine 2 classes in one
//Use AutoFRAPTableModel for saving summary table

//modifications 062015
//focus on repetitive FRAP
//menu linking: jobs, image tags, channels?


public class JobDistributor_012016_newMacro_Gld_multPos extends RunJythonOnMonitoredFiles implements PlugIn {

	private static final int swd=Toolkit.getDefaultToolkit().getScreenSize().width;

	
//	private static final String roi_wd="exp_rois";
	private static String pth="";

	private static boolean showDemo=true;
	private static boolean analChange=false;
	private static int pt_num=6;
	private static double defzpos=1.0;
	
//	private String roi_pth=null;
	
	private TableModel outTbl=null;
	private Overlay ovl=null;
	private int except_cnt=0;

	private Roi [] cell_sort=null;
	private Point2D.Double [] pts=null;
	private int counter=0;
	private ExceptionWriter ewr=null;
	private Roi best_cell=null;
	private double lPixSz=0;
	private Roi best_eres=null;
	
	private Random rndGen=new Random();
	private final Close_all_forced closer=new Close_all_forced();
	private String Exper_nm=null;
	private String curImgFnm=null;
	private ImagePlus img=null;
	private File imgFile=null;
	private static String[] ColTags=null;
	
	private enum ImgType{
		AutoFocus("DE_1_","AFocus",true),
		NegMask("DE_2_","Z1.A647",true),
		CellsmCherry("DE_3_","Z1.mCherry",true),
		CellsYFP("DE_4_","Z1.YFP",true),
		ZoomStackYFP("TR1_1_","HZ.YFP",true),
		FrapYFP("TR2_1_","FRAP.YFP",false),
		;
		private String tag;
		private String colTag;
		private boolean needImg;
		
		private ImgType(String _tag, String _colTag, boolean _needImg){
			this.tag=_tag;
			this.colTag=_colTag;
			this.needImg=_needImg;
		}
		
		public String getTag(){
			return tag;
		}
		
		public String getColTag(){
			return colTag;
		}

		public boolean isNeeded(){
			return needImg;
		}
	}
	
	private static ImgType getImgType(String _fnm){
		for (ImgType tp:ImgType.values()){
			if (_fnm.indexOf(tp.getTag())>=0)
				return tp;
		}
		return null;
	}
	
	private ImgType imgTp;
	

	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){
			//create new generic dialog and fill-in settings
			GenericDialog gd_start=new GenericDialog("Monitoring startup");
			gd_start.addCheckbox("Analyse changed files", analChange);
			gd_start.addCheckbox("Show demo", showDemo);
			gd_start.addNumericField("Number of points per cell", pt_num,0);

			gd_start.showDialog();
	      	if (gd_start.wasCanceled()){
	      		IJ.showMessage("Job distributor was aborted by user.");
	      		return;
	      	}
	      	analChange=gd_start.getNextBoolean();
	      	showDemo=gd_start.getNextBoolean();
	      	pt_num=(int)gd_start.getNextNumber();
	      	
			DirectoryChooser.setDefaultDirectory(pth);
			DirectoryChooser dc = new DirectoryChooser ("Set root directory for Online Image Analysis");
			pth = dc.getDirectory();
			if (pth==null){
	      		IJ.showMessage("No folder specified. Abort Job distributor.");
	      		return;
			}
			pth=new File(pth).getAbsolutePath();//needed to remove last "\\" that sometimes appears in the path
	    //
			IJ.log("Input parameters");
			IJ.log("Analyse changed files: "+ analChange);
			IJ.log("Show demo: "+ showDemo);
			IJ.log("Number of points per cell: "+ pt_num);
			IJ.log("Root directory: "+ pth);
			IJ.log("*******");
	    //
		
		}
		
		//monitoring
		final String[] succ= {"Success"};
		final String[] zm= {"Zoom.X","Zoom.Y"};
		final String[] dt= {"Date.Time"};
		final String[] eRois= {"Seg.Cells","Seg.Glg","Sel.Cell","Sel.Gld","Zoom.Pos","ERES.HZ"};

		try{
			//Start monitoring
			IJ.log("Start monitoring");
			this.setWatchpath(pth);
			outTbl=new TableModel(1, ColTags, eRois,null, zm, succ,null, dt, pth);  //AutoFRAPTableModel(1,pth);//new AutoFRAPTableModel(1,pth);
			try{
				this.startMonitoring();
			}catch (Exception e){
				IJ.log("Unable to start monitoring");
				return;
			}
			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
			this.stopMonitor();
			IJ.log("Stop monitoring");
			IJ.log(this.except_cnt+" exceptions were raised");
		}catch (Exception e){
			IJ.error("Exception raised when trying to monitor files.\nPlugin will stop");
			return;
		}
	}

	public JobDistributor_012016_newMacro_Gld_multPos(){
		super();
		List<String> ctags=new ArrayList<String>();
		for (ImgType itp:ImgType.values())
			ctags.add(itp.getColTag());
		
		ColTags=ctags.toArray(new String[ctags.size()]);
	}
	
	public void RunDistributor()throws Exception{
		closer.run("");//IJ.run("Close all forced","");
		IJ.freeMemory();
		IJ.log ("Current memory is: " + IJ.currentMemory());
		curImgFnm=imgFile.getName();
		imgTp=getImgType(curImgFnm);
		if(imgTp==null){
			IJ.log("This is unclassified image. Do nothing currently");
			return;
		}
//		if (imgTp.equals(ImgType.Frap)){//delay for opening bigger file
//			TimeUnit.MILLISECONDS.sleep(500);
//		}
		

		if (imgTp.isNeeded()){		
			img=ImageOpenerWithBioformats.openImage(imgFile);
			ovl=new Overlay();
		}else{
			img=null;
			ovl=null;
		}
		if (showDemo&&imgTp.isNeeded())
			this.showImg(img, 0, 0);

		if (imgTp==ImgType.AutoFocus)
			outTbl.cleanRecord(0);
		if (imgTp==ImgType.ZoomStackYFP)
			this.CleanHighZoomRec();
			
		outTbl.setFileAbsolutePath(imgFile, 0, imgTp.getColTag(), "IMG");
		
		switch (imgTp) { //perform action depending on the image class
			case AutoFocus: 	ProcessAutofocus();		break;
			case NegMask: 		ProcessNegMasks();		break;
			case CellsmCherry: 	ProcessGldImg();		break;
			case CellsYFP: 		ProcessYFPImg(); 		break;
			case ZoomStackYFP: 	ProcessZoomImg();		break;
			case FrapYFP: RecordSummDatasetSucc(true);	break;
			default: //what to do if unclassified image occurs
				IJ.log("This is unclassified image. Do nothing currently");
		}

		if (showDemo&&imgTp.isNeeded())	
			img.setOverlay(ovl);
		if (ovl!=null)
			ROIManipulator2D.svOvlToFl(imgFile.getParent(), FileUtils.cutExtension(curImgFnm), ovl);
	}
	
	private void showImg(ImagePlus _img, int _dx, int _dy){
		ImageWindow.setNextLocation(swd-600+_dx,120+_dy);//get actual size of the screen
		img.show();
	}
	
	
	private void ProcessAutofocus()throws Exception{
		Exper_nm=curImgFnm.substring(0, curImgFnm.indexOf(ImgType.AutoFocus.getTag()));
		this.counter=0;
		cell_sort=null;
		best_cell=null;
		
		//find focus and send to the microscope macro
		img.setRoi(0,0,img.getWidth(), img.getHeight());
		double [] vals=new ProfilePlot(img,true).getProfile();
		int npoints=vals.length;
		double maxv=0;
		int maxind=-1;
		for (int i=0;i<npoints;i++){
			if (vals[i]>maxv){
				maxind=i;
				maxv=vals[i];
			}
		}
		
		Line ln=new Line(0,maxind,img.getWidth(),maxind);
		ln.setStrokeColor(Color.ORANGE);
		ovl.add(ln);
		
		ZeissKeys.submitCommandsToMicroscope("focus", ""+(img.getWidth()-1)/2.0,"0",""+maxind,"","","","","");
		
	}
	
	private void ProcessNegMasks()throws Exception{
		cell_sort=FRAPCellSegm.SegmCellsRed_Stack(img, 1);
		if (cell_sort!=null){	
			for (Roi cs:cell_sort){
				cs.setStrokeColor(Color.cyan);	
				ovl.add(cs);
			}
		}
		ROIManipulator2D.removeSliceInfo(ovl);
	}
	
	private void ProcessGldImg()throws Exception{
//		if (cell_sort!=null)
//			cell_sort=Job_CellFlFilt.SelectCellFluorMaxPr(img, cell_sort, 1, 30.0);
		if (cell_sort!=null){
			cell_sort=CellFlFilt.SelectCellGld(img, cell_sort,2);
			ROIManipulator2D.addOvlToOvl(ovl, CellFlFilt.getOverlay());
		}
		if(cell_sort!=null)
			ROIManipulator2D.addRoisToOvl(ovl, cell_sort);
		ROIManipulator2D.removeSliceInfo(ovl);
	}
	
	
	private void ProcessYFPImg()throws Exception{
		lPixSz=img.getCalibration().pixelWidth;
		if (cell_sort!=null){
			cell_sort=CellFlFilt.SelectCellFluorMaxPr(img, cell_sort,1,100.0);
		}
		if (cell_sort==null){
			best_cell=null;
			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable cell is not found");
			this.RecordSummDatasetSucc(false);
			return;
		}
		
		best_cell=cell_sort[rndGen.nextInt(cell_sort.length)];
			
		best_cell.setStrokeColor(Color.yellow);

		for (int i=0;i<cell_sort.length;i++){
			cell_sort[i].setName("c"+Integer.toString(i+1));
			ovl.add(cell_sort[i]);
		}
		ImagePlus gldImg=ImageOpenerWithBioformats.openImage(outTbl.getFile(0, ImgType.CellsmCherry.getColTag(), "IMG"));
		Roi [] gldRois=GolgiSegm.SegGolgiMax(gldImg, best_cell, 1);
		Roi bigGld=ROIManipulator2D.selBiggestRoi(gldImg, gldRois);
		bigGld.setStrokeWidth(2);
		bigGld.setStrokeColor(Color.PINK);
		ovl.add(bigGld);
		Roi allGld=ROIManipulator2D.RoiUnion(gldRois);
		allGld.setStrokeColor(Color.PINK);
		ovl.add(allGld);
		
		
		
		ShapeRoi shapeGld=new ShapeRoi(RoiEnlarger.enlarge(bigGld, 10));
		ShapeRoi zoneA=new ShapeRoi(best_cell);
		zoneA.and(shapeGld);
		ShapeRoi zoneB=new ShapeRoi(best_cell);
		zoneB.not(zoneA);

		
		ROIManipulator2D.removeSliceInfo(ovl);
		
		if(ROIManipulator2D.isEmptyRoi(zoneA)||ROIManipulator2D.isEmptyRoi(zoneB)){
			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Zone definition problem");
			this.RecordSummDatasetSucc(false);
			return;
		}

		Point2D.Double [] ptsA,ptsB;
		ptsA=ROIManipulator2D.genRandPoints(zoneA, pt_num/2);
		ptsB=ROIManipulator2D.genRandPoints(zoneB, pt_num/2);
		
		pts=new Point2D.Double [pt_num];
		for (int ij=0;ij<pt_num/2;ij++){
			pts[2*ij]=ptsA[ij];
			pts[2*ij+1]=ptsB[ij];
		}
		
//		pts=AH_ROIManipulator.genRandPoints(best_cell, pt_num);

		String xstr="";
		String ystr="";
		String zstr="";
		double x;
		double y;
		PointRoi pr;
		for (int i=0;i<pt_num;i++){
			if (i>0){
				xstr+=";";
				ystr+=";";
				zstr+=";";
			}
			x=pts[i].getX();
			y=pts[i].getY();
			xstr+=x;
			ystr+=y;
			zstr+=defzpos;
			pr=new PointRoi(x,y);
			pr.setName("p"+Integer.toString(i+1));
			ovl.add(pr);
		}
		
		ROIManipulator2D.removeSliceInfo(ovl);

		ZeissKeys.submitCommandsToMicroscope("trigger1", xstr, ystr, zstr,null,null,null,null,"");
		//remedy because trigger job does not accept z position with script modified by Tischi
		
		//ZeissKeys.submitCommandsToMicroscope("focus;trigger1", xstr,ystr,zstr,"","","","","");
	}
	
	private void CleanHighZoomRec()throws Exception{
		outTbl.cleanRecordField(0,"Zoom.X_NUM");
		outTbl.cleanRecordField(0,"Zoom.Y_NUM");
		outTbl.cleanFileRecord(0, ImgType.ZoomStackYFP.colTag, "IMG");
		outTbl.cleanFileRecord(0, ImgType.FrapYFP.colTag, "IMG");
	}
	
	private void ProcessZoomImg()throws Exception{
		best_eres=null;
//		this.CleanHighZoomRec();
		outTbl.setNumericValue(pts[counter].getX(), 0, "Zoom.X");// .setStringValue(Double.toString(pts[counter].getX()), "Zoom_X", 0);
		outTbl.setNumericValue(pts[counter].getY(), 0, "Zoom.Y");//.setStringValue(Double.toString(pts[counter].getY()), "Zoom_Y", 0);
		double pixRatio=lPixSz/img.getCalibration().pixelWidth;
		IJ.run(img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		Roi [] good_eres=null;
		Job_ERESSegm_new.SetParams(1,4,10,10,100,17,254,15);
		good_eres=Job_ERESSegm_new.SegFiltERES_stack(img,best_cell,pts[counter].getX(),pts[counter].getY(),pixRatio);
		if(good_eres!=null){
			int best_ind=rndGen.nextInt(good_eres.length);
			for (int i=0;i<good_eres.length;i++){
				good_eres[i].setStrokeColor(Color.cyan);
				ovl.add(good_eres[i]);
			}
			best_eres=good_eres[best_ind];
			best_eres.setStrokeColor(Color.YELLOW);
			int zpos=best_eres.getPosition();
			img.setZ(zpos);
			img.setRoi(best_eres);
			ImageStatistics best_stat=img.getStatistics(ImageStatistics.CENTER_OF_MASS);
			IJ.run(img, "Select None", "");//img.setRoi(null);
			double x=best_stat.xCenterOfMass;
			double y=best_stat.yCenterOfMass;
			String xroi=""+x+", "+(x+6);
			String yroi=""+y+", "+(y+6);
			ZeissKeys.submitCommandsToMicroscope("trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleachAnalyse", xroi, yroi,"");
			//remedy because trigger job does not accept z position with script modified by Tischi
			//ZeissKeys.submitCommandsToMicroscope("focus;trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleachAnalyse", xroi, yroi,"");
		}
		else{
			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
			this.RecordSummDatasetSucc(false);
		}
		counter+=1;
	}
	
	private void RecordSummDatasetSucc(boolean _succ)throws Exception{
		outTbl.setStringValue(new Date().toString(), 0, "Date.Time");
		//outTbl.setStringValue(new Date().toString(), "Date.Time", 0);
		
		outTbl.setBooleanValue(_succ, 0, "Success");//.setSuccess(0, true);//rec.addRecordToFl(true);
		outTbl.writeRecordOnline("summary_"+Exper_nm+".txt", 0);
	}
	
	@Override
	public void runOnNewFile(File file) {
		try{ //In case something goes wrong monitor does not have to crash. Current acquisition will not be recorded in summary file
			String fpth = file.getCanonicalPath();
			IJ.log("New file: " + fpth);
			if (file.isFile() && fpth.substring(fpth.lastIndexOf(".")).equals(".lsm")){
				imgFile=file;
				RunDistributor();
			}
		}
		catch (Exception e){
			IJ.log("Exception rased: "+e.getMessage());
			ewr.addRecord(file.getName(), e.getMessage());
			except_cnt+=1;
			ZeissKeys.submitCommandsToMicroscope("nothing", "Exception raised in online image analysis",null,null,null,null,null,null,null);
		}
	}

	@Override
	public void runOnChangedFile(File file) {
		if(analChange)
			runOnNewFile(file);
	}

	@Override
	public void runOnFileRemove(File file) {}
	
	@Override
    public void startMonitoring() throws Exception {
		super.startMonitoring();
		ewr=new ExceptionWriter(getWatchpath());
	}

//	private void getCellInOut(){
//		 if (best_cell==null) return;
//		 best_cell_in=new ShapeRoi(RoiEnlarger.enlarge(best_cell,-cell_border_size));
//		 best_cell_out=new ShapeRoi(best_cell);
//		 if (best_cell_in!=null) best_cell_out.not(best_cell_in);
//	}
	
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
		Class<?> clazz = JobDistributor_012016_newMacro_Gld_multPos.class;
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
		
		//if (DEBUG)
		//	ImageWindow.setNextLocation((int)Toolkit.getDefaultToolkit().getScreenSize().getWidth()-600,120);

		// run the plugin
		pth="C:\\Halavatyi_Work\\temp_data\\Afrap";
		showDemo=true;
		pt_num=6;
		IJ.runPlugIn(clazz.getName(),"no dialog");
		//IJ.runPlugIn(clazz.getName(),"");

	}

}
