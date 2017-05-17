package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import ij.process.ShortProcessor;
import process.segment.ParticleSegmentor;
import process.track.ParticleTracker;
import ij.io.*;
import ij.plugin.ChannelSplitter;
import ij.plugin.PlugIn;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.gui.GenericDialog;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;
import java.lang.Math;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.util.Date;

import automic.utils.imagefiles.ImageOpenerWithBioformats;


public class AH_Quantify_ERES_FRAP_012015_ implements PlugIn {

	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	private static int nprebl=10;			// number of prebleach time points.	
	
	private static String in_pth="";
	private static String in_fnm="";
	private static String out_pth="";
	private static String out_fold="Analysis";	//folder where output files are stored
	private static String name_for_anal="TR2";
	private static boolean constRoiSz=true;
	private File out_fld;
	private static int suc_cnt=0;
	private static int fl_cnt=0;
	private static int max_step=10;
	
	private static  RoiManager rMan;
	private static ParticleSegmentor PSegm=null;
	private static ParticleTracker PTrack=null;

	private int dt_num;												//number of datasets
	private AutoFRAPTableModel exp_table;		//information about datasets
	private AnalysisRecord an_rec=null;
	
	class AnalysisRecord{
		//Analysis Exit codes
		public static final int FINE_CODE=0;
		public static final int EMPTY_IMAGEPLUS_CODE=1;
		public static final int NO_BL_PARTICLE_CODE=2;
		public static final int NO_TRACK_CODE=4;
		public static final int UNKNOWN_EXCEPTION_CODE=8;
		public static final int NO_EXP_FILE_CODE=16;
		public static final int WRONG_EXP_DIM_CODE=32;
		public static final int TIME_TAGS_ERR_CODE=64;
		public static final int SEGM_ERR_CODE=128;
		public static final int TRACK_ERR_CODE=256;
		public static final int QUANT_ERR_CODE=512;
		public static final int WRITE_ERR_CODE=1024;
		
		private static final String delim="\t";
		
		

		public String dt="";
		public String FileName="";
		public double integrated=-1;
		public double msd=-1;
		public int wellNum=-1;
		public int posNum=-1;
		public int subPosNum=-1;
		
		int succ_code=0;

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

			bufsumfl.write("Exit_MSG");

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
			

			switch (succ_code){
				case FINE_CODE:
					bufsumfl.write("Fine");
					break;
				case EMPTY_IMAGEPLUS_CODE:
					bufsumfl.write("Fine");
					break;
				case NO_BL_PARTICLE_CODE:
					bufsumfl.write("No bleached particle");
					break;
				case NO_TRACK_CODE:
					bufsumfl.write("No continous FRAP track");
					break;
				case UNKNOWN_EXCEPTION_CODE:
					bufsumfl.write("Unknown exception");
					break;
				case NO_EXP_FILE_CODE:
					bufsumfl.write("No experimental file found");
					break;
				case WRONG_EXP_DIM_CODE:
					bufsumfl.write("Wrong experimental dimensions");
					break;
				case TIME_TAGS_ERR_CODE:
					bufsumfl.write("Failed extracting time tags");
					break;
				case SEGM_ERR_CODE:
					bufsumfl.write("Segmentation error");
					break;
				case TRACK_ERR_CODE:
					bufsumfl.write("Tracking error");
					break;
				case QUANT_ERR_CODE:
					bufsumfl.write("Quantification error");
					break;
				case WRITE_ERR_CODE:
					bufsumfl.write("Export analysis error");
					break;

					
				default:
					bufsumfl.write("Unknown code");
			}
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
			//gd_in.addStringField("Use name for analysis: ", name_for_anal);
			gd_in.addCheckbox("Constant Roi size (moving mask)", constRoiSz);

			gd_in.showDialog();
			if (gd_in.wasCanceled()){
				IJ.log("Plugin is aborted by user.");
				return;
			}
	    
			nprebl=(int)gd_in.getNextNumber();
			out_fold=gd_in.getNextString();
			//name_for_anal=gd_in.getNextString();
			constRoiSz=gd_in.getNextBoolean();
	   
	    //
			IJ.log("Input parameters");
			IJ.log("Number of prebleach time points: "+ nprebl);
			IJ.log("Output folder name: "+ out_fold);
			//IJ.log("Use name for analysis: "+ name_for_anal);
			IJ.log("Constant Roi size (moving mask): "+ constRoiSz);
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

		PSegm=new ParticleSegmentor(0,5);
		PTrack=new ParticleTracker(out_pth,max_step,false);

		//Open and read file with parameters of experiments
		try{
			this.exp_table=new AutoFRAPTableModel(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Unable to load summary file");
			return;
		}
		dt_num=exp_table.getRowCount();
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
			an_rec=new AnalysisRecord();
			if (exp_table.getSuccess(i)>0){// process successful acquisitions
				IJ.freeMemory();
				
				enm=exp_table.getFileName(i, name_for_anal);///!!!!why null
				enm=enm.substring(0,enm.lastIndexOf('.'));

				fl_cnt++;
				try{
					fnm=exp_table.getFileAPth(i, "TR2");
					if (fnm!=null)
						succ=ProcFlERES(fnm,enm);
					else
						succ=AnalysisRecord.NO_EXP_FILE_CODE;
				}catch (Exception e){
					succ=AnalysisRecord.UNKNOWN_EXCEPTION_CODE;
				}
				an_rec.succ_code=succ;
				if (succ==AnalysisRecord.FINE_CODE){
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

	}
	
	private int ProcFlERES(String _in_file, String _name) throws Exception{//currently assume always one channel for simplicity
		an_rec.FileName=_name;
//		int an_success=-1;
		
		rMan.runCommand("Reset");
		ImagePlus init=null;
		try{
			init=ImageOpenerWithBioformats.openImage(_in_file,false);
		}catch (Exception e){
			return AnalysisRecord.NO_EXP_FILE_CODE;
		}
		IJ.run(init, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		
		if (init==null)
			return AnalysisRecord.EMPTY_IMAGEPLUS_CODE;
		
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
			return AnalysisRecord.WRONG_EXP_DIM_CODE;
		}
		IJ.run(init, "Grays", "");// convert LUT to gray scale

		int npoints=init.getNFrames();
		
		//quantify FRAP region
		double [] time=new double[npoints];
		double [] frap_intens=null;
				
		//get time tags
		try{
			ImageOpenerWithBioformats.getTimeTags(_in_file, time);
		}catch (Exception e){
			init.changes=false;
			init.close();
			return AnalysisRecord.TIME_TAGS_ERR_CODE;
		}
		
		//find upper left corner of the region to cut and position of the bleached ROI inside this region
		Roi bl_roi=ImageOpenerWithBioformats.getImageRois(_in_file)[0];
		rMan.runCommand("Reset");
		ImagePlus iseg=null;
		try{
			iseg=PSegm.segstack(init, null, false, ParticleAnalyzer.SHOW_ROI_MASKS, "TopHat");
		}catch (Exception ex){
			init.changes=false;
			init.close();
			return AnalysisRecord.SEGM_ERR_CODE;
		}
		
		//tracking - get transformed file
		try{
			PTrack.matchstack(iseg, _name);
		}catch (Exception ex){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			return AnalysisRecord.TRACK_ERR_CODE;
		}
		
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
			return AnalysisRecord.NO_BL_PARTICLE_CODE;
		}
		
		//check if the particle exists on the first and on the last frame
		/**
		 * change code in order to get parts of the tracks as well
		 */
		if ((PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(1), eind)==null)||(PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(npoints), eind)==null)){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			return AnalysisRecord.NO_TRACK_CODE;
		}
		
		
		Roi[] tr_rois=new Roi[npoints];
		for (int j=0;j<npoints;j++){
			tr_rois[j]=PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), eind);
		}
		IJ.run(init, "Gaussian Blur...", "sigma=1 stack");
		//IJ.run(init, "Subtract Background...", "rolling=20 stack");
		ParticleQuantifier pq=new ParticleQuantifier(1,2);
		frap_intens=pq.MeasureStackMov(init, tr_rois, tr_rois[0], null, null);//QuantTrack(init,npoints,tr_rois);
		if (frap_intens==null){
			init.changes=false;
			init.close();
			iseg.changes=false;
			iseg.close();
			return AnalysisRecord.QUANT_ERR_CODE;
		}
		ImageProcessor pinit=init.getStack().getProcessor(1);
		pinit.setRoi(tr_rois[0]);
		ImageStatistics st=pinit.getStatistics();
		an_rec.integrated=st.mean*st.area;
		an_rec.msd=getMSD(init,tr_rois,npoints);
		
		//put data to the datagrid
		DataGrid dg_out;
		dg_out=new DataGrid(npoints,2);
		dg_out.setHeaderValue(0, "Time");
		dg_out.setHeaderValue(1, "FRAP");
		
		dg_out.setColumnValues(0,time);
		dg_out.setColumnValues(1,frap_intens);

//save table
		try {
			dg_out.writeToFile(new File(out_fld, /*"frap_"+*/_name+".txt"));
		} catch (IOException e) {
			return AnalysisRecord.WRITE_ERR_CODE;
		}		

		rMan.runCommand("Reset");		
		
		init.changes=false;
		init.close();
		iseg.changes=false;
		iseg.close();

		return AnalysisRecord.FINE_CODE;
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

/*	private double[] ProcessERESTrack(ImagePlus _icut, Roi _bl_roi, int _npoints, Roi [] _SegRois, Roi [] _SegFAs){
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
			return null;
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
		if (pnum==0){islice.close();return null;}
		rind=0;
		RMan=RoiManager.getInstance();
		int rnum=RMan.getCount();
		if (pnum!=rnum){islice.close();return null;}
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
			if (pnum==0) {islice.close();return null;}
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
		
		return QuantTrack(_icut,_npoints,_SegRois);	
	}
*/	

/*	private double[] QuantTrack(ImagePlus _idat, int _npoints, Roi [] _qrois){	//quantify intensities in the moving ROI(s)
		if (DEBUG)
			_idat.show();
		ImageStack sdat=_idat.getStack();
		if ((sdat.getSize()!=_npoints)||(_qrois.length!=_npoints))return null;
		double [] intens=new double[_npoints];
		ImageProcessor imp1;
		ImageStatistics stat;
		
		for (int i=1; i<=_npoints; i++){
			imp1=sdat.getProcessor(i);
			imp1.setRoi(_qrois[i-1]);
			stat=imp1.getStatistics();
			intens[i-1]=stat.mean;
			if (DEBUG){
				_idat.setSlice(i);
				_idat.setRoi(_qrois[i-1]);
				_idat.updateAndRepaintWindow();
			}
		}
		if (DEBUG)
			_idat.hide();

		return intens;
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
*/	
	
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
		Class<?> clazz = AH_Quantify_ERES_FRAP_012015_.class;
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
		in_pth="C:\\Halavatyi_Work\\temp_data\\13032015__AutoFRAP__Sec31";
		in_fnm="summary_tst4.txt";
		out_fold="Analysis_new";
		name_for_anal="TR2";
		
		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
		//this.ProcessData();
		//IJ.runPlugIn(clazz.getName(), "no dialog");
		IJ.runPlugIn(clazz.getName(), "");

	}

}
