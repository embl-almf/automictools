package p150_paper;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.segment.ParticleSegmentor;
import ij.plugin.PlugIn;

import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.gui.GenericDialog;
import ij.gui.Roi;

import ij.gui.TextRoi;
import ij.gui.WaitForUserDialog;
import ij.io.DirectoryChooser;


import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;

public class VSVG_count_carriers implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static double tophat_rad=1.5;
	private static double sm_width=0.5;
	private static int min_sz=3;
	private static int low_thr=6;


	
	private static String quant_pth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\28052015_VSVG_timecourse_siRNAs\\Quant car rnum\\";
//	private static String cell_nm="DS2--L--001";
	private static String summ_nm="Summary";
	private static final boolean Debug=true;

	private Roi cell_roi=null;

	
	
	class QuantSummRes{
		private static final String delim="\t";
		
		public String Cell_name;
		public int n_carr;
		public double CellArea;
		
		public QuantSummRes(){
			this.Cell_name=null;
			this.n_carr=-1;
			this.CellArea=-1;
			
		}
		
		private void createGFl(File _sumfl) throws Exception{

			_sumfl.createNewFile();
			BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));

			bufsumfl.write("Cell_name");
			bufsumfl.write(delim);
			bufsumfl.write("Carr_num");
			bufsumfl.write(delim);
			bufsumfl.write("Cell_area");

			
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
			bufsumfl.write(Integer.valueOf(n_carr).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(CellArea).toString());
			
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
			//gd_start.addStringField("cell_Name", cell_nm);
			gd_start.addStringField("summary_Name", summ_nm);

			gd_start.showDialog();
	      	if (gd_start.wasCanceled()){
	      		IJ.showMessage("ERES_SteadyState_Analyzer was aborted by user.");
	      		return;
	      	}
	      	
	      	//cell_nm=gd_start.getNextString();
	      	summ_nm=gd_start.getNextString();
			DirectoryChooser.setDefaultDirectory(quant_pth);
			DirectoryChooser dc = new DirectoryChooser ("Set directory for storing quantification results");
			quant_pth = dc.getDirectory();
			if (quant_pth==null){
	      		IJ.showMessage("No folder specified. Abort ERES_SteadyState_Analyzer.");
	      		return;
			}
	   
			IJ.log("Input parameters");
			//IJ.log("Cell_name: "+ cell_nm);
			IJ.log("Summary_file_name: "+ summ_nm);
			IJ.log("Output directory: "+ quant_pth);
			IJ.log("*******");
			
			
		}
		
		ImagePlus img=IJ.getImage();
		

		
		//!!!change for other acquisitions
		IJ.run(img, "Set Scale...", "distance=7.5879 known=1 pixel=1 unit=micron global");
		
		new WaitForUserDialog("Define ROIs").show();
		
		RoiManager rm=RoiManager.getInstance();
		if (rm==null){
			IJ.error("VSVG_count_carriers: No ROI Manager");
			return;
		}
		
		Roi [] rs=rm.getRoisAsArray();
		
		if (rs==null){
			IJ.error("VSVG_count_carriers: No ROIs in Manager");
			return;
		}
		if (rs.length!=1){
			IJ.error("VSVG_count_carriers: number of ROIs in Manager is not correct");
			return;
		}
		cell_roi=rs[0];
		
		//perform quantifications
		try{
			CountCarr(img, cell_roi);
		}catch (Exception ex){
			String msg=ex.getMessage();
			if (msg==null)
				msg="null";
			IJ.error("VSVG_count_carriers: Exception raised", msg);
		}
		
	}

	private void CountCarr(ImagePlus _img, Roi _croi)throws Exception{
		QuantSummRes res=new QuantSummRes();
		res.Cell_name=_img.getTitle();
		ParticleSegmentor ps=new ParticleSegmentor(min_sz);

		IJ.run(_img, "Select None", "");
		
		if (Debug)
			_img.show();
		ImageProcessor pproc=_img.getProcessor();

		IJ.run(_img, "Select None", "");
		
		pproc.setColor(Color.BLACK);
		pproc.fillOutside(_croi);

		
		if(Debug)
			_img.updateAndRepaintWindow();

		_img.setRoi(_croi);
		ImageStatistics stat=_img.getStatistics(ImageStatistics.AREA);
		res.CellArea=stat.area;
		IJ.run(_img, "Select None", "");
		
		IJ.run(_img,"Gaussian Blur...", "sigma="+sm_width);
		ImagePlus th_im=ps.getTopHatImg(_img, tophat_rad);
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
			res.n_carr=sRois.length;
		}else{
			res.n_carr=0;
		}
		
		res.addRecordToGFl(new File(quant_pth,summ_nm+".txt"));
		
		//proj_im.changes=false;
		//proj_im.close();
		th_im.changes=false;
		th_im.close();
				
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
		Class<?> clazz = VSVG_count_carriers.class;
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
		String in_pth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\28052015_VSVG_timecourse_siRNAs\\Quant car rnum\\";
		String in_fnm="DS19--74--015.tif";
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
			img=TIFProcessorImageJ.openTIFImage(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		img.show();
		
		// run the plugin
		quant_pth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\28052015_VSVG_timecourse_siRNAs\\Quant car rnum\\";
		
		//cell_nm="DS2--L--001";
		summ_nm="summary1 - wholecell";
		
		IJ.runPlugIn(clazz.getName(), "no dialog");
	}
}
