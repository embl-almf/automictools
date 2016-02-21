package automic.online.jobdistributors;

import ij.IJ;
import ij.Prefs;
import ij.io.DirectoryChooser;
import ij.plugin.PlugIn;
import ij.gui.GenericDialog;
import ij.gui.WaitForUserDialog;

import java.awt.Toolkit;
import java.lang.Exception;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import ah.utils.Utils;
import automic.online.jobs.AbstractJob;
import automic.table.TableModel;
import embl.almf.RunJythonOnMonitoredFiles;
import embl.almf.Close_all_forced;

public abstract class JobDistributor_Abstract extends RunJythonOnMonitoredFiles implements PlugIn {

//	private static final String roi_wd="exp_rois";
	public static int xvis=Toolkit.getDefaultToolkit().getScreenSize().width-600;
	public static int yvis=120;
			
	private static String pth="";

	private static boolean showDemo=true;
	private static boolean analChange=false;
//	private static int pt_num=6;
//	private static double defzpos=1.0;
	
//	private String roi_pth=null;
	
	private TableModel outTbl=null;
//	private Overlay ovl=null;
	private int except_cnt=0;
	private ExceptionWriter ewr=null;

	private final Close_all_forced closer=new Close_all_forced();
	private String Exper_nm=null;
	private String curImgFnm=null;
	HashJobImg curImgJob;
	private File imgFile=null;
//	private static String[] ColTags=null;
	
	protected class HashJobImg{
		private String fileTag;
		private String colTag;
		private AbstractJob Job;
		
		public HashJobImg(String _fileTag, String _colTag, Class<?> _JobClass)/*throws Exception*/{
			this.fileTag=_fileTag;
			this.colTag=_colTag;
			if ((_JobClass==null)||(!AbstractJob.class.isAssignableFrom(_JobClass)))
				Job=null;
			else{
				try{
					Job=(AbstractJob)_JobClass.newInstance();    //  ();
				}catch (Exception ex){
					Utils.generErrMsg("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
				}
			}
		}
		
		public HashJobImg(String _fileTag, String _colTag, AbstractJob _Job)/*throws Exception*/{
			this.fileTag=_fileTag;
			this.colTag=_colTag;
			Job=_Job;
		}

		public HashJobImg(String _fileTag, String _colTag)/*throws Exception*/{
			this.fileTag=_fileTag;
			this.colTag=_colTag;
			Job=null;
		}
		
		public AbstractJob getJob(){
			return Job;
		}
		
		public String getFileTag(){
			return fileTag;
		}
		
		public String getColTag(){
			return colTag;
		}
		
		public void runJob(TableModel _tbl, int _dind)throws Exception{
			Job.doJob(_tbl);
		}
		
		public boolean goodforFnm(String _fnm){
			return _fnm.indexOf(fileTag)>0;
		}
		
		public boolean hasJob(){
			return Job!=null;
		}
		
	}
	
	private List<HashJobImg> JobList=null;
	
	public HashJobImg getHashByFTag(String _fTag){
		for (HashJobImg hs:JobList){
			if (hs.getFileTag().equals(_fTag))
				return hs;
		}
		return null;
	}
	
	public HashJobImg getHashForFnm(String _fnm){
		for (HashJobImg hs:JobList){
			if (hs.goodforFnm(_fnm))
				return hs;
		}
		return null;
	}
	
	protected abstract void  constructJobList();
	protected abstract TableModel constructTabModel();

	protected void setExpNm(String _expNm){
		Exper_nm=_expNm;
	}

	protected String getExpNm(){
		return Exper_nm;
	}

	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){
			if(!runStartDialog())
				IJ.showMessage("Job distributor was aborted by user.");
		}
		
		try{
			//Start monitoring
			IJ.log("Start monitoring");
			this.setWatchpath(pth);
			this.constructJobList();
			outTbl=this.constructTabModel();
			outTbl.setRootPath(pth);
			try{
				this.startMonitoring();
			}catch (Exception e){
				IJ.log("Unable to start monitoring");
				return;
			}
			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
			this.stopMonitor();
			IJ.log("Stop monitoring");
			IJ.log(this.except_cnt+" exceptions were raised");
		}catch (Exception e){
			IJ.error("Exception raised when trying to monitor files.\nPlugin will stop");
			return;
		}
	}
	
	
	private boolean runStartDialog(){
		
		//create new generic dialog and fill-in settings
		GenericDialog gd_start=new GenericDialog("Monitoring startup");
		gd_start.addCheckbox("Analyse changed files", Prefs.getBoolean("automic.JobDistributor_analChange", analChange));
		gd_start.addCheckbox("Show demo", Prefs.getBoolean("automic.JobDistributor_showDemo", showDemo));

		gd_start.showDialog();
      	if (gd_start.wasCanceled())
      		return false;
      	analChange=gd_start.getNextBoolean();
      	showDemo=gd_start.getNextBoolean();
      	
		DirectoryChooser.setDefaultDirectory(Prefs.getString("automic.JobDistributor_pth",pth));
		DirectoryChooser dc = new DirectoryChooser ("Set root directory for Online Image Analysis");
		pth = dc.getDirectory();
		if (pth==null)
			return false;
		pth=new File(pth).getAbsolutePath();//needed to remove last "\\" that sometimes appears in the path
    //
		IJ.log("Input parameters");
		IJ.log("Analyse changed files: "+ analChange);
		IJ.log("Show demo: "+ showDemo);
		IJ.log("Root directory: "+ pth);
		IJ.log("*******");
    //
		//save prefecences for future use
		Prefs.set("automic.JobDistributor_analChange", analChange);
		Prefs.set("automic.JobDistributor_showDemo", showDemo);
		Prefs.set("automic.JobDistributor_pth", pth);
		
		return true;
	}

	public JobDistributor_Abstract(){
		super();
		JobList=new ArrayList<HashJobImg>();
//		List<String> ctags=new ArrayList<String>();
//		for (ImgType itp:ImgType.values())
//			ctags.add(itp.getColTag());
//		
//		ColTags=ctags.toArray(new String[ctags.size()]);
	}
	
	public void addImgJob(String _fileTag,String _colTag,Class<?> _JobClass)/*throws Exception*/{
		JobList.add(new HashJobImg(_fileTag,_colTag,_JobClass));
	}
	
	public void addImgJob(String _fileTag,String _colTag,AbstractJob _Job)/*throws Exception*/{
		JobList.add(new HashJobImg(_fileTag,_colTag,_Job));
	}
	
	public void addImgJob(String _fileTag,String _colTag){
		JobList.add(new HashJobImg(_fileTag,_colTag));
	}
	
	public List<HashJobImg> getJobList(){
		return JobList;
	}
	
	
	public void RunDistributor()throws Exception{
		closer.run("");//IJ.run("Close all forced","");
		IJ.freeMemory();
		IJ.log ("Current memory is: " + IJ.currentMemory());
		curImgFnm=imgFile.getName();
		
		curImgJob=this.getHashForFnm(curImgFnm);
		
		outTbl.setFileApth(0, imgFile, curImgJob.getColTag(), "IMG");
		
		if(!curImgJob.hasJob()){
			IJ.log("This is unclassified image. Do nothing currently");
			return;
		}
		
		curImgJob.runJob(outTbl, 0);
		
		if (showDemo)
			curImgJob.getJob().visualise(xvis,yvis);
	}
	
//	private void ProcessAutofocus()throws Exception{
//		Exper_nm=curImgFnm.substring(0, curImgFnm.indexOf(ImgType.AutoFocus.getTag()));
//		this.counter=0;
//		cell_sort=null;
//		best_cell=null;
//		
//		//find focus and send to the microscope macro
//		img.setRoi(0,0,img.getWidth(), img.getHeight());
//		double [] vals=new ProfilePlot(img,true).getProfile();
//		int npoints=vals.length;
//		double maxv=0;
//		int maxind=-1;
//		for (int i=0;i<npoints;i++){
//			if (vals[i]>maxv){
//				maxind=i;
//				maxv=vals[i];
//			}
//		}
//		
//		Line ln=new Line(0,maxind,img.getWidth(),maxind);
//		ln.setStrokeColor(Color.ORANGE);
//		ovl.add(ln);
//		
//		ZeissKeys.submitCommandsToMicroscope("focus", ""+(img.getWidth()-1)/2.0,"0",""+maxind,"","","","","");
//		
//	}
	
//	private void ProcessNegMasks()throws Exception{
//		cell_sort=Job_FRAPCellSegm.SegmCellsRed_Stack(img, 1);
//		if (cell_sort!=null){	
//			for (Roi cs:cell_sort){
//				cs.setStrokeColor(Color.cyan);	
//				ovl.add(cs);
//			}
//		}
//		ROIManipulator.remSliceInfo(ovl);
//	}
	
//	private void ProcessGldImg()throws Exception{
////		if (cell_sort!=null)
////			cell_sort=Job_CellFlFilt.SelectCellFluorMaxPr(img, cell_sort, 1, 30.0);
//		if (cell_sort!=null){
//			cell_sort=Job_CellFlFilt.SelectCellGld(img, cell_sort,2);
//			AH_ROIManipulator.addOvlToOvl(ovl, Job_CellFlFilt.getOvl());
//		}
//		if(cell_sort!=null)
//			AH_ROIManipulator.addRoisToOvl(ovl, cell_sort);
//		AH_ROIManipulator.remSliceInfo(ovl);
//	}
	
	
//	private void ProcessYFPImg()throws Exception{
//		lPixSz=img.getCalibration().pixelWidth;
//		if (cell_sort!=null){
//			cell_sort=Job_CellFlFilt. SelectCellFluorMaxPr(img, cell_sort,1,100.0);
//		}
//		if (cell_sort==null){
//			best_cell=null;
//			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable cell is not found");
//			this.RecordSummDatasetSucc(false);
//			return;
//		}
//		
//		best_cell=cell_sort[rndGen.nextInt(cell_sort.length)];
//			
//		best_cell.setStrokeColor(Color.yellow);
//
//		for (int i=0;i<cell_sort.length;i++){
//			cell_sort[i].setName("c"+Integer.toString(i+1));
//			ovl.add(cell_sort[i]);
//		}
//		ImagePlus gldImg=AH_LSMprocessor.OpenLSM(outTbl.getFile(0, ImgType.CellsmCherry.getColTag(), "IMG"));
//		Roi [] gldRois=Job_GolgiSegm.SegGolgiMax(gldImg, best_cell, 1);
//		Roi bigGld=AH_ROIManipulator.selBiggestRoi(gldImg, gldRois);
//		bigGld.setStrokeWidth(2);
//		bigGld.setStrokeColor(Color.PINK);
//		ovl.add(bigGld);
//		Roi allGld=AH_ROIManipulator.RoiUnion(gldRois);
//		allGld.setStrokeColor(Color.PINK);
//		ovl.add(allGld);
		
		
		
//		ShapeRoi shapeGld=new ShapeRoi(RoiEnlarger.enlarge(bigGld, 10));
//		ShapeRoi zoneA=new ShapeRoi(best_cell);
//		zoneA.and(shapeGld);
//		ShapeRoi zoneB=new ShapeRoi(best_cell);
//		zoneB.not(zoneA);

		
//		ROIManipulator.remSliceInfo(ovl);
		
//		if(AH_ROIManipulator.isEmptyRoi(zoneA)||AH_ROIManipulator.isEmptyRoi(zoneB)){
//			AH_ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Zone definition problem");
//			this.RecordSummDatasetSucc(false);
//			return;
//		}

//		Point2D.Double [] ptsA,ptsB;
//		ptsA=AH_ROIManipulator.genRandPoints(zoneA, pt_num/2);
//		ptsB=AH_ROIManipulator.genRandPoints(zoneB, pt_num/2);
		
//		pts=new Point2D.Double [pt_num];
//		for (int ij=0;ij<pt_num/2;ij++){
//			pts[2*ij]=ptsA[ij];
//			pts[2*ij+1]=ptsB[ij];
//		}
		
//		pts=ROIManipulator.genRandPoints(best_cell, pt_num);
//
//		String xstr="";
//		String ystr="";
//		String zstr="";
//		double x;
//		double y;
//		PointRoi pr;
//		for (int i=0;i<pt_num;i++){
//			if (i>0){
//				xstr+=";";
//				ystr+=";";
//				zstr+=";";
//			}
//			x=pts[i].getX();
//			y=pts[i].getY();
//			xstr+=x;
//			ystr+=y;
//			zstr+=defzpos;
//			pr=new PointRoi(x,y);
//			pr.setName("p"+Integer.toString(i+1));
//			ovl.add(pr);
//		}
//		
//		ROIManipulator.remSliceInfo(ovl);
//
//		ZeissKeys.submitCommandsToMicroscope("trigger1", xstr, ystr, zstr,null,null,null,null,"");
//		//remedy because trigger job does not accept z position with script modified by Tischi
//		
//		//AH_ZeissKeys.submitCommandsToMicroscope("focus;trigger1", xstr,ystr,zstr,"","","","","");
//	}
	
//	private void CleanHighZoomRec()throws Exception{
//		outTbl.cleanRecField(0,"Zoom.X_NUM");
//		outTbl.cleanRecField(0,"Zoom.Y_NUM");
//		outTbl.cleanFileRec(0, ImgType.ZoomStackYFP.colTag, "IMG");
//		outTbl.cleanFileRec(0, ImgType.FrapYFP.colTag, "IMG");
//	}
	
//	private void ProcessZoomImg()throws Exception{
//		best_eres=null;
////		this.CleanHighZoomRec();
//		outTbl.setNumVal(pts[counter].getX(), 0, "Zoom.X");// .setStringValue(Double.toString(pts[counter].getX()), "Zoom_X", 0);
//		outTbl.setNumVal(pts[counter].getY(), 0, "Zoom.Y");//.setStringValue(Double.toString(pts[counter].getY()), "Zoom_Y", 0);
//		double pixRatio=lPixSz/img.getCalibration().pixelWidth;
//		IJ.run(img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
//		Roi [] good_eres=null;
//		Job_ERESSegm_new.SetParams(1,4,10,10,100,17,254,15);
//		good_eres=Job_ERESSegm_new.SegFiltERES_stack(img,best_cell,pts[counter].getX(),pts[counter].getY(),pixRatio);
//		if(good_eres!=null){
//			int best_ind=rndGen.nextInt(good_eres.length);
//			for (int i=0;i<good_eres.length;i++){
//				good_eres[i].setStrokeColor(Color.cyan);
//				ovl.add(good_eres[i]);
//			}
//			best_eres=good_eres[best_ind];
//			best_eres.setStrokeColor(Color.YELLOW);
//			int zpos=best_eres.getPosition();
//			img.setZ(zpos);
//			img.setRoi(best_eres);
//			ImageStatistics best_stat=img.getStatistics(ImageStatistics.CENTER_OF_MASS);
//			IJ.run(img, "Select None", "");//img.setRoi(null);
//			double x=best_stat.xCenterOfMass;
//			double y=best_stat.yCenterOfMass;
//			String xroi=""+x+", "+(x+6);
//			String yroi=""+y+", "+(y+6);
//			ZeissKeys.submitCommandsToMicroscope("trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleachAnalyse", xroi, yroi,"");
//			//remedy because trigger job does not accept z position with script modified by Tischi
//			//AH_ZeissKeys.submitCommandsToMicroscope("focus;trigger2","63.5","63.5",Integer.toString(zpos-1),"circle","bleachAnalyse", xroi, yroi,"");
//		}
//		else{
//			ZeissKeys.submitCommandsToMicroscope("nothing",null,null,null,null,null,null,null, "Suitable ERES is not found");
//			this.RecordSummDatasetSucc(false);
//		}
//		counter+=1;
//	}
	
//	private void RecordSummDatasetSucc(boolean _succ)throws Exception{
//		outTbl.setStringValue(new Date().toString(), "Date.Time", 0);
//		
//		outTbl.setBoolVal(_succ, 0, "Success");//.setSuccess(0, true);//rec.addRecordToFl(true);
//		outTbl.WriteRecordOnline(pth, "summary_"+Exper_nm+".txt", 0);
//	}
	
	@Override
	public void runOnNewFile(File file) {
		try{ //In case something goes wrong monitor does not have to crash. Current acquisition will not be recorded in summary file
			String fpth = file.getCanonicalPath();
			IJ.log("New file: " + fpth);
			if (file.isFile() && fpth.substring(fpth.lastIndexOf(".")).equals(".lsm")){
				imgFile=file;
				RunDistributor();
			}
		}
		catch (Exception e){
			IJ.log("Exception rased: "+e.getMessage());
			ewr.addRecord(file.getName(), e.getMessage());
			except_cnt+=1;
			ZeissKeys.submitCommandsToMicroscope("nothing", "Exception raised in online image analysis",null,null,null,null,null,null,null);
		}
	}

	@Override
	public void runOnChangedFile(File file) {
		if(analChange)
			runOnNewFile(file);
	}

	@Override
	public void runOnFileRemove(File file) {}
	
	@Override
    public void startMonitoring() throws Exception {
		super.startMonitoring();
		ewr=new ExceptionWriter(getWatchpath());
	}

	//abstract method does not assume debugging "main" method
}
