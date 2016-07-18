package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.segment.ParticleSegmentor;

import java.io.File;
import java.lang.Exception;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

import org.apache.commons.io.FileUtils;

import automic.table.TableModel;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ParticleFilterer;
import automic.utils.roi.ROIManipulator2D;


public class Job_ERESSegm_new implements PlugIn {
	private static double tophat_rad=4.0;
	private static double sm_width=1.0;
	private static double min_sz=5.0;//for Sec23      //7.0;//for Sar1
	private static double max_sz=100.0;
	private static double min_intens=30.0;
	private static double max_intens=254.0;

	private static double min_border=10;
	
	
	private static int low_thr=7;//for Sec23;		//40;//for Sar1
	
	public static boolean Debug=false;
	
	
	
	private static final Duplicator Dupl=new Duplicator();
	private static ParticleSegmentor ps=null;
	
	@Override
	public void run(String arg){
		ImagePlus im=IJ.getImage();
		RoiManager rm=RoiManager.getInstance();
		Roi [] oRois=null;
		if (rm!=null){
			oRois=rm.getRoisAsArray();
		}

		
		Roi[] ERES_rois=null;
		try{
			SetParams(1,4,10,5,120,17,254,15);
			ERES_rois=SegFiltERES_stack(im);
			//ERES_rois=SegFiltERES(im,2);
		}
		catch (Exception ex){
			String msg=ex.getMessage();
			if(msg==null)
				msg="null";
			IJ.error("ERES segmentation: exception raised", msg);
		}
		
		rm=ROIManipulator2D.getEmptyRm();
		if (ERES_rois==null){
			IJ.showMessage("No ERES were found");
		}
		else{
			int nr=ERES_rois.length;
			for (int i=0;i<nr;i++){
				ERES_rois[i].setName("ERES "+ (i+1));
				rm.addRoi(ERES_rois[i]);
			}
		}
		if (oRois!=null)
			for (int i=0;i<oRois.length;i++)
				rm.addRoi(oRois[i]);
		int zpos=ERES_rois[0].getPosition();
		im.setZ(zpos);
				
	}
	
	

//	public static Roi [] SegERESNoFilt(ImagePlus _img) throws Exception{
//		if (ps==null)
//			ps=new ParticleSegmentor();
//		IJ.setForegroundColor(255, 255, 255);
//		IJ.setBackgroundColor(0, 0, 0);
//		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
//
//		ImagePlus init=Dupl.run(_img, 1, 1, 1, 1, 1, 1); //keep original image non-modified
//		if (Debug)
//			init.show();
//		IJ.run(init,"Gaussian Blur...", "sigma="+sm_width);
//		ImagePlus th_im=ps.getTopHatImg(init, tophat_rad);
//		if (Debug)
//			th_im.show();
//		RoiManager rm=AH_ROIManipulator.getEmptyRm();		
//		ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, low_thr);
//		Roi [] sRois=rm.getRoisAsArray();
//		
//		if (sRois==null){
//			init.changes=false;
//			init.close();
//			th_im.changes=false;
//			th_im.close();
//			return null;
//		}
//		
//		ParticleFilterer pf=new ParticleFilterer(_img.getProcessor(),sRois);
//		pf.filterThr(ParticleFilterer.AREA, min_sz, max_sz);
//		pf.filterThr(ParticleFilterer.BORDER, min_border, 10*_img.getWidth());
//		pf.filterThr(ParticleFilterer.MAX, min_intens, max_intens);
//		Roi[] fRois1=pf.getPassedRois();
//
//		if (fRois1==null){
//			init.changes=false;
//			init.close();
//			th_im.changes=false;
//			th_im.close();
//			return null;
//		}
//		
//		pf=new ParticleFilterer(th_im.getProcessor(),fRois1);
//		pf.filterThr(ParticleFilterer.MAX, min_intens, max_intens);
//		Roi[] fRois2=pf.getPassedRois();
//
//		init.changes=false;
//		init.close();
//		th_im.changes=false;
//		th_im.close();
//		
//		return fRois2;
//	}
	
	public static void SetParams(double _smWidth,double _th_rad, double _thr, double _min_sz, double _max_sz, double _min_intens, double _max_intens, double _border){
		tophat_rad=_th_rad;
		sm_width=_smWidth;
		min_sz=_min_sz;
		max_sz=_max_sz;
		min_intens=_min_intens;
		max_intens=_max_intens;
		min_border=_border;
		low_thr=(int)_thr;
	}
	
	public static Roi [] SegFiltERES(ImagePlus _img) throws Exception{
		int ndim=_img.getNDimensions();
		int stInd;
		
		switch (ndim){
			case 2:stInd=1; break;
			case 3:stInd=_img.getStackSize()/2+1;break;
			default: throw new Exception("Job_ERESSegm.SegFiltERES:wrong dimension of input image");
		}
		return SegFiltERES(_img,stInd);
	}
	
	public static Roi [] SegFiltERES(ImagePlus _img, int _stInd) throws Exception{
		if(_img.getNDimensions()>3)
			throw new Exception("Job_ERESSegm.SegFiltERES:wrong dimension of input image");
		if (ps==null)
			ps=new ParticleSegmentor();
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);

		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
		ImagePlus init=Dupl.run(_img,_stInd, _stInd); //keep original image non-modified

		if (Debug)
			init.show();
		IJ.run(init,"Gaussian Blur...", "sigma="+sm_width);
		ImagePlus th_im=ps.getTopHatImg(init, tophat_rad);
		if (Debug)
			th_im.show();
		RoiManager rm=ROIManipulator2D.getEmptyRm();		
		ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, low_thr);
		Roi [] sRois=rm.getRoisAsArray();
		
		if (sRois==null){
			init.changes=false;
			init.close();
			th_im.changes=false;
			th_im.close();
			return null;
		}
		
		ParticleFilterer pf=new ParticleFilterer(_img.getStack().getProcessor(_stInd),sRois);
		pf.filterThr(ParticleFilterer.AREA, min_sz, max_sz);
		if(min_border>0.0001)
			pf.filterThr(ParticleFilterer.BORDER, min_border, 10*_img.getWidth());
		pf.filterThr(ParticleFilterer.MAX, min_intens, max_intens);
		Roi[] fRois1=pf.getPassedRois();

		if (fRois1==null){
			init.changes=false;
			init.close();
			th_im.changes=false;
			th_im.close();
			return null;
		}
		
		pf=new ParticleFilterer(th_im.getProcessor(),fRois1);
		pf.filterThr(ParticleFilterer.MAX, min_intens, max_intens);
		Roi[] fRois2=pf.getPassedRois();

		init.changes=false;
		init.close();
		th_im.changes=false;
		th_im.close();
		if(fRois2==null)return null;
		int nr2=fRois2.length;
		if(nr2==0) return null;
		for(int i=0;i<nr2;i++)
			fRois2[i].setPosition(_stInd);
		return fRois2;
	}
	
//	public static Roi [] SegFiltERES(ImagePlus _img, int _stInd, double _thr, double _min_sz, double _max_sz, double _min_intens, double _max_intens, double _border) throws Exception{
//		if(_img.getNDimensions()>3)
//			throw new Exception("Job_ERESSegm.SegFiltERES:wrong dimension of input image");
//		if (ps==null)
//			ps=new ParticleSegmentor();
//		IJ.setForegroundColor(255, 255, 255);
//		IJ.setBackgroundColor(0, 0, 0);
//
//		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration
//		ImagePlus init=Dupl.run(_img,_stInd, _stInd); //keep original image non-modified
//
//		if (Debug)
//			init.show();
//		IJ.run(init,"Gaussian Blur...", "sigma="+sm_width);
//		ImagePlus th_im=ps.getTopHatImg(init, tophat_rad);
//		if (Debug)
//			th_im.show();
//		RoiManager rm=AH_ROIManipulator.getEmptyRm();		
//		ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, _thr);
//		Roi [] sRois=rm.getRoisAsArray();
//		
//		if (sRois==null){
//			init.changes=false;
//			init.close();
//			th_im.changes=false;
//			th_im.close();
//			return null;
//		}
//		
//		ParticleFilterer pf=new ParticleFilterer(_img.getStack().getProcessor(_stInd),sRois);
//		pf.filterThr(ParticleFilterer.AREA, _min_sz, _max_sz);
//		if(_border>0.0001)
//			pf.filterThr(ParticleFilterer.BORDER,_border, 10*_img.getWidth());
//		pf.filterThr(ParticleFilterer.MAX, _min_intens, _max_intens);
//		Roi[] fRois1=pf.getPassedRois();
//
//		if (fRois1==null){
//			init.changes=false;
//			init.close();
//			th_im.changes=false;
//			th_im.close();
//			return null;
//		}
//		
//		pf=new ParticleFilterer(th_im.getProcessor(),fRois1);
//		pf.filterThr(ParticleFilterer.MAX, _min_intens, _max_intens);
//		Roi[] fRois2=pf.getPassedRois();
//
//		init.changes=false;
//		init.close();
//		th_im.changes=false;
//		th_im.close();
//		if(fRois2==null)return null;
//		int nr2=fRois2.length;
//		if(nr2==0) return null;
//		for(int i=0;i<nr2;i++)
//			fRois2[i].setPosition(_stInd);
//		return fRois2;
//	}
	
	public static Roi [] SegFiltERES(ImagePlus _img,Roi _bRoi,double _xZm, double _yZm,double _pixRatio) throws Exception{
		Roi [] cand_rois=SegFiltERES(_img);
		if(cand_rois==null) return null;
		ParticleFilterer pf=new ParticleFilterer(_img.getProcessor(),cand_rois);
		pf.filterInRoi(_bRoi, _xZm, _yZm, _pixRatio);//.filterInRoi(_bRoi,_xZm,_yZm);
		return pf.getPassedRois();
	}

	public static Roi [] SegFiltERES(ImagePlus _img,Roi _bRoi,double _xZm, double _yZm,double _pixRatio, int _stInd) throws Exception{
		Roi [] cand_rois=SegFiltERES(_img,_stInd);
		if(cand_rois==null) return null;
		ParticleFilterer pf=new ParticleFilterer(_img.getProcessor(),cand_rois);
		pf.filterInRoi(_bRoi,_xZm,_yZm, _pixRatio);
		return pf.getPassedRois();
	}

	
	/**
	 * @param _img image should contain stack of slices
	 * @return stack of segmented and filtered ROIs, each ROI contains slice tag
	 * @throws Exception
	 */
	public static Roi [] SegFiltERES_stack(ImagePlus _img) throws Exception{
		// set initial settings
		if (ps==null) ps=new ParticleSegmentor();
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //replace later with proper API function for calibration

		//get image stack, determine index of the central slice
		ImageStack stk=_img.getStack();
		int nz=stk.getSize();
		int ind_cent=(int)Math.round((nz+1)/2.0);
		
		//segment ROIs on the central slice
		ImagePlus im_cent=Dupl.run(_img, 1,1, ind_cent, ind_cent, 1, 1);
		if (Debug)
			im_cent.show();
		IJ.run(im_cent,"Gaussian Blur...", "sigma="+sm_width);
		ImagePlus th_im=ps.getTopHatImg(im_cent, tophat_rad);
		if (Debug)
			th_im.show();
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, low_thr);
		Roi [] sRois=rm.getRoisAsArray();

		im_cent.changes=false;
		im_cent.close();
		
		if (sRois==null){
			th_im.changes=false;
			th_im.close();
			return null;
		}
		
		//filtration of ROIs on the central slice (smoothed)
		ParticleFilterer pf=new ParticleFilterer(stk.getProcessor(ind_cent),sRois);
		pf.filterThr(ParticleFilterer.AREA, min_sz, max_sz,Debug);
		pf.filterThr(ParticleFilterer.BORDER, min_border, 10*_img.getWidth(),Debug);
		pf.filterThr(ParticleFilterer.MAX, min_intens, max_intens,Debug);
		sRois=pf.getPassedRois();
//		im_cent.changes=false;
//		im_cent.close();

		if (sRois==null){
			th_im.changes=false;
			th_im.close();
			return null;
		}
		
		//filtration of ROIs on TopHat image
		pf=new ParticleFilterer(th_im.getProcessor(),sRois);
		pf.filterThr(ParticleFilterer.MAX, min_intens, max_intens);
		sRois=pf.getPassedRois();
		th_im.changes=false;
		th_im.close();
		if(sRois==null)
			return null;
		
		//check focusing of ROIs
		int nr=sRois.length;
		int ind;
		double var,nvar,nvar_max;
		Roi r_test;
		ImageProcessor pr;
		ImageStatistics stat;
		List<Roi> finRois=new ArrayList<Roi>();
		for (int i=0;i<nr;i++){
			r_test=RoiEnlarger.enlarge(sRois[i], 1);
			r_test.setPosition(0);
			nvar_max=0;
			ind=0;
			for (int j=1;j<=nz;j++){
				pr=stk.getProcessor(j);
				pr.setRoi(r_test);
				stat=pr.getStatistics();
				var=stat.stdDev*stat.stdDev;
				nvar=var/stat.mean;
				if (nvar>nvar_max){
					nvar_max=nvar;
					ind=j;
				}
			}
			if ((ind>1)&&(ind<nz)){//do not include particles for which border slices are predicted to be optimal
				sRois[i].setPosition(ind);
				finRois.add(sRois[i]);
			}
		}

		int nfin=finRois.size();
		if (nfin==0) return null;
		return finRois.toArray(new Roi[nfin]);

	}
	
	public static Roi [] SegFiltERES_stack(ImagePlus _img,Roi _bRoi,double _xZm, double _yZm,double _pixRatio) throws Exception{
		Roi [] cand_rois=SegFiltERES_stack(_img);
		if(cand_rois==null) return null;
		ParticleFilterer pf=new ParticleFilterer(_img.getProcessor(),cand_rois);
		pf.filterInRoi(_bRoi,_xZm,_yZm, _pixRatio);
		return pf.getPassedRois();
	}	
	
	
	
	public static void testFile(File _Fl){
		ImagePlus img=null;
		try{
			img=ImageOpenerWithBioformats.openImage(_Fl,true,false);
		}catch (Exception ex){
			IJ.error("Can not open test image");
			return;
		}
			img.show();
			Debug=true;
	}	

	public static void testFilePath(){
		// path to the test image
		String in_pth="C:\\Halavatyi_Work\\temp_data\\Afrap";
		String in_fnm="gr1_TR1_1_W0001_P0024_T0001.lsm";
		testFile(new File (in_pth,in_fnm));
	}
	
	public static void testFileName()throws Exception{
		File targFl=null;
		String[] extensions = {"lsm"};
		String dirPth="C:/tempDat/2colExp/Jan-Feb2016/22012016-AutoFRAP-2col-siRNA";
		String imFnm="gr1_TR1_1_W0001_P0133_T0001.lsm";
		
		Collection<File> files = FileUtils.listFiles(new File(dirPth), extensions,true);
		for (Iterator<File> iterator = files.iterator(); iterator.hasNext();) {
            File fl = (File) iterator.next();
            if (fl.getName().equals(imFnm)){
            	targFl=fl;
            	break;
            }
        }
		
		if(targFl==null)
			IJ.log("TestFile is not found");
		else
			testFile(targFl);
	}
	
	public static void testMicTable()throws Exception{
		final String tblAPth="C:/tempDat/2colExp/22122015-AutoFRAP-2col-siRNA/Analysis Dec2015/summary_gr1_mov_HZRois.txt";
		final String imgTag="HZ.YFP";
		final String fileNm="gr1_TR1_1_W0001_P0001_T0001.lsm";
		
		TableModel tbl=new TableModel(new File(tblAPth));
		final int dind=tbl.getRowIndexByFileName(fileNm, imgTag, "IMG");
		testFile(tbl.getFile(dind, imgTag, "IMG"));
	}
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args)throws Exception{
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = Job_ERESSegm_new.class;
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
		
//		testFilePath();
		testFileName();
//		testMicTable();
		
		Debug=true;
		IJ.runPlugIn(clazz.getName(), "no dialog");
	}

}
