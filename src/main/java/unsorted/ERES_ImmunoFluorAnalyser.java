package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.ZProjector;
import ij.plugin.filter.MaximumFinder;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import process.segment.ParticleSegmentor;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class ERES_ImmunoFluorAnalyser implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	private static int nucIndMin=2;
	private static int nucIndMax=5;
	private static double nucSmoothRad=5;
	private static int nucMinSize=3000;
	private static int nucThresh=3000;
	
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String postImgDir="Post Images";
	private static File postImgDirFl=null;
	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;
	private static String expRoisDir="exp_rois";
	private static File expRoisDirFl=null;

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
		"Cell Positive",
		"Integr intensity A647",
		"Integr intensity A568",
		"YFP",
		"nPart A647",
		"nPart A568",
		"Part intensity A647",
		"Part intensity A568",
		"Success"};
	
	
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	AutoFRAPTableModel outTbl;
	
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
		MaxProj.setMethod(ZProjector.MAX_METHOD);
		
		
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
		postRoisDirFl=new File(rootpth,postRoisDir);
		expRoisDirFl=new File(rootpth,expRoisDir);

		
		if (postImgDirFl.exists())
			throw new Exception("PostImage Directory already exists");
		if (!postImgDirFl.mkdir())
			throw new Exception("Unable to create PostImage Directory");

		if (postRoisDirFl.exists())
			throw new Exception("PostRois Directory already exists");
		if (!postRoisDirFl.mkdir())
			throw new Exception("Unable to create PostRois Directory");

		if (expRoisDirFl.exists())
			throw new Exception("ExpRois Directory already exists");
		if (!expRoisDirFl.mkdir())
			throw new Exception("Unable to create ExpRois Directory");
		
		if (!inFl.isFile())
			throw new Exception("Input file does not exists");
		if(outFl.exists())
			throw new Exception("Output file already exists");
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
	
		//to debug only
		//	ndat=10;
		
		
		outTbl=new AutoFRAPTableModel(1,rootpth, OutCols);
		outTbl.WriteNew(outFl, false);
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			GetImageCells(i);
			outTbl.AddRecToFl(outFl, 0);
		}
		
		IJ.log("Plugin finished");
		
		
		
		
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
		Class<?> clazz = ERES_ImmunoFluorAnalyser.class;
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
		
		inSummNm="summary_post.txt";
		outSummNm="summary_analysis1.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
