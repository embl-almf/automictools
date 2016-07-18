package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageStatistics;
import process.cellseg.FRAPCellSegm;
import process.cellseg.CellFlFilt;
import ij.io.*;
import ij.plugin.PlugIn;
import ij.gui.GenericDialog;
import ij.gui.ImageWindow;
import ij.gui.Line;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.ProfilePlot;
import ij.gui.Roi;
import ij.gui.WaitForUserDialog;

import java.awt.Color;
import java.awt.Toolkit;
import java.awt.geom.Point2D;
import java.lang.Exception;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import automic.online.jobdistributors.ZeissKeys;
import automic.online.jobdistributors.ExceptionWriter;
import automic.table.TableModel;
import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ParticleFilterer;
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


public class JobDistributor_Java_102015_newMacro_cargoFRAPe extends RunJythonOnMonitoredFiles implements PlugIn {

	
//	private static final String roi_wd="exp_rois";
	private static String pth="";

	private static boolean showDemo=true;
	private static boolean analChange=false;
	private static int pt_num=1;
	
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
		NegMask("DE_2_","Z1-A647",true),
		CellsCFP("DE_3_","Z1-CFP",true),
		CellsYFP("DE_4_","Z1-YFP",true),
		ZoomStackCFP("TR1_1_","HZ-CFP",true),
		ZoomStackYFP("TR1_2_","HZ-YFP",true),
		ZoomStackCFPpre("TR2_1_","HZ-CFP-pre",true),
		FrapYFP("TR2_2_","FRAP-YFP",true),
		ZoomStackCFPpost("TR2_3_","HZ-CFP-Post",true)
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
//		File roi_ffl=new File(pth,roi_wd);
//		//create ROI folder if it does not exist
//		if (!roi_ffl.exists()){
//			if(!roi_ffl.mkdir()){
//				IJ.error("Unable to create directory for ROIs");
//				return;
//			}
//		}
//		roi_pth=roi_ffl.getAbsolutePath();
		
		//monitoring
		final String[] succ= {"Success"};
		final String[] zm= {"Zoom_X","Zoom_Y"};
		try{
			//Start monitoring
			IJ.log("Start monitoring");
			this.setWatchpath(pth);
			outTbl=new TableModel(1, ColTags, null,null, zm, succ,null, null, pth);  //AutoFRAPTableModel(1,pth);//new AutoFRAPTableModel(1,pth);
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

	public JobDistributor_Java_102015_newMacro_cargoFRAPe(){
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
		if (showDemo&&imgTp.isNeeded()){
			int swd=Toolkit.getDefaultToolkit().getScreenSize().width;
			ImageWindow.setNextLocation(swd-600,120);//get actual size of the screen
			img.show();
		}

		if (imgTp==ImgType.AutoFocus)
			outTbl.cleanRecord(0);
		if (imgTp==ImgType.ZoomStackCFP)
			this.CleanHighZoomRec();
			
		outTbl.setFileAbsolutePath(imgFile, 0, imgTp.getColTag(), "IMG");
		
		switch (imgTp) { //perform action depending on the image class
			case AutoFocus: ProcessAutofocus();  break;
			case NegMask:	ProcessNegMasks();	break;
			case CellsCFP: 	 break;
			case CellsYFP: 	ProcessCellImg(); 	break;
			case ZoomStackCFP: 	break;
			case ZoomStackYFP: ProcessZoomImg();	break;
			case ZoomStackCFPpre: 		break;
			case FrapYFP: 		break;
			case ZoomStackCFPpost: 	RecordSummDatasetSucc();	break;
			default: //what to do if unclassified image occurs
				IJ.log("This is unclassified image. Do nothing currently");
		}

		if (showDemo&&imgTp.isNeeded())	
			img.setOverlay(ovl);
		if (ovl!=null)
			ROIManipulator2D.svOvlToFl(imgFile.getParent(), FileUtils.cutExtension(curImgFnm), ovl);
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
		cell_sort=FRAPCellSegm.SegmCellsRed_OpenPinh(img, 1);
		if (cell_sort!=null){	
			for (int i=0;i<cell_sort.length;i++){
				cell_sort[i].setStrokeColor(Color.cyan);	
				cell_sort[i].setPosition(0,0,0);
				ovl.add(cell_sort[i]);
			}
		}
	}
	
	private void ProcessCellImg()throws Exception{
		String xstr="";
		String ystr="";
		Roi best_spot=null;
		lPixSz=img.getCalibration().pixelWidth;
		IJ.run(img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		if (cell_sort!=null)
			cell_sort=CellFlFilt.SelectCellFluorMaxPr(img, cell_sort, 1, 30);// .SelectCellYFP(img, cell_sort);
		
		ImagePlus imgCFP=ImageOpenerWithBioformats.openImage(outTbl.getFile(0, "Z1-CFP", "IMG"));
		IJ.run(imgCFP, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		imgCFP.show();
		if (cell_sort!=null)
			cell_sort=CellFlFilt.SelectCellFluorMaxPr(imgCFP, cell_sort, 1, 30);// .SelectCellYFP(img, cell_sort);
		if (cell_sort!=null){//select spots in segmented cells
			for (int i=0;i<cell_sort.length;i++){
				cell_sort[i].setName("c"+Integer.toString(i+1));
				cell_sort[i].setPosition(0, 0, 0);
				ovl.add(cell_sort[i]);
			}
			
			Roi cellUnion=ROIManipulator2D.RoiUnion(cell_sort);
			Job_ERESSegm.SetParams(1,4,10,10,100,17,254,15);//.SetParams(1,4,10,5,25,17,254,0);
			Roi[] spots=Job_ERESSegm.SegFiltERES(imgCFP, 2);
			
			ParticleFilterer pf=new ParticleFilterer(imgCFP.getProcessor(),spots);
			pf.filterInRoi(cellUnion);
			spots=pf.getPassedRois();
			if(spots!=null){
				best_spot=spots[rndGen.nextInt(spots.length)];
				double x=best_spot.getBounds().getCenterX();
				double y=best_spot.getBounds().getCenterY();
				pts=new Point2D.Double[1];
				pts[0]=new Point2D.Double(x,y);
				Roi pr=new PointRoi(x,y);
				pr.setName("p_best");
				ovl.add(pr);
				
				xstr=Double.toString(x);
				ystr=Double.toString(y);
				for (int i=0;i<cell_sort.length;i++){
					if (ROIManipulator2D.isParticleInside(cell_sort[i], best_spot)){
						best_cell=cell_sort[i];
						best_cell.setStrokeColor(Color.yellow);
						break;
					}
				}
			}
		}
		
		
		
		
//		if (cell_sort!=null){
//			best_cell=cell_sort[rndGen.nextInt(cell_sort.length)];
//			
//			best_cell.setStrokeColor(Color.yellow);
//
//			for (int i=0;i<cell_sort.length;i++){
//				cell_sort[i].setName("c"+Integer.toString(i+1));
//				cell_sort[i].setPosition(0, 0, 0);
//				ovl.add(cell_sort[i]);
//			}
//			
//			pts=AH_ROIManipulator.genRandPoints(best_cell, pt_num);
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
//			
//		}
		
		
		if((best_cell!=null)&&(!xstr.equals(""))&&(!ystr.equals(""))){
			ZeissKeys.submitCommandsToMicroscope("trigger1", xstr, ystr, "2",null,null,null,null,"");
		}
		else{
			best_cell=null;
			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable cell is not found");
			outTbl.setBooleanValue(false, 0, "Success");//rec.addRecordToFl(false);
			outTbl.writeRecordOnline("summary_"+Exper_nm+".txt", 0);
		}
	}
	
	private void CleanHighZoomRec()throws Exception{
		outTbl.cleanRecordField(0,"Zoom_X_NUM");
		outTbl.cleanRecordField(0,"Zoom_Y_NUM");
		outTbl.cleanFileRecord(0, ImgType.ZoomStackCFP.colTag, "IMG");
		outTbl.cleanFileRecord(0, ImgType.ZoomStackYFP.colTag, "IMG");
		outTbl.cleanFileRecord(0, ImgType.ZoomStackCFPpre.colTag, "IMG");
		outTbl.cleanFileRecord(0, ImgType.FrapYFP.colTag, "IMG");
		outTbl.cleanFileRecord(0, ImgType.ZoomStackCFPpost.colTag, "IMG");
	}
	
	private void ProcessZoomImg()throws Exception{
		ImagePlus imgCFP=ImageOpenerWithBioformats.openImage(outTbl.getFile(0, "HZ-CFP", "IMG"));
		IJ.run(imgCFP, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		imgCFP.show();
		best_eres=null;
//		this.CleanHighZoomRec();
		outTbl.setNumericValue(pts[counter].getX(), 0, "Zoom_X");// .setStringValue(Double.toString(pts[counter].getX()), "Zoom_X", 0);
		outTbl.setNumericValue(pts[counter].getY(), 0, "Zoom_Y");//.setStringValue(Double.toString(pts[counter].getY()), "Zoom_Y", 0);
		double pixRatio=lPixSz/img.getCalibration().pixelWidth;
		IJ.run(img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		Roi [] good_eres=null;
		Job_ERESSegm.SetParams(1,4,10,5,25,17,254,15);
		good_eres=Job_ERESSegm.SegFiltERES_stack(imgCFP,best_cell,pts[counter].getX(),pts[counter].getY(),pixRatio);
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
		}
		else{
			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
			outTbl.setBooleanValue(false, 0, "Success");//.setSuccess(0, false);//rec.addRecordToFl(false);
			outTbl.writeRecordOnline("summary_"+Exper_nm+".txt", 0);
		}
		counter+=1;
	}
	
	private void RecordSummDatasetSucc()throws Exception{
		//outTbl.setFileApth(0, imgFile, "TR2");//rec.setTR2path(imgFile.getAbsolutePath());
		outTbl.setBooleanValue(true, 0, "Success");//.setSuccess(0, true);//rec.addRecordToFl(true);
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
		Class<?> clazz = JobDistributor_Java_102015_newMacro_cargoFRAPe.class;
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
		pt_num=1;
		IJ.runPlugIn(clazz.getName(),"no dialog");
		//IJ.runPlugIn(clazz.getName(),"");

	}

}
