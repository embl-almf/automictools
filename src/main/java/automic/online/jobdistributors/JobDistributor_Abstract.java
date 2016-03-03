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
	
	private TableModel outTbl=null;
	private int except_cnt=0;
	private ExceptionWriter ewr=null;

	private final Close_all_forced closer=new Close_all_forced();
	private String Exper_nm=null;
	private String curImgFnm=null;
	private File imgFile=null;
	
//	protected class HashJobImg{
//		private String fileTag;
//		private String colTag;
//		private AbstractJob Job;
//		
//		public HashJobImg(String _fileTag, String _colTag, Class<?> _JobClass)/*throws Exception*/{
//			this.fileTag=_fileTag;
//			this.colTag=_colTag;
//			if ((_JobClass==null)||(!AbstractJob.class.isAssignableFrom(_JobClass)))
//				Job=null;
//			else{
//				try{
//					Job=(AbstractJob)_JobClass.newInstance();    //  ();
//				}catch (Exception ex){
//					Utils.generErrMsg("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
//				}
//			}
//		}
//		
//		public HashJobImg(String _fileTag, String _colTag, AbstractJob _Job)/*throws Exception*/{
//			this.fileTag=_fileTag;
//			this.colTag=_colTag;
//			Job=_Job;
//			Job.setNewImgTag(_colTag);
//		}
//
//		public HashJobImg(String _fileTag, String _colTag)/*throws Exception*/{
//			this.fileTag=_fileTag;
//			this.colTag=_colTag;
//			Job=null;
//		}
//		
//		public AbstractJob getJob(){
//			return Job;
//		}
//		
//		public String getFileTag(){
//			return fileTag;
//		}
//		
//		public String getColTag(){
//			return colTag;
//		}
//		
//		public boolean goodforFnm(String _fnm){
//			return _fnm.indexOf(fileTag)>0;
//		}
//	}
	
	private List<AbstractJob> JobList=null;
	
	public AbstractJob getJobByFTag(String _fTag){
		for (AbstractJob job:JobList){
			if (job.getFileTag().equals(_fTag))
				return job;
		}
		return null;
	}
	
	public AbstractJob getJobForFnm(String _fnm){
		for (AbstractJob job:JobList){
			if (job.goodForFnm(_fnm))
				return job;
		}
		return null;
	}
	
	protected abstract void fillJobList();
	protected abstract TableModel constructTabModel(String _rpth);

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
			this.fillJobList();
			outTbl=this.constructTabModel(pth);
			//outTbl.setRootPath(pth);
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
		JobList=new ArrayList<AbstractJob>();
	}
	
	public void addImgJob(String _fileTag,String _colTag,Class<?> _JobClass)/*throws Exception*/{
//		this.fileTag=_fileTag;
//		this.colTag=_colTag;
		AbstractJob job;
		if ((_JobClass==null)||(!AbstractJob.class.isAssignableFrom(_JobClass)))
			Utils.generErrMsg("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
		else{
			try{
				job=(AbstractJob)_JobClass.newInstance();    //  ();
				job.setTags(_fileTag, _colTag);
				JobList.add(job);
			}catch (Exception ex){
				Utils.generErrMsg("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
			}
		}
//		JobList.add(new HashJobImg(_fileTag,_colTag,_JobClass));
	}
	
//	public void addImgJob(String _fileTag,String _colTag,AbstractJob _Job)/*throws Exception*/{
//		JobList.add(new HashJobImg(_fileTag,_colTag,_Job));
//	}
	
//	public void addImgJob(String _fileTag,String _colTag){
//		JobList.add(new HashJobImg(_fileTag,_colTag));
//	}
	
	public List<AbstractJob> getJobList(){
		return JobList;
	}
	
	
	public void RunDistributor()throws Exception{
		AbstractJob curImgJob;
		
		closer.run("");//IJ.run("Close all forced","");
		IJ.freeMemory();
		IJ.log ("Current memory is: " + IJ.currentMemory());
		curImgFnm=imgFile.getName();
		
		curImgJob=this.getJobForFnm(curImgFnm);
		
		if(curImgJob==null){
			IJ.log("This is unclassified image. Do nothing currently");
			return;
		}

		//curJob.cleanTbl(0,outTbl);
		//outTbl.setFileApth(0, imgFile, curImgJob.getColTag(), "IMG");
		curImgJob.doJob(0,outTbl,imgFile);
		//curImgJob.runJob(outTbl, 0);
		
		if (showDemo)
			curImgJob.visualise(xvis,yvis);
	}
	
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
