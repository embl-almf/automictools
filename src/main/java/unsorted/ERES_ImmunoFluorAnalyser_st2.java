package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.plugin.HyperStackConverter;
import ij.plugin.PlugIn;
import ij.plugin.RGBStackConverter;
import ij.plugin.ZProjector;
import ij.plugin.filter.MaximumFinder;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.segment.ParticleSegmentor;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.FileUtils;
import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class ERES_ImmunoFluorAnalyser_st2 implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	private static int nucIndMin=2;
	private static int nucIndMax=5;
	private static double nucSmoothRad=5;
	private static int nucMinSize=3000;
	private static int nucThresh=3000;
	private static final int segChan=3;
	
	private static double back_A647=1735;
	private static double back_A568=3248;
	private static double back_YFP=2302;
	private static double pos_YFP_thr=1000;
	
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String postImgDir="TR2 Images";
	private static File postImgDirFl=null;
	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;
	private static String expRoisDir="exp_rois";
	private static File expRoisDirFl=null;

	private static final String[] CondNms={
		"RUFY3",
		"YFP",
		"KHK",
		"STC1",
		"KHK",
		"STC1",
		"RUFY3",
		"YFP",
	};
	
	private static final String[] OutCols={
		"Condition",
		"Dataset",
		"PathName_AQ",
		"FileName_AQ",
		"PathName_AL",
		"FileName_AL",
		"PathName_TR1",
		"FileName_TR1",
		"PathName_TR2",
		"FileName_TR2",
		"Cell_area",
		"YFP_positive",
		"Integr_intensity_A647",
		"Integr_intensity_A568",
		"Integr_intensity_YFP",
		"nPart_A647",
		"nPart_A568",
		"Part_intensity_A647",
		"Part_intensity_A568",
		"Success"};
	
	
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	AutoFRAPTableModel outTbl;
	private int outDataCnt;
	
	private static Duplicator Dupl=new Duplicator();
	private static ZProjector MaxProj;
	private static RoiManager rMan;
	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		MaxProj=new ZProjector();
		MaxProj.setMethod(ZProjector.AVG_METHOD);
		
		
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
		postImgDirFl=new File(rootpth,postImgDir);
		if(!postImgDirFl.isDirectory())
			postImgDirFl.mkdir();
		postRoisDirFl=new File(rootpth,postRoisDir);
		expRoisDirFl=new File(rootpth,expRoisDir);

		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
		rMan=ROIManipulator2D.getEmptyRm();
		//to debug only
		//	ndat=10;
		
		
		outTbl=new AutoFRAPTableModel(1,rootpth, OutCols);
		if (!outFl.exists())
			outTbl.WriteNew(outFl, false);
		outDataCnt=0;
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			outTbl.cleanRec(0);
			SegmentMeasureCells(i);
			//outTbl.AddRecToFl(outFl, 0);
		}
		IJ.log("Plugin finished");
	}

	private ImagePlus createTR2Im(ImagePlus _im1){
		if(_im1==null)return null;
		ImagePlus im=Dupl.run(_im1);
		if (DEBUG)
			im.show();
		im.setPosition(3);
		IJ.run(im, "Delete Slice", "");
		IJ.setMinAndMax(im, 0, 65535);
		IJ.run(im, "8-bit", "");
		
		ImagePlus res = HyperStackConverter.toHyperStack(im, 3, 1, 1, "default", "Composite");
		if (DEBUG)
			res.show();
		res.setC(1);
		IJ.run(res, "Blue", "");
		res.setC(2);
		IJ.run(res, "Red", "");
		res.setC(3);
		IJ.run(res, "Green", "");
		RGBStackConverter.convertToRGB(res);
		if (DEBUG)
			res.updateAndRepaintWindow();
		im.changes=false;
		im.close();
		return res;
	}
	
	private void SegmentMeasureCells(int _ind)throws Exception{
		ImagePlus inImg=null;
		ImagePlus segImg=null;
		ImagePlus cellMaskImg=null;
		ImagePlus tr2Im=null;
		int nCells;
		
		
		//outTbl.setFileApth(0, inTbl.getFile(_ind, "AQ"), "AQ");
		//outTbl.setFileApth(0, inTbl.getFile(_ind, "AL"), "AL");
		outTbl.setFileApth(0, inTbl.getFile(_ind, "TR1"), "TR1");
		String inRoiFnm=FileUtils.cutExtension(outTbl.getFileName(0, "TR1"));
		int wnum=Utils.getNumTag(inRoiFnm, 'W');
		outTbl.setStringValue(CondNms[wnum-1], "Condition", 0);
		//create and write TR2 image
		inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, "TR1"));
		tr2Im=createTR2Im(inImg);
		String t2FileNm=outTbl.getFileName(0, "TR1").replace("TR1", "TR2");
		File t2Fl=new File(postImgDirFl,t2FileNm);
		if (!DEBUG)
			TIFProcessorImageJ.saveTIFImage(tr2Im, t2Fl);
		tr2Im.changes=false;
		tr2Im.close();
		outTbl.setFileApth(0, t2Fl, "TR2");
		//
		
		Roi[] nucRois=ROIManipulator2D.flsToRois(expRoisDirFl.getAbsolutePath(), inRoiFnm);
		if (nucRois==null){//no nuclei, Nothing to do with this image
			outDataCnt++;
			outTbl.setStringValue("DS"+outDataCnt, "Dataset", 0);
			outTbl.setStringValue("0", "Success", 0);
			outTbl.AddRecToFl(outFl, 0);
			inImg.changes=false;
			inImg.close();
			return;
		}	
		outTbl.setStringValue("1", "Success", 0);
		//Nuclei found - segment and measure cells
		
		//segment cells first
		if (DEBUG)
			inImg.show();
		nCells=nucRois.length;
		segImg=Dupl.run(inImg,segChan,segChan);
		if (DEBUG)
			segImg.show();
		IJ.setMinAndMax(segImg,0,65535);
		IJ.run(segImg, "8-bit", "");
		IJ.run(segImg, "Gaussian Blur...", "sigma=7");
		ImageProcessor segProc=segImg.getProcessor();
		segProc.setColor(Color.WHITE);
		for (int iCell=0;iCell<nCells;iCell++){
			segProc.fill(nucRois[iCell]);
		}
		IJ.run(segImg, "Select All", "");
		segProc.setLineWidth(2);
		segProc.draw(segImg.getRoi());
		if (DEBUG)
			segImg.updateAndRepaintWindow();
		IJ.run(segImg, "Select None", "");
		IJ.setThreshold(segImg, 15, 255);
		MaximumFinder WSegm=new MaximumFinder();
		cellMaskImg=new ImagePlus("Cell Masks",WSegm.findMaxima(segProc,100,15,MaximumFinder.SEGMENTED,false,false));
		if (DEBUG)
			cellMaskImg.show();
		IJ.setThreshold(cellMaskImg,100,255);
		rMan=ROIManipulator2D.getEmptyRm();
		//AutoSteps.AnalysePart(cellMaskImg,nucMinSize,false,true,0,1);
		IJ.run(cellMaskImg, "Analyze Particles...", "size="+nucMinSize+"-Infinity show=Nothing exclude add");
		Roi[] cellRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");
		IJ.run(cellMaskImg, "Select None", "");
		nCells=cellRois.length;
		
		//measure cells
		String DSname;
		Roi[] cellRoisSv=new Roi[1];
		ImageStack stk=inImg.getStack();
		ImageProcessor pr;
		ImageStatistics stat;
		double ar,avg,integr;
		for (int iCell=0;iCell<nCells;iCell++){
			outDataCnt++;
			DSname="DS"+outDataCnt;
			outTbl.setStringValue(DSname, "Dataset", 0);
			cellRoisSv[0]=cellRois[iCell];

			//Quantify A647
			pr=stk.getProcessor(2);
			pr.setRoi(cellRoisSv[0]);
			stat=pr.getStatistics();
			ar=stat.area;
			avg=stat.mean-back_A647;
			integr=avg*ar;
			outTbl.setStringValue(Double.toString(ar), "Cell_area", 0);
			outTbl.setStringValue(Double.toString(integr), "Integr_intensity_A647", 0);
			
			//Quantify A568
			pr=stk.getProcessor(3);
			pr.setRoi(cellRoisSv[0]);
			stat=pr.getStatistics();
			avg=stat.mean-back_A568;
			integr=avg*ar;
			outTbl.setStringValue(Double.toString(integr), "Integr_intensity_A568", 0);
			
			//Quantify YFP
			pr=stk.getProcessor(4);
			pr.setRoi(cellRoisSv[0]);
			stat=pr.getStatistics();
			avg=stat.mean-back_YFP;
			integr=avg*ar;
			outTbl.setStringValue(Double.toString(integr), "Integr_intensity_YFP", 0);
			if(avg>pos_YFP_thr){
				outTbl.setStringValue("1", "YFP_positive", 0);
				cellRoisSv[0].setStrokeColor(Color.GREEN);
			}else{
				outTbl.setStringValue("0", "YFP_positive", 0);
				cellRoisSv[0].setStrokeColor(Color.RED);
			}

			
			ROIManipulator2D.saveRoisToFile(postRoisDirFl.getAbsolutePath(), DSname, cellRoisSv);
			outTbl.AddRecToFl(outFl, 0);
		}
		
		//...
		cellMaskImg.changes=false;
		cellMaskImg.close();
		segImg.changes=false;
		segImg.close();
		inImg.changes=false;
		inImg.close();
		
		
	}
	
	
	private void GetImageCells(int _ind)throws Exception{
		ImagePlus rawImg,dupImg,chanImg, resImg;
		ImageStack resStack;
		String resImgFnm;
		Roi[] nucRois;
		int nZ;
		
		//open raw Image
		rawImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(_ind, "AQ"));
		nZ=rawImg.getNSlices();
		if (DEBUG)
			rawImg.show();
		//name to store new file
		resImgFnm=inTbl.getFileName(_ind, "AQ").replaceAll("_AQ_", "_TR1_");
		resImgFnm=resImgFnm.replaceAll(".lsm", ".tif");

		resStack=new ImageStack(rawImg.getWidth(),rawImg.getHeight());
		
		//process DAPI image
		dupImg=Dupl.run(rawImg, 1, 1, nucIndMin, nucIndMax, 1, 1);
		if (DEBUG)
			dupImg.show();
		MaxProj.setImage(dupImg);
		MaxProj.doProjection();
		chanImg=MaxProj.getProjection();

		dupImg.changes=false;
		dupImg.close();
		
		IJ.run(chanImg, "Grays", "");
		IJ.run(chanImg, "Median...", "radius="+nucSmoothRad);
		
		if (DEBUG)
			chanImg.show();
		resStack.addSlice("DAPI",chanImg.getProcessor().duplicate());
		rMan=ROIManipulator2D.getEmptyRm();

		ParticleSegmentor nucSegm=new ParticleSegmentor(nucMinSize);
		ImagePlus nucMaskImg=nucSegm.SegSliceThreshold(chanImg, ParticleAnalyzer.SHOW_MASKS, true, nucThresh);
		
		if (DEBUG){
			IJ.resetThreshold(chanImg);
			chanImg.show();
			nucMaskImg.show();
		}
		nucRois=rMan.getRoisAsArray();
		IJ.run(chanImg, "8-bit", "");
		ImageProcessor chanProc=chanImg.getProcessor();
		if(nucRois!=null){
			Roi allNuc=ROIManipulator2D.RoiUnion(nucRois);
			chanProc.setColor(Color.BLACK);
			chanProc.fillOutside(allNuc);
		}
		
		if(DEBUG)
			chanImg.updateAndRepaintWindow();
		IJ.run(chanImg, "Select None", "");
		rMan.runCommand("Reset");
		IJ.run(nucMaskImg, "Distance Map", "");
		IJ.setThreshold(nucMaskImg,25,255);
		IJ.run(nucMaskImg, "Analyze Particles...", "size="+350+"-Infinity show=Nothing include add");
		Roi[] seedRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");
		IJ.run(chanImg, "Select None", "");
		if (seedRois!=null){
			chanProc.setColor(Color.WHITE);
			for (int j=0;j<seedRois.length;j++){
				chanProc.fill(seedRois[j]);
			}
		}
		if(DEBUG)
			chanImg.updateAndRepaintWindow();
		IJ.setThreshold(chanImg,10,255);
		

		nucMaskImg.changes=false;
		nucMaskImg.close();

		MaximumFinder WSegm=new MaximumFinder();
		nucMaskImg=new ImagePlus("Final Nuclear masks",WSegm.findMaxima(chanProc,100,10,MaximumFinder.SEGMENTED,false,false));
		if (DEBUG)
			nucMaskImg.show();
		IJ.setThreshold(nucMaskImg,100,255);
		IJ.run(nucMaskImg, "Analyze Particles...", "size="+nucMinSize+"-Infinity show=Nothing include exclude add");
		Roi[] finNucRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");
		IJ.run(chanImg, "Select None", "");
		
		
		nucMaskImg.changes=false;
		nucMaskImg.close();
		chanImg.changes=false;
		chanImg.close();
		nucMaskImg.changes=false;
		nucMaskImg.close();
		
		//process Alexa647 image
		dupImg=Dupl.run(rawImg, 2, 2, 1, nZ, 1, 1);
		if (DEBUG)
			dupImg.show();
		MaxProj.setImage(dupImg);
		MaxProj.doProjection();
		chanImg=MaxProj.getProjection();

		dupImg.changes=false;
		dupImg.close();
		
		if (DEBUG){
			chanImg.show();
		}
		resStack.addSlice("A647",chanImg.getProcessor());
		chanImg.changes=false;
		chanImg.close();
		
		//process Alexa568 image
		dupImg=Dupl.run(rawImg, 4, 4, 1, nZ, 1, 1);
		if (DEBUG)
			dupImg.show();
		MaxProj.setImage(dupImg);
		MaxProj.doProjection();
		chanImg=MaxProj.getProjection();

		dupImg.changes=false;
		dupImg.close();
		
		if (DEBUG){
			chanImg.show();
		}
		resStack.addSlice("A568",chanImg.getProcessor());
		chanImg.changes=false;
		chanImg.close();
		
		//close raw image
		rawImg.changes=false;
		rawImg.close();

		//process YFP image
		rawImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(_ind, "AL"));
		if (DEBUG)
			rawImg.show();
		
		MaxProj.setImage(rawImg);
		MaxProj.doProjection();
		chanImg=MaxProj.getProjection();
		rawImg.changes=false;
		rawImg.close();
		if (DEBUG){
			chanImg.show();
		}
		resStack.addSlice("YFP",chanImg.getProcessor());
		chanImg.changes=false;
		chanImg.close();

		//save final file and update records
		resImg=new ImagePlus("Stack", resStack);
		if (DEBUG)
			resImg.show();
		outTbl.setFileApth(0, inTbl.getFile(_ind, "AQ"), "AQ");
		outTbl.setFileApth(0, inTbl.getFile(_ind, "AL"), "AL");
		File resImgFl=new File(postImgDirFl,resImgFnm);
		TIFProcessorImageJ.saveTIFImage(resImg, resImgFl);
		outTbl.setFileApth(0, resImgFl, "TR1");
		outTbl.setSuccess(0, inTbl.getSuccess(_ind));
		
		resImg.changes=false;
		resImg.close();
		//save ROIs
		if(finNucRois!=null)
			ROIManipulator2D.saveRoisToFile(expRoisDirFl.getAbsolutePath(), FileUtils.cutExtension(resImgFnm), finNucRois);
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
		Class<?> clazz = ERES_ImmunoFluorAnalyser_st2.class;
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
		rootpth="D:\\Sasha\\current data\\17022015__STC1 overexpression__";
		
		inSummNm="summary_analysis1.txt";
		outSummNm="summary_analysis2.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
