package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.plugin.Duplicator;
import ij.gui.Roi;

import java.io.File;
import java.lang.Exception;

import automic.table.TableModel;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;


public class AFRAP4_QuantFRAPFixed extends AFRAP_AbstractPlugin implements PlugIn{
	
//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static final String FRAPImgTag="FRAP";
	private static final String BRoiTag="Bleach.Roi";
	
	
	private static final String[] AdTxts={
		"FRAP.Quant",
	};
	

	private static final  String[] subTblNum={
		"Time",
		"Intens"
	};

	private ParticleQuantifier Pq;
	
	@Override
	protected void InitialiseAnalysis(){
		Pq=new ParticleQuantifier();
		
		this.AdditTxts=AdTxts;
	}
	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		
		if (!tbl.getBooleanValue(_dind, "Success")){
			IJ.log("Success=0");
			return;
		}
		quantFixed(_dind);
	}
	
	private void quantFixed(int _dind) throws Exception{
		final String quant_nm="QFRAP"+(_dind+1);
		
		File fl=tbl.getFile(_dind,FRAPImgTag, "IMG");
		ImagePlus fimg=ImageOpenerWithBioformats.openImage(fl);
		if (fimg==null) throw new Exception("AFRAP4_QuantFRAPFixed.quantFixed: no input image");
		if ((fimg.getNSlices()>1)||(fimg.getNChannels()>1)){
			IJ.log("Warning: miltislice or multichannel image. First slice and first channel are processed");
			fimg=new Duplicator().run(fimg, 1,1,1,1,1,fimg.getNFrames());
		}
		if (fimg.getNDimensions()!=3) throw new Exception("AFRAP4_QuantFRAPFixed.quantFixed: wrong input image format"); //expect time stack with one channel

		Roi blRoi=ROIManipulator2D.flsToRois(tbl.getFile(_dind, BRoiTag, "ROI"))[0];
		if (blRoi==null) throw new Exception("AFRAP4_QuantFRAPFixed.quantFixed: no bleach ROI");

		TableModel FTbl=quantFrFixed(fimg, fl, blRoi);

		tbl.svSubTblToTbl(_dind, FTbl, "FRAP.Quant", quant_nm);
	}
	
	private TableModel quantFrFixed(ImagePlus _img, File _ifl, Roi _bRoi)throws Exception{
		int n_fr=_img.getNFrames();
		TableModel FrTbl=new TableModel(n_fr,null,null,null,subTblNum,null,null,null,"");
		double [] time=new double[n_fr];
		double [] intens=new double[n_fr];
		//get time tags
		ImageOpenerWithBioformats.getTimeTags(_ifl.getAbsolutePath(), time);
		intens=Pq.MeasureStackFixed(_img, _bRoi,null, null);
		
		//put numbers to the table
		for (int i=0;i<n_fr;i++){
			FrTbl.setNumericValue(time[i], i, "Time");
			FrTbl.setNumericValue(intens[i], i, "Intens");
		}
		
		return FrTbl;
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
		Class<?> clazz = AFRAP4_QuantFRAPFixed.class;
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
		sumpth="C:/tempDat/FRAP tests for book chapter 2015/11092015--FRAP--tests--book--chapter/ARF1 GFP live NLO/Processing 18012016";
		inSummNm="summary_BlRois.txt";
		outSummNm="summary_Quant.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
