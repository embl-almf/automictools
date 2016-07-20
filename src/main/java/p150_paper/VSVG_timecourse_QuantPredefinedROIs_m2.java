package p150_paper;

//import fiji.threshold.Auto_Local_Threshold;


import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import unsorted.AutoFRAPTableModel;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;
import java.io.File;

import org.apache.commons.lang.ArrayUtils;

import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

public class VSVG_timecourse_QuantPredefinedROIs_m2 implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
//	private static String outSummNmTot;
	
//	private int outDataCnt=0;

	private static String postRoisDir="post_rois";
	private static File postRoisDirFl=null;
	
//	private static double sm_width=1;
	
	private File inFl;
	private File outFl;
	
	AutoFRAPTableModel inTbl;
	AutoFRAPTableModel outTbl;

	
	private String[] InCols;
	private String[] OutCols;


	private static final String[] AdditCols={
		"SliceNum",
		"CarrSize",
		"MeanCarrIntensMax",
		"MaxCarrIntensMax",
		"MeanCytoIntensMax",
		"MeanCellIntensMax",
		"MeanCarrIntensAvg",
		"MaxCarrIntensAvg",
		"MeanCytoIntensAvg",
		"MeanCellIntensAvg"};

	
//	private static Duplicator Dupl=new Duplicator();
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
		outFl=new File(rootpth,outSummNm);
		postRoisDirFl=new File(rootpth,postRoisDir);
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();

		InCols=inTbl.getColumnNames();
		OutCols = (String[])ArrayUtils.addAll(InCols, AdditCols);
		outTbl=new AutoFRAPTableModel(1,rootpth, OutCols);
		outTbl.WriteNew(outFl, false);
//		outDataCnt=0;

		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			MeasurePart(i);
		}
		IJ.log("Plugin finished");
	}
	
	private void MeasurePart(int _ind)throws Exception{
		ImagePlus inImg=null;
		Roi[] segRois=null;
		ImageProcessor sliceProc=null;
		ImageStatistics stat;
		int sliceNum;

		//copy data from input table to output table
		for(String colNm:InCols){
			outTbl.setStringValue(inTbl.getStringValue(colNm, _ind), colNm, 0);
		}

		//get ROIs
		segRois=ROIManipulator2D.flsToRois(postRoisDirFl.getAbsolutePath(), inTbl.getStringValue("Dataset", _ind));
		sliceNum=segRois[0].getPosition();
		outTbl.setStringValue(Integer.toString(sliceNum), "SliceNum", 0);
		
		//process stack with Max Projections
		inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, "TR2"));
		sliceProc=inImg.getStack().getProcessor(sliceNum);
		sliceProc.setRoi(segRois[0]);
		stat=sliceProc.getStatistics();
		outTbl.setStringValue(Double.toString(stat.mean), "MeanCarrIntensMax", 0);
		outTbl.setStringValue(Double.toString(stat.max), "MaxCarrIntensMax", 0);
		outTbl.setStringValue(Double.toString(stat.area), "CarrSize", 0);
		sliceProc.setRoi(segRois[1]);
		stat=sliceProc.getStatistics();
		outTbl.setStringValue(Double.toString(stat.mean), "MeanCytoIntensMax", 0);
		sliceProc.setRoi(segRois[2]);
		stat=sliceProc.getStatistics();
		outTbl.setStringValue(Double.toString(stat.mean), "MeanCellIntensMax", 0);
		inImg.changes=false;
		inImg.close();
		
		//process stack with Avg Projections
		inImg=TIFProcessorImageJ.openTIFImage(inTbl.getFile(_ind, "TR1"));
		sliceProc=inImg.getStack().getProcessor(sliceNum);
		sliceProc.setRoi(segRois[0]);
		stat=sliceProc.getStatistics();
		outTbl.setStringValue(Double.toString(stat.mean), "MeanCarrIntensAvg", 0);
		outTbl.setStringValue(Double.toString(stat.max),  "MaxCarrIntensAvg", 0);
		outTbl.setStringValue(Double.toString(stat.area), "CarrSize", 0);
		sliceProc.setRoi(segRois[1]);
		stat=sliceProc.getStatistics();
		outTbl.setStringValue(Double.toString(stat.mean), "MeanCytoIntensAvg", 0);
		sliceProc.setRoi(segRois[2]);
		stat=sliceProc.getStatistics();
		outTbl.setStringValue(Double.toString(stat.mean), "MeanCellIntensAvg", 0);

		inImg.changes=false;
		inImg.close();
		
		// add record to output file
		outTbl.AddRecToFl(outFl, 0);
		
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
		Class<?> clazz = VSVG_timecourse_QuantPredefinedROIs_m2.class;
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
		rootpth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\28052015_VSVG_timecourse_siRNAs";
		
		inSummNm="summary_manual_proj_m2_segm.txt";
		outSummNm="summary_manual_proj_m2_segm_quant.txt";
		//DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
