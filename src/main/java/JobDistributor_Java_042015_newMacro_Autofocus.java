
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
import java.util.Random;
import java.util.concurrent.TimeUnit;

import ah.utils.LSMprocessor;
import ah.utils.ROIManipulator;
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


public class JobDistributor_Java_042015_newMacro_Autofocus extends RunJythonOnMonitoredFiles implements PlugIn {
	static class ZeissKeys{
	    // Configurable parameters
		static final String regkey = "SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro";
	    //subkey_changed = "has_changed"
	    static final String subkey_codemic = "codeMic";
	    static final String subkey_codeoia = "codeOia";
	    static final String subkey_filename = "filepath";
	    static final String subkey_xpos = "X";
	    static final String subkey_ypos = "Y";
	    static final String subkey_zpos = "Z";
	    static final String subkey_fcsx = "fcsX";
	    static final String subkey_fcsy = "fcsY";
	    static final String subkey_fcsz = "fcsZ";
	    static final String subkey_roix = "roiX";
	    static final String subkey_roiy = "roiY";
	    static final String subkey_roitype = "roiType";
	    static final String subkey_roiaim = "roiAim";
	    static final String subkey_errormsg = "errorMsg";
	}

	
	private static final String roi_wd="exp_rois";
	private static String pth="";

	private static boolean showDemo=true;
	private static boolean analChange=false;
	private static boolean segGolgi=false;
	private static boolean segERESstack=true;
	private static boolean inOut=false;
	private static boolean repFRAP=false;
	private static int pt_num=1;
	private static int cell_border_size=20;
	
	private String roi_pth=null;


	
	private AutoFRAPTableModel outTbl=null;
	private Overlay ovl=null;
	private int except_cnt=0;

	private Roi [] cell_sort=null;
	private Point2D.Double [] pts=null;
	private int counter=0;
	private ExceptionWriter ewr=null;
	private Roi best_cell=null;
	private ShapeRoi best_cell_in=null;
	private ShapeRoi best_cell_out=null;
	private double lPixSz=0;
	private Roi best_eres=null;
	private Roi rep_eres=null;
	
	private Random rndGen=new Random();
	private final Close_all_forced closer=new Close_all_forced();
	private String Exper_nm=null;
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){

			//create new generic dialog and fill-in settings
			GenericDialog gd_start=new GenericDialog("Monitoring startup");
			gd_start.addCheckbox("Analyse changed files", analChange);
			gd_start.addCheckbox("Show demo", showDemo);
			gd_start.addCheckbox("Segment Golgi", segGolgi);
			gd_start.addCheckbox("Segment ERES from the stack", segERESstack);
			gd_start.addCheckbox("Repetitive FRAP", repFRAP);
			gd_start.addCheckbox("In-out region selection", inOut);
			gd_start.addNumericField("Number of points per cell", pt_num,0);

			gd_start.showDialog();
	      	if (gd_start.wasCanceled()){
	      		IJ.showMessage("Job distributor was aborted by user.");
	      		return;
	      	}
	      	analChange=gd_start.getNextBoolean();
	      	showDemo=gd_start.getNextBoolean();
	      	segGolgi=gd_start.getNextBoolean();
	      	segERESstack=gd_start.getNextBoolean();
	      	repFRAP=gd_start.getNextBoolean();
	      	inOut=gd_start.getNextBoolean();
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
			IJ.log("Segment Golgi: "+ segGolgi);
			IJ.log("Segment ERES from the stack: "+ segERESstack);
			IJ.log("Repetitive FRAP: "+ repFRAP);
			IJ.log("In-out region selection: "+ inOut);
			IJ.log("Number of points per cell: "+ pt_num);
			IJ.log("Root directory: "+ pth);
			IJ.log("*******");
	    //
		
		}
		File roi_ffl=new File(pth,roi_wd);
		//create ROI folder if it does not exist
		if (!roi_ffl.exists()){
			if(!roi_ffl.mkdir()){
				IJ.error("Unable to create directory for ROIs");
				return;
			}
		}
		roi_pth=roi_ffl.getAbsolutePath();
		
		//monitoring
		try{
			//Start monitoring
			IJ.log("Start monitoring");
			this.setWatchpath(pth);
			outTbl=new AutoFRAPTableModel(1,pth);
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

	public JobDistributor_Java_042015_newMacro_Autofocus(){
		super();
	}
	
	public void RunDistributor(File _fl)throws Exception{
		closer.run("");//IJ.run("Close all forced","");
		IJ.freeMemory();
		IJ.log ("Current memory is: " + IJ.currentMemory());

		String fnm=_fl.getName();
		
		boolean needImg;
		if (repFRAP)
			needImg=(fnm.indexOf("DE_1_")>=0)||(fnm.indexOf("DE_2_")>=0)||(fnm.indexOf("DE_3_")>=0)||(fnm.indexOf("_TR1_1_")>=0)||(fnm.indexOf("_TR2_1_")>=0);
		else
			needImg=(fnm.indexOf("DE_1_")>=0)||(fnm.indexOf("DE_2_")>=0)||(fnm.indexOf("DE_3_")>=0)||(fnm.indexOf("_TR1_1_")>=0);
		
		if (fnm.indexOf("_TR2_1_")>=0){//delay for opening bigger file
			TimeUnit.MILLISECONDS.sleep(500);
		}
		
		ImagePlus img=null;
		if (needImg){		
			img=LSMprocessor.OpenLSM(_fl);
			ovl=new Overlay();
		}else{
			ovl=null;
		}
		if (showDemo&&needImg){
			int swd=Toolkit.getDefaultToolkit().getScreenSize().width;
			ImageWindow.setNextLocation(swd-600,120);//get actual size of the screen
			img.show();
		}
		if (fnm.indexOf("DE_1_")>=0){		//what to do with the result of "Autofocus"
			Exper_nm=fnm.substring(0, fnm.indexOf("DE_1_"));
			outTbl.cleanRec(0);
			this.counter=0;
			cell_sort=null;
			best_cell=null;
			best_cell_in=null;
			best_cell_out=null;
			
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
			
			submitCommandsToMicroscope("focus", ""+(img.getWidth()-1)/2.0,"0",""+maxind,"","","","","");
			
		}else if (fnm.indexOf("_DE_2_")>=0){		//what to do with the result of "Acquisition"
			outTbl.setFileApth(0, _fl, "AQ");//rec.setAQpath(_fl.getAbsolutePath());
			cell_sort=Job_FRAPCellSegm.SegmCellsRed_OpenPinh(img, 1);
			if (cell_sort!=null){	
				for (int i=0;i<cell_sort.length;i++){
					cell_sort[i].setStrokeColor(Color.cyan);	
					cell_sort[i].setPosition(0,0,0);
					ovl.add(cell_sort[i]);
				}
			}
		}else if (fnm.indexOf("_DE_3_")>=0){		//what to do with the result of "Alternative acquisition"
			outTbl.setFileApth(0, _fl, "AL");//rec.setALpath(_fl.getAbsolutePath());
			lPixSz=img.getCalibration().pixelWidth;
			if (cell_sort!=null){
				cell_sort=Job_CellFlFilt. SelectCellFluorMaxPr(img, cell_sort,1,30.0);
				if (segGolgi&&(cell_sort!=null))	
					cell_sort=Job_CellFlFilt.SelectCellGld(img, cell_sort,2);
			}
			if (cell_sort!=null){
				best_cell=cell_sort[rndGen.nextInt(cell_sort.length)];
				if (inOut)
					this.getCellInOut();
				
				best_cell.setStrokeColor(Color.yellow);

				for (int i=0;i<cell_sort.length;i++){
					cell_sort[i].setName("c"+Integer.toString(i+1));
					cell_sort[i].setPosition(0, 0, 0);
					ovl.add(cell_sort[i]);
				}
				
				if(inOut)
					pts=ROIManipulator.genRandPoints_InOut(best_cell_in,best_cell_out,pt_num);//AH_ROIManipulator.genRandPoints(best_cell,pt_num);
				else
					pts=ROIManipulator.genRandPoints(best_cell, pt_num);
				String xstr="";
				String ystr="";
				double x;
				double y;
				PointRoi pr;
				for (int i=0;i<pt_num;i++){
					if (i>0){
						xstr+=";";
						ystr+=";";
					}
					x=pts[i].getX();
					y=pts[i].getY();
					xstr+=x;
					ystr+=y;
					pr=new PointRoi(x,y);
					pr.setName("p"+Integer.toString(i+1));
					ovl.add(pr);
				}
				submitCommandsToMicroscope("trigger1", xstr, ystr, "",null,null,null,null,"");
			}
			else{
				best_cell=null;
				submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable cell is not found");
				outTbl.setSuccess(0, false);//rec.addRecordToFl(false);
				outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
			}
			
		}else if (fnm.indexOf("TR1_1_")>=0){		//what to do with the result of "Trigger 1"
			
			best_eres=null;
			outTbl.CleanHighZoomRec(0);
			outTbl.setStringValue(Double.toString(pts[counter].getX()), "Zoom_X", 0);
			outTbl.setStringValue(Double.toString(pts[counter].getY()), "Zoom_Y", 0);
			//rec.setZoomPos(pts[counter].getX(),pts[counter].getY());
			outTbl.setFileApth(0, _fl, "TR1");//rec.setTR1path(_fl.getAbsolutePath());
			//Point2D.Double best_pos=null;//!!!implement=BestERESFinder(img,_demo)
			double pixRatio=lPixSz/img.getCalibration().pixelWidth;
			Roi [] good_eres=null;
			if(segERESstack)
				good_eres=Job_ERESSegm.SegFiltERES_stack(img,best_cell,pts[counter].getX(),pts[counter].getY(),pixRatio);
			else
				good_eres=Job_ERESSegm.SegFiltERES(img,best_cell,pts[counter].getX(),pts[counter].getY(),pixRatio);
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
				submitCommandsToMicroscope("trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleachAnalyse", xroi, yroi,"");
			}
			else{
				submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
				outTbl.setSuccess(0, false);//rec.addRecordToFl(false);
				outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
			}
			counter+=1;
		}else if (fnm.indexOf("TR2_1_")>=0){	//what to do with the result of "Trigger 2"
			outTbl.setFileApth(0, _fl, "TR2");//rec.setTR2path(_fl.getAbsolutePath());
			outTbl.setSuccess(0, true);//rec.addRecordToFl(true);
			outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);

			if (repFRAP){//repetitive FRAP
				int nt=img.getStackSize();
				img.setPosition(nt);
				rep_eres=null;
				//clear fields
				outTbl.setStringValue(AutoFRAPTableModel.NullString, "PathName_TR2", 0);
				outTbl.setStringValue(AutoFRAPTableModel.NullString, "FileName_TR2", 0);
				outTbl.setSuccess(0, false);
				//segment on the last slice
				Roi [] cand_rep;
				cand_rep=Job_ERESSegm.SegFiltERES(img,best_cell,pts[counter-1].getX(),pts[counter-1].getY(),nt);
				if(cand_rep==null){//bleach the same ROI, set success to null
					submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
				}else{//bleach closest ROI, set success to 1
					for (int i=0;i<cand_rep.length;i++){
						cand_rep[i].setStrokeColor(Color.cyan);
						ovl.add(cand_rep[i]);
					}
					ImageProcessor pr=img.getStack().getProcessor(nt);
					rep_eres=ROIManipulator.FindClosestRoi(pr, best_eres,cand_rep);
					rep_eres.setStrokeColor(Color.YELLOW);
					
					pr.setRoi(rep_eres);
					ImageStatistics best_stat=pr.getStatistics();
					double x=best_stat.xCenterOfMass;
					double y=best_stat.yCenterOfMass;
					String xroi=""+x+", "+(x+6);
					String yroi=""+y+", "+(y+6);
					submitCommandsToMicroscope("setRoi",null,null,null,"circle","bleachAnalyse", xroi, yroi,"");
				}
					//find closest ERES to the bleached ERES
					
			}
		}else if (fnm.indexOf("TR2_2_")>=0){//to be used only for repetitive FRAP
			if (repFRAP){
				outTbl.setFileApth(0, _fl, "TR2");
				if(rep_eres==null)
					outTbl.setSuccess(0, false);//rec.addRecordToFl(true);
				else
					outTbl.setSuccess(0, true);
				outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
			}
		}else{							//what to do if unclassified image occurs
			IJ.log("This is unclassified image. Do nothing currently");
		}
		
		if (showDemo&&needImg)	
			img.setOverlay(ovl);
		if (ovl!=null)
			ROIManipulator.svOvlToFl(roi_pth, ROIManipulator.cutExt(fnm), ovl);
	}
	
	
	private void submitCommandsToMicroscope(String _codeM, String _X,String _Y,String _Z,String _roiT,String _roiA,String _roiX,String _roiY,String _errMsg){	
		if(_X!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_xpos, _X );
		if(_Y!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_ypos, _Y);
		if(_Z!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_zpos, _Z);

		if(_roiT!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_roitype,_roiT);
		if(_roiA!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_roiaim,_roiA);

		if(_roiX!=null)	WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_roix,_roiX);
		if(_roiY!=null)	WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_roiy,_roiY);

		if(_errMsg!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_errormsg, _errMsg);
		if(_codeM!=null)WindowsRegistry.writeRegistry("HKCU\\SOFTWARE\\VB and VBA Program Settings\\OnlineImageAnalysis\\macro", ZeissKeys.subkey_codemic, _codeM);
	}
	
	
	@Override
	public void runOnNewFile(File file) {
		try{ //In case something goes wrong monitor does not have to crash. Current acquisition will not be recorded in summary file
			String fpth = file.getCanonicalPath();
			IJ.log("New file: " + fpth);
			if (file.isFile() && fpth.substring(fpth.lastIndexOf(".")).equals(".lsm"))
				RunDistributor(file);
		}
		catch (Exception e){
			IJ.log("Exception rased: "+e.getMessage());
			ewr.addRecord(file.getName(), e.getMessage());
			except_cnt+=1;
			submitCommandsToMicroscope("nothing", "Exception raised in online image analysis",null,null,null,null,null,null,null);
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
		 if (best_cell==null) return;
		 best_cell_in=new ShapeRoi(RoiEnlarger.enlarge(best_cell,-cell_border_size));
		 best_cell_out=new ShapeRoi(best_cell);
		 if (best_cell_in!=null) best_cell_out.not(best_cell_in);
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
		Class<?> clazz = JobDistributor_Java_042015_newMacro_Autofocus.class;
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
