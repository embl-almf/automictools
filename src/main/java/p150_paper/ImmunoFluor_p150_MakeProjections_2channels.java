package p150_paper;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.plugin.HyperStackConverter;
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

public class ImmunoFluor_p150_MakeProjections_2channels implements PlugIn {

	private static boolean DEBUG=false;
	
	private static String rootpth;
	private static String inSummNm;
	private static String outSummNm;
	private static String maxImgDir="MaxProjImgs";
	private static String avgImgDir="AvgProjImgs";
	
	private File inFl;
	private File outFl;
	AutoFRAPTableModel inTbl;
	
	private static Duplicator Dupl=new Duplicator();
	private static ZProjector MaxProj;
	private static ZProjector AvgProj;
	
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
		
		inTbl=new AutoFRAPTableModel(inFl);
		int ndat=inTbl.getRowCount();
	
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			GetImageCellsMax(i);
			GetImageCellsAvg(i);
		}
		inTbl.WriteNew(outFl, true);
		IJ.log("Plugin finished");
	}
	
	private void GetImageCellsMax(int _ind)throws Exception{
		File MaxImgDirFl=new File(rootpth,maxImgDir);
		if(!MaxImgDirFl.isDirectory())
			MaxImgDirFl.mkdir();
		
		ImagePlus rawImg,dupImg,chanImg, resImg;
		ImageStack resStack;
		String resImgFnm;
		int nZ;
		
		//open A568
		rawImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(_ind, "AQ"));
		nZ=rawImg.getNSlices();
		if (DEBUG)
			rawImg.show();

		resStack=new ImageStack(rawImg.getWidth(),rawImg.getHeight());
		
		//process A568 image
		dupImg=Dupl.run(rawImg, 1, 1, 1, nZ, 1, 1);
		ConvertIm32(dupImg);
		if (DEBUG)
			dupImg.show();
		MaxProj.setImage(dupImg);
		MaxProj.doProjection();
		chanImg=MaxProj.getProjection();

		dupImg.changes=false;
		dupImg.close();
		
		if (DEBUG)
			chanImg.show();
		resStack.addSlice("A568",chanImg.getProcessor().duplicate());
		
		chanImg.changes=false;
		chanImg.close();
		rawImg.changes=false;
		rawImg.close();
		
		//process DAPI image
		rawImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(_ind, "AL"));
		ConvertIm32(rawImg);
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
		resStack.addSlice("DAPI",chanImg.getProcessor());
		chanImg.changes=false;
		chanImg.close();

		//save final file and update records
		resImg=new ImagePlus("Stack", resStack);
		if (DEBUG)
			resImg.show();
		//making Img to look properly
		ImagePlus resImg2=HyperStackConverter.toHyperStack(resImg, 2, 1, 1, "default", "Composite");
		resImg.changes=false;
		resImg.close();
		resImg=resImg2;
		resImg.setC(1);
		IJ.run(resImg, "Red", "");
		resImg.setC(2);
		IJ.run(resImg, "Blue", "");
		//
		resImgFnm=inTbl.getStringValue("Dataset", _ind)+".tif";		//name to store new file
		File resImgFl=new File(MaxImgDirFl,resImgFnm);
		TIFProcessorImageJ.saveTIFImage(resImg, resImgFl,true);
		inTbl.setFileApth(_ind, resImgFl, "TR2");
		
		resImg.changes=false;
		resImg.close();
	
	}
	
	private void GetImageCellsAvg(int _ind)throws Exception{
		File AvgImgDirFl=new File(rootpth,avgImgDir);
		if(!AvgImgDirFl.isDirectory())
			AvgImgDirFl.mkdir();
		
		ImagePlus rawImg,dupImg,chanImg;
		String resImgFnm;
		int nZ;
		
		//open A568
		rawImg=ImageOpenerWithBioformats.openImage(inTbl.getFile(_ind, "AQ"));
		nZ=rawImg.getNSlices();
		if (DEBUG)
			rawImg.show();

		//process A568 image
		dupImg=Dupl.run(rawImg, 1, 1, 1, nZ, 1, 1);
		ConvertIm32(dupImg);
		if (DEBUG)
			dupImg.show();
		AvgProj.setImage(dupImg);
		AvgProj.doProjection();
		chanImg=AvgProj.getProjection();

		dupImg.changes=false;
		dupImg.close();
		
		if (DEBUG)
			chanImg.show();
		
		rawImg.changes=false;
		rawImg.close();

		//save final file and update records
		//making Img to look properly
		IJ.run(chanImg, "Red", "");
		resImgFnm=inTbl.getStringValue("Dataset", _ind)+".tif";		//name to store new file
		File resImgFl=new File(AvgImgDirFl,resImgFnm);
		TIFProcessorImageJ.saveTIFImage(chanImg, resImgFl,true);
		inTbl.setFileApth(_ind, resImgFl, "TR1");
		
		chanImg.changes=false;
		chanImg.close();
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
		Class<?> clazz = ImmunoFluor_p150_MakeProjections_2channels.class;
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
		
		inSummNm="summary_merged_cond.txt";
		outSummNm="summary_merged_cond_proj.txt";
		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
