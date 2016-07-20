package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import process.segment.ParticleSegmentor;

import java.io.File;
import java.io.IOException;
import java.lang.Exception;
//import java.util.Arrays;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ParticleFilterer;
import automic.utils.roi.ROIManipulator2D;

public class Job_VSVGSegm implements PlugIn {
	private static double tophat_rad=10.0;
//	private static double sm_width=1.0;
	private static int min_sz=5;
	private static int max_sz=60;
	private static int Nibl_width=30;
	private static double Nibl_LocThr=1;
	private static double min_MAX_intens=0.05;
	private static double max_MAX_intens=10;
	private static Roi cellRoi=null;

//	private static int low_thr=7;	
	public static boolean Debug=false;
	
	private static final Duplicator Dupl=new Duplicator();
	private static ParticleSegmentor ps=null;
	private static RoiManager rm;
	
	@Override
	public void run(String arg){
		ImagePlus im=IJ.getImage();
		rm=ROIManipulator2D.getEmptyRm();
		
		Roi[] VSVG_rois=null;
		try{
			VSVG_rois=SegFiltVSVG(im,cellRoi);
		}
		catch (Exception ex){
			String msg=ex.getMessage();
			if(msg==null)
				msg="null";
			IJ.error("VSVG carrier segmentation: exception raised", msg);
		}
		
		rm=ROIManipulator2D.getEmptyRm();
		if (VSVG_rois==null){
			IJ.showMessage("No carriers were found");
		}
		else{
			int nr=VSVG_rois.length;
			for (int i=0;i<nr;i++){
				VSVG_rois[i].setName("carrier "+ (i+1));
				rm.addRoi(VSVG_rois[i]);
			}
		}
	}
	
	

	public static Roi[] SegFiltVSVG(ImagePlus _img, Roi _cellRoi) throws Exception{
		//if (_img.getType()!=ImagePlus.GRAY8) throw new Exception("SegVSVG: need 8-bit image");
		if (_img.getNDimensions()!=2) throw new Exception("SegVSVG: stacks are not supported");
		
		if(ps==null)
			ps=new ParticleSegmentor(min_sz);
		
		ImagePlus img2=Dupl.run(_img);
		IJ.run(img2, "Select None", "");
		if (Debug){
			img2.show();
			//IJ.run(img2, "Enhance Contrast...", "saturated=0.5");
		}

		//ImagePlus th_im=ps.getTopHatImg(img2, tophat_rad);
		ImagePlus th_im=ps.getMedianSubtrImg(img2, tophat_rad);
		if(Debug){
			th_im.show();
			//IJ.run(th_im, "Enhance Contrast...", "saturated=0.5");
		}
		rm=ROIManipulator2D.getEmptyRm();

		ps.SegSliceLocal(th_im, ParticleAnalyzer.SHOW_NONE, true, Nibl_width, Nibl_LocThr);
		Roi [] sRois=rm.getRoisAsArray();
		if(Debug)
			th_im.setOverlay(ROIManipulator2D.roisToOverlay(sRois));
		
		if (sRois==null){
			img2.changes=false;
			img2.close();
			th_im.changes=false;
			th_im.close();
			return null;
		}
			
		//now filter particles
		
		ParticleFilterer pf=new ParticleFilterer(th_im.getProcessor(),sRois);
		pf.filterThr(ParticleFilterer.AREA, min_sz, max_sz);
		if(Debug)
			th_im.setOverlay(ROIManipulator2D.roisToOverlay(pf.getPassedRois()));
		pf.filterThr(ParticleFilterer.MAX, min_MAX_intens, max_MAX_intens);
		if(Debug)
			th_im.setOverlay(ROIManipulator2D.roisToOverlay(pf.getPassedRois()));
		if (_cellRoi!=null)
			pf.filterInRoi(_cellRoi);
		if(Debug)
			th_im.setOverlay(ROIManipulator2D.roisToOverlay(pf.getPassedRois()));
		
		sRois=pf.getPassedRois();
		
		th_im.changes=false;
		th_im.close();
		img2.changes=false;
		img2.close();
		
		return sRois;
		
		
		
	}
	
	
	
	
	public static ImagePlus segTStack(ImagePlus _init) throws Exception {
		/**
		 * runs segmentation for the 32-bit images which were previously subjected to background subtraction and smoothing 
		 * 
		 * @param	_init	initial image to segment
		 * @return 	16 bit image stack with particle masks
		 * @throws	IOException if input does not correspond to what is expected. Other exceptions if something goes wrong
		 */
		if ((_init.getType()!=ImagePlus.GRAY32)||(_init.getNDimensions()!=3))
			throw new IOException();

		if(ps==null)
			ps=new ParticleSegmentor(min_sz);
		//ImageStack sinit=_init.getStack();
		int pnum=_init.getStackSize();//sinit.getSize();

		if (Debug)
			_init.show();
		//
		IJ.run(_init, "Select None", "");

		IJ.resetThreshold(_init);
		ImagePlus iseg,th_im;
		ImagePlus imask=null; //temporary image for segmented mask
		ImageStack smask=null;
		smask=new ImageStack(_init.getWidth(),_init.getHeight()); //stack with masks

		IJ.run(_init, "Select None", "");
		IJ.setForegroundColor(0,0,0);
		for (int j=0; j<pnum; j++){
			iseg=Dupl.run(_init, j+1, j+1);//iseg=new ImagePlus("temp for segment",sinit.getProcessor(j+1));
			if (Debug)
				iseg.show();
			
			th_im=ps.getTopHatImg(iseg, tophat_rad);
			if(Debug){
				th_im.show();
			}
			imask=ps.SegSliceLocal(th_im, ParticleAnalyzer.SHOW_ROI_MASKS, false, Nibl_width, Nibl_LocThr);
			
		
			smask.addSlice("timestep "+j,imask.getProcessor());
			iseg.changes=false;
			iseg.close();
			th_im.changes=false;
			th_im.close();
				
			imask.changes=false;
			imask.close();
			
			IJ.log("Segmented slice "+(j+1)+" of "+pnum);
		}
		
		ImagePlus out_im=new ImagePlus("mask stack",smask);
		IJ.resetMinAndMax(out_im);
			
		//if (Arrays.asList(IJ.getLuts()).contains("glasbey")/*Executer.loadLut("glasbey")*/)
		//	IJ.run(out_im, "glasbey", "");
		return out_im;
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
		Class<?> clazz = Job_VSVGSegm.class;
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
		
		//if (Debug)
		//	ImageWindow.setNextLocation((int)Toolkit.getDefaultToolkit().getScreenSize().getWidth()-600,120);

		// path to the test image
		String in_pth="C:\\Users\\halavatyi\\Desktop\\TestVSVGSeg";
		String in_fnm="TryLocThrVSVG.tif";
		String roi_fnm="Ds1";
		ImagePlus img=null;
		try{
			img=TIFProcessorImageJ.openTIFImage(new File(in_pth,in_fnm));
			cellRoi=ROIManipulator2D.flsToRois(in_pth, roi_fnm)[0];
		}catch (Exception ex){
			IJ.error("Can not open test image");
			return;
		}
		img.show();
		Debug=false;
		IJ.runPlugIn(clazz.getName(), "no dialog");

	}

}
