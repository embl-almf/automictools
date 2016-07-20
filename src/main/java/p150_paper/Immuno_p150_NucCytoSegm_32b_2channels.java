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

public class Immuno_p150_NucCytoSegm_32b_2channels implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static String tag_MaxProj="TR2";
	private static int chInd_A568Max=1;
	private static int chInd_DAPIMax=2;
	private static String tag_AvgProj="TR1";
	private static int chInd_A568Avg=1;
	
	
	private static double back_A568Max=0.069982;
	private static double back_A568Avg=0.058024;
	private static double back_DAPIMax=0.030577;
	
	private int outDataCnt=0;

	private static double nucSmoothRad=5;
	private static double cytoSmoothRad=3;
	private static int nucMinSize=1400;
	private static double nucThresh=0.05;
	private static double cytoThresh=0.0024;
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;

	private String[] InCols;
	private String[] OutCols;
	
	private static final String[] AdditCols={
		//"Dataset",
		"CellArea",
		"IntegrIntensA568Max",
		"IntegrIntensA568Avg",
		};
	
	 private String datasEndTag="_sb";
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	AutoFRAPTableModel outTbl;
	
	private static Duplicator Dupl=new Duplicator();
	private static MaximumFinder WSegm=new MaximumFinder();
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
		
		if (DEBUG)
			if(outFl.exists())
				outFl.delete();
		

		if (!postRoisDirFl.exists())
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
			SegQuantCells(i);
		}
		
		IJ.log("Plugin finished");
	}
	
	private void SegQuantCells(int _ind)throws Exception{
		ImagePlus sliceImg;
		Roi[] nucRois,cellRois;
		Roi[] cellRoisSv=new Roi[1];
		final String oldDatasNm=inTbl.getStringValue("Dataset", _ind);
		
		//copy data from input table to output table
		outTbl.cleanRec(0);
		for(String colNm:InCols){
			outTbl.setStringValue(inTbl.getStringValue(colNm, _ind), colNm, 0);
		}
		
		//Segment nuclei
		sliceImg= this.getSimpImage(_ind, tag_MaxProj, chInd_DAPIMax);
		if(DEBUG)
			sliceImg.show();
		IJ.run(sliceImg, "Grays", "");
		IJ.run(sliceImg, "Subtract...", "value="+back_DAPIMax);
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

		
		//modification of work with nuclear masks
/*		double sval;
		for (Roi r:nucRois){
			nucMaskImg.setRoi(r);
			sval=255-nucMaskImg.getStatistics().max;
			IJ.run(nucMaskImg, "Add...", "value="+sval);
		}
		IJ.run(nucMaskImg, "Select None", "");
*/		//
		
		IJ.setThreshold(nucMaskImg,15,255);
		IJ.run(nucMaskImg, "Analyze Particles...", "size="+200+"-Infinity show=Nothing include add");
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
		
		nucMaskImg=new ImagePlus("Final Nuclear masks",WSegm.findMaxima(sliceProc,0.3,nucThresh,MaximumFinder.SEGMENTED,false,false));
		if (DEBUG)
			nucMaskImg.show();
		//just in case - fill in lost nuclei
		for (Roi r:nucRois){
			nucMaskImg.setRoi(r);
			if(nucMaskImg.getStatistics().max<1)
				IJ.run(nucMaskImg, "Add...", "value="+255);
		}
		IJ.run(nucMaskImg, "Select None", "");
		
		//
		IJ.setThreshold(nucMaskImg,100,255);
		IJ.run(nucMaskImg, "Analyze Particles...", "size="+nucMinSize+"-Infinity show=Nothing include add"); // exclude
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
			outTbl.setStringValue(oldDatasNm+"_"+String.format("%04d", outDataCnt)+datasEndTag, "Dataset", 0);
			outTbl.setStringValue("0", "Success", 0);
			outTbl.AddRecToFl(outFl, 0);
			return;
		}	
		outTbl.setStringValue("1", "Success", 0);
		
		//segment cytoplasm
		sliceImg=this.getSimpImage(_ind, tag_AvgProj, chInd_A568Avg);
		cellRois=segCyto(sliceImg,nucRois,back_A568Avg);
		sliceImg.close();
		
		//stop if no cell Rois are defined
		if(ROIManipulator2D.isEmptyRoiArr(cellRois)){
			sliceImg.changes=false;
			sliceImg.close();
			
			outDataCnt++;
			outTbl.setStringValue(oldDatasNm+"_"+String.format("%04d", outDataCnt)+datasEndTag, "Dataset", 0);
			outTbl.setStringValue("0", "Success", 0);
			outTbl.AddRecToFl(outFl, 0);
			return;
		}
		
		//measure cells
		ImagePlus sliceA568Max,sliceA568Avg;
		ImageProcessor PrA568Max,PrA568Avg;
		String DSname;
		sliceA568Max=this.getSimpImage(_ind, tag_MaxProj, chInd_A568Max);
		sliceA568Avg=this.getSimpImage(_ind, tag_AvgProj, chInd_A568Avg);
		PrA568Max=sliceA568Max.getProcessor();
		PrA568Avg=sliceA568Avg.getProcessor();
		ImageStatistics stat;
		double ar,integrA568Max,integrA568Avg;
		for (Roi rcell:cellRois){
			outDataCnt++;
			DSname=oldDatasNm+"_"+String.format("%04d", outDataCnt)+datasEndTag;
			outTbl.setStringValue(DSname, "Dataset", 0);
			cellRoisSv[0]=rcell;

			//Quantify A568
			PrA568Max.setRoi(rcell);
			stat=PrA568Max.getStatistics();
			ar=stat.area;
			integrA568Max=(stat.mean-back_A568Max)*ar;
			PrA568Avg.setRoi(rcell);
			integrA568Avg=(PrA568Avg.getStatistics().mean-back_A568Avg)*ar;
			outTbl.setStringValue(Double.toString(ar), "CellArea", 0);
			outTbl.setStringValue(Double.toString(integrA568Max), "IntegrIntensA568Max", 0);
			outTbl.setStringValue(Double.toString(integrA568Avg), "IntegrIntensA568Avg", 0);
			
			//save cell Roi
			rcell.setStrokeColor(Color.GREEN);
			ROIManipulator2D.saveRoisToFile(postRoisDirFl.getAbsolutePath(), DSname, cellRoisSv);
			
			outTbl.AddRecToFl(outFl, 0);
		}
		
		sliceA568Max.changes=false;
		sliceA568Max.close();
		sliceA568Avg.changes=false;
		sliceA568Avg.close();

	}
	
	private Roi[] segCyto(ImagePlus _img,Roi[] _nucRois, double _backSignal){
		ImagePlus cellMaskImg;
		Roi[] cellRois;
		
		if (DEBUG)
			_img.show();
		IJ.run(_img, "Subtract...", "value="+_backSignal);
		IJ.run(_img, "Gaussian Blur...", "sigma="+cytoSmoothRad);

		ImageProcessor segProc=_img.getProcessor();
		segProc.setValue(segProc.getStatistics().max*2);//.setColor(Color.WHITE);
		for (Roi nc:_nucRois){
			segProc.fill(nc);
		}
		IJ.run(_img, "Select All", "");
		segProc.setLineWidth(2);
		segProc.draw(_img.getRoi());
		if (DEBUG)
			_img.updateAndRepaintWindow();
		IJ.run(_img, "Select None", "");
		//IJ.setThreshold(_img, cytoThresh, _img.getStatistics().max);
		_img.getProcessor().setThreshold(cytoThresh, _img.getStatistics().max, ImageProcessor.RED_LUT);
		if (DEBUG)
			_img.updateAndRepaintWindow();
		cellMaskImg=new ImagePlus("Cell Masks",WSegm.findMaxima(segProc,segProc.getStatistics().max/3,cytoThresh,MaximumFinder.SEGMENTED,false,false));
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
		_img.changes=false;
		_img.close();
		
		return cellRois;
	}
	
	private ImagePlus getSimpImage(int _ind,String _tag, int _stNum)throws Exception{
		ImagePlus inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, _tag));
		switch (inImg.getNDimensions()){
			case 2:
				if (_stNum==1)
					return inImg;
				else
					throw new Exception("getSimpImage: index must be 1 for 2D image");
			case 3:
				ImagePlus resImg=Dupl.run(inImg, _stNum, _stNum);
				inImg.changes=false;
				inImg.close();
				return resImg;
			default:throw new Exception ("getSimpImage: wrong number of image dimensions");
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
		Class<?> clazz = Immuno_p150_NucCytoSegm_32b_2channels.class;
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
		rootpth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\31052015--p150KD--stacks";
		
		inSummNm="summary_merged_cond_proj.txt";
		outSummNm="summary_merged_cond_proj_segm.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
