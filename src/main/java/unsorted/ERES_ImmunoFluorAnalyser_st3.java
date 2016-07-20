package unsorted;

import fiji.threshold.Auto_Local_Threshold;


import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.segment.ParticleSegmentor;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class ERES_ImmunoFluorAnalyser_st3 implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;
	
	private static double enlarge_fact=2;
	private static double tophat_rad=2.0;
	private static double sm_width=0.5;
	private static int min_sz=3;
	private static int low_thr=6500;
	
	private static int back_A647=1735;
	private static int back_A568=3248;

	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	
	private static Duplicator Dupl=new Duplicator();
	private static RoiManager rMan;
	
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
		outFl=new File(rootpth,outSummNm);
		postRoisDirFl=new File(rootpth,postRoisDir);
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
		rMan=ROIManipulator2D.getEmptyRm();
		//to debug only
		//	ndat=10;
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			if(inTbl.getSuccess(i)==1)
				SegmentMeasurePart(i);
			//outTbl.AddRecToFl(outFl, 0);
		}
		inTbl.WriteNew(outFl, true);
		IJ.log("Plugin finished");
	}
	
	private void SegmentMeasurePart(int _ind)throws Exception{
		ImagePlus inImg=null;
		ImagePlus sliceImg=null;
		int nPart;
		double partIntens;
		String datasetNm=null;
		Overlay outOvl=null;
		Roi[] segRois=null;
		int chNum;

		
		datasetNm=inTbl.getStringValue("Dataset", _ind);
		inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, "TR1"));
		if (DEBUG)
			inImg.show();
		
		Roi cellRoi=ROIManipulator2D.flsToRois(postRoisDirFl.getAbsolutePath(), datasetNm)[0];
		outOvl=new Overlay(cellRoi);
		//segment and measure A647 particles
		chNum=2;
		sliceImg=Dupl.run(inImg, chNum, chNum);
		if(DEBUG)
			sliceImg.show();
		segRois=SegERES(sliceImg,cellRoi,back_A647);
		if(segRois==null){//no particles detected
			inTbl.setStringValue("0", "nPart_A647", _ind);
			inTbl.setStringValue("0", "Part_intensity_A647", _ind);
		}else{//particles detected
			nPart=segRois.length;
			partIntens=getERESTotIntens(sliceImg,segRois);
			inTbl.setStringValue(Integer.toString(nPart), "nPart_A647", _ind);
			inTbl.setStringValue(Double.toString(partIntens), "Part_intensity_A647", _ind);
			for(int j=0;j<nPart;j++){
				segRois[j].setPosition(chNum);
				outOvl.add(segRois[j]);
			}
				
		}
		sliceImg.changes=false;
		sliceImg.close();
		//segment and measure A568 particles
		chNum=3;
		sliceImg=Dupl.run(inImg, chNum, chNum);
		if(DEBUG)
			sliceImg.show();
		segRois=SegERES(sliceImg,cellRoi,back_A568);
		if(segRois==null){//no particles detected
			inTbl.setStringValue("0", "nPart_A568", _ind);
			inTbl.setStringValue("0", "Part_intensity_A568", _ind);
		}else{//particles detected
			nPart=segRois.length;
			partIntens=getERESTotIntens(sliceImg,segRois);
			inTbl.setStringValue(Integer.toString(nPart), "nPart_A568", _ind);
			inTbl.setStringValue(Double.toString(partIntens), "Part_intensity_A568", _ind);
			for(int j=0;j<nPart;j++){
				segRois[j].setPosition(chNum);
				outOvl.add(segRois[j]);
			}
		}
		sliceImg.changes=false;
		sliceImg.close();
		
		//...
		datasetNm=datasetNm+"_p";
		inTbl.setStringValue(datasetNm, "Dataset", _ind);
		ROIManipulator2D.svOvlToFl(postRoisDirFl.getAbsolutePath(), datasetNm, outOvl);
		
		inImg.changes=false;
		inImg.close();
		
		
	}
	
	private Roi[] SegERES(ImagePlus _img, Roi _croi,int _back_val)throws Exception{
		ParticleSegmentor ps=new ParticleSegmentor(min_sz);
		ImagePlus img2=Dupl.run(_img);
		IJ.run(img2, "Select None", "");
		if (DEBUG)
			img2.show();
		ImageProcessor pproc=img2.getProcessor();

		IJ.run(img2, "Select None", "");
		IJ.run(img2, "Subtract...", "value="+_back_val);

		IJ.run(img2,"Gaussian Blur...", "sigma="+sm_width);
		
		pproc.setColor(Color.BLACK);
		pproc.fillOutside(_croi);

		if(DEBUG)
			img2.updateAndRepaintWindow();

		ImagePlus th_im=ps.getTopHatImg(img2, tophat_rad);
		if(DEBUG)
			th_im.show();
		IJ.setMinAndMax(th_im,0, 65535);
		IJ.run(th_im, "8-bit", "");
		rMan=ROIManipulator2D.getEmptyRm();
		//ps.SegSliceThreshold(th_im, ParticleAnalyzer.SHOW_NONE, true, low_thr);
		ps.SegSliceLocal(th_im, ParticleAnalyzer.SHOW_NONE, true, 10, 1);
		Roi [] sRois=rMan.getRoisAsArray();
		
		th_im.changes=false;
		th_im.close();
		img2.changes=false;
		img2.close();
		
		return sRois;
				
	}
	
	private double getERESTotIntens (ImagePlus _img,Roi[] _rois) throws Exception{
		if(_rois==null) return 0;
		
		double i1,i2,a1,a2;
		ImageStatistics stat;
		//ImageProcessor proc=_img.getProcessor();
		Roi tr=ROIManipulator2D.RoiUnion(_rois);
		if(tr==null) return 0;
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
		Class<?> clazz = ERES_ImmunoFluorAnalyser_st3.class;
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
		rootpth="C:\\Halavatyi_Work\\temp_data\\17022015__STC1 overexpression__";
		
		inSummNm="summary_analysis2_filtered_all.txt";
		outSummNm="summary_analysis2_filtered_all_part.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
