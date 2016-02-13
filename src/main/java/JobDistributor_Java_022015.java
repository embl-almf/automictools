
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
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

public class JobDistributor_Java_022015 implements PlugIn {

	private static final String roi_wd="exp_rois";
	private static String pth="";
	private static boolean showDemo;
	private static boolean analChange;
	private static boolean segGolgi;
	private static boolean segERESstack;
	private static boolean inOut;
	private static int pt_num=8;
	private String roi_pth=null;

	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){

			//create new generic dialog and fill-in settings
			GenericDialog gd_start=new GenericDialog("Monitoring startup");
			gd_start.addCheckbox("Analyse changed files", analChange);
			gd_start.addCheckbox("Show demo", showDemo);
			gd_start.addCheckbox("Segment Golgi", segGolgi);
			gd_start.addCheckbox("Segment ERES from the stack", segERESstack);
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
	      	inOut=gd_start.getNextBoolean();
	      	pt_num=(int)gd_start.getNextNumber();
			DirectoryChooser.setDefaultDirectory(pth);
			DirectoryChooser dc = new DirectoryChooser ("Set root directory for Online Image Analysis");
			pth = dc.getDirectory();
			if (pth==null){
	      		IJ.showMessage("No folder specified. Abort Job distributor.");
	      		return;
			}
	   
	    //
			IJ.log("Input parameters");
			IJ.log("Analyse changed files: "+ analChange);
			IJ.log("Show demo: "+ showDemo);
			IJ.log("Segment Golgi: "+ segGolgi);
			IJ.log("Segment ERES from the stack: "+ segERESstack);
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
			MyMonitor mnt=new MyMonitor(showDemo,analChange,segGolgi,segERESstack,inOut,pt_num);
			mnt.setWatchpath(pth);
			try{
				mnt.startMonitoring();
			}catch (Exception e){
				IJ.log("Unable to start monitoring");
				return;
			}
			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
			mnt.stopMonitor();
			IJ.log("Stop monitoring");
			IJ.log(mnt.getExceptCnt()+" exceptions were raised");
		}catch (Exception e){
			IJ.error("Exception raised when trying to monitor files.\nPlugin will stop");
			return;
		}
	}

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
	
	
	class MyMonitor extends RunJythonOnMonitoredFiles{
		
		private boolean anal_changes;
		private boolean demo;
		private boolean segGolgi;
		private boolean segERESstack;
		private boolean inOut;
		private Overlay ovl;
		private AutoFRAP_record_CellProfiler_Annotation rec=null;
		private int except_cnt=0;
		private int pt_num=0; //number of points per cell
		private Roi [] cell_sort;
		private Point2D.Double [] pts;
		private int counter=0;
		private ExceptionWriter ewr=null;
		private Roi best_cell=null;
		private ShapeRoi best_cell_in=null;
		private ShapeRoi best_cell_out=null;
		private double lPixSz=0;
		private static final int cell_border_size=20;
		
		private Random rndGen=null;
		
		private final Close_all_forced closer=new Close_all_forced();
//		private final ReadWriteWindowsRegistry regWriter=new ReadWriteWindowsRegistry();
		
		public MyMonitor(boolean _demo, boolean _analchanges,boolean _segGolgi,boolean _segERESstack,boolean _inOut, int _ptnum){
			super();
			this.anal_changes=_analchanges;
			this.demo=_demo;
			this.segGolgi=_segGolgi;
			this.segERESstack=_segERESstack;
			this.inOut=_inOut;
			this.rec=null;
			this.except_cnt=0;
			this.pt_num=_ptnum;
			this.pts=null;
			cell_sort=null;
			
			rndGen=new Random();
			
			this.counter=0;
			
		}
		
		public void RunDistributor(File _fl)throws Exception{
			closer.run("");//IJ.run("Close all forced","");
			IJ.freeMemory();
			
			IJ.log ("Current memory is: " + IJ.currentMemory());

			String fnm=_fl.getName();
			boolean needImg=(fnm.indexOf("_AQ_")>=0)||(fnm.indexOf("_AL_")>=0)||(fnm.indexOf("_TR1_")>=0);
			
			ImagePlus img=null;
			if (needImg){		
				img=LSMprocessor.OpenLSM(_fl);
				ovl=new Overlay();
			}else{
				ovl=null;
			}
			if (demo&&needImg){
				int swd=Toolkit.getDefaultToolkit().getScreenSize().width;
				ImageWindow.setNextLocation(swd-600,120);//get actual size of the screen
				img.show();
			}
			if (fnm.indexOf("_AF_")>=0){		//what to do with the result of "Autofocus"
				rec= new AutoFRAP_record_CellProfiler_Annotation(pth);
				this.counter=0;
				cell_sort=null;
				best_cell=null;
				best_cell_in=null;
				best_cell_out=null;
			}else if (fnm.indexOf("_AQ_")>=0){		//what to do with the result of "Acquisition"
				rec.setAQpath(_fl.getAbsolutePath());
				cell_sort=Job_FRAPCellSegm.SegmCellsRed_OpenPinh(img, 1);
				if (cell_sort!=null){	
					for (int i=0;i<cell_sort.length;i++){
						cell_sort[i].setStrokeColor(Color.cyan);	
						cell_sort[i].setPosition(0,0,0);
						ovl.add(cell_sort[i]);
					}
				}
			}else if (fnm.indexOf("_AL_")>=0){		//what to do with the result of "Alternative acquisition"
				rec.setALpath(_fl.getAbsolutePath());
				lPixSz=img.getCalibration().pixelWidth;
				if (cell_sort!=null){
					cell_sort=Job_CellFlFilt.SelectCellYFP(img, cell_sort);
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
					rec.addRecordToFl(false);
				}
				
			}else if (fnm.indexOf("_TR1_")>=0){		//what to do with the result of "Trigger 1"
				rec.CleanHighZoomRec();
				rec.setZoomPos(pts[counter].getX(),pts[counter].getY());
				rec.setTR1path(_fl.getAbsolutePath());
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
					Roi best_eres=good_eres[best_ind];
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
					submitCommandsToMicroscope("trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleach", xroi, yroi,"");
				}
				else{
					submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
					rec.addRecordToFl(false);		
				}
				counter+=1;
			}else if (fnm.indexOf("_TR2_")>=0){	//what to do with the result of "Trigger 2"
				rec.setTR2path(_fl.getAbsolutePath());
				rec.addRecordToFl(true);
			}else{							//what to do if unclassified image occurs
				IJ.log("This is unclassified image. Do nothing currently");
			}
			
			if (demo&&needImg)	
				img.setOverlay(ovl);
			if (ovl!=null)
				ROIManipulator.svOvlToFl(roi_pth, ROIManipulator.cutExt(fnm), ovl);
		}
		
		 private void getCellInOut(){
			 if (best_cell==null) return;
			 best_cell_in=new ShapeRoi(RoiEnlarger.enlarge(best_cell,-cell_border_size));
			 best_cell_out=new ShapeRoi(best_cell);
			 if (best_cell_in!=null) best_cell_out.not(best_cell_in);
		 }
		
		public int getExceptCnt(){
			return except_cnt;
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
			if(this.anal_changes)
				runOnNewFile(file);
		}

		@Override
		public void runOnFileRemove(File file) {}
		
		@Override
	    public void startMonitoring() throws Exception {
			super.startMonitoring();
			ewr=new ExceptionWriter(getWatchpath());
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
		Class<?> clazz = JobDistributor_Java_022015.class;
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
		pt_num=8;
		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
		//this.ProcessData();
		IJ.runPlugIn(clazz.getName(), "no dialog");

	}

}
