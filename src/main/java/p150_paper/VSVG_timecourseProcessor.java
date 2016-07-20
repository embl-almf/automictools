package p150_paper;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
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

public class VSVG_timecourseProcessor implements PlugIn {

	//private static boolean DEBUG=false;
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String postImgDir="MaxProjections";
	
	private static double backSignal=0.07794;
	private static double sm_width=1;
	
	private File postImgDFl;
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	
	private static Duplicator Dupl=new Duplicator();
	private static ZProjector MaxProj;
	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		MaxProj=new ZProjector();
		MaxProj.setMethod(ZProjector.MAX_METHOD);
		
		if (!arg.equals("no dialog")){//initialise with dialog
		}
		
		//perform quantifications
		try{
			ProcessData();
		}catch (Exception ex){
			String msg=ex.getMessage();
			if(msg==null)
				msg=null;
			IJ.error("Data Processing Raised an expression", msg);
			return;
		}
		IJ.log("Plugin finished");
	}
	
	private void ProcessData() throws Exception{//expects that all initialisations are done
		inFl=new File(rootpth,inSummNm);
		outFl=new File(rootpth,outSummNm);
		postImgDFl=new File(rootpth,postImgDir);
		
		if (!inFl.isFile())
			throw new Exception("Input file does not exists");
		if(outFl.exists())
			throw new Exception("Output file already exists");
		if(postImgDFl.exists())
			throw new Exception("Folder specified for projected images already exists");
		postImgDFl.mkdir();
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
		
		ImagePlus inImg, outImg;
		File outImgFl;
		String outImgFnm;
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			inImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(i, "AQ"));
			outImg=GetMaxProject(inImg);

			outImgFnm=inTbl.getStringValue("Dataset", i)+".tif";
			outImgFl=new File(postImgDFl,outImgFnm);
			
			TIFProcessorImageJ.saveTIFImage(outImg, outImgFl,true);
			inTbl.setFileApth(i, outImgFl, "TR2");
			
			inImg.changes=false;
			inImg.close();
			outImg.changes=false;
			outImg.close();
		}
		inTbl.WriteNew(outFl, true);
	}
	
	private ImagePlus GetMaxProject(ImagePlus _inImg)throws Exception{//assume several-zPlanes and TimePoints but 1 channel
		ImagePlus dupImg,projTImg;
		ImageStack resStack;
		int nZ,nT;

		nZ=_inImg.getNSlices();
		nT=_inImg.getNFrames();
		
		resStack=new ImageStack(_inImg.getWidth(),_inImg.getHeight());

		for (int it=0;it<nT;it++){
			dupImg=Dupl.run(_inImg, 1, 1, 1, nZ, it, it);
			MaxProj.setImage(dupImg);
			MaxProj.doProjection();
			projTImg=MaxProj.getProjection();
			ConvertIm32(projTImg);
			IJ.run(projTImg, "Subtract...", "value="+backSignal);
			IJ.run(projTImg, "Gaussian Blur...", "sigma="+sm_width);
			resStack.addSlice("T"+it,projTImg.getProcessor().duplicate());
			
			dupImg.changes=false;
			dupImg.close();
			projTImg.changes=false;
			projTImg.close();
		}
		return new ImagePlus("Max Projected TimeCourse",resStack);
	}

	private static void ConvertIm32(ImagePlus _img)throws Exception{
		if (_img==null)throw new Exception("ConvertIm32: input can not be null");		//has to be an Exception
		int in_tp=_img.getType();
		IJ.run(_img, "32-bit", "");
		switch (in_tp){
			case ImagePlus.GRAY8:
				IJ.run(_img, "Divide...", "value=256 stack");
				break;
			case ImagePlus.GRAY16:
				IJ.run(_img, "Divide...", "value=65536 stack");
				break;
			default:
				throw new Exception("ConvertIm32:Unknown Initial Image type");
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
		Class<?> clazz = VSVG_timecourseProcessor.class;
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
		rootpth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\28052015_VSVG_timecourse_siRNAs";
		
		inSummNm="summary_manual.txt";
		outSummNm="summary_manual_proj.txt";
		//DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
