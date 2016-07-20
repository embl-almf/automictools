package p150_paper;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.process.ImageProcessor;
import unsorted.AutoFRAPTableModel;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class ImmunoFluor_p150_MeasureBackground_2channels implements PlugIn {

	private static boolean DEBUG=false;
	
	private static String rootpth;
	private static String roiFldNm="post_rois";
	private static String inSummNm;
	private static String outSummNm;
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	
	private static String maxTag="TR2";
	private static String avgTag="TR1";
	
	
	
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
		
		if (!inFl.isFile())
			throw new Exception("Input file does not exists");
		if(outFl.exists())
			throw new Exception("Output file already exists");
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
	
		ImagePlus avgImg, maxImg;
		Roi bRoi=null;
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			avgImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(i, avgTag));
			maxImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(i, maxTag));
			bRoi=ROIManipulator2D.flsToRois(new File(rootpth,roiFldNm).getAbsolutePath(), inTbl.getStringValue("Dataset",i))[0];
			
			inTbl.setStringValue(Double.toString(MeasureRoiAvg(maxImg,bRoi,1)), "BackA568Max", i);
			inTbl.setStringValue(Double.toString(MeasureRoiAvg(maxImg,bRoi,2)), "BackDAPIMax", i);
			inTbl.setStringValue(Double.toString(MeasureRoiAvg(avgImg,bRoi,1)), "BackA568Avg", i);
			
			maxImg.changes=false;
			maxImg.close();
			avgImg.changes=false;
			avgImg.close();
		}
		inTbl.WriteNew(outFl, true);
		IJ.log("Plugin finished");
	}
	

	private double MeasureRoiAvg(ImagePlus _img,Roi _r,int _sliceNum)throws Exception{
		if (DEBUG){
			_img.show();
			_img.setPosition(_sliceNum);
			_img.setRoi(_r);
		}
		ImageProcessor proc=_img.getStack().getProcessor(_sliceNum);
		proc.setRoi(_r);
		double val=proc.getStatistics().mean;
		proc.resetRoi();
		
		return val;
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
		Class<?> clazz = ImmunoFluor_p150_MeasureBackground_2channels.class;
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
		
		inSummNm="summary_merged_cond_proj_back.txt";
		outSummNm="summary_merged_cond_proj_backm.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
