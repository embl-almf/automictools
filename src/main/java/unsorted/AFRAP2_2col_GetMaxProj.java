package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.plugin.HyperStackConverter;
import ij.plugin.PlugIn;
import ij.plugin.ZProjector;

import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;

import java.io.File;

public class AFRAP2_2col_GetMaxProj extends AFRAP_AbstractPlugin implements PlugIn {

//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static final String rawYFPTag="Z1.YFP";
	private static final String rawmCherryTag="Z1.mCherry";
	private static final int rawYFPChan=1;
	private static final int rawmCherryChan=1;

	
	private static Duplicator Dupl=new Duplicator();
	private static ZProjector MaxProj=new ZProjector();

	private static final String[] AdImages={
		"YFP.MProj",
		"mCherry.MProj",
		"Merge.MProj"
	};
	
//	private static final String[] AdRois={
//		"CellRois",
//		"FRAPLZmPos",
//		"GolgiRois"
//	};
//	
//	private static final String[] AdNums={
//		"NGfragm",
//		"BiggestSz",
//		"BiggestGIndex"
//	};
	

	@Override
	protected void InitialiseAnalysis(){
		MaxProj.setMethod(ZProjector.MAX_METHOD);
		this.AdditImages=AdImages;
	}
	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		getMaxProjs(_dind);
	}
	
	private void getMaxProjs(int _ind)throws Exception{
		File imgFl=null;
		final String cellNm="Cell"+(_ind+1);
		ImagePlus rawImg,yfpImg,mCherryImg,mergeImg;
		ImageStack mergeStack;
		int nSlices;
		//check if raw image exists
		imgFl=tbl.getFile(_ind, rawYFPTag, "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;

		rawImg=ImageOpenerWithBioformats.openImage(imgFl);
		mergeStack=new ImageStack(rawImg.getWidth(),rawImg.getHeight());
		nSlices=rawImg.getNSlices();
		
		//Get YFP Max projection
		MaxProj.setImage(Dupl.run(rawImg, rawYFPChan, rawYFPChan, 1, nSlices, 1, 1));
		MaxProj.doProjection();
		yfpImg=MaxProj.getProjection();
		tbl.svImgTbl(_ind, yfpImg, "YFP.MProj", cellNm);
		
		//Get mCherry Max projection
		imgFl=tbl.getFile(_ind, rawmCherryTag, "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;

		rawImg=ImageOpenerWithBioformats.openImage(imgFl);
		nSlices=rawImg.getNSlices();
		
		MaxProj.setImage(Dupl.run(rawImg, rawmCherryChan, rawmCherryChan, 1, nSlices, 1, 1));
		MaxProj.doProjection();
		mCherryImg=MaxProj.getProjection();
		tbl.svImgTbl(_ind, mCherryImg, "mCherry.MProj", cellNm);
		
		//getMergedImage
		mergeStack.addSlice("YFP",yfpImg.getProcessor());
		mergeStack.addSlice("mCherry",mCherryImg.getProcessor());
		mergeImg=new ImagePlus("MaxProjStack",mergeStack);
		ImagePlus mergeImg2=HyperStackConverter.toHyperStack(mergeImg, 2, 1, 1, "default", "Composite");
		mergeImg2.setC(1);
		IJ.run(mergeImg2, "Green", "");
		mergeImg2.setC(2);
		IJ.run(mergeImg2, "Red", "");
		tbl.svImgTbl(_ind, mergeImg2, "Merge.MProj", cellNm);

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
		Class<?> clazz = AFRAP2_2col_GetMaxProj.class;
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
		sumpth="C:/tempDat/2colExp/Jan-Feb2016/22012016-AutoFRAP-2col-siRNA/Analysis Jan2016";
		inSummNm="summary_gr1_mov_cond_LZ.txt";
		outSummNm="summary_gr1_mov_cond_LZ_proj.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
