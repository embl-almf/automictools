package automic.postaq.protocols;
import ij.IJ;
import ij.ImageJ;
import ij.io.*;
import ij.plugin.PlugIn;
import ij.gui.GenericDialog;


public class Process_FRAP_ERES_plugin implements PlugIn {
	Process_FRAP_ERES EresFRAPProcessor=null;
	
	String rootPath;
	String analysisFolderName="Analysis1";
	String inputTableFileName;
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){
			EresFRAPProcessor=new Process_FRAP_ERES();

			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose summary file for analysis", null);
			rootPath=dlo.getDirectory();
			inputTableFileName=dlo.getFileName();
			if (inputTableFileName==null){
				return; //stop if input file was not selected 
			}

			
			
			//create new generic dialog and fill-in settings
			GenericDialog gd_in=new GenericDialog("Input parameters for quantifying FRAP at ERES");
			//gd_in.addNumericField("Number of prebleach time points: ", nprebl,0);
			gd_in.addStringField("Analysis folder name: ", analysisFolderName);
			//gd_in.addCheckbox("Constant Roi size (moving mask)", constRoiSz);

			gd_in.showDialog();
			if (gd_in.wasCanceled()){
				IJ.log("Plugin is aborted by user.");
				return;
			}
	    
			//nprebl=(int)gd_in.getNextNumber();
			analysisFolderName=gd_in.getNextString();
			//constRoiSz=gd_in.getNextBoolean();
	   
	    //
			//IJ.log("Input parameters");
			//IJ.log("Number of prebleach time points: "+ nprebl);
			//IJ.log("Analysis folder name: "+ analysisFolderName);
			//IJ.log("Constant Roi size (moving mask): "+ constRoiSz);
			//IJ.log("*******");
	    //
			
			//parse input
			EresFRAPProcessor.dataPath=rootPath;
			EresFRAPProcessor.subPathAnalysis=analysisFolderName;
			EresFRAPProcessor.globalExperimentTableName=inputTableFileName;
			EresFRAPProcessor.mergeTableName="summary_Processed.txt";
			EresFRAPProcessor.tempTableName="summary_Processed_temp.txt";
			

		}
		try{
			EresFRAPProcessor.runProtocol();
		}catch (Exception e){
			IJ.error("Exception raised when processing data.\nPlugin will stop");
			return;
		}
	}
	
//	private void ProcessData()throws Exception{
//	    //initial ImageJ settings
//		TextRoi.setFont("Times New Roman", 14, 1, true);
//		IJ.setForegroundColor(255, 255, 255);
//		IJ.setBackgroundColor(0, 0, 0);
//		Roi.setColor(Color.ORANGE);
//		rMan=ROIManipulator2D.getEmptyRm();
//		
//		
//		// create output folder
//		out_fld=new File(in_pth,out_fnm);
//		//in the debug mode create previous analysis directory if it is exists
//		if(out_fld.isDirectory()){
//			if(IJ.showMessageWithCancel("Output directory already exixts", "Press YES to Rewrite output directory and continue or NO to stop plugin"))
//				FileUtils.deleteDirectory(out_fld);
//			else 
//				return;
//		}
//		if (!out_fld.mkdir()){
//			IJ.error("Unable to create output directory.\nPlugin will stop");
//			return;
//		}
//		out_pth=out_fld.getAbsolutePath();
//		
//		rois_Fld=new File(in_pth,rois_FldNm);
//		if(rois_Fld.isDirectory()){
//			if(IJ.showMessageWithCancel("Rois directory already exixts", "Press YES to Rewrite output directory and continue or NO to stop plugin"))
//				FileUtils.deleteDirectory(rois_Fld);
//			else 
//				return;
//		}
//		if (!rois_Fld.mkdir()){
//			IJ.error("Unable to create Rois directory.\nPlugin will stop");
//			return;
//		}
//		
//		PSegm=new ParticleSegmentor(0,5);
//		PTrack=new ParticleTracker(out_pth,max_step,false);
//
//		//Open and read file with parameters of experiments
//		try{
//			this.exp_table=new AutoFRAPTableModel(new File(in_pth,in_fnm));
//		}catch (Exception ex){
//			IJ.error("Unable to load summary file");
//			return;
//		}
//		dt_num=exp_table.getRowCount();
//		IJ.log("Summary file is loaded. It contains information about "+dt_num+" datasets");
//
//		out_Fl=new File(in_pth,out_fnm+".txt");
//		InCols=exp_table.getColumnNames();
//		OutCols = (String[])ArrayUtils.addAll(InCols, AnalysisRecord.AdditCols);
//		out_table=new AutoFRAPTableModel(1,in_pth, OutCols);
//		out_table.WriteNew(out_Fl, false);
//
//		
//		//IJ.redirectErrorMessages(true);
//		String datasNm,fnm;		//Dataset Name
//		suc_cnt=0;	// number of successfully processed files
//		fl_cnt=0;		//number of successfully acquired datasets
//		int succ;
//		for(int i=0;i<dt_num;i++){
//			for(String colNm:InCols){
//				out_table.setStringValue(exp_table.getStringValue(colNm, i), colNm, 0);
//			}
//			for(String colNm:AnalysisRecord.AdditCols){
//				out_table.setStringValue(AutoFRAPTableModel.NullString, colNm, 0);
//			}
//			datasNm="DS"+String.format("%04d", i+1);
//			out_table.setStringValue(datasNm,"Dataset",0);
//			
//			succ=0;
//			an_rec=new AnalysisRecord();
//			an_rec.wellNum=Utils.getNumTag(out_table.getFileName(0, "AQ"), 'W');
//			an_rec.posNum=Utils.getNumTag(out_table.getFileName(0, "AQ"), 'P');
//			an_rec.subPosNum=Utils.getNumTag(out_table.getFileName(0, "TR1"), 'P');
//			
//			if (exp_table.getSuccess(i)>0){// process successful acquisitions
//				IJ.freeMemory();
//				fl_cnt++;
//				try{
//					fnm=exp_table.getFileAPth(i, "TR2");
//					if (fnm!=null)
//						succ=ProcFlERES(fnm,datasNm);
//					else
//						succ=AnalysisRecord.NO_EXP_FILE_CODE;
//				}catch (Exception e){
//					succ=AnalysisRecord.UNKNOWN_EXCEPTION_CODE;
//				}
//				an_rec.succ_code=succ;
//				if (succ==AnalysisRecord.FINE_CODE){
//					IJ.log("+ Dataset "+ datasNm +" was processed sucessfully.");
//					suc_cnt++;
//				}else{
//					IJ.log("- Dataset "+ datasNm +" was not processed. Error messsge: "+an_rec.getSuccessWord(succ));
//				}
//				an_rec.addRecordToTbModel(out_table, 0);
//			}
//			out_table.AddRecToFl(out_Fl, 0);
//		}
//		
//		IJ.log("!Plugin finished its job");
//		IJ.log(""+fl_cnt+" files were tried for analysis");
//		IJ.log(""+suc_cnt+" files were processed successfully");
//
//	}
//	
//	private int ProcFlERES(String _in_file, String _name) throws Exception{//currently assume always one channel for simplicity
//		
//		rMan.runCommand("Reset");
//		ImagePlus init=null;
//		try{
//			init=LSMprocessor.OpenLSM(_in_file, true,false);
//		}catch (Exception e){
//			return AnalysisRecord.NO_EXP_FILE_CODE;
//		}
//		IJ.run(init, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
//		
//		if (init==null)
//			return AnalysisRecord.EMPTY_IMAGEPLUS_CODE;
//		
//		if (DEBUG)
//			init.show();
//
//		//get the first channel if more than one
//		if (init.getNChannels()>1){
//			int nc=init.getNChannels();
//			ImagePlus[] init_st=ChannelSplitter.split(init);
//			init.close();
//			init=init_st[0];
//			for(int j=1;j<nc;j++)
//				init_st[j].close();
//		}
//		if (DEBUG)
//			init.show();
//
//		
//		if (init.getNDimensions()!=3){//expect time stack with one channel
//			init.changes=false;
//			init.close();
//			return AnalysisRecord.WRONG_EXP_DIM_CODE;
//		}
//		IJ.run(init, "Grays", "");// convert LUT to gray scale
//
//		int npoints=init.getNFrames();
//		
//		//quantify FRAP region
//		double [] time=new double[npoints];
//		double [] frap_intens=null;
//				
//		//get time tags
//		try{
//			LSMprocessor.getTimeTags(_in_file, time);
//		}catch (Exception e){
//			init.changes=false;
//			init.close();
//			return AnalysisRecord.TIME_TAGS_ERR_CODE;
//		}
//		
//		//find upper left corner of the region to cut and position of the bleached ROI inside this region
//		Roi bl_roi=rMan.getRoisAsArray()[0];
//		rMan.runCommand("Reset");
//		ImagePlus iseg=null;
//		try{
//			iseg=PSegm.segstack(init, null, false, ParticleAnalyzer.SHOW_ROI_MASKS, "TopHat");
//		}catch (Exception ex){
//			init.changes=false;
//			init.close();
//			return AnalysisRecord.SEGM_ERR_CODE;
//		}
//		
//		if (DEBUG)
//			iseg.show();
//		
//		//tracking - get transformed file
//		try{
//			PTrack.matchstack(iseg, _name);
//		}catch (Exception ex){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return AnalysisRecord.TRACK_ERR_CODE;
//		}
//		
//		if (DEBUG)
//			iseg.show();
//		//
//		
//		//find if the particle inside bleached roi at bleached time point
//		//iseg.setRoi(bl_roi);
//		ImageStack sseg=iseg.getStack();
//		ShortProcessor cproc=(ShortProcessor)sseg.getProcessor(nprebl);
//		ShapeRoi[] cand=PTrack.CntMasksToSRois(cproc,new ShapeRoi(bl_roi));
//		ShapeRoi eroi=PTrack.ClosestSRoi(new ShapeRoi(bl_roi), cand);
//		int eind=PTrack.getRoiValue(cproc, eroi);
//		if ((eroi==null)||(eind==0)){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return AnalysisRecord.NO_BL_PARTICLE_CODE;
//		}
//		
//		//check if the particle exists on the first and on the last frame
//		/**
//		 * change code in order to get parts of the tracks as well
//		 */
//		if ((PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(1), eind)==null)||(PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(npoints), eind)==null)){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return AnalysisRecord.NO_TRACK_CODE;
//		}
//		
//		
//		Roi[] tr_rois=new Roi[npoints];
//		for (int j=0;j<npoints;j++){
//			tr_rois[j]=PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), eind);
//		}
//		IJ.run(init, "Gaussian Blur...", "sigma=1 stack");
//		ParticleQuantifier pq=new ParticleQuantifier(1,2);
//		frap_intens=pq.MeasureStackMov(init, tr_rois, tr_rois[0], null, null);//QuantTrack(init,npoints,tr_rois);
//		if (frap_intens==null){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return AnalysisRecord.QUANT_ERR_CODE;
//		}
//		ImageProcessor pinit=init.getStack().getProcessor(1);
//		pinit.setRoi(tr_rois[0]);
//		ImageStatistics st=pinit.getStatistics();
//		an_rec.integrated=st.mean*st.area;
//		an_rec.msd=getMSD(init,tr_rois,npoints);
//		
//		//put data to the datagrid
//		DataGrid dg_out;
//		dg_out=new DataGrid(npoints,2);
//		dg_out.setHeaderValue(0, "Time");
//		dg_out.setHeaderValue(1, "FRAP");
//		
//		dg_out.setColumnValues(0,time);
//		dg_out.setColumnValues(1,frap_intens);
//
////save table
//		try {
//			dg_out.writeToFile(new File(out_fld, /*"frap_"+*/_name+".txt"));
//		} catch (IOException e) {
//			return AnalysisRecord.WRITE_ERR_CODE;
//		}		
//
//		rMan.runCommand("Reset");		
//		
//		init.changes=false;
//		init.close();
//		iseg.changes=false;
//		iseg.close();
//
//		return AnalysisRecord.FINE_CODE;
//	}
//	
//	private double getMSD(ImagePlus _im,Roi [] _rois,int _np){
//		if (DEBUG)
//			_im.show();
//		ImageStack st=_im.getStack();
//		ImageProcessor pr;
//		ImageStatistics stat;
//		double [] x=new double[_np];
//		double [] y=new double[_np];		
//		for (int i=0;i<_np;i++){
//			pr=st.getProcessor(i+1);
//			pr.setRoi(_rois[i]);
//			stat=pr.getStatistics();
//			x[i]=stat.xCenterOfMass;
//			y[i]=stat.yCenterOfMass;
//			if (DEBUG){
//				_im.setPosition(i+1);
//				_im.updateAndRepaintWindow();
//			}
//		}
//
//		double res=0;
//		for (int i=1;i<_np;i++){
//			res+=Math.pow(x[i]-x[0],2)+Math.pow(y[i]-y[0],2);
//		}
//		if (_np>1)
//			res/=_np-1;
//		
//		return res;
//	}
//

	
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
		Class<?> clazz = Process_FRAP_ERES_plugin.class;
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
		
		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
		//this.ProcessData();
		IJ.runPlugIn(clazz.getName(), "");

	}

}
