package process.cellseg;

import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ParticleFilterer;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.ZProjector;
import ij.plugin.frame.RoiManager;

/**
 * Plugin performing segmentation of cells in automated FRAP experiments
 * @author Aliaksandr Halavatyi
 * Last update: 21.01.2015
 *
 */
public class CellFlFilt implements PlugIn{

	private static final Duplicator Dupl=new Duplicator();

	public static double sm_width=1;
	public static double min_YFP_range=100;
	public static int max_n_Gfragm=7;
	public static double min_Gld_range=30;
	
	private static ZProjector MaxPr=null;
	
	private static Overlay resOvl;
	private static Roi[] golgiRois;
	
	
	@Override
	/**
	 * run work on an active image
	 * segmentation results go to RoiManager
	 */
	public void run(String arg) {
		ImagePlus img=IJ.getImage();
		RoiManager rm=RoiManager.getInstance();
		if (rm==null){
			IJ.error("Job_CellFlFilt: No ROI Manager");
			return;
		}
		
		Roi [] rs=rm.getRoisAsArray();
		
		if (rs==null){
			IJ.error("Job_CellFlFilt: No ROIs in Manager");
			return;
		}
		for (int i=0;i<rs.length;i++)
			rs[i].setStrokeColor(Color.RED);
		
		
		//make selection based on YFP intensity
		Roi [] rs_sel_YFP=null;
		try{
			rs_sel_YFP=SelectCellYFP(img, rs);
		}catch (Exception ex){
			String msg=ex.getMessage();
			if (msg==null)
				msg="null";
			IJ.error("Job_CellFlFilt.SelectCellYFP: Exception raised", msg);
		}
		if (rs_sel_YFP!=null){
			for (int i=0;i<rs_sel_YFP.length;i++)
				rs_sel_YFP[i].setStrokeColor(Color.YELLOW);
		
			//make selection based on Golgi channel
			Roi [] rs_sel_Gld=null;
			try{
				rs_sel_Gld=SelectCellGld(img, rs,2);
			}catch (Exception ex){
				String msg=ex.getMessage();
				if (msg==null)
					msg="null";
				IJ.error("Job_CellFlFilt.SelectCellGld: Exception raised", msg);
			}
			if (rs_sel_Gld!=null){
				for (int i=0;i<rs_sel_Gld.length;i++)
					rs_sel_Gld[i].setStrokeColor(Color.GREEN);
			}
		}
		
		rm.runCommand("Reset");
		for (int i=0;i<rs.length;i++)
			rm.addRoi(rs[i]);
		
	}
	
	public static Roi [] SelectCellYFP(ImagePlus _img, Roi [] _RawRois)throws Exception{
		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
		ImagePlus img_YFP=Dupl.run(_img, 1, 1, 1, 1, 1, 1);
		IJ.run(img_YFP, "Select None", "");
		IJ.run(img_YFP,"Gaussian Blur...", "sigma="+sm_width+" stack");//IJ.run is used as an example here. Can be any other command or list of commands

		ParticleFilterer pf=new ParticleFilterer(img_YFP.getProcessor(),_RawRois);
		pf.filterThr(ParticleFilterer.RANGE, min_YFP_range, 255);
		pf.filterThr(ParticleFilterer.MAX, min_YFP_range, 254);
		img_YFP.changes=false;
		img_YFP.close();
		return pf.getPassedRois();
	}
	
	public static Roi [] SelectCellFluorMaxPr(ImagePlus _img, Roi [] _RawRois,int _chNum, double _min_fl_range)throws Exception{
		if(MaxPr==null){
			MaxPr=new ZProjector();
			MaxPr.setMethod(ZProjector.MAX_METHOD);
		}
		IJ.run(_img, "Select None", "");
		ImagePlus img_test=Dupl.run(_img, _chNum, _chNum, 1, _img.getNSlices(), 1, 1);
		IJ.run(img_test,"Gaussian Blur...", "sigma="+sm_width+" stack");
		MaxPr.setImage(_img);
		MaxPr.doProjection();
		ImagePlus max_img=MaxPr.getProjection();
		ParticleFilterer pf=new ParticleFilterer(max_img.getProcessor(),_RawRois);
		pf.filterThr(ParticleFilterer.RANGE, _min_fl_range, 255);
		pf.filterThr(ParticleFilterer.MAX, _min_fl_range, 255);
		return pf.getPassedRois();
	}
	
	public static Roi [] SelectCellGld(ImagePlus _img, Roi [] _RawRois,int _chNum)throws Exception{
		resOvl=new Overlay();
		if(MaxPr==null){
			MaxPr=new ZProjector();
			MaxPr.setMethod(ZProjector.MAX_METHOD);
		}
		
		
		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration

		//make selection based on intensities in Golgi channel
		ImagePlus img_Gld=Dupl.run(_img, _chNum, _chNum, 1, _img.getNSlices(), 1,1);
		IJ.run(img_Gld, "Select None", "");
		MaxPr.setImage(img_Gld);
		MaxPr.doProjection();
		img_Gld=MaxPr.getProjection();
		IJ.run(img_Gld,"Gaussian Blur...", "sigma="+sm_width+" stack");//IJ.run is used as an example here. Can be any other command or list of commands

		ParticleFilterer pf=new ParticleFilterer(img_Gld.getProcessor(),_RawRois);
		pf.filterThr(ParticleFilterer.RANGE, min_Gld_range, 255);
		//img_Gld.changes=false;
		//img_Gld.close();
		Roi[] sel1=pf.getPassedRois();
		if (sel1==null) return null;
		int n1=sel1.length;
		if (n1==0) return null;
		
		// now make selections based on counts of Golgi fragments
		List<Roi> lsel2=new ArrayList<Roi>();
		Roi [] gldRois;
		//Roi gldTot;
		int nGld;
		//double cell_area,gld_area;
		for (int icell=0;icell<n1;icell++){
			gldRois=GolgiSegm.SegGolgi(img_Gld, sel1[icell], 1, 1);
			if (gldRois==null)
				continue;
			//gldTot=AH_ROIManipulator.RoiUnion(gldRois);

			ROIManipulator2D.addRoisToOvl(resOvl, gldRois);
			nGld=gldRois.length;
			if((nGld>0)&&(nGld<=max_n_Gfragm))
				lsel2.add(sel1[icell]);
		}
		int n2=lsel2.size();
		if (n2==0) return null;
		
		return lsel2.toArray(new Roi[n2]);
	}
	
	public static Overlay getOverlay(){
		return resOvl;
	}

	public static Roi[] getGolgiRois(){
		return golgiRois;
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
		Class<?> clazz = CellFlFilt.class;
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
		String in_pth="C:\\Halavatyi_Work\\temp_data\\Afrap";
		String in_fnm="tst5_AL_W0001_P0006_T0001.lsm";
		String r_pth="C:\\Halavatyi_Work\\temp_data\\Afrap\\exp_rois";
		String r_fnm="tst5_AQ_W0001_P0006_T0001";
		
		Roi [] rs=null;
		try{
			rs=ROIManipulator2D.flsToRois(r_pth, r_fnm);
		}catch (Exception ex){
			Utils.generateErrorMessage("Job_CellFlFilt.main", ex);
			return;
		}
		
		RoiManager rm=RoiManager.getInstance();
		if (rm==null)
			rm=new RoiManager();
		else
			rm.runCommand("Reset");
		for (int i=0;i<rs.length;i++){
			rs[i].setPosition(0);
			rm.addRoi(rs[i]);
		}
		
		ImagePlus img=null;
		try{
			img=ImageOpenerWithBioformats.openImage(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		img.show();
		//this.ProcessData();
		//new WaitForUserDialog("Select ROIs to filter").show();
		IJ.runPlugIn(clazz.getName(), "");

	}
}
