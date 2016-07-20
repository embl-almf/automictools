package p150_paper;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.plugin.ZProjector;
import unsorted.AutoFRAPTableModel;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.imagefiles.TIFProcessorImageJ;

import java.io.File;

public class ImmunoFluor_p150_MakeCFPImgsAfterSegm implements PlugIn {

	private static boolean DEBUG=false;
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String StackSmoothDir="Smooth Stacks";
	private static String MaxProjSmoothDir="Smooth Max Project";
	private static String AvgProjSmoothDir="Smooth Avg Project";
	private File SmoothDirFl;
	private File MaxDirFl;
	private File AvgDirFl;
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	
	private static ZProjector MaxProj;
	private static ZProjector AvgProj;
	
	private static double sm_rad=1.0;
	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		MaxProj=new ZProjector();
		MaxProj.setMethod(ZProjector.MAX_METHOD);
		
		AvgProj=new ZProjector();
		AvgProj.setMethod(ZProjector.AVG_METHOD);

		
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
		
		SmoothDirFl=new File(rootpth,StackSmoothDir);
		if(!SmoothDirFl.isDirectory())
			SmoothDirFl.mkdir();
		
		MaxDirFl=new File(rootpth,MaxProjSmoothDir);
		if(!MaxDirFl.isDirectory())
			MaxDirFl.mkdir();
		
		AvgDirFl=new File(rootpth,AvgProjSmoothDir);
		if(!AvgDirFl.isDirectory())
			AvgDirFl.mkdir();
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
	
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			GetCFPImages(i);
		}
		inTbl.WriteNew(outFl, true);
		IJ.log("Plugin finished");
	}
	
	private void GetCFPImages(int _ind)throws Exception{
		ImagePlus rawImg,maxImg, avgImg;
		String newImgNm=inTbl.getStringValue("Dataset", _ind)+".tif";
		File newImgFl;
		
		//change path to initial stack from AQ to AL
		inTbl.setFileApth(_ind, inTbl.getFileAPth(_ind, "AL"), "AQ");
		
		//open CFP image
		rawImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(_ind, "AL"));
		IJ.run(rawImg, "32-bit", "");//ConvertIm32(rawImg);
		if (DEBUG)
			rawImg.show();
		
		//filter image and save it and assign to AL path
		IJ.run(rawImg, "Gaussian Blur...", "sigma="+sm_rad+" stack");
		newImgFl=new File(SmoothDirFl,newImgNm);
		TIFProcessorImageJ.saveTIFImage(rawImg, newImgFl);
		inTbl.setFileApth(_ind, newImgFl, "AL");
		
		//make max projection, save and put to TR1 path
		MaxProj.setImage(rawImg);
		MaxProj.doProjection();
		maxImg=MaxProj.getProjection();
		newImgFl=new File(MaxDirFl,newImgNm);
		TIFProcessorImageJ.saveTIFImage(maxImg, newImgFl);
		inTbl.setFileApth(_ind, newImgFl, "TR1");
		
		//make avg projection, save and put to TR2 path
		AvgProj.setImage(rawImg);
		AvgProj.doProjection();
		avgImg=AvgProj.getProjection();
		newImgFl=new File(AvgDirFl,newImgNm);
		TIFProcessorImageJ.saveTIFImage(avgImg, newImgFl);
		inTbl.setFileApth(_ind, newImgFl, "TR2");
		
		rawImg.changes=false;
		rawImg.close();
		maxImg.changes=false;
		maxImg.close();
		avgImg.changes=false;
		avgImg.close();

	}
	
//	private static void ConvertIm32(ImagePlus _img) throws Exception{
//		if (_img==null)throw new Exception("ConvertIm32: input can not be null");		//has to be an Exception
//		int in_tp=_img.getType();
//		IJ.run(_img, "32-bit", "");
//		switch (in_tp){
//		case ImagePlus.GRAY8:
//			IJ.run(_img, "Divide...", "value=256 stack");
//			break;
//		case ImagePlus.GRAY16:
//			IJ.run(_img, "Divide...", "value=65536 stack");
//			break;
//		default:
//			throw new Exception("ConvertIm32:Unknown Initial Image type");
//	}
//	}

	
	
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
		Class<?> clazz = ImmunoFluor_p150_MakeCFPImgsAfterSegm.class;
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
		
		inSummNm="summary_merged_cond_proj_segm_chGood.txt";
		outSummNm="summary_merged_cond_proj_segm_chGood_SmoothCFPImgs.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
