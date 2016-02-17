package automic.online.jobdistributors;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import ij.io.*;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.gui.GenericDialog;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.gui.WaitForUserDialog;

import java.awt.Color;
import java.awt.Toolkit;
import java.awt.geom.Point2D;
import java.lang.Exception;
import java.io.File;
import java.util.Random;
import java.util.concurrent.TimeUnit;

//import AutoFRAPTableModel;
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

//modifications 082015
//general classs to be extended by particular protocols


public class JobDistributor_Java_082015_general extends RunJythonOnMonitoredFiles implements PlugIn {

	
	private static final String roi_wd="exp_rois";
	private static String pth="";

	private static boolean showDemo=true;
	private static boolean analChange=false;
//	private static boolean inOut=false;
//	private static int pt_num=8;
//	private static int cell_border_size=20;
	
	private String roi_pth=null;
	
//	private AutoFRAPTableModel outTbl=null;
	private Overlay ovl=null;
	private int except_cnt=0;

//	private Roi [] cell_sort=null;
//	private Point2D.Double [] pts=null;
	private int counter=0;
	private ExceptionWriter ewr=null;
//	private Roi best_cell=null;
//	private ShapeRoi best_cell_in=null;
//	private ShapeRoi best_cell_out=null;
//	private Roi best_eres=null;
//	private Roi rep_eres=null;
	
//	private Random rndGen=new Random();
//	private final Close_all_forced closer=new Close_all_forced();
	private String Exper_nm=null;
	private String curImgFnm=null;
	private ImagePlus img=null;
	private File imgFile=null;

	
	private class AssociationRecord{
		private String imageTag;
		private boolean analyse;
		private String recordTag;
		
		public AssociationRecord(String _imgTg,boolean _flNeeded,String _recordTg){
			imageTag=_imgTg;
			analyse=_flNeeded;
			recordTag=_recordTg;
		}
		
		public String getImgTg(){return imageTag;}
		public String getRecordTg(){return recordTag;}
		public boolean isNeeded(){return analyse;}
	}

	public class AssociationTable{
		
	}
	
	
	
//	private enum ImgType{
//		AutoFocus("DE_1_",false),
//		NegMask("DE_2_",true),
//		CellsYFP("DE_3_",true),
//		ZoomStack("TR1_1_",true),
//		Frap1("TR2_1_",true),
//		Frap2("TR2_2_",false)
//		;
//		private String tag;
//		private boolean needImg;
//		
//		private ImgType(String _tag, boolean _needImg){
//			this.tag=_tag;
//			this.needImg=_needImg;
//		}
//		
//		public String getTag(){
//			return tag;
//		}
//
//		public boolean isNeeded(){
//			return needImg;
//		}
//	}
	
//	private static ImgType getImgType(String _fnm){
//		for (ImgType tp:ImgType.values()){
//			if (_fnm.indexOf(tp.getTag())>=0)
//				return tp;
//		}
//		return null;
//	}
//	
//	private ImgType imgTp;
	

	
	@Override
	public void run(String arg) {
//		if (!arg.equals("no dialog")){
//			//create new generic dialog and fill-in settings
//			GenericDialog gd_start=new GenericDialog("Monitoring startup");
//			gd_start.addCheckbox("Analyse changed files", analChange);
//			gd_start.addCheckbox("Show demo", showDemo);
//			gd_start.addCheckbox("In-out region selection", inOut);
//			gd_start.addNumericField("Number of points per cell", pt_num,0);
//
//			gd_start.showDialog();
//	      	if (gd_start.wasCanceled()){
//	      		IJ.showMessage("Job distributor was aborted by user.");
//	      		return;
//	      	}
//	      	analChange=gd_start.getNextBoolean();
//	      	showDemo=gd_start.getNextBoolean();
//	      	inOut=gd_start.getNextBoolean();
//	      	pt_num=(int)gd_start.getNextNumber();
//	      	
//			DirectoryChooser.setDefaultDirectory(pth);
//			DirectoryChooser dc = new DirectoryChooser ("Set root directory for Online Image Analysis");
//			pth = dc.getDirectory();
//			if (pth==null){
//	      		IJ.showMessage("No folder specified. Abort Job distributor.");
//	      		return;
//			}
//			pth=new File(pth).getAbsolutePath();//needed to remove last "\\" that sometimes appears in the path
//	    //
//			IJ.log("Input parameters");
//			IJ.log("Analyse changed files: "+ analChange);
//			IJ.log("Show demo: "+ showDemo);
//			IJ.log("In-out region selection: "+ inOut);
//			IJ.log("Number of points per cell: "+ pt_num);
//			IJ.log("Root directory: "+ pth);
//			IJ.log("*******");
//	    //
//		
//		}
//		File roi_ffl=new File(pth,roi_wd);
//		//create ROI folder if it does not exist
//		if (!roi_ffl.exists()){
//			if(!roi_ffl.mkdir()){
//				IJ.error("Unable to create directory for ROIs");
//				return;
//			}
//		}
//		roi_pth=roi_ffl.getAbsolutePath();
//		
//		//monitoring
//		try{
//			//Start monitoring
//			IJ.log("Start monitoring");
//			this.setWatchpath(pth);
//			outTbl=new AutoFRAPTableModel(1,pth);
//			try{
//				this.startMonitoring();
//			}catch (Exception e){
//				IJ.log("Unable to start monitoring");
//				return;
//			}
//			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
//			this.stopMonitor();
//			IJ.log("Stop monitoring");
//			IJ.log(this.except_cnt+" exceptions were raised");
//		}catch (Exception e){
//			IJ.error("Exception raised when trying to monitor files.\nPlugin will stop");
//			return;
//		}
	}

	public JobDistributor_Java_082015_general(){
		super();
	}
	
	public void RunDistributor()throws Exception{
//		closer.run("");//IJ.run("Close all forced","");
//		IJ.freeMemory();
//		IJ.log ("Current memory is: " + IJ.currentMemory());
//		curImgFnm=imgFile.getName();
//		imgTp=getImgType(curImgFnm);
//		if(imgTp==null){
//			IJ.log("This is unclassified image. Do nothing currently");
//			return;
//		}
//		
//
//		if (imgTp.isNeeded()){		
//			img=AH_LSMprocessor.OpenLSM(imgFile);
//			ovl=new Overlay();
//		}else{
//			img=null;
//			ovl=null;
//		}
//
//		if (imgTp.equals(ImgType.Frap1)){//delay for opening bigger file
//			TimeUnit.MILLISECONDS.sleep(500);
//		}
//
//		if (showDemo&&imgTp.isNeeded()){
//			int swd=Toolkit.getDefaultToolkit().getScreenSize().width;
//			ImageWindow.setNextLocation(swd-600,120);//get actual size of the screen
//			img.show();
//		}
//		
//		switch (imgTp) { //perform action depending on the image class
//			case AutoFocus: ProcessAutofocus(); break;
//			case NegMask:	ProcessNegMasks();	break;
//			case CellsYFP: 	ProcessCellImg(); 	break;
//			case ZoomStack: ProcessZoomImg();	break;
//			case Frap1: 	ProcessFrap1Img();	break;
//			case Frap2: 	ProcessFrap2Img();	break;
//			default: //what to do if unclassified image occurs
//				IJ.log("This is unclassified image. Do nothing currently");
//		}
//		
//		if (showDemo&&imgTp.isNeeded())	
//			img.setOverlay(ovl);
//		if (ovl!=null)
//			AH_ROIManipulator.svOvlToFl(roi_pth, AH_ROIManipulator.cutExt(curImgFnm), ovl);
//	}
//	
//	
//	private void ProcessAutofocus()throws Exception{
//		Exper_nm=curImgFnm.substring(0, curImgFnm.indexOf(ImgType.AutoFocus.getTag()));
//		outTbl.cleanRec(0);
//		this.counter=0;
//		cell_sort=null;
//		best_cell=null;
//		best_cell_in=null;
//		best_cell_out=null;
//	}
//	
//	private void ProcessNegMasks()throws Exception{
//		outTbl.setFileApth(0, imgFile, "AQ");
//		cell_sort=Job_FRAPCellSegm.SegmCellsRed_OpenPinh(img, 1);
//		if (cell_sort!=null){	
//			for (int i=0;i<cell_sort.length;i++){
//				cell_sort[i].setStrokeColor(Color.cyan);	
//				cell_sort[i].setPosition(0,0,0);
//				ovl.add(cell_sort[i]);
//			}
//		}
	}
	
	private void ProcessCellImg()throws Exception{
//		outTbl.setFileApth(0, imgFile, "AL");//rec.setALpath(imgFile.getAbsolutePath());
//		if (cell_sort!=null)
//			cell_sort=Job_CellFlFilt.SelectCellYFP(img, cell_sort);
//		if (cell_sort!=null){
//			best_cell=cell_sort[rndGen.nextInt(cell_sort.length)];
//			if (inOut)
//				this.getCellInOut();
//			
//			best_cell.setStrokeColor(Color.yellow);
//
//			for (int i=0;i<cell_sort.length;i++){
//				cell_sort[i].setName("c"+Integer.toString(i+1));
//				cell_sort[i].setPosition(0, 0, 0);
//				ovl.add(cell_sort[i]);
//			}
//			
//			if(inOut)
//				pts=AH_ROIManipulator.genRandPoints_InOut(best_cell_in,best_cell_out,pt_num);//AH_ROIManipulator.genRandPoints(best_cell,pt_num);
//			else
//				pts=AH_ROIManipulator.genRandPoints(best_cell, pt_num);
//			String xstr="";
//			String ystr="";
//			double x;
//			double y;
//			PointRoi pr;
//			for (int i=0;i<pt_num;i++){
//				if (i>0){
//					xstr+=";";
//					ystr+=";";
//				}
//				x=pts[i].getX();
//				y=pts[i].getY();
//				xstr+=x;
//				ystr+=y;
//				pr=new PointRoi(x,y);
//				pr.setName("p"+Integer.toString(i+1));
//				ovl.add(pr);
//			}
//			AH_ZeissKeys.submitCommandsToMicroscope("trigger1", xstr, ystr, "",null,null,null,null,"");
//		}
//		else{
//			best_cell=null;
//			AH_ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable cell is not found");
//			outTbl.setSuccess(0, false);//rec.addRecordToFl(false);
//			outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
//		}
	}
	
	private void ProcessZoomImg()throws Exception{
//		best_eres=null;
//		outTbl.CleanHighZoomRec(0);
//		outTbl.setStringValue(Double.toString(pts[counter].getX()), "Zoom_X", 0);
//		outTbl.setStringValue(Double.toString(pts[counter].getY()), "Zoom_Y", 0);
//		outTbl.setFileApth(0, imgFile, "TR1");
//		Roi [] good_eres=null;
//		good_eres=Job_ERESSegm.SegFiltERES_stack(img,best_cell,pts[counter].getX(),pts[counter].getY());
//		if(good_eres!=null){
//			int best_ind=rndGen.nextInt(good_eres.length);
//			for (int i=0;i<good_eres.length;i++){
//				good_eres[i].setStrokeColor(Color.cyan);
//				ovl.add(good_eres[i]);
//			}
//			best_eres=good_eres[best_ind];
//			best_eres.setStrokeColor(Color.YELLOW);
//			int zpos=best_eres.getPosition();
//			img.setZ(zpos);
//			img.setRoi(best_eres);
//			ImageStatistics best_stat=img.getStatistics(ImageStatistics.CENTER_OF_MASS);
//			IJ.run(img, "Select None", "");//img.setRoi(null);
//			double x=best_stat.xCenterOfMass;
//			double y=best_stat.yCenterOfMass;
//			String xroi=""+x+", "+(x+6);
//			String yroi=""+y+", "+(y+6);
//			AH_ZeissKeys.submitCommandsToMicroscope("trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleachAnalyse", xroi, yroi,"");
//		}
//		else{
//			AH_ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
//			outTbl.setSuccess(0, false);//rec.addRecordToFl(false);
//			outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
//		}
//		counter+=1;
	}
	
	private void ProcessFrap1Img()throws Exception{
//		outTbl.setFileApth(0, imgFile, "TR2");//rec.setTR2path(imgFile.getAbsolutePath());
//		outTbl.setSuccess(0, true);//rec.addRecordToFl(true);
//		outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
//
//		//for repetitive FRAP here
//		int nt=img.getStackSize();
//		img.setPosition(nt);
//		rep_eres=null;
//		//clear fields
//		outTbl.setStringValue(AutoFRAPTableModel.NullString, "PathName_TR2", 0);
//		outTbl.setStringValue(AutoFRAPTableModel.NullString, "FileName_TR2", 0);
//		outTbl.setSuccess(0, false);
//		//segment on the last slice
//		Roi [] cand_rep;
//		cand_rep=Job_ERESSegm.SegFiltERES(img,best_cell,pts[counter-1].getX(),pts[counter-1].getY(),nt);
//		if(cand_rep==null){//bleach the same ROI, set success to null
//			AH_ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
//		}else{//bleach closest ROI, set success to 1
//			for (int i=0;i<cand_rep.length;i++){
//				cand_rep[i].setStrokeColor(Color.cyan);
//				ovl.add(cand_rep[i]);
//			}
//			ImageProcessor pr=img.getStack().getProcessor(nt);
//			rep_eres=AH_ROIManipulator.FindClosestRoi(pr, best_eres,cand_rep);
//			rep_eres.setStrokeColor(Color.YELLOW);
//				
//			pr.setRoi(rep_eres);
//			ImageStatistics best_stat=pr.getStatistics();
//			double x=best_stat.xCenterOfMass;
//			double y=best_stat.yCenterOfMass;
//			String xroi=""+x+", "+(x+6);
//			String yroi=""+y+", "+(y+6);
//			AH_ZeissKeys.submitCommandsToMicroscope("setRoi",null,null,null,"circle","bleachAnalyse", xroi, yroi,"");
//		}
	}
	
	private void ProcessFrap2Img()throws Exception{
//		outTbl.setFileApth(0, imgFile, "TR2");
//		if(rep_eres==null)
//			outTbl.setSuccess(0, false);//rec.addRecordToFl(true);
//		else
//			outTbl.setSuccess(0, true);
//		outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);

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

	private void getCellInOut(){
//		 if (best_cell==null) return;
//		 best_cell_in=new ShapeRoi(RoiEnlarger.enlarge(best_cell,-cell_border_size));
//		 best_cell_out=new ShapeRoi(best_cell);
//		 if (best_cell_in!=null) best_cell_out.not(best_cell_in);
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
		Class<?> clazz = JobDistributor_Java_082015_general.class;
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
		//pt_num=2;
		IJ.runPlugIn(clazz.getName(),"no dialog");
		//IJ.runPlugIn(clazz.getName(),"");

	}

}
