package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.segment.ParticleSegmentor;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.plugin.ZProjector;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.gui.GenericDialog;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.gui.TextRoi;
import ij.gui.WaitForUserDialog;
import ij.io.DirectoryChooser;
import ij.io.OpenDialog;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.LSMprocessor;
import automic.utils.roi.ROIManipulator2D;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;

public class ERES_SteadyState_Analyzer implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static double tophat_rad=2.0;
	private static double sm_width=0.5;
	private static int min_sz=3;
	private static int low_thr=6500;
	private static double enlarge_fact=2;


	
	private static String quant_pth="C:\\Halavatyi_Work\\temp_data\\steady_state_test\\quant\\";
	private static String cell_nm="Sec23_fixed_7";
	private static String summ_nm="Summary";
	private static final boolean Debug=true;

	private Roi cell_roi=null;
	private Roi back_roi=null;
	
	
	class QuantSummRes{
		private static final String delim="\t";
		
		public String Cell_name;
		public int n_eres;
		public double Total_intens;
		public double ERES_intens; // mean intensity of Golgi obgects in the cell
		public double Cyto_intens;
		
		public QuantSummRes(){
			this.Cell_name=null;
			this.n_eres=-1;
			this.Total_intens=-1;
			this.ERES_intens=-1;
			this.Cyto_intens=-1;
			
		}
		
		private void createGFl(File _sumfl) throws Exception{

			_sumfl.createNewFile();
			BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));

			bufsumfl.write("Cell_name");
			bufsumfl.write(delim);
			bufsumfl.write("ERES_num");
			bufsumfl.write(delim);
			bufsumfl.write("Total_intens");
			bufsumfl.write(delim);
			bufsumfl.write("ERES_intens");
			bufsumfl.write(delim);
			bufsumfl.write("Cyto_intens");

			
			bufsumfl.close();
			
		}
		
		public void addRecordToGFl(File _fl)throws Exception{
		    _fl.setReadable(true);
		    _fl.setWritable(true);
		    if(!_fl.exists())
		    	createGFl(_fl);
		    BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl,true));
			bufsumfl.newLine();

			bufsumfl.write(Cell_name);
			bufsumfl.write(delim);
			bufsumfl.write(Integer.valueOf(n_eres).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(Total_intens).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(ERES_intens).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(Cyto_intens).toString());

			
			bufsumfl.close();
		}
	}
	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		if (arg==""){//initialise with dialog

			GenericDialog gd_start=new GenericDialog("Monitoring startup");
			gd_start.addStringField("cell_Name", cell_nm);
			gd_start.addStringField("summary_Name", summ_nm);

			gd_start.showDialog();
	      	if (gd_start.wasCanceled()){
	      		IJ.showMessage("ERES_SteadyState_Analyzer was aborted by user.");
	      		return;
	      	}
	      	
	      	cell_nm=gd_start.getNextString();
	      	summ_nm=gd_start.getNextString();
			DirectoryChooser.setDefaultDirectory(quant_pth);
			DirectoryChooser dc = new DirectoryChooser ("Set directory for storing quantification results");
			quant_pth = dc.getDirectory();
			if (quant_pth==null){
	      		IJ.showMessage("No folder specified. Abort ERES_SteadyState_Analyzer.");
	      		return;
			}
	   
			IJ.log("Input parameters");
			IJ.log("Cell_name: "+ cell_nm);
			IJ.log("Summary_file_name: "+ summ_nm);
			IJ.log("Output directory: "+ quant_pth);
			IJ.log("*******");
			
			new WaitForUserDialog("Define ROIs").show();
		}
		
		ImagePlus img=IJ.getImage();
		if(img.isHyperStack()){
			IJ.run(img, "Reduce Dimensionality...", "  slices");
			img=IJ.getImage();
		}
		
		RoiManager rm=RoiManager.getInstance();
		if (rm==null){
			IJ.error("ERES_SteadyState_Analyser: No ROI Manager");
			return;
		}
		
		Roi [] rs=rm.getRoisAsArray();
		
		if (rs==null){
			IJ.error("ERES_SteadyState_Analyser: No ROIs in Manager");
			return;
		}
		if (rs.length!=2){
			IJ.error("ERES_SteadyState_Analyser: number of ROIs in Manager is not correct");
			return;
		}
		cell_roi=rs[0];
		back_roi=rs[1];
		
		//perform quantifications
		try{
			QuantERES(img, cell_roi,back_roi);
		}catch (Exception ex){
			String msg=ex.getMessage();
			if (msg==null)
				msg="null";
			IJ.error("Job_CellFlFilt.SelectCellYFP: Exception raised", msg);
		}
		
	}

	private void QuantERES(ImagePlus _img, Roi _croi, Roi _broi)throws Exception{
		QuantSummRes res=new QuantSummRes();
		res.Cell_name=cell_nm;
		ParticleSegmentor ps=new ParticleSegmentor(min_sz);

		IJ.run(_img, "Select None", "");
		
		ZProjector zproj=new ZProjector(_img);////!!!optimise not to create a new projector each time
		zproj.setMethod(ZProjector.MAX_METHOD);
		zproj.doProjection();
		ImagePlus proj_im=zproj.getProjection();
		
		if (Debug)
			proj_im.show();
		ImageProcessor pproc=proj_im.getProcessor();
		pproc.setRoi(_broi);
		double back_intens=pproc.getStatistics().mean;

		IJ.run(proj_im, "Select None", "");
		IJ.run(proj_im, "Subtract...", "value="+back_intens);
		
		pproc.setColor(Color.BLACK);
		pproc.fillOutside(_croi);

		
		if(Debug)
			proj_im.updateAndRepaintWindow();

		proj_im.setRoi(_croi);
		ImageStatistics stat=proj_im.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
		res.Total_intens=stat.area*stat.mean;
		IJ.run(proj_im, "Select None", "");
		
		IJ.run(proj_im,"Gaussian Blur...", "sigma="+sm_width);
		ImagePlus th_im=ps.getTopHatImg(proj_im, tophat_rad);
		if(Debug)
			th_im.show();
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		//IJ.run("Threshold...", "");
		//IJ.setThreshold(th_im, low_thr, th_im.getStatistics().max);
		//IJ.setAutoThreshold(th_im, "Mean dark");
		//new WaitForUserDialog("Check threshold for ERES").show();
		//low_thr=(int)pproc.getMinThreshold();
		ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, low_thr);
		Roi [] sRois=rm.getRoisAsArray();
		
		if (sRois!=null){
			res.n_eres=sRois.length;
			res.ERES_intens=this.getERESTotIntens(proj_im,sRois);
		}else{
			res.n_eres=0;
			res.ERES_intens=0;
		}
		
		res.Cyto_intens=res.Total_intens-res.ERES_intens;
		res.addRecordToGFl(new File(quant_pth,summ_nm+".txt"));
		
		//proj_im.changes=false;
		//proj_im.close();
		th_im.changes=false;
		th_im.close();
				
	}
	
	private double getERESTotIntens (ImagePlus _img,Roi[] _rois) throws Exception{
		double i1,i2,a1,a2;
		ImageStatistics stat;
		//ImageProcessor proc=_img.getProcessor();
		Roi tr=ROIManipulator2D.RoiUnion(_rois);
		_img.setRoi(tr);
		stat=_img.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
		a1=stat.area;
		i1=stat.mean*a1;
		Roi tr2=RoiEnlarger.enlarge(tr, enlarge_fact);
		_img.setRoi(tr2);
		stat=_img.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
		a2=stat.area;
		i2=stat.mean*a2;
		
		
		return i1-(i2-i1)/(a2-a1)*a1;
		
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
		Class<?> clazz = ERES_SteadyState_Analyzer.class;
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
		

		// path to the test image
		int cnum=1;
		String in_pth="Z:\\halavaty\\New\\07022015__ZStacks\\Sec31 life\\st1__multipos_AQ_W"+String.format("%04d", cnum)+"_P0001";
		String in_fnm="st1__multipos_AQ_W"+String.format("%04d", cnum)+"_P0001_T0001.lsm";
		//String r_fnm="rois";
		
		//Roi [] rs=AH_ROIManipulator.flsToRois(in_pth, r_fnm);
		//RoiManager rm=RoiManager.getInstance();
		//if (rm==null)
		//	rm=new RoiManager();
		//else
		//	rm.runCommand("Reset");
		//for (int i=0;i<rs.length;i++){
		//	rs[i].setPosition(0);
		//	rm.addRoi(rs[i]);
		//}
		
		ImagePlus img=null;
		try{
			img=LSMprocessor.openLSM(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		img.show();
		
		// run the plugin
		quant_pth="C:\\Halavatyi_Work\\temp_data\\steady_state_test\\quant\\";
		
		cell_nm="Sec31_test_"+cnum;
		summ_nm="test";
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
