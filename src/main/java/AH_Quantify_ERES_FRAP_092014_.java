import ij.IJ;
import ij.ImageJ;
import ij.WindowManager;
import ij.ImagePlus;
import ij.ImageStack;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import ij.process.ShortProcessor;
import ij.io.*;
import ij.plugin.ChannelSplitter;
import ij.plugin.PlugIn;
import ij.plugin.Duplicator;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.gui.GenericDialog;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.gui.TextRoi;
import ij.measure.ResultsTable;
import fiji.threshold.Auto_Local_Threshold;

import java.awt.Color;
import java.lang.Exception;
import java.lang.Math;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.util.Date;

import ah.utils.LSMprocessor;


public class AH_Quantify_ERES_FRAP_092014_ implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	private static int nprebl=10;			// number of prebleach time points.	
	
	private static String in_pth="";
	private static String in_fnm="";
	private static String out_pth="";
	private static String out_fold="Analysis";	//folder where output files are stored
	private static String name_for_anal="AQ";
	private File out_fld;
	private static String BandsName="bands.tiff";
	private static int suc_cnt=0;
	private static int fl_cnt=0;
	private static int max_step=10;
	
	private Roi seg_roi;
	
	private static final Auto_Local_Threshold LocThr=new Auto_Local_Threshold();		//local thresholding
	private static final Duplicator Dupl=new Duplicator();
	private static  RoiManager rMan;
	private static ParticleSegmentor PSegm=null;
	private static ParticleTracker PTrack=null;

	private int dt_num;												//number of datasets
	private AutoFRAP_record_CellProfiler_Annotation[] datas;		//information about datasets
	private AnalysisRecord an_rec=null;
	
	class AnalysisRecord{
		private static final String delim="\t";

		public String dt="";
		public String FileName="";
		public double integrated=-1;
		public double msd=-1;
		public int wellNum=-1;
		public int posNum=-1;
		public int subPosNum=-1;
		
		int succ=0;

		public AnalysisRecord(){
			dt=new Date().toString();
		}
		
		public void createFl(File _sumfl) throws Exception{

			_sumfl.createNewFile();
			BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));

			bufsumfl.write("Date and time");
			bufsumfl.write(delim);

			bufsumfl.write("FileName");
			bufsumfl.write(delim);
			bufsumfl.write("Integrated");
			bufsumfl.write(delim);

			bufsumfl.write("MSD");
			bufsumfl.write(delim);
			
			bufsumfl.write("Well");
			bufsumfl.write(delim);

			bufsumfl.write("Position");
			bufsumfl.write(delim);

			bufsumfl.write("SubPosition");
			bufsumfl.write(delim);

			bufsumfl.write("Success");

			bufsumfl.close();
			
		}
		
		public void addRecordToFl(File _fl)throws Exception{
		    _fl.setReadable(true);
		    _fl.setWritable(true);
		    if(!_fl.exists())
		    	createFl(_fl);
		    BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl,true));
			bufsumfl.newLine();

			bufsumfl.write(dt);
			bufsumfl.write(delim);

			bufsumfl.write(FileName);
			bufsumfl.write(delim);

			bufsumfl.write(Double.valueOf(integrated).toString());
			bufsumfl.write(delim);

			bufsumfl.write(Double.valueOf(msd).toString());
			bufsumfl.write(delim);
			
			bufsumfl.write(Integer.valueOf(wellNum).toString());
			bufsumfl.write(delim);

			bufsumfl.write(Integer.valueOf(posNum).toString());
			bufsumfl.write(delim);

			bufsumfl.write(Integer.valueOf(subPosNum).toString());
			bufsumfl.write(delim);
			
			bufsumfl.write(Integer.valueOf(succ).toString());
			
			bufsumfl.close();
		}
	}
	
	
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){
			//create new generic dialog and fill-in settings
			GenericDialog gd_in=new GenericDialog("Input parameters for quantifying FRAP at ERES");
			gd_in.addNumericField("Number of prebleach time points: ", nprebl,0);
			gd_in.addStringField("Output folder name: ", out_fold);
			gd_in.addStringField("Use name for analysis: ", name_for_anal);

			gd_in.showDialog();
			if (gd_in.wasCanceled()){
				IJ.log("Plugin is aborted by user.");
				return;
			}
	    
			nprebl=(int)gd_in.getNextNumber();
			out_fold=gd_in.getNextString();
			name_for_anal=gd_in.getNextString();
			
	   
	    //
			IJ.log("Input parameters");
			IJ.log("Number of prebleach time points: "+ nprebl);
			IJ.log("Output folder name: "+ out_fold);
			IJ.log("Use name for analysis: "+ name_for_anal);
			IJ.log("*******");
	    //
		
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose text file with image filenames", null);
			in_pth=dlo.getDirectory();
			in_fnm=dlo.getFileName();
			if (in_fnm==null){
				return; //stop if input file was not selected 
			}

		}
		try{
			ProcessData();
		}catch (Exception e){
			IJ.error("Exception raised when processing data.\nPlugin will stop");
			return;
		}

		
	}
	
	private void ProcessData()throws Exception{
	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		rMan=RoiManager.getInstance();
		if (rMan==null)
			rMan=new RoiManager();
		PSegm=new ParticleSegmentor(0,5);
		
		// create output folder
		out_fld=new File(in_pth,out_fold);
		//in the debug mode create previous analysis directory if it is exists
		//if (DEBUG)
			if(out_fld.exists())
				out_fld.delete();
		if (!out_fld.mkdir()){
			IJ.error("Unable to create output directory.\nPlugin will stop");
			return;
		}
		out_pth=out_fld.getAbsolutePath();
		PTrack=new ParticleTracker(out_pth,max_step,false);

		//delete file "bands_xxxx.tiff" if it exists in the output folder
		File f = new File(BandsName);
		if (f.exists()) f.delete();
		
		//Open and read file with parameters of experiments
		try{
			datas=RecordFileHandler.ReadFile(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Unable to load summary file");
			return;
		}
		dt_num=datas.length;
		IJ.log("Summary file is loaded. It contains information about "+dt_num+" datasets");
		
		//IJ.redirectErrorMessages(true);
		String fnm;		//name of file for the analysis
		suc_cnt=0;	// number of successfully processed files
		fl_cnt=0;		//number of successfully acquired datasets
		String enm; //experiment name
		int succ;

		for(int i=0;i<dt_num;i++){
			fnm="";
			enm="";
			succ=0;
			AutoFRAP_record_CellProfiler_Annotation summ=datas[i];
			an_rec=new AnalysisRecord();
			if (summ.getSuccess()>0){// process successful acquisitions
				IJ.freeMemory();
				enm=summ.getFileName(name_for_anal).substring(0,summ.getFileName(name_for_anal).lastIndexOf('.'));
				fl_cnt++;
				try{
					fnm=summ.getFileAPth("TR2");
					if (fnm!=null){
						succ=ProcFlERES(fnm,enm);
						an_rec.succ=succ;
					}
					else
						an_rec.succ=-99;
				}catch (Exception e){
					succ=-100;
					an_rec.succ=-100;
				}
				if (succ>0){
					IJ.log("+ Dataset "+ enm +" was processed sucessfully.");
					suc_cnt++;
				}else{
					IJ.log("- Dataset "+ enm +" was not processed. Error code: "+succ);
				}
				an_rec.addRecordToFl(new File(out_fld,"analysis_summary.txt"));
			}
		}
		
		IJ.log("!Plugin finished its job");
		IJ.log(""+fl_cnt+" files were tried for analysis");
		IJ.log(""+suc_cnt+" files were processed successfully");

		
		
		//at the end make montage of all frap bands
		/*ImagePlus ifull=IJ.openImage(BandsName);
		if (ifull!=null){//image with bands does not exist yet
			IJ.run(ifull, "Make Montage...", "columns=1 rows="+ifull.getNSlices()+" scale=1 increment=1 border=1 font=12");
			ifull.close();
			ifull=IJ.getImage();
			IJ.saveAs(ifull,"tiff",BandsName);
		}*/

		
	}
	
	private int ProcFlERES(String _in_file, String _name) throws Exception{//currently assume always one channel for simplicity
		an_rec.FileName=_name;
		int an_success=0;
		
		rMan.runCommand("Reset");
		ImagePlus init=null;
		try{
			init=LSMprocessor.OpenLSM(_in_file, true,false);
		}catch (Exception e){
			an_success=-1;
			return an_success;
		}
		IJ.run(init, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		
		if (init==null){
			an_success=-2;
			return an_success;
		}
		if (DEBUG)
			init.show();

		//get the first channel if more than one
		if (init.getNChannels()>1){
			int nc=init.getNChannels();
			ImagePlus[] init_st=ChannelSplitter.split(init);
			init.close();
			init=init_st[0];
			for(int j=1;j<nc;j++)
				init_st[j].close();
		}
		if (DEBUG)
			init.show();

		
		if (init.getNDimensions()!=3){//expect time stack with one channel
			init.changes=false;
			init.close();
			an_success=-3;
			return an_success;
		}
		IJ.run(init, "Grays", "");// convert LUT to gray scale

		int npoints=init.getNFrames();
		
		//quantify FRAP region
		double [] time=new double[npoints];
		double [] frap_intens=new double[npoints];
		double [] ref_intens=new double[npoints];
				
		//get time tags
		try{
			LSMprocessor.getTimeTags(_in_file, time);
		}catch (Exception e){
			init.changes=false;
			init.close();
			an_success=-4;
			return an_success;
		}
		
		//find upper left corner of the region to cut and position of the bleached ROI inside this region
		Roi bl_roi=rMan.getRoisAsArray()[0];
		rMan.runCommand("Reset");
		ImagePlus iseg=null;
		try{
			iseg=PSegm.segstack(init, null, false, ParticleAnalyzer.SHOW_ROI_MASKS, "TopHat");
		}catch (Exception ex){
			init.changes=false;
			init.close();
			an_success=-5;
			return an_success;
		}
		IJ.saveAs(iseg, "Tiff", new File(out_fld, /*"frap_"+*/_name+"_segm.tif").getAbsolutePath());
//		if (DEBUG)
//			iseg.show();
		
		//tracking - get transformed file
		try{
			PTrack.matchstack(iseg, _name);
		}catch (Exception ex){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			an_success=-15;
			return an_success;
		}
		IJ.saveAs(iseg, "Tiff", new File(out_fld, /*"frap_"+*/_name+"_track.tif").getAbsolutePath());
		
		if (DEBUG)
			iseg.show();
		//
		
		//find if the particle inside bleached roi at bleached time point
		//iseg.setRoi(bl_roi);
		ImageStack sseg=iseg.getStack();
		ShortProcessor cproc=(ShortProcessor)sseg.getProcessor(nprebl);
		ShapeRoi[] cand=PTrack.CntMasksToSRois(cproc,new ShapeRoi(bl_roi));
		ShapeRoi eroi=PTrack.ClosestSRoi(new ShapeRoi(bl_roi), cand);
		int eind=PTrack.getRoiValue(cproc, eroi);
		if ((eroi==null)||(eind==0)){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			an_success=-6;
			return an_success;
		}
		
		//check if the particle exists on the first and on the last frame
		if ((PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(1), eind)==null)||(PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(npoints), eind)==null)){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			an_success=-7;
			return an_success;
		}
		
//		//find reference index
//		int ref_ind=0;
//		cproc=(ShortProcessor)sseg.getProcessor(1);
//		int num1=(int)(new ShortStatistics(cproc, ShortStatistics.MIN_MAX, null).max);
//		cproc=(ShortProcessor)sseg.getProcessor(npoints);
//		for (int k=1;k<=num1;k++){
//			if ((PTrack.getRoiByValue(cproc, k)!=null)&&(k!=eind)){
//				ref_ind=k;
//				break;
//			}
//		}
//		if (ref_ind==0){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			an_success=-8;
//			return an_success;
//		}

		
		Roi[] tr_rois=new Roi[npoints];
//		Roi[] ref_rois=new Roi[npoints];
		for (int j=0;j<npoints;j++){
			tr_rois[j]=PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), eind);
//			ref_rois[j]=PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), ref_ind);
		}
		IJ.run(init, "Gaussian Blur...", "sigma=1 stack");
		IJ.run(init, "Subtract Background...", "rolling=20 stack");
		
		if (!QuantTrack(init,npoints,tr_rois,frap_intens)){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			an_success=-8;
			return an_success;
		}
		ImageProcessor pinit=init.getStack().getProcessor(1);
		pinit.setRoi(tr_rois[0]);
		ImageStatistics st=pinit.getStatistics();
		an_rec.integrated=st.mean*st.area;
		an_rec.msd=getMSD(init,tr_rois,npoints);
		
//		if (!QuantTrack(init,npoints,ref_rois,ref_intens)){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			an_success=-9;
//			return an_success;
//		}
		
		//put data to the datagrid
		DataGrid dg_out;
		dg_out=new DataGrid(npoints,3);
		dg_out.setHeaderValue(0, "Time");
		dg_out.setHeaderValue(1, "FRAP");
		dg_out.setHeaderValue(2, "Ref");
		
		dg_out.setColumnValues(0,time);
		dg_out.setColumnValues(1,frap_intens);
		dg_out.setColumnValues(2,ref_intens);

		//save table
		try {
			dg_out.writeToFile(new File(out_fld, /*"frap_"+*/_name+".txt"));
		} catch (IOException e) {
			an_success=-10;
			return an_success;
		}		

		rMan.runCommand("Reset");		
		
		init.changes=false;
		init.close();
		iseg.changes=false;
		iseg.close();

		return 1;
	}
	
	private double getMSD(ImagePlus _im,Roi [] _rois,int _np){
		if (DEBUG)
			_im.show();
		ImageStack st=_im.getStack();
		ImageProcessor pr;
		ImageStatistics stat;
		double [] x=new double[_np];
		double [] y=new double[_np];		
		for (int i=0;i<_np;i++){
			pr=st.getProcessor(i+1);
			pr.setRoi(_rois[i]);
			stat=pr.getStatistics();
			x[i]=stat.xCenterOfMass;
			y[i]=stat.yCenterOfMass;
			if (DEBUG){
				_im.setPosition(i+1);
				_im.updateAndRepaintWindow();
			}
		}

		double res=0;
		for (int i=1;i<_np;i++){
			res+=Math.pow(x[i]-x[0],2)+Math.pow(y[i]-y[0],2);
		}
		if (_np>1)
			res/=_np-1;
		
		return res;
	}

//	private boolean ProcFl0213(String _in_file/*, int [] _roi_coord*/){
//		RoiManager RMan=RoiManager.getInstance();
//		RMan.runCommand("Reset");
//		
//		ImagePlus init=null;
//		try{
//			init=AH_LSMprocessor.OpenLSM(_in_file, true,false);
//		}catch (Exception e){
//			return false;
//		}
//		IJ.run(init, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
//		
//		if (init==null)
//			return false;
//		for(int i=1; i<=init.getNChannels(); i++){
//			init.setPosition(i,1,1);
//			IJ.run(init, "Grays", "");// convert LUT to gray scale
//		}
//		
//		int npoints=init.getNFrames();
//				
//		//quantify FRAP region
//		double [] frap_intens=new double[npoints];
//		double [] ref_intens=new double[npoints];
//				
//		//find upper left corner of the region to cut and position of the bleached ROI inside this region
//		Roi bl_roi=RoiManager.getInstance().getRoisAsArray()[1];
//		RMan.runCommand("Reset");
//		
//		IJ.run(init, "Select None", "");
//		ImagePlus iseg= Dupl.run(init);
//		iseg.setTitle(_in_file);
//				
//		boolean succs;
//		switch (meth_ind){
//			case 0:
//				succs=ProcessFA0113(icrop,bl_roi,npoints, frap_intens);
//				//MakeImBand0213(icrop,bl_roi,seg_roi);
//				break;
//			case 1:
//				if (ich_frap==ich_track){
//					Roi [] SegRois=new Roi[npoints];
//					Roi [] SegFAs=new Roi[npoints];
//					succs=ProcessERESTrack(icrop,bl_roi,npoints,frap_intens, SegRois, SegFAs);
//					/*if (succs){
//						MakeImBand0213(icrop,bl_roi,SegRois);
//						MakeFullBand0213(icrop,bl_roi,SegFAs);
//					}*/
//				}
//				else{//ich_frap!=ich_track
//					Roi [] SegRois2=new Roi[npoints];
//					Roi [] SegFAs2=new Roi[npoints];
//					//Duplicator dupl=new Duplicator();
//					ImagePlus icrop1=Dupl.run(icrop,ich_track,ich_track,1,1,1,npoints);
//					ImagePlus icrop2=Dupl.run(icrop,ich_frap,ich_frap,1,1,1,npoints);
//					
//					icrop1.setTitle("ch1"+suc_cnt);//icrop1.setTitle(icrop.getTitle()+"ch1");
//					icrop2.setTitle("ch2"+suc_cnt);
//					succs=ProcessERESTrack(icrop1,bl_roi,npoints,frap_intens, SegRois2, SegFAs2);
//					if (succs)
//						succs=QuantTrack(icrop2,npoints,SegRois2,frap_intens2);
//					/*if (succs){
//						MakeImBand0213(icrop1,bl_roi,SegRois2);
//						MakeImBand0213(icrop2,bl_roi,SegRois2);
//					}*/
//					icrop1.close();
//					icrop2.close();
//				}
//				break;
//			default: succs=false;
//		}
//		icrop.changes=false;
//		icrop.close();
//		init.changes=false;
//		init.close();
//		if (!succs)
//			return false;
//
//	
//		// load text file with initial data
///*		DataGrid dg_in;
//		try {
//			dg_in=new DataGrid(new File(in_pth+_in_file+".txt"));
//		} catch (IOException e) {
//			IJ.log("Problem with loading text file "+_in_file);
//			return false;
//		}
//		int nraw=dg_in.getWidth();
//		
//		//if averaging is applied modify table with the initial data accordingly
//		if(naver>1){
//			double sred;
//			for (int i=0; i<nraw; i++){
//				for (int j=0; j<npoints; j++){
//					sred=0;
//					for (int k=0; k<naver; k++){
//						sred+=dg_in.getValue(j*naver+k,i);
//					}
//					dg_in.setValue(j, i, sred/(double)nraw);
//				}
//			}
//		}
//*/		
//
//		//put original and quantified values to the merged DataGrid
//		DataGrid dg_out;
//		/*if (ich_frap!=ich_track)///number of additional columns depends on the quantification type
//			dg_out=new DataGrid(npoints,nraw+2);
//		else
//			dg_out=new DataGrid(npoints,nraw+1);*/
//		dg_out=new DataGrid(npoints,2);
//		/*for (int j=0; j<nraw; j++){
//			dg_out.setHeaderValue(j,dg_in.getHeaderValue(j));
//		}*/
//		dg_out.setHeaderValue(0, "Time");
//		dg_out.setHeaderValue(/*nraw*/1, "FRAP"/*"Mean quant ch " +ich_track*/);
//		/*if (ich_frap!=ich_track)
//			dg_out.setHeaderValue(nraw+1, "Mean quant ch " +ich_frap);*/
//		
//		dg_out.setColumnValues(1, frap_intens);
//		
//		for (int i=0; i<npoints; i++){
//			/*for (int j=0; j<nraw; j++){
//				dg_out.setValue(i, j, dg_in.getValue(i,j));
//			}*/
//			
//			dg_out.setValue(i, /*nraw*/0, i*0.18/*(double)time[i]*/);
//			//dg_out.setValue(i, /*nraw*/1, (double)frap_intens[i]);
//			
//			/*if (ich_frap!=ich_track)
//				dg_out.setValue(i, nraw+1, (double)frap_intens2[i]);*/
//		}
//	
//		//save table
//		try {
//			dg_out.writeToFile(new File(out_pth+"\\fr"+suc_cnt+".txt"));
//		} catch (IOException e) {
//			return false;
//		}		
//
//		RMan.runCommand("Reset");
//		
//
////		init.changes=false;
////		init.close();
////		icrop.changes=false;
////		icrop.close();
//		return true;
//	}

//	private ImageStack MakeBStack(ImagePlus _icut){
//		
//		IJ.run(_icut, "RGB Color", "");//new ImageConverter(icut).convertToRGB();
//		ImageStack icuts=_icut.getStack();
//		int n_t=icuts.getSize();
//		if (nprebl+1>n_t) return null;
//
//		ImageStack sband=new ImageStack(_icut.getWidth(),_icut.getHeight());		
//		sband.addSlice("prebleach", icuts.getProcessor(nprebl));  		//add last prebleach slice
//		sband.addSlice("postbleach", icuts.getProcessor(nprebl+1));		//add first postbleach slice
//		sband.addSlice("last", icuts.getProcessor(n_t));				//add last slice slice in the series
//		
//		return sband;
//	}
	
//	private boolean MakeImBand0213(ImagePlus _icut, Roi _roi1, Roi _roi2){
//		return true;  //debug
//		
//		/*
//		ImageStack sband=MakeBStack(_icut);								//here we make stack with the images
//		if (sband==null) return false;  
//		ImagePlus iband=new ImagePlus("band",sband);
//		IJ.run(iband, "Make Montage...", "columns="+sband.getSize()+" rows=1 scale=1 increment=1 border=1 font=12");
//		ImagePlus imont1=IJ.getImage();
//		
//		// make picture with ROIs
//		ImageProcessor pband;
//		for (int i=1; i<=sband.getSize(); i++){
//			pband=sband.getProcessor(i);
//			pband.setLineWidth(1);
//			pband.setColor(0xFF0000);
//			pband.draw(_roi1);
//			if (_roi2!=null){
//				pband.setColor(0x00FF00);
//				pband.draw(_roi2);	
//			}
//		}
//
//		IJ.run(iband, "Make Montage...", "columns="+sband.getSize()+" rows=1 scale=1 increment=1 border=1 font=12");
//		ImagePlus imont2=IJ.getImage();
//		
//		sband=new StackCombiner().combineVertically(imont1.getStack(), imont2.getStack());
//		imont1.close();
//		imont2.close();
//		iband=new ImagePlus("band",sband);
//		
//		IJ.run(iband, "Canvas Size...", "width="+iband.getWidth()+" height="+(iband.getHeight()+20)+" position=Bottom-Center");
//		TextRoi rlabl=new TextRoi(1,1,_icut.getTitle());
//		iband.setRoi(rlabl);
//		IJ.setForegroundColor(255, 255, 255);
//		IJ.run(iband, "Draw", "");
//		//now we want to save all bands in one file
//		ImagePlus ifull=IJ.openImage(BandsName);
//		if (ifull==null){//image with bands does not exist yet
//			IJ.saveAs(iband,"tiff",BandsName);
//		}
//		else{
//			ImageStack sfull=ifull.getStack();
//			sfull.addSlice("", iband.getProcessor());
//			ifull=new ImagePlus("bands",sfull);
//			IJ.saveAs(ifull,"tiff",BandsName);
//		}
//		iband.changes=false;
//		iband.close();
//		return true;*/
//	}
	
//	private boolean MakeImBand0213(ImagePlus _icut, Roi _roi1, Roi [] _rois2){
//		int n_t=_icut.getStackSize();
//		ImageStack sband=MakeBStack(_icut);								//here we make stack with the images
//		if (sband==null) return false;  
//		if (_rois2!=null)
//			if (_rois2.length!=n_t)return false;						//dimensions of the image array and ROI stack must agree
//		ImagePlus iband=new ImagePlus("band",sband);
//		IJ.run(iband, "Make Montage...", "columns="+sband.getSize()+" rows=1 scale=1 increment=1 border=1 font=12");
//		ImagePlus imont1=IJ.getImage();
//
//		// make picture with ROIs
//		ImageProcessor pband;
//		for (int i=1; i<=sband.getSize(); i++){
//			pband=sband.getProcessor(i);
//			pband.setLineWidth(1);
//			pband.setColor(0xFF0000);
//			pband.draw(_roi1);
//		}
//		if (_rois2!=null){
//			pband=sband.getProcessor(1);
//			pband.setColor(0x00FF00);
//			pband.draw(_rois2[nprebl-1]);
//			pband=sband.getProcessor(2);
//			pband.setColor(0x00FF00);
//			pband.draw(_rois2[nprebl]);
//			pband=sband.getProcessor(3);
//			pband.setColor(0x00FF00);
//			pband.draw(_rois2[n_t-1]);
//		}
//
//		IJ.run(iband, "Make Montage...", "columns="+sband.getSize()+" rows=1 scale=1 increment=1 border=1 font=12");
//		ImagePlus imont2=IJ.getImage();
//		
//		sband=new StackCombiner().combineVertically(imont1.getStack(), imont2.getStack());
//		imont1.close();
//		imont2.close();
//		iband=new ImagePlus("band",sband);
//
//		IJ.run(iband, "Canvas Size...", "width="+iband.getWidth()+" height="+(iband.getHeight()+20)+" position=Bottom-Center");
//		TextRoi rlabl=new TextRoi(1,1,_icut.getTitle());
//		iband.setRoi(rlabl);
//		IJ.setForegroundColor(255, 255, 255);
//		IJ.run(iband, "Draw", "");
//		//now we want to save all bands in one file
//		ImagePlus ifull=IJ.openImage(BandsName);
//		if (ifull==null){//image with bands does not exist yet
//			IJ.saveAs(iband,"tiff",BandsName);
//		}
//		else{
//			ImageStack sfull=ifull.getStack();
//			sfull.addSlice("", iband.getProcessor());
//			ifull=new ImagePlus("bands",sfull);
//			IJ.saveAs(ifull,"tiff",BandsName);
//		}
//		iband.changes=false;
//		iband.close();
//		return true;
//	}

//	private boolean MakeFullBand0213(ImagePlus _icut, Roi _roi1, Roi [] _rois2){
//		ImagePlus iband= new Duplicator().run(_icut);
//		IJ.run(iband, "RGB Color", "");
//		int n_t=iband.getStackSize();
//		ImageStack sband=iband.getImageStack();								//here we make stack with the images
//		if (sband==null) return false;  
//		if (_rois2!=null)
//			if (_rois2.length!=n_t)return false;						//dimensions of the image array and ROI stack must agree
//		
//		//IJ.run(_icut, "Make Montage...", "columns="+sband.getSize()+" rows=1 scale=1 increment=1 border=1 font=12");
//		//ImagePlus imont1=IJ.getImage();
//
//		// make picture with ROIs
//		ImageProcessor pband;
//		for (int i=1; i<=n_t; i++){
//			pband=sband.getProcessor(i);
//			pband.setLineWidth(1);
//			pband.setColor(0xFF0000);
//			pband.draw(_roi1);
//			if (_rois2!=null){
//				pband.setColor(0x00FF00);
//				pband.draw(_rois2[i-1]);
//			}
//		}
//
//		IJ.run(iband, "Make Montage...", "columns="+sband.getSize()+" rows=1 scale=1 increment=1 border=1 font=12");
//		iband=IJ.getImage();
//		
//		IJ.run(iband, "Canvas Size...", "width="+iband.getWidth()+" height="+(iband.getHeight()+20)+" position=Bottom-Center");
//		TextRoi rlabl=new TextRoi(1,1,_icut.getTitle());
//		iband.setRoi(rlabl);
//		IJ.setForegroundColor(255, 255, 255);
//		IJ.run(iband, "Draw", "");
//		//now we want to save all band as a TIFF file
//		IJ.saveAs(iband,"tiff",out_pth+_icut.getTitle()+"b.tiff");
//		iband.changes=false;
//		iband.close();
//		return true;
//	}
	
	private boolean ProcessFA0113(ImagePlus _icut, Roi _bl_roi, int _npoints, double[] _intens){//process focal adhesion defined by (circular) ROI
		IJ.run(_icut, "Gaussian Blur...", "sigma=1 stack");
		ImageStack icuts=_icut.getStack();
		IJ.run(_icut, "Z Project...", "start=1 stop="+nprebl+" projection=[Average Intensity]");
		ImagePlus ipreb=WindowManager.getCurrentImage();
		//IJ.run(ipreb, "Subtract Background...", "rolling=50");
		//IJ.setAutoThreshold(ipreb, "MaxEntropy dark");
		IJ.run("Set Measurements...", "area redirect=None decimal=3");
		IJ.setAutoThreshold(ipreb, "MaxEntropy dark");
		ipreb.setRoi(_bl_roi);
		IJ.run(ipreb, "Analyze Particles...", "size=10-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
		ResultsTable tab=ResultsTable.getResultsTable();

		int pnum=tab.getCounter();
		if (pnum==0){return false;}
		int rind=0;
		if (pnum>1){
			double ar=tab.getValue("Area", 0);
			for (int i=1; i<pnum; i++){
				if (tab.getValue("Area", i)>ar){
					ar=tab.getValue("Area", i);
					rind=i;
				}
			}
		}
		IJ.run("Clear Results", "");
		seg_roi=RoiManager.getInstance().getRoisAsArray()[rind];
		ipreb.setRoi(seg_roi);
		IJ.resetThreshold(ipreb);//
		_icut.setRoi(seg_roi);
		_icut.show();//
		
		//new WaitForUserDialog("Check focal adhesion segmentation").show();
		//if(!IJ.showMessageWithCancel("Check focal adhesion segmentation", "Press OK to continue. Press cancel to stop processing current dataset.")){return false;}
		
		if (!QuantFixed(icuts,_npoints,seg_roi,_intens)){
			return false;
		}
		ipreb.changes=false;//to close image without asking to save changes
		ipreb.close();
		return true;
	}
	
//	private boolean ProcessFATrack(ImagePlus _icut, Roi _bl_roi, int _npoints, double[] _intens, Roi [] _SegRois, Roi [] _SegFAs){
//		//preprocessing
//		IJ.run(_icut, "Gaussian Blur...", "sigma=0.5 stack");
//		ImageStack icuts=_icut.getStack();
//		
//		//and now we analyse every slice individually
//		ImageProcessor pslice; //processor for the current slice
//		ImagePlus islice;
//		Roi rslice;
//		double x0;		//coordinates of the FA centre on the first slice
//		double y0;
//		double xi;		//coordinates of the FA centre on other slices
//		double yi;
//		double dist2min;
//		double dist2test;
//		
//		IJ.run("Set Measurements...", "area centroid redirect=None decimal=3");
//		RoiManager RMan;
//		//analysing the first slice
//		pslice=icuts.getProcessor(1);
//		islice=new ImagePlus ("Slice",pslice);
//		
//		//
//		//IJ.run(islice, "Subtract Background...", "rolling=50");
//		//
//		//
//		islice.show();
//		//
//		
//		IJ.setAutoThreshold(islice, "Otsu dark");
//		islice.setRoi(_bl_roi);
//		IJ.run(islice, "Analyze Particles...", "size=10-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
//		ResultsTable tab=ResultsTable.getResultsTable();
//
//		int pnum=tab.getCounter();
//		if (pnum==0){
//			return false;
//		}
//		int rind=0;
//		if (pnum>1){
//			double ar=tab.getValue("Area", 0);
//			for (int i=1; i<pnum; i++){
//				if (tab.getValue("Area", i)>ar){
//					ar=tab.getValue("Area", i);
//					rind=i;
//				}
//			}
//		}
//		rslice=RoiManager.getInstance().getRoisAsArray()[rind];
//		int xsl0=rslice.getBounds().x;
//		int ysl0=rslice.getBounds().y;
//		_SegRois[0]=(Roi)rslice.clone();
//		
//		//RoiManager.
//		IJ.run("Clear Results", "");
//		
//
//		
//		//now analyse once again without limitation to the bleaching ROI
//		IJ.run(islice, "Select None", "");
//		IJ.run(islice, "Analyze Particles...", "size=10-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
//		tab=ResultsTable.getResultsTable();
//		
//		pnum=tab.getCounter();
//		if (pnum==0){return false;}
//		rind=0;
//		RMan=RoiManager.getInstance();
//		int rnum=RMan.getCount();
//		if (pnum!=rnum){return false;}
//		RMan.addRoi(rslice);
//		int [] indexes=new int[2];
//		for (rind=0; rind<pnum; rind++){
//			indexes[0]=rind;
//			indexes[1]=pnum;
//			RMan.setSelectedIndexes(indexes);
//			RMan.runCommand("AND");
//			if (islice.getRoi()==null)
//				continue;
//			else
//				break;
//			
//		}
//		_SegFAs[0]=(Roi)RMan.getRoisAsArray()[rind].clone();
//		
//		x0=tab.getValue("X", rind);
//		y0=tab.getValue("Y", rind);
//		
//		//
//		islice.close();
//		//
//		IJ.run("Clear Results", "");
//		//analyse all the remaining slices
//		for (int i=1; i<_npoints; i++){
//			pslice=icuts.getProcessor(i+1);
//			islice=new ImagePlus ("Slice",pslice);
//
//			//
//			//islice.show();
//			//
//			
//			IJ.setAutoThreshold(islice, "Otsu dark");
//			IJ.run(islice, "Analyze Particles...", "size=10-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
//			tab=ResultsTable.getResultsTable();
//			pnum=tab.getCounter();
//			//need to find the closest object to the initial
//			dist2min=islice.getWidth()*islice.getWidth()+islice.getHeight()*islice.getHeight();
//			rind=0;
//			for (int j=0; j<pnum; j++){
//				xi=tab.getValue("X", j)-x0;
//				yi=tab.getValue("Y", j)-y0;
//				dist2test=xi*xi+yi*yi;
//				if(dist2test<dist2min){
//					dist2min=dist2test;
//					rind=j;
//				}
//			}
//			xi=tab.getValue("X", rind)-x0;
//			yi=tab.getValue("Y", rind)-y0;
//			_SegFAs[i]=(Roi)RMan.getRoisAsArray()[rind].clone();
//			
//			_SegRois[i]=(Roi)rslice.clone();
//			_SegRois[i].setLocation((int)Math.round(xsl0+xi), (int)Math.round(ysl0+yi));
//			//IJ.log(Math.round(xi)+"   "+Math.round(yi));
//			
//			IJ.run("Clear Results", "");
//
//			islice.setRoi(_SegRois[i]);
//
//			//
//			//islice.close();
//			//
//		}
//		
//		return QuantTrack(icuts,_npoints,_SegRois,_intens);	
//	}
	
	private boolean ProcessERESTrack(ImagePlus _icut, Roi _bl_roi, int _npoints, double[] _intens, Roi [] _SegRois, Roi [] _SegFAs){
		if (DEBUG)
			_icut.show();
		//preprocessing
		IJ.run(_icut, "Gaussian Blur...", "sigma=1 stack");
		//ImageStack icuts=_icut.getStack();
		
		//and now we analyse every slice individually
		//ImageProcessor pslice; //processor for the current slice
		ImagePlus islice;
		Roi rslice;
		double x0;		//coordinates of the FA centre on the first slice
		double y0;
		double xi;		//coordinates of the FA centre on other slices
		double yi;
		double dist2min;
		double dist2test;
		
		IJ.run("Set Measurements...", "area centroid redirect=None decimal=3");
		RoiManager RMan;
		//analysing the first slice
		//pslice=icuts.getProcessor(1);
		islice=Dupl.run(_icut, 1, 1);//islice=new ImagePlus ("Slice",pslice);
		
		//if (DEBUG)
			islice.show();
		
		LocThr.exec(islice,"Niblack",20,5,0,true);
		//IJ.run(islice,"Auto Local Threshold","method=Niblack radius=20 parameter_1=5 parameter_2=0 white");
		
		//IJ.setAutoThreshold(islice, "Otsu dark");
		islice.setRoi(_bl_roi);
		IJ.run(islice, "Analyze Particles...", "size=5-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
		ResultsTable tab=ResultsTable.getResultsTable();

		int pnum=tab.getCounter();
		if (pnum==0){
			islice.close();
			return false;
		}
		int rind=0;
		if (pnum>1){
			double ar=tab.getValue("Area", 0);
			for (int i=1; i<pnum; i++){
				if (tab.getValue("Area", i)>ar){
					ar=tab.getValue("Area", i);
					rind=i;
				}
			}
		}
		rslice=RoiManager.getInstance().getRoisAsArray()[rind];
		int xsl0=rslice.getBounds().x;
		int ysl0=rslice.getBounds().y;
		_SegRois[0]=(Roi)rslice.clone();
		
		//RoiManager.
		IJ.run("Clear Results", "");
		

		
		//now analyse once again without limitation to the bleaching ROI
		IJ.run(islice, "Select None", "");
		IJ.run(islice, "Analyze Particles...", "size=5-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
		tab=ResultsTable.getResultsTable();
		
		pnum=tab.getCounter();
		if (pnum==0){islice.close();return false;}
		rind=0;
		RMan=RoiManager.getInstance();
		int rnum=RMan.getCount();
		if (pnum!=rnum){islice.close();return false;}
		RMan.addRoi(rslice);
		int [] indexes=new int[2];
		for (rind=0; rind<pnum; rind++){
			indexes[0]=rind;
			indexes[1]=pnum;
			RMan.setSelectedIndexes(indexes);
			RMan.runCommand("AND");
			if (islice.getRoi()==null)
				continue;
			else
				break;
			
		}
		_SegFAs[0]=(Roi)RMan.getRoisAsArray()[rind].clone();
		
		x0=tab.getValue("X", rind);
		y0=tab.getValue("Y", rind);
		
		//if (DEBUG)
			islice.close();
		
		IJ.run("Clear Results", "");
		//analyse all the remaining slices
		for (int i=1; i<_npoints; i++){
			//pslice=icuts.getProcessor(i+1);
			//islice=new ImagePlus ("Slice",pslice);
			IJ.run(_icut, "Select None", "");
			islice=Dupl.run(_icut, i+1, i+1);

			
			if (DEBUG)
				islice.show();
			
			LocThr.exec(islice,"Niblack",20,5,0,true);
			//IJ.run(islice,"Auto Local Threshold","method=Niblack radius=20 parameter_1=5 parameter_2=0 white");
			IJ.run(islice, "Analyze Particles...", "size=5-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");

			//IJ.setAutoThreshold(islice, "Otsu dark");
			//IJ.run(islice, "Analyze Particles...", "size=10-Infinity pixel circularity=0.00-1.00 show=Nothing display clear add");
			tab=ResultsTable.getResultsTable();
			pnum=tab.getCounter();
			if (pnum==0) {islice.close();return false;}
			//need to find the closest object to the initial
			dist2min=islice.getWidth()*islice.getWidth()+islice.getHeight()*islice.getHeight();
			rind=0;
			for (int j=0; j<pnum; j++){
				xi=tab.getValue("X", j)-x0;
				yi=tab.getValue("Y", j)-y0;
				dist2test=xi*xi+yi*yi;
				if(dist2test<dist2min){
					dist2min=dist2test;
					rind=j;
				}
			}
			xi=tab.getValue("X", rind)-x0;
			yi=tab.getValue("Y", rind)-y0;
			_SegFAs[i]=(Roi)RMan.getRoisAsArray()[rind].clone();
			
			_SegRois[i]=(Roi)rslice.clone();
			_SegRois[i].setLocation((int)Math.round(xsl0+xi), (int)Math.round(ysl0+yi));
			//IJ.log(Math.round(xi)+"   "+Math.round(yi));
			
			IJ.run("Clear Results", "");

			if (DEBUG){
				RMan.runCommand("Show None");
				islice.setRoi(_SegRois[i]);
				_icut.setSlice(i+1);
				_icut.setRoi(_SegRois[i]);
			}

			islice.close();
		}
		
		if (DEBUG)
			_icut.hide();
		
		return QuantTrack(_icut,_npoints,_SegRois,_intens);	
	}
	

	private boolean QuantTrack(ImagePlus _idat, int _npoints, Roi [] _qrois, double[] _intens){	//quantify intensities in the moving ROI(s)
		if (DEBUG)
			_idat.show();
		ImageStack sdat=_idat.getStack();
		if ((sdat.getSize()!=_npoints)|(_qrois.length!=_npoints)|(_intens.length!=_npoints))return false;
		ImageProcessor imp1;
		ImageStatistics stat;
		
		for (int i=1; i<=_npoints; i++){
			imp1=sdat.getProcessor(i);
			imp1.setRoi(_qrois[i-1]);
			stat=imp1.getStatistics();
			_intens[i-1]=stat.mean;
			if (DEBUG){
				_idat.setSlice(i);
				_idat.setRoi(_qrois[i-1]);
				_idat.updateAndRepaintWindow();
			}
		}
		if (DEBUG)
			_idat.hide();

		return true;
	}
	
	
	private boolean QuantFixed(ImageStack _sdat, int _npoints, Roi _qroi, double[] _intens){		//quantify intensities in the fixed ROI
		ImageProcessor imp1;
		ImageStatistics stat;
		for (int i=1; i<=_npoints; i++){
			imp1=_sdat.getProcessor(i);
			imp1.setRoi(_qroi);
			stat=imp1.getStatistics();
			_intens[i-1]=stat.mean;
		}
		return true;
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
		Class<?> clazz = AH_Quantify_ERES_FRAP_092014_.class;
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
		
		//if (DEBUG)
		//	ImageWindow.setNextLocation((int)Toolkit.getDefaultToolkit().getScreenSize().getWidth()-600,120);

		// run the plugin
		in_pth="Z:\\halavaty\\New\\19062015--repFRAP--Sec23";
		in_fnm="summary_gr1_form.txt";
		out_fold="Analysis_exp15_15042015";
		name_for_anal="TR2";
		
		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
		//this.ProcessData();
		//IJ.runPlugIn(clazz.getName(),"no dialog");
		IJ.runPlugIn(clazz.getName(),"");

	}

}
