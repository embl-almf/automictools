package automic.online.jobdistributors;

import ij.IJ;
import ij.ImageJ;
import ij.Prefs;
import ij.io.DirectoryChooser;
import ij.plugin.PlugIn;
import ij.gui.GenericDialog;
import ij.gui.WaitForUserDialog;

import java.awt.Toolkit;
import java.lang.Exception;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.scijava.java3d.loaders.IncorrectFormatException;

import automic.online.jobdistributors.xml.JobDistributorXMLWriter;
import automic.online.jobs.Job_Default;
import automic.online.microscope.MicroscopeCommanderFactory;
import automic.online.microscope.MicroscopeCommanderInterface;
import automic.parameters.ParameterCollection;
import automic.parameters.gui.ParameterGuiManager;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.Utils;
import embl.almf.RunJythonOnMonitoredFiles;
import embl.almf.Close_all_forced;

public abstract class JobDistributor_Abstract extends RunJythonOnMonitoredFiles implements PlugIn {
	protected String fileExtension="lsm";
//	private static final String roi_wd="exp_rois";
	public static int xvis=Toolkit.getDefaultToolkit().getScreenSize().width-600;
	public static int yvis=120;
			
	protected String experimentFolderPath="";

	protected boolean showDemo=true;
	private boolean analChange=false;
	private boolean saveParameters=true;
	
	private TableModel outputTable=null;
	private TableProcessor outputTableProcessor=null;
	private int except_cnt=0;
	private ExceptionWriter ewr=null;

	private final Close_all_forced closer=new Close_all_forced();
//	private String Exper_nm=null;
	private String curImgFnm=null;
	private File imgFile=null;
	
	private List<Job_Default> JobList=null;
	protected Map<String,Object> SharedData=null;
	protected MicroscopeCommanderInterface microscopeCommander=null;
	
	public Job_Default getJobByFTag(String _fTag){
		for (Job_Default job:JobList){
			if (job.getFileTag().equals(_fTag))
				return job;
		}
		return null;
	}
	
	public Job_Default getJobForFnm(String _fnm){
		for (Job_Default job:JobList){
			if (job.goodForFnm(_fnm))
				return job;
		}
		return null;
	}
	
	protected abstract void fillJobList();
	protected abstract TableModel constructTabModel(String _rpth);
	protected abstract void putProtocolPreferencesToDialog(GenericDialog _dialog);
	protected abstract void getProtocolPreferencesFromDialog(GenericDialog _dialog);
	protected abstract void 	setDebugConfiguration();
	protected abstract boolean 	showDialogInDebugRun();
	
	
	protected TableProcessor configureTableProcessor(TableModel _tModel)throws Exception{
		return new TableProcessor(_tModel);
	}
	
	public void setGeneralOptions(String _rootPath,boolean _showDemo, boolean _analyseChangedFiles){
		this.experimentFolderPath=_rootPath;
		this.analChange=_analyseChangedFiles;
		this.showDemo=_showDemo;
	}
	
	@Override
	public void run(String arg) {
		if ((!arg.equals("Debug run"))||showDialogInDebugRun()){
			if(!runStartDialog()){
				IJ.showMessage("Job distributor was aborted by user.");
				return;
			}
		}
		else{//debug without dialog in run
			this.setDebugConfiguration();
		}
		
		try{
			//Start monitoring
			IJ.log("Start monitoring");
			
			this.setWatchpath(experimentFolderPath);
			
			this.fillJobList();
			outputTable=this.constructTabModel(experimentFolderPath);
			outputTableProcessor=this.configureTableProcessor(outputTable);
			//outTbl.setRootPath(pth);
			
			if(saveParameters) {
				Date date=new Date();
				DateFormat dFormat=new SimpleDateFormat("YYYYMMdd-HHmmss");
				String fileName=String.format("AutoMic_pareameters-%s.xml", dFormat.format(date));//"AutoMic_pareameters.xml";//
				new JobDistributorXMLWriter().writePipelineToFile(this, new File(experimentFolderPath,fileName));
			}
			
			try{
				this.startMonitoring();
			}catch (Exception e){
				Utils.generateErrorMessage("Unable to start monitoring", e);;
				return;
			}
			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
			this.stopMonitor();
			IJ.log("Stop monitoring");
			IJ.log(this.except_cnt+" exceptions were raised");
		}catch (Exception e){
			Utils.generateErrorMessage("Exception raised when trying to monitor files.\nPlugin will stop", e);
			return;
		}
	}
	
	
	private boolean runStartDialog(){
		
		//create new generic dialog and fill-in settings
		GenericDialog gd_start=new GenericDialog("Monitoring startup");
		gd_start.addCheckbox("Analyse changed files", Prefs.getBoolean("automic.JobDistributor_analChange", analChange));
		gd_start.addCheckbox("Show demo", Prefs.getBoolean("automic.JobDistributor_showDemo", showDemo));
		gd_start.addCheckbox("Save parameters", Prefs.getBoolean("automic.JobDistributor_saveParameters", saveParameters));
		gd_start.addStringField("File Extension", Prefs.get("automic.JobDistributor_fileExtension", fileExtension));
		this.putProtocolPreferencesToDialog(gd_start);
		
		gd_start.showDialog();
      	if (gd_start.wasCanceled())
      		return false;
      	analChange=gd_start.getNextBoolean();
      	showDemo=gd_start.getNextBoolean();
      	saveParameters=gd_start.getNextBoolean();
      	fileExtension=gd_start.getNextString();
      	getProtocolPreferencesFromDialog(gd_start);
      	
		DirectoryChooser.setDefaultDirectory(Prefs.getString("automic.JobDistributor_pth",experimentFolderPath));
		DirectoryChooser dc = new DirectoryChooser ("Set root directory for Online Image Analysis");
		experimentFolderPath = dc.getDirectory();
		if (experimentFolderPath==null)
			return false;
		experimentFolderPath=new File(experimentFolderPath).getAbsolutePath();//needed to remove last "\\" that sometimes appears in the path
    //
		IJ.log("Input parameters");
		IJ.log("Analyse changed files: "+ analChange);
		IJ.log("Show demo: "+ showDemo);
		IJ.log("Save parameters: "+ saveParameters);
		IJ.log("Root directory: "+ experimentFolderPath);
		IJ.log("*******");
    //
		//save prefecences for future use
		Prefs.set("automic.JobDistributor_analChange", analChange);
		Prefs.set("automic.JobDistributor_showDemo", showDemo);
		Prefs.set("automic.JobDistributor_saveParameters", saveParameters);
		Prefs.set("automic.JobDistributor_pth", experimentFolderPath);
		Prefs.set("automic.JobDistributor_fileExtension", fileExtension);
		
		return true;
	}

	public JobDistributor_Abstract(){
		this(MicroscopeCommanderFactory.ZEISS_ZEN_BLACK,null);
	}
	
	public JobDistributor_Abstract(String _microscopeTag,ParameterCollection _microscopeParameters){
		this(MicroscopeCommanderFactory.createMicroscopeCommander(_microscopeTag,_microscopeParameters));
	}	

	public JobDistributor_Abstract(MicroscopeCommanderInterface _microscopeCommander){
		super();
		JobList=new ArrayList<Job_Default>();
		SharedData=new HashMap<String, Object>();
		microscopeCommander = _microscopeCommander;
	}	
	
	
	public void addImageJob(Class<?> _JobClass,String _fileTag,String _colTag,boolean _visual)/*throws Exception*/{
		
		
		Job_Default job;
		if ((_JobClass==null)||(!Job_Default.class.isAssignableFrom(_JobClass)))
			Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
		else{
			try{
				job=(Job_Default)_JobClass.newInstance();    //  ();

				//
				ParameterCollection jobParameters=job.createJobParameters();
				int nParameters=jobParameters.getNumberOfParameters();
				jobParameters.setUndefinedValuesFromDefaults();
				if (nParameters>0) {
					ParameterGuiManager pgManager=new ParameterGuiManager(jobParameters);
					try{
						pgManager.refineParametersViaDialog("Parameters for"+_JobClass.getName());
					}catch(Exception _ex){
						new WaitForUserDialog("error in parameter values");
						throw new IncorrectFormatException();
					}
					
					job.parseInputParameterValues(pgManager.getParameterCollection());
				}
				//
				
				job.initialise(_fileTag, _colTag, _visual);
				JobList.add(job);
			}catch (Exception ex){
				Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
			}
		}
	}
	
	public void addImageJob(Job_Default _job,String _fileTag,String _colTag,boolean _visual)/*throws Exception*/{
		_job.initialise(_fileTag, _colTag, _visual);
		JobList.add(_job);
	}
	
	public List<Job_Default> getJobList(){
		return JobList;
	}
	
	public void runDistributor()throws Exception{
		Job_Default curImgJob;
		
		closer.run("");//IJ.run("Close all forced","");
		IJ.freeMemory();
		IJ.log ("Current memory is: " + IJ.currentMemory());
		curImgFnm=imgFile.getName();
		
		curImgJob=this.getJobForFnm(curImgFnm);
		
		if(curImgJob==null){
			IJ.log("This is unclassified image. Do nothing currently");
			return;
		}

		curImgJob.setSharedData(SharedData);
		curImgJob.doJob(0,outputTable,outputTableProcessor,imgFile,true);
		SharedData=curImgJob.getSharedData();
		
		if (showDemo&&curImgJob.getVisFlag())
			curImgJob.visualise(xvis,yvis);
	}
	
	@Override
	public void runOnNewFile(File file) {
		try{ //In case something goes wrong monitor does not have to crash. Current acquisition will not be recorded in summary file
			String fpth = file.getCanonicalPath();
			IJ.log("New file: " + fpth);
			if (file.isFile() && fpth.substring(fpth.lastIndexOf(".")+1).equals(fileExtension)){
				imgFile=file;
				runDistributor();
			}
		}
		catch (Exception e){
			IJ.log("Exception rased: "+e.getMessage());
			ewr.addRecord(file.getName(), e.getMessage());
			except_cnt+=1;
			microscopeCommander.skipJobsInCurrentPosition();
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

	/**
	 * main method for debugging.
	 * Sets debug configuration via the method defined for each JobDistributor implementation
	 * Then executes JobDistributor
	 * 
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = JobDistributor_FRAP_EresYfp.class;
		//String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		//String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		//System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// run the plugin
		
		//exrerimentFolderPath="D:/tempDat/AutoFRAP_test";
		//showDemo=true;
		//pnum=1;
		//setDebugConfiguration();
		

		IJ.runPlugIn(clazz.getName(),"Debug run");
		//IJ.runPlugIn(clazz.getName(),"");

	}

}
