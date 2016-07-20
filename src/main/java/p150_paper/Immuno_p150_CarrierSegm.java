package p150_paper;

//import fiji.threshold.Auto_Local_Threshold;


import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
//import ij.plugin.filter.ParticleAnalyzer;
//import ij.plugin.frame.RoiManager;
//import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import unsorted.AutoFRAPTableModel;
import unsorted.Job_VSVGSegm;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class Immuno_p150_CarrierSegm implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String outSummNmTot;

	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;
	private static String SliceDir="VSVGBackGausImgs";
	private static File SliceDirFl;
	
	private static int chNum=2;
	private static double backSignal=0.059833;
	
	private static double enlarge_rad1=2;
	private static double enlarge_rad2=2;
	private static int minArCyto=10;
	
	private static double sm_width=1;
	
	private File inFl;
	private File outFl;
	private File outFlTot;
	
	AutoFRAPTableModel inTbl;
	AutoFRAPTableModel outTbl;

	private static final String[] OutTbCols={
		"Dataset",
		"MeanCarrIntens",
		"CarrSize",
		"MeanCytoIntens",
		"Success"};

	
	private static Duplicator Dupl=new Duplicator();
//	private static RoiManager rMan;
	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		if (arg==""){//initialise with dialog
		}
		
		//perform quantifications
		try{
			ProcessData();
		}catch (Exception ex){
			String msg=ex.getMessage();
			if(msg==null)
				msg=null;
			IJ.error("Data Processing Raised an expression", msg);
		}
		
	}
	
	private void ProcessData() throws Exception{//expects that all initialisations are done
		inFl=new File(rootpth,inSummNm);
		outFlTot=new File(rootpth,outSummNmTot);
		outFl=new File(rootpth,outSummNm);
		postRoisDirFl=new File(rootpth,postRoisDir);
		SliceDirFl=new File(rootpth,SliceDir);
		if (!SliceDirFl.isDirectory())
			SliceDirFl.mkdir();
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
//		rMan=AH_ROIManipulator.getEmptyRm();

		outTbl=new AutoFRAPTableModel(1,rootpth,OutTbCols);
		outTbl.WriteNew(outFl, false);
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			if(inTbl.getSuccess(i)==1)
				SegmentMeasurePart(i);
			else{
				inTbl.setFileApth(i, new File(""), "TR1");
			}
			//outTbl.AddRecToFl(outFl, 0);
		}
		inTbl.WriteNew(outFlTot, true);
		IJ.log("Plugin finished");
	}
	
	private void SegmentMeasurePart(int _ind)throws Exception{
		ImagePlus inImg=null;
		ImagePlus sliceImg=null;
		int nPart;
		double partIntens;
		String datasetNm=null;
		String datasetNmNew=null;
		Overlay outOvl=null;
		Roi[] segRois=null;
		ImageStatistics stat;
		Roi ringr,totRoi;

		
		datasetNm=inTbl.getStringValue("Dataset", _ind);
		datasetNmNew=datasetNm+"_p";
		inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, "TR2"));
		if (DEBUG)
			inImg.show();
		
		Roi cellRoi=ROIManipulator2D.flsToRois(postRoisDirFl.getAbsolutePath(), datasetNm)[0];
		outOvl=new Overlay(cellRoi);
		//segment and measure CFP particles

		sliceImg=Dupl.run(inImg, chNum, chNum);
		if(DEBUG){
			sliceImg.show();
			IJ.run(sliceImg, "Enhance Contrast...", "saturated=0.5");
		}
		IJ.run(sliceImg, "Subtract...", "value="+backSignal);
		IJ.run(sliceImg, "Gaussian Blur...", "sigma="+sm_width);
		
		File sliceFl=new File(SliceDirFl,datasetNmNew+".tif");
		TIFProcessorImageJ.saveTIFImage(sliceImg, sliceFl, true);
		inTbl.setFileApth(_ind, sliceFl, "TR1");
		
		segRois=Job_VSVGSegm.SegFiltVSVG(sliceImg,cellRoi);
		if(segRois==null){//no particles detected
			inTbl.setStringValue("0", "CarrNum", _ind);
			inTbl.setStringValue("0", "CarrTotIntens", _ind);
		}else{//particles detected
			totRoi=ROIManipulator2D.RoiUnion(segRois);
			nPart=segRois.length;
			//partIntens=getCarrTotIntens(sliceImg,segRois);
			sliceImg.setRoi(totRoi);
			stat=sliceImg.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
			partIntens=stat.mean*stat.area;
			inTbl.setStringValue(Integer.toString(nPart), "CarrNum", _ind);
			inTbl.setStringValue(Double.toString(partIntens), "CarrTotIntens", _ind);
			
			outTbl.setStringValue(datasetNmNew, "Dataset", 0);
			outTbl.setSuccess(0, true);
			
			for(Roi sr:segRois){
				//segRois[j].setPosition(chNum);
				outOvl.add(sr);
				sliceImg.setRoi(sr);
				stat=sliceImg.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
				outTbl.setStringValue(Double.toString(stat.mean), "MeanCarrIntens", 0);
				outTbl.setStringValue(Double.toString(stat.area), "CarrSize", 0);
				ringr=getRingRoi(sr, totRoi,cellRoi);
				sliceImg.setRoi(ringr);
				stat=sliceImg.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
				if (stat.area>minArCyto)
					outTbl.setStringValue(Double.toString(stat.mean), "MeanCytoIntens", 0);
				else 
					outTbl.setStringValue("NA", "MeanCytoIntens", 0);
				outTbl.AddRecToFl(outFl,0);
			}
		}
		//...
		inTbl.setStringValue(datasetNmNew, "Dataset", _ind);
		ROIManipulator2D.svOvlToFl(postRoisDirFl.getAbsolutePath(), datasetNmNew, outOvl);

		sliceImg.changes=false;
		sliceImg.close();
		inImg.changes=false;
		inImg.close();
	}
	
//	private Roi[] SegCarr(ImagePlus _img, Roi _croi)throws Exception{
//		ParticleSegmentor ps=new ParticleSegmentor(min_sz);
//		ImagePlus img2=Dupl.run(_img);
//		IJ.run(img2, "Select None", "");
//		if (DEBUG)
//			img2.show();
//		ImageProcessor pproc=img2.getProcessor();
//
//		IJ.run(img2, "Select None", "");
//		
//		pproc.setColor(Color.BLACK);
//		pproc.fillOutside(_croi);
//
//		if(DEBUG)
//			img2.updateAndRepaintWindow();
//
//		ImagePlus th_im=ps.getTopHatImg(img2, tophat_rad);
//		if(DEBUG)
//			th_im.show();
//		rMan=AH_ROIManipulator.getEmptyRm();
//		IJ.setMinAndMax(th_im,0, 1);
//		IJ.run(th_im, "8-bit", "");
//		ps.SegSliceLocal(th_im, ParticleAnalyzer.SHOW_NONE, true, 10, 0.1);
//		//ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, low_thr);
//		Roi [] sRois=rMan.getRoisAsArray();
//		
//		th_im.changes=false;
//		th_im.close();
//		img2.changes=false;
//		img2.close();
//		
//		return sRois;
//				
//	}
	
//	private double getCarrTotIntens (ImagePlus _img,Roi[] _rois) throws Exception{
//		if(_rois==null) return 0;
//		
//		double i1/*,i2*/,a1/*,a2*/;
//		ImageStatistics stat;
//		//ImageProcessor proc=_img.getProcessor();
//		Roi tr=AH_ROIManipulator.RoiUnion(_rois);
//		if(tr==null) return 0;
//		_img.setRoi(tr);
//		stat=_img.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
//		a1=stat.area;
//		i1=stat.mean*a1;
//		//Roi tr2=RoiEnlarger.enlarge(tr, enlarge_fact);
//		//_img.setRoi(tr2);
//		//stat=_img.getStatistics(ImageStatistics.AREA|ImageStatistics.MEAN);
//		//a2=stat.area;
//		//i2=stat.mean*a2;
//		
//		return i1/*-(i2-i1)/(a2-a1)*a1*/;
//		
//	}
	
	private Roi getRingRoi(Roi _part, Roi _allPart, Roi _cellRoi){
		ShapeRoi r1=new ShapeRoi(RoiEnlarger.enlarge(_part, enlarge_rad1+enlarge_rad2));
		ShapeRoi r2=new ShapeRoi(RoiEnlarger.enlarge(_part, enlarge_rad1));

		r1.not(r2);
		if(_allPart!=null)
			r1.not(new ShapeRoi(_allPart));
		if(_cellRoi!=null)
			r1.and(new ShapeRoi(_cellRoi));
		
		return r1;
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
		Class<?> clazz = Immuno_p150_CarrierSegm.class;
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
		
		// run the plugin
		//rootpth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\30052014_VSVG_fixedCells stacks\\Fixed samples+VSVG--coverslips";
		rootpth="D:\\Alex\\current data\\data_03062015\\30052014_VSVG_fixedCells stacks\\Fixed samples+VSVG--coverslips";
		
		inSummNm="summary_merged_cond_proj_segm_ch1.txt";
		outSummNmTot="summary_merged_cond_proj_segm_ch1_CarrTot.txt";
		outSummNm="summary_merged_cond_proj_segm_ch1_CarrDetail.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
