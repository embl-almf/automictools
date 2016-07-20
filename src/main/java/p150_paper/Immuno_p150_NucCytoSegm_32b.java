package p150_paper;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.filter.MaximumFinder;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import process.segment.ParticleSegmentor;
import unsorted.AutoFRAPTableModel;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;
import java.io.File;

import org.apache.commons.lang.ArrayUtils;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

public class Immuno_p150_NucCytoSegm_32b implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static int chInd_A568=1;
	private static int chInd_CFP=2;
	private static int chInd_DAPI=3;
	
	private static double back_A568=0.066167;
	private static double back_CFP=0.059833;
	private static double back_DAPI=0.027083;
	
	private int outDataCnt=0;

	private static double nucSmoothRad=5;
	private static double cytoSmoothRad=7;
	private static int nucMinSize=3000;
	private static double nucThresh=0.12;
	private static double cytoThresh=0.01;
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;

	private String[] InCols;
	private String[] OutCols;
	
	private static final String[] AdditCols={
		"Dataset",
		"CellArea",
		"IntegrIntensA568",
		"IntegrIntensCFP",
		"Success"};
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	AutoFRAPTableModel outTbl;
	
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
		

		if (postRoisDirFl.exists())
			throw new Exception("PostRois Directory already exists");
		if (!postRoisDirFl.mkdir())
			throw new Exception("Unable to create PostRois Directory");

		if (!inFl.isFile())
			throw new Exception("Input file does not exists");
		if(outFl.exists())
			throw new Exception("Output file already exists");
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
	
		InCols=inTbl.getColumnNames();
		OutCols = (String[])ArrayUtils.addAll(InCols, AdditCols);
		outTbl=new AutoFRAPTableModel(1,rootpth, OutCols);
		outTbl.WriteNew(outFl, false);
		outDataCnt=0;
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			GetImageCells(i);
		}
		
		IJ.log("Plugin finished");
	}
	
	private void GetImageCells(int _ind)throws Exception{
		ImagePlus inImg, sliceImg,segImg,cellMaskImg;
		Roi[] nucRois,cellRois;
		Roi[] cellRoisSv=new Roi[1];
		
		//copy data from input table to output table
		for(String colNm:InCols){
			outTbl.setStringValue(inTbl.getStringValue(colNm, _ind), colNm, 0);
		}
		
		//open InputStack with Max Projections
		inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, "TR2"));
		
		//Segment nuclei
		sliceImg=Dupl.run(inImg, chInd_DAPI, chInd_DAPI);
		if(DEBUG)
			sliceImg.show();
		IJ.run(sliceImg, "Grays", "");
		IJ.run(sliceImg, "Subtract...", "value="+back_DAPI);
		IJ.run(sliceImg, "Median...", "radius="+nucSmoothRad);
		
		
		rMan=ROIManipulator2D.getEmptyRm();

		ParticleSegmentor nucSegm=new ParticleSegmentor(nucMinSize);
		ImagePlus nucMaskImg=nucSegm.SegSliceThreshold(sliceImg, ParticleAnalyzer.SHOW_MASKS, true, nucThresh);
		
		if (DEBUG){
			IJ.resetThreshold(sliceImg);
			sliceImg.show();
			nucMaskImg.show();
		}
		nucRois=rMan.getRoisAsArray();

		ImageProcessor sliceProc=sliceImg.getProcessor();
		if(nucRois!=null){
			Roi allNuc=ROIManipulator2D.RoiUnion(nucRois);
			sliceProc.setColor(Color.BLACK);
			sliceProc.fillOutside(allNuc);
		}
		
		if(DEBUG)
			sliceImg.updateAndRepaintWindow();

		IJ.run(sliceImg, "Select None", "");
		rMan.runCommand("Reset");
		IJ.run(nucMaskImg, "Distance Map", "");
		IJ.setThreshold(nucMaskImg,25,255);
		IJ.run(nucMaskImg, "Analyze Particles...", "size="+350+"-Infinity show=Nothing include add");
		Roi[] seedRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");
		IJ.run(sliceImg, "Select None", "");

		if (seedRois!=null){
			sliceProc.setColor(Color.WHITE);
			for (int j=0;j<seedRois.length;j++){
				sliceProc.fill(seedRois[j]);
			}
		}
		if(DEBUG)
			sliceImg.updateAndRepaintWindow();
		IJ.setThreshold(sliceImg,nucThresh,1);
		

		nucMaskImg.changes=false;
		nucMaskImg.close();
		MaximumFinder WSegm=new MaximumFinder();
		nucMaskImg=new ImagePlus("Final Nuclear masks",WSegm.findMaxima(sliceProc,0.3,nucThresh,MaximumFinder.SEGMENTED,false,false));
		if (DEBUG)
			nucMaskImg.show();
		IJ.setThreshold(nucMaskImg,100,255);
		IJ.run(nucMaskImg, "Analyze Particles...", "size="+nucMinSize+"-Infinity show=Nothing include exclude add");
		nucRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");
		IJ.run(sliceImg, "Select None", "");

		nucMaskImg.changes=false;
		nucMaskImg.close();
		sliceImg.changes=false;
		sliceImg.close();
		
		//if no nuclei - finish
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
		
		//segment cytoplasm
		sliceImg=Dupl.run(inImg, chInd_A568, chInd_A568);
		if (DEBUG)
			sliceImg.show();
		//IJ.run(sliceImg, "Subtract...", "value="+back_A568);
		
		segImg=Dupl.run(sliceImg);
		if (DEBUG)
			segImg.show();
		IJ.run(segImg, "Subtract...", "value="+back_A568);
		IJ.run(segImg, "Gaussian Blur...", "sigma="+cytoSmoothRad);

		ImageProcessor segProc=segImg.getProcessor();
		segProc.setColor(Color.WHITE);
		for (Roi nc:nucRois){
			segProc.fill(nc);
		}
		IJ.run(segImg, "Select All", "");
		segProc.setLineWidth(2);
		segProc.draw(segImg.getRoi());
		if (DEBUG)
			segImg.updateAndRepaintWindow();
		IJ.run(segImg, "Select None", "");
		//IJ.setThreshold(segImg, cytoThresh, segImg.getStatistics().max);
		segImg.getProcessor().setThreshold(cytoThresh, segImg.getStatistics().max, ImageProcessor.RED_LUT);
		if (DEBUG)
			segImg.updateAndRepaintWindow();
		cellMaskImg=new ImagePlus("Cell Masks",WSegm.findMaxima(segProc,0.3,cytoThresh,MaximumFinder.SEGMENTED,false,false));
		if (DEBUG)
			cellMaskImg.show();
		IJ.setThreshold(cellMaskImg,100,255);
		rMan=ROIManipulator2D.getEmptyRm();

		IJ.run(cellMaskImg, "Analyze Particles...", "size="+nucMinSize+"-Infinity show=Nothing exclude add");
		cellRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");
		IJ.run(cellMaskImg, "Select None", "");
		cellMaskImg.changes=false;
		cellMaskImg.close();
		segImg.changes=false;
		segImg.close();
		

		
		
		//measure cells
		String DSname;
		ImageProcessor slicePr=sliceImg.getProcessor();
		ImageProcessor slicePrCFP=inImg.getStack().getProcessor(chInd_CFP);
		ImageStatistics stat;
		double ar,integrA568,integrCFP;
		for (Roi rcell:cellRois){
			outDataCnt++;
			DSname="DS"+outDataCnt;
			outTbl.setStringValue(DSname, "Dataset", 0);
			cellRoisSv[0]=rcell;

			//Quantify A568
			slicePr.setRoi(rcell);
			stat=slicePr.getStatistics();
			ar=stat.area;
			integrA568=(stat.mean-back_A568)*ar;
			slicePrCFP.setRoi(rcell);
			integrCFP=(slicePrCFP.getStatistics().mean-back_CFP)*ar;
			outTbl.setStringValue(Double.toString(ar), "CellArea", 0);
			outTbl.setStringValue(Double.toString(integrA568), "IntegrIntensA568", 0);
			outTbl.setStringValue(Double.toString(integrCFP), "IntegrIntensCFP", 0);
			
			//save cell Roi
			rcell.setStrokeColor(Color.GREEN);
			ROIManipulator2D.saveRoisToFile(postRoisDirFl.getAbsolutePath(), DSname, cellRoisSv);
			
			outTbl.AddRecToFl(outFl, 0);
		}
		
		sliceImg.changes=false;
		sliceImg.close();
		
		//close input image
		inImg.changes=false;
		inImg.close();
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
		Class<?> clazz = Immuno_p150_NucCytoSegm_32b.class;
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
		rootpth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\30052014_VSVG_fixedCells stacks\\Fixed samples+VSVG--coverslips";
		
		inSummNm="summary_merged_cond_proj.txt";
		outSummNm="summary_merged_cond_proj_segm.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
