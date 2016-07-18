package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.PlugIn;
import ij.plugin.filter.ParticleAnalyzer;
import ij.process.ShortProcessor;
import process.segment.ParticleSegmentor;
import process.track.ParticleTracker;
import ij.gui.Roi;
import ij.gui.ShapeRoi;

import java.io.File;
import java.lang.Exception;

import automic.table.TableModel;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;


public class AFRAP4_QuantFRAP extends AFRAP_AbstractPlugin implements PlugIn{

	public enum AnalysisResult{
		//Analysis Exit codes
		FINE(0,"Fine"),
		EMPTY_IMAGEPLUS(1,"No Image found"),
		NO_BL_PARTICLE(2,"No bleached particle"),
		NO_TRACK(4,"No continous FRAP track"),
		UNKNOWN_EXCEPTION(8,"Unknown exception"),
		NO_EXP_FILE(16,"No experimental file found"),
		WRONG_EXP_DIM(32,"Wrong experimental dimensions"),
		TIME_TAGS_ERR(64,"Failed extracting time tags"),
		SEGM_ERR(128,"Segmentation error"),
		TRACK_ERR(256,"Tracking error"),
		QUANT_ERR(512,"Quantification error"),
		WRITE_ERR(1024,"Export analysis error"),
		NO_BROI(2048,"Bleach ROI is not found");
		
		private final int errCode;
		private final String errMsg;
		
		private AnalysisResult  (int _errCd, String _ErrMsg){
			errCode=_errCd;
			errMsg=_ErrMsg;
		}
		
		public int getErrCode(){
			return errCode;
		}
		
		public String getErrMsg(){
			return errMsg;
		}
	}
	
	
//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	private static int nprebl=10;			// number of prebleach time points.	
	
	private static final String FRAPImgTag="FRAP";
	private static final String BRoiTag="BleachRois";
	
	
	private static final String[] AdTxts={
		"FRAP-Quant",
	};
	
	private static final String[] AdRois={
		"ERES-track",
	};

	private static final String[] AdNums={
		"Integr-Intens",
		"Sub-SS"
	};
	
	private static final String[] AdFact={
		"AnalysisMsg"
	};

	private static final  String[] subTblNum={
		"Time",
		"Intens"
	};
	

	private AnalysisResult AnRes=null;
	private ParticleSegmentor Ps;
	private ParticleTracker Pt;
	private ParticleQuantifier Pq;
	
	@Override
	protected void InitialiseAnalysis(){
		Ps=new ParticleSegmentor(0,5);
		Pt=new ParticleTracker("",10,false);
		Pq=new ParticleQuantifier(2,4);
		
		this.AdditRois=AdRois;
		this.AdditTxts=AdTxts;
		this.AdditNums=AdNums;
		this.AdditFacts=AdFact;
	}
	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		
		
		if (!tbl.getBooleanValue(_dind, "Success")){
			IJ.log("Success=0");
			return;
		}
		try{
			AnRes=doQuant(_dind);
		}catch (Exception ex){
			AnRes=AnalysisResult.UNKNOWN_EXCEPTION;
		}
		tbl.setFactorValue(AnRes.getErrMsg(), _dind, "AnalysisMsg");
		IJ.log(AnRes.getErrMsg());
	}
	
	private AnalysisResult doQuant (int _dind) throws Exception{
		
		AnRes=null;
		
		final String quant_nm="QFRAP"+(_dind+1);
		
		File fl=tbl.getFile(_dind,FRAPImgTag, "IMG");
		ImagePlus fimg=ImageOpenerWithBioformats.openImage(fl);
		if (fimg==null) return AnalysisResult.NO_EXP_FILE;
		if (fimg.getNDimensions()!=3)return AnalysisResult.WRONG_EXP_DIM; //expect time stack with one channel
		Roi blRoi=ROIManipulator2D.flsToRois(tbl.getFile(_dind, BRoiTag, "ROI"))[0];
		if (blRoi==null) return AnalysisResult.NO_BROI;

		Roi[] trRois=trackBEres(fimg, blRoi);
		if(trRois!=null)
			tbl.svRoisTbl(_dind, trRois, "ERES-track", quant_nm);
		if(AnRes!=null) return AnRes;
		TableModel FTbl=quantBEres(fimg, fl, trRois);
		if(AnRes!=null) return AnRes;

		tbl.svSubTblToTbl(_dind, FTbl, "FRAP-Quant", quant_nm);
		return AnalysisResult.FINE;
	}
	
	private Roi[] trackBEres(ImagePlus _img, Roi _blRoi)throws Exception{
		int n_fr=_img.getNFrames();
		
		ImagePlus iseg=null;
		try{
			iseg=Ps.segstack(_img, null, false, ParticleAnalyzer.SHOW_ROI_MASKS, "TopHat");
		}catch (Exception ex){
			AnRes=AnalysisResult.SEGM_ERR;
			return null;
		}
		
		//tracking - get transformed file
		try{
			Pt.matchstack(iseg, "");
		}catch (Exception ex){
			AnRes=AnalysisResult.TRACK_ERR;
			return null;
		}
		
//		if (Debug)
//			iseg.show();
		//
		
		//find if the particle inside bleached roi at bleached time point
		//iseg.setRoi(bl_roi);
		ImageStack sseg=iseg.getStack();
		ShortProcessor cproc=(ShortProcessor)sseg.getProcessor(nprebl);
		ShapeRoi[] cand=Pt.CntMasksToSRois(cproc,new ShapeRoi(_blRoi));
		ShapeRoi eroi=Pt.ClosestSRoi(new ShapeRoi(_blRoi), cand);
		int eind=Pt.getRoiValue(cproc, eroi);
		if ((eroi==null)||(eind==0)){
			AnRes=AnalysisResult.NO_BL_PARTICLE;
			return null;
		}
		

		Roi[] tr_rois=new Roi[n_fr];
		for (int j=0;j<n_fr;j++){
			tr_rois[j]=Pt.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), eind);
			if(tr_rois[j]!=null)
				tr_rois[j].setPosition(j+1);//.setPosition(1, 1, j+1);//
		}
		
		//check if the particle exists on the first and on the last frame
		/**
		 * change code in order to get parts of the tracks as well
		 */
		if ((tr_rois[0]==null)||(tr_rois[n_fr-1]==null)){
			AnRes=AnalysisResult.NO_TRACK;
		}
		
		return tr_rois;
	}
	
	private TableModel quantBEres(ImagePlus _img, File _ifl, Roi[] _trRois)throws Exception{
		int n_fr=_img.getNFrames();
		TableModel FrTbl=new TableModel(n_fr,null,null,null,subTblNum,null,null,null,"");
		double [] time=new double[n_fr];
		double [] intens=new double[n_fr];
		//get time tags
		try{
			ImageOpenerWithBioformats.getTimeTags(_ifl.getAbsolutePath(), time);
		}catch (Exception e){
			AnRes=AnalysisResult.TIME_TAGS_ERR;
			return null;
		}
		
		try{
			intens=Pq.MeasureStackMov(_img, _trRois, _trRois[0], null, null);
		}catch (Exception e){
			AnRes=AnalysisResult.QUANT_ERR;
			return null;
		}
		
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
		Class<?> clazz = AFRAP4_QuantFRAP.class;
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
		sumpth="C:\\tempDat\\AFRAP CHX\\20112015--AutoFRAP--+-CHX\\Analysis November 2015";
		inSummNm="summary_gr1_Form3_PostRois.txt";
		outSummNm="summary_gr1_Form3_PostRois_FRAPQ.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
