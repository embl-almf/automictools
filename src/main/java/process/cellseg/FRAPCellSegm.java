package process.cellseg;

import java.io.File;

import automic.utils.AutoSteps;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.plugin.ZProjector;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;

/**
 * Plugin performing segmentation of cells in automated FRAP experiments
 * @author Aliaksandr Halavatyi
 * Last update: 30.10.2014
 *
 */
public class FRAPCellSegm implements PlugIn{
	//analysis parameters
	public static double sm_width		=5;
	public static double tolerance_up	=5;
	public static double tolerance_up_OpenPinh	=5;
	public static double tolerance_down	=100;
	public static double min_sz_up		=1000;
	public static double min_sz_down	=4000;
	public static double min_sz_down_OpenPinh	=3000;
	public static double fr_thresh_up	=0.4;
	public static double fr_thresh_up_OpenPinh=0.5;
	public static double fr_thresh_down	=0.1;
	public static double fr_thresh_down_OpenPinh=0.25;//=0.1;	
	public static double fr_subtr_up	=0.05;
	public static double fr_subtr_down	=0.05;
	public static double min_range_up	=20;
	public static double min_range_down	=10;
	
	public static boolean Debug=false;

	private static final Duplicator Dupl=new Duplicator();

	private static ImagePlus sm_red=null;
	private static ImagePlus slice_im=null;
	private static ImagePlus msk_slice=null;
	
	private static ZProjector AvProj=new ZProjector();////!!!optimise not to create a new projector each time
	


	@Override
	/**
	 * run work on an active image
	 * segmentation results go to RoiManager
	 */
	public void run(String arg) {
		ImagePlus img=IJ.getImage();
		Roi [] rs=null;
		try{
			rs=SegmCellsRed_Stack(img, 1);
		}catch (Exception ex){
			String msg=ex.getMessage();
			if (msg==null)
				msg="null";
			IJ.error("Job_FRAPCellSegm: Exception raised", msg);
		}
		
		RoiManager rm=RoiManager.getInstance();
		if (rm==null)
			rm=new RoiManager();
		else
			rm.runCommand("Reset");
		if (rs!=null)
			for (int i=0;i<rs.length;i++)
				rm.addRoi(rs[i]);
	}
	
	
	/**
	 * 
	 * @param _img original image. Remains unmodified. Supposed to be 8-bit,have two z-positions and 1 time point
	 * @param chan channel for segmentation
	 * @return list of ROIs containing segmented cells
	 * @throws Exception
	 */
	public static Roi [] SegmCellsRed(ImagePlus _img, int _chan) throws Exception{
		// to do: add steps that can be called by interactive tester
		
		if (_img==null)
			throw new Exception("SegmCellsRed: image is not specified");
		if ((_img.getType()!=ImagePlus.GRAY8)||(_img.getNSlices()!=2)||(_img.getNChannels()<_chan)||(_img.getNFrames()!=1))
			throw new Exception("SegmCellsRed: wrong image format or channel specification");

		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		
		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
		ImagePlus r_im=Dupl.run(_img, _chan, _chan, 1, 2, 1, 1);
		sm_red=AutoSteps.SmoothGaus(r_im,sm_width);
		r_im.changes=false;
		r_im.close();
		IJ.run(sm_red, "Invert", "stack");
		if (Debug)
			sm_red.show();
		
		slice_im=Dupl.run(sm_red,1,1,2,2,1,1);
		if (Debug)
			slice_im.show();
		double f_lev=AutoSteps.getFractCount(slice_im, fr_subtr_up);
		IJ.run(slice_im, "Subtract...", "value="+f_lev);

		if (slice_im.getStatistics().max<min_range_up){
			CloseImages();
			return null;
		}

		
		AutoSteps.SetFractThresh (slice_im, fr_thresh_up);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_up);
		if (Debug)
			msk_slice.show();
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi [] bas_rois=AutoSteps.AnalysePart(_img=msk_slice,min_sz_up,true,false,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		
		if ((bas_rois==null)||(bas_rois.length==0)){
			sm_red.changes=false;sm_red.close();
			return null;
		}
		int n_bas_rois=bas_rois.length;
		
		slice_im=Dupl.run(sm_red,1,1,1,1,1,1);
		if (Debug)
			slice_im.show();
		
		double min_lev=AutoSteps.getFractCount(slice_im, fr_subtr_down); //low_im.getStatistics().min;
		IJ.run(slice_im, "Subtract...", "value="+min_lev);
		if (slice_im.getStatistics().max<min_range_down){
			CloseImages();
			return null;

		}
		
		AutoSteps.SetFractThresh(slice_im,fr_thresh_down);
		
		ImageProcessor low_pr=slice_im.getProcessor();
		low_pr.setColor(255);
		for(int i=0;i<n_bas_rois;i++)
			low_pr.fill(bas_rois[i]);
		AutoSteps.DrawFrame(slice_im,1,255);
		if (Debug)	
			slice_im.updateAndRepaintWindow();

		//AutoSteps.SetFractThresh(low_im,fr_thresh_down);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_down);
		if (Debug)	
			msk_slice.show();	
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi[] cell_rois=AutoSteps.AnalysePart(msk_slice,min_sz_down,false,true,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		sm_red.changes=false;sm_red.close();
		
		if (cell_rois==null) return null;
		
		for (int i=0;i<cell_rois.length;i++){
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], 2);
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], -2);
		}
			
		
		return cell_rois;
	}
	
	/**
	 * 
	 * @param _img original image. Remains unmodified. Supposed to be 8-bit,have two z-positions and 1 time point. Modification of the previous function for the opened pinhole 
	 * @param chan channel for segmentation
	 * @return list of ROIs containing segmented cells
	 * @throws Exception
	 */
	public static Roi [] SegmCellsRed_OpenPinh(ImagePlus _img, int _chan) throws Exception{
		// to do: add steps that can be called by interactive tester
		if (_img==null)
			throw new Exception("SegmCellsRed: image is not specified");
		int nsl=_img.getNSlices();
		if ((_img.getType()!=ImagePlus.GRAY8)/*||(_img.getNSlices()!=2)*/||(_img.getNChannels()<_chan)||(_img.getNFrames()!=1))
			throw new Exception("SegmCellsRed: wrong image format or channel specification");

		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		
		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
		ImagePlus r_im=Dupl.run(_img, _chan, _chan, 1, nsl, 1, 1);
		sm_red=AutoSteps.SmoothGaus(r_im,sm_width);
		r_im.changes=false;
		r_im.close();
		IJ.run(sm_red, "Invert", "stack");
		if (Debug)
			sm_red.show();
		
		slice_im=Dupl.run(sm_red,1,1,nsl,nsl,1,1);
		if (Debug)
			slice_im.show();
		double f_lev=AutoSteps.getFractCount(slice_im, fr_subtr_up);
		IJ.run(slice_im, "Subtract...", "value="+f_lev);

		if (slice_im.getStatistics().max<min_range_up){
			CloseImages();
			return null;
		}

		
		AutoSteps.SetFractThresh (slice_im, fr_thresh_up_OpenPinh);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_up_OpenPinh);
		if (Debug)
			msk_slice.show();
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi [] bas_rois=AutoSteps.AnalysePart(_img=msk_slice,min_sz_up,true,false,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		
		if ((bas_rois==null)||(bas_rois.length==0)){
			sm_red.changes=false;sm_red.close();
			return null;
		}
		int n_bas_rois=bas_rois.length;
		
		//slice_im=Dupl.run(sm_red,1,1,1,1,1,1);
		ZProjector zproj=new ZProjector(sm_red);////!!!optimise not to create a new projector each time
		zproj.setMethod(ZProjector.AVG_METHOD);
		zproj.doProjection();
		slice_im=zproj.getProjection();
		
		if (Debug)
			slice_im.show();
		
		double min_lev=AutoSteps.getFractCount(slice_im, fr_subtr_down); //low_im.getStatistics().min;
		IJ.run(slice_im, "Subtract...", "value="+min_lev);
		if (slice_im.getStatistics().max<min_range_down){
			CloseImages();
			return null;

		}
		
		AutoSteps.SetFractThresh(slice_im,fr_thresh_down_OpenPinh);
		
		ImageProcessor low_pr=slice_im.getProcessor();
		low_pr.setColor(255);
		for(int i=0;i<n_bas_rois;i++)
			low_pr.fill(bas_rois[i]);
		AutoSteps.DrawFrame(slice_im,1,255);
		if (Debug)	
			slice_im.updateAndRepaintWindow();

		//AutoSteps.SetFractThresh(low_im,fr_thresh_down);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_down);
		if (Debug)	
			msk_slice.show();	
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi[] cell_rois=AutoSteps.AnalysePart(msk_slice,min_sz_down_OpenPinh,false,true,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		sm_red.changes=false;sm_red.close();
		
		if (cell_rois==null) return null;
		
		for (int i=0;i<cell_rois.length;i++){
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], 2);
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], -2);
		}
			
		
		return cell_rois;
	}
	
	
	/**
	 * 
	 * @param _img original image. Remains unmodified. Supposed to be 8-bit,have two z-positions and 1 time point. Modification of the previous function for the opened pinhole 
	 * @param chan channel for segmentation
	 * @return list of ROIs containing segmented cells
	 * @throws Exception
	 */
	public static Roi [] SegmCellsRed_Stack(ImagePlus _img, int _chan) throws Exception{
		AvProj.setMethod(ZProjector.AVG_METHOD);
		
		// to do: add steps that can be called by interactive tester
		if (_img==null)
			throw new Exception("SegmCellsRed: image is not specified");
		int nsl=_img.getNSlices();
		if ((_img.getType()!=ImagePlus.GRAY8)||(_img.getNChannels()<_chan)||(_img.getNFrames()!=1))
			throw new Exception("SegmCellsRed: wrong image format or channel specification");

		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		
		ImagePlus r_im=Dupl.run(_img, _chan, _chan, 1, nsl, 1, 1);
		IJ.run(r_im, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
		sm_red=AutoSteps.SmoothMedian(r_im, sm_width);
		IJ.run(sm_red, "Invert", "stack");
		if (Debug)
			sm_red.show();
		
		AvProj.setImage(sm_red);
		AvProj.setStartSlice(nsl-2);
		AvProj.setStopSlice(nsl);
		AvProj.doProjection();
		slice_im=AvProj.getProjection();
		if (Debug)
			slice_im.show();
		double f_lev=AutoSteps.getFractCount(slice_im, fr_subtr_up);
		IJ.run(slice_im, "Subtract...", "value="+f_lev);

		if (slice_im.getStatistics().max<min_range_up){
			CloseImages();
			return null;
		}

		
		AutoSteps.SetFractThresh (slice_im, fr_thresh_up);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_up);
		if (Debug)
			msk_slice.show();
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi [] bas_rois=AutoSteps.AnalysePart(_img=msk_slice,min_sz_up,true,false,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		
		if ((bas_rois==null)||(bas_rois.length==0)){
			sm_red.changes=false;sm_red.close();
			return null;
		}
		int n_bas_rois=bas_rois.length;
		
		AvProj.setImage(sm_red);
		AvProj.setStartSlice(1);
		AvProj.setStopSlice(nsl);
		AvProj.doProjection();
		slice_im=AvProj.getProjection();
		
		if (Debug)
			slice_im.show();
		
		double min_lev=AutoSteps.getFractCount(slice_im, fr_subtr_down); //low_im.getStatistics().min;
		IJ.run(slice_im, "Subtract...", "value="+min_lev);
		if (slice_im.getStatistics().max<min_range_down){
			CloseImages();
			return null;

		}
		
		AutoSteps.SetFractThresh(slice_im,fr_thresh_down);
		
		ImageProcessor low_pr=slice_im.getProcessor();
		low_pr.setColor(255);
		for(int i=0;i<n_bas_rois;i++)
			low_pr.fill(bas_rois[i]);
		AutoSteps.DrawFrame(slice_im,1,255);
		if (Debug)	
			slice_im.updateAndRepaintWindow();

		//AutoSteps.SetFractThresh(low_im,fr_thresh_down);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_down);
		if (Debug)	
			msk_slice.show();	
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi[] cell_rois=AutoSteps.AnalysePart(msk_slice,min_sz_down,false,true,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		sm_red.changes=false;sm_red.close();
		
		if (cell_rois==null) return null;
		
		for (int i=0;i<cell_rois.length;i++){
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], 5);
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], -5);
		}
			
		
		return cell_rois;
	}
	
	public static Roi [] SegmCellsYfp_Stack(ImagePlus _img, int _chan) throws Exception{
		AvProj.setMethod(ZProjector.AVG_METHOD);
		
		// to do: add steps that can be called by interactive tester
		if (_img==null)
			throw new Exception("SegmCellsRed: image is not specified");
		int nsl=_img.getNSlices();
		if ((_img.getType()!=ImagePlus.GRAY8)||(_img.getNChannels()<_chan)||(_img.getNFrames()!=1))
			throw new Exception("SegmCellsRed: wrong image format or channel specification");

		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		
		ImagePlus r_im=Dupl.run(_img, _chan, _chan, 1, nsl, 1, 1);
		IJ.run(r_im, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
		ImagePlus smoothImage=AutoSteps.SmoothMedian(r_im, sm_width);
		//IJ.run(smoothImage, "Invert", "stack");
		if (Debug)
			smoothImage.show();
		
		AvProj.setImage(smoothImage);
		AvProj.setStartSlice(nsl-1);
		AvProj.setStopSlice(nsl);
		AvProj.doProjection();
		slice_im=AvProj.getProjection();
		if (Debug)
			slice_im.show();
		double f_lev=AutoSteps.getFractCount(slice_im, fr_subtr_up);
		IJ.run(slice_im, "Subtract...", "value="+f_lev);

		if (slice_im.getStatistics().max<min_range_up){
			CloseImages();
			return null;
		}

		
		AutoSteps.SetFractThresh (slice_im,0.05 /*fr_thresh_up*/);
		msk_slice=AutoSteps.WaterSegm(slice_im,/*tolerance_up*/15);
		if (Debug)
			msk_slice.show();
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi [] bas_rois=AutoSteps.AnalysePart(_img=msk_slice,min_sz_up,true,false,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		
		if ((bas_rois==null)||(bas_rois.length==0)){
			sm_red.changes=false;sm_red.close();
			return null;
		}
		int n_bas_rois=bas_rois.length;
		
		AvProj.setImage(smoothImage);
		AvProj.setStartSlice(1);
		AvProj.setStopSlice(nsl);
		AvProj.doProjection();
		slice_im=AvProj.getProjection();
		
		if (Debug)
			slice_im.show();
		
		double min_lev=AutoSteps.getFractCount(slice_im, fr_subtr_down); //low_im.getStatistics().min;
		IJ.run(slice_im, "Subtract...", "value="+min_lev);
		if (slice_im.getStatistics().max<min_range_down){
			CloseImages();
			return null;

		}
		
		AutoSteps.SetFractThresh(slice_im,/*fr_thresh_down*/0.05);
		
		ImageProcessor low_pr=slice_im.getProcessor();
		low_pr.setColor(255);
		for(int i=0;i<n_bas_rois;i++)
			low_pr.fill(bas_rois[i]);
		AutoSteps.DrawFrame(slice_im,1,255);
		if (Debug)	
			slice_im.updateAndRepaintWindow();

		//AutoSteps.SetFractThresh(low_im,fr_thresh_down);
		msk_slice=AutoSteps.WaterSegm(slice_im,tolerance_down);
		if (Debug)	
			msk_slice.show();	
		AutoSteps.SetLowThresh(msk_slice, 125);//find out why it is required. why binary images considered to be inverted
		Roi[] cell_rois=AutoSteps.AnalysePart(msk_slice,min_sz_down,false,true,0,1);
		
		slice_im.changes=false;slice_im.close();
		msk_slice.changes=false;msk_slice.close();
		smoothImage.changes=false;smoothImage.close();
		
		if (cell_rois==null) return null;
		
		for (int i=0;i<cell_rois.length;i++){
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], 5);
			cell_rois[i]=RoiEnlarger.enlarge(cell_rois[i], -5);
		}
			
		
		return cell_rois;
	}

	
	private static void CloseImages(){
		if (slice_im!=null){
			slice_im.changes=false;
			slice_im.close();
			slice_im=null;
		}
		if (msk_slice!=null){
			msk_slice.changes=false;
			msk_slice.close();
			msk_slice=null;
		}

		if (sm_red!=null){
			sm_red.changes=false;
			sm_red.close();
			sm_red=null;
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
		Class<?> clazz = FRAPCellSegm.class;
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
		String root_pth="C:/tempDat/temp_to_delete/20180124__AutoFRAP__Sec31__test";
		String exp_name="gr2";
		int wnum=1;
		int pnum=3;

		String tag1="_W"+String.format("%04d", wnum);
		String tag2=tag1+"_P"+String.format("%04d", pnum);
		String in_pth=root_pth+"\\"+/*exp_name+"_DE"+tag1+"\\"+*/exp_name+"_DE"+tag2;
		String in_fnm=exp_name+"_DE_2"+tag2+"_T0001.lsm";
		ImagePlus img=null;
		try{
			img=ImageOpenerWithBioformats.openImage(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		Debug=true;
		img.show();
		//this.ProcessData();
		IJ.runPlugIn(clazz.getName(), "");

	}
}
