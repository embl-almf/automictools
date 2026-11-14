package automic.online.jobdistributors;

import ij.IJ;
import ij.plugin.PlugIn;
import ij.gui.GenericDialog;
import ij.gui.WaitForUserDialog;
import ij.measure.ResultsTable;

import java.awt.Toolkit;
import java.lang.Exception;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.scijava.command.Command;

//import javax.xml.parsers.DocumentBuilder;
//import javax.xml.parsers.DocumentBuilderFactory;

import org.scijava.java3d.loaders.IncorrectFormatException;
//import org.w3c.dom.Document;
//import org.w3c.dom.Element;
import org.w3c.dom.Node;

import automic.geom.Point3D;
import automic.online.jobdistributors.toml.AutomicCommanderState;
import automic.online.jobdistributors.toml.AutomicDistributorState;
import automic.online.jobdistributors.toml.AutomicJobState;
import automic.online.jobdistributors.toml.AutomicRunMode;
import automic.online.jobdistributors.toml.AutomicRunModeDialog;
import automic.online.jobdistributors.toml.AutomicSharedTomlReader;
import automic.online.jobdistributors.toml.AutomicSharedTomlWriter;
import automic.online.jobdistributors.toml.AutomicTomlContext;
import automic.online.jobdistributors.toml.AutomicTomlReloadCheckResult;
import automic.online.jobdistributors.toml.AutomicTomlReloadValidator;
import automic.online.jobdistributors.toml.AutomicTomlReader;
import automic.online.jobdistributors.toml.AutomicTomlState;
import automic.online.jobdistributors.toml.AutomicTomlStateBuilder;
import automic.online.jobdistributors.toml.AutomicTomlWriter;
import automic.online.jobdistributors.toml.ParameterCollectionTomlAdapter;
import automic.online.jobdistributors.xml.JobDistributorXMLWriter;
import automic.online.jobs.Job_Default;
import automic.online.microscope.MicroscopeCommanderFactory;
import automic.online.microscope.MicroscopeCommanderInterface;
import automic.parameters.ArrayParameter;
import automic.parameters.Parameter;
import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.parameters.SelectionParameter;
import automic.parameters.gui.ParameterGuiManager;
import automic.parameters.gui.ParameterPrefsManager;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.Utils;
import embl.almf.RunJythonOnMonitoredFiles;
import de.embl.cba.utils.ij.Close_all_forced;


public abstract class JobDistributor_Abstract extends RunJythonOnMonitoredFiles implements PlugIn,Command{

	
	private static final String PREFS_PREFIX="Automic.JobDistributor";
	
	private static final String KEY_EXPERIMENT_PATH="Experiment folder";
	private static final String KEY_CHANGED_FILES="Analyse changed files";
	private static final String KEY_SHOW_DEMO="Show Demo";
	private static final String KEY_SAVE_PARAMETERS="Save Parameters";
	private static final String KEY_SHOW_CONFIGURATION="Show jobdistributor configuration";
	
	private static final String KEY_FILE_EXTENSION="Image File Extension";
	//private static final String KEY_FILL_JOB_PARAMETERS_FROM_FILE="Fill parameters from file";
	//private static final String KEY_INPUT_JOB_PARAMETERS="Input file with job paramters";
	private static final String KEY_MICROSCOPE_COMMANDER="Microscope commander";
	private static final String KEY_JOB_FILE_TAG="AutoMic file tag";
	private static final String KEY_JOB_COLUMN_TAG="AutoMic column tag";
	

	
	private Map<String,Class<? extends MicroscopeCommanderInterface>> microscopeCommanderMap;

	
	protected ParameterCollection distributorParameters;
	Node jobsNode; 
	public static int xvis=Toolkit.getDefaultToolkit().getScreenSize().width-600;
	public static int yvis=120;
	
	private TableModel outputTable=null;
	private TableProcessor outputTableProcessor=null;
	private int except_cnt=0;
	private ExceptionWriter ewr=null;

	private final Close_all_forced closer=new Close_all_forced();
	private String curImgFnm=null;
	private File imgFile=null;
	
	private List<Job_Default> JobList=null;
	private Map<Job_Default,String> jobStepIds=null;
	protected Map<String,Object> SharedData=null;
	protected MicroscopeCommanderInterface microscopeCommander=null;
	private AutomicTomlContext activeTomlContext = AutomicTomlContext.currentMode();
	private AutomicTomlState activeTomlState = null;
	private File activeTomlFile = null;
	private AutomicTomlReloadCheckResult activeTomlReloadCheck = null;
	private boolean tomlReloadValidationOnly = false;
	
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
	
	
	protected TableModel constructTabModel(String _rpth) {
		TableModel newTable=new TableModel(_rpth);
		
		newTable.addRow(new Object[newTable.getColumnCount()]);
		
		return newTable;
	}
	
	
	
	protected void setDebugConfiguration() {}
	
	@Deprecated
	protected boolean 	showDialogInDebugRun() {
		return false;
	}

	@Deprecated
	protected void putProtocolPreferencesToDialog(GenericDialog _dialog) {
		
	}
	
	@Deprecated
	protected void getProtocolPreferencesFromDialog(GenericDialog _dialog) {
		
	}

	
	protected TableProcessor configureTableProcessor(TableModel _tModel)throws Exception{
		return new TableProcessor(_tModel);
	}
	
	public void setGeneralOptions(String _rootPath,boolean _showDemo, boolean _analyseChangedFiles){
		distributorParameters.setParameterValue(KEY_EXPERIMENT_PATH, _rootPath);
		distributorParameters.setParameterValue(KEY_CHANGED_FILES, _analyseChangedFiles);
		distributorParameters.setParameterValue(KEY_SHOW_DEMO, _showDemo);
	}
	
	@Override
	public void run(String arg) {
		AutomicTomlContext tomlContext = determineRunContext(arg);
		if (tomlContext == null) {
			IJ.showMessage("Job distributor was aborted by user.");
			return;
		}
		resetTomlContext();
		if (AutomicRunMode.TOML_CREATE.equals(tomlContext.getRunMode())) {
			if (!tomlContext.hasTomlFile()) {
				IJ.showMessage("No Experiment TOML was selected.");
				return;
			}
			try {
				activateTomlCreateContext(tomlContext);
			} catch (IOException ioException) {
				Utils.generateErrorMessage("Could not load TOML-backed configuration", ioException);
				return;
			}
		}
		if (AutomicRunMode.TOML_RELOAD.equals(tomlContext.getRunMode())) {
			if (!tomlContext.hasTomlFile()) {
				IJ.showMessage("No Experiment TOML was selected.");
				return;
			}
			if (!tomlContext.getTomlFile().exists()) {
				IJ.showMessage("The selected Experiment TOML does not exist.");
				return;
			}
			try {
				activateTomlReloadContext(tomlContext);
			} catch (IOException ioException) {
				Utils.generateErrorMessage("Could not load TOML-backed configuration", ioException);
				return;
			}
			if (!validateTomlReloadConfiguration()) {
				if (!offerTomlCreateFallbackForIncompleteReload()) {
					IJ.showMessage("Job distributor was aborted by user.");
					return;
				}
				try {
					switchTomlReloadToCreateMode();
				} catch (IOException ioException) {
					Utils.generateErrorMessage("Could not switch to TOML_create", ioException);
					return;
				}
			}
		}
		
		try{

			/*
			if ((Boolean)distributorParameters.getParameterValue(KEY_FILL_JOB_PARAMETERS_FROM_FILE)) {
				DocumentBuilder documentBuilder;
				documentBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
				Document xmlDocument=documentBuilder.parse(distributorParameters.getParameterStringValue(KEY_INPUT_JOB_PARAMETERS));
				Element root = xmlDocument.getDocumentElement();
				
				
				jobsNode = root.getElementsByTagName("jobs").item(0);

			
			}
			*/
			
			if ((!arg.equals("Debug run"))||showDialogInDebugRun()){
				if (!isTomlReloadMode()) {
					ParameterGuiManager startupDialog=new ParameterGuiManager(distributorParameters);
					if(!startupDialog.refineParametersViaDialog("JobDistributorParameters")){
						IJ.showMessage("Job distributor was aborted by user.");
						return;
					}
				}
			}
			else{//debug without dialog in run
				this.setDebugConfiguration();
			}

			
			
			String experimentFolderPath=distributorParameters.getParameterStringValue(KEY_EXPERIMENT_PATH);
			//Start monitoring
			IJ.log("Start monitoring");
			
			this.setWatchpath(experimentFolderPath);
			microscopeCommander = createMicroscopeCommander();

			
			outputTable=this.constructTabModel(experimentFolderPath);
			outputTableProcessor=this.configureTableProcessor(outputTable);
			Job_Default.watchTablePath=experimentFolderPath;
			
			JobList.clear();
			jobStepIds.clear();
			this.fillJobList();
			if (isTomlReloadMode() && activeTomlReloadCheck != null && !activeTomlReloadCheck.isComplete()) {
				IJ.showMessage("TOML_reload failed during startup.\n\n" + activeTomlReloadCheck.formatIssues());
				return;
			}
			persistTomlConfigurationIfNeeded();

			//outTbl.setRootPath(pth);
			
			if((Boolean)distributorParameters.getParameterValue(KEY_SAVE_PARAMETERS)) {
				Date date=new Date();
				DateFormat dFormat=new SimpleDateFormat("YYYYMMdd-HHmmss");
				String fileName=String.format("AutoMic_pareameters-%s.xml", dFormat.format(date));//"AutoMic_pareameters.xml";//
				new JobDistributorXMLWriter().writePipelineToFile(this, new File(experimentFolderPath,fileName));
			}
			if((Boolean)distributorParameters.getParameterValue(KEY_SHOW_CONFIGURATION)) {
				showJobDistributorConfiguration();
			}
			
			try{
				this.startFolderMonitoring();
			}catch (Exception e){
				Utils.generateErrorMessage("Unable to start monitoring", e);;
				return;
			}
			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
			this.stopMonitor();
			microscopeCommander.stopCommander();
			IJ.log("Stop monitoring");
			IJ.log(this.except_cnt+" exceptions were raised");
		}catch (Exception e){
			Utils.generateErrorMessage("Exception raised when trying to monitor files.\nPlugin will stop", e);
			return;
		}
	}

	private AutomicTomlContext determineRunContext(String arg) {
		if ("Debug run".equals(arg) && !showDialogInDebugRun()) {
			return AutomicTomlContext.currentMode();
		}
		return AutomicRunModeDialog.showDialog();
	}

	private void resetTomlContext() {
		activeTomlContext = AutomicTomlContext.currentMode();
		activeTomlState = null;
		activeTomlFile = null;
		activeTomlReloadCheck = null;
		tomlReloadValidationOnly = false;
	}

	private boolean isTomlCreateMode() {
		return activeTomlContext != null && AutomicRunMode.TOML_CREATE.equals(activeTomlContext.getRunMode());
	}

	private boolean isTomlReloadMode() {
		return activeTomlContext != null && AutomicRunMode.TOML_RELOAD.equals(activeTomlContext.getRunMode());
	}

	private void activateTomlCreateContext(AutomicTomlContext tomlContext) throws IOException {
		activeTomlContext = tomlContext;
		activeTomlFile = tomlContext.getTomlFile();
		activeTomlReloadCheck = null;
		tomlReloadValidationOnly = false;
		activeTomlState = activeTomlFile.exists()
				? new AutomicTomlReader().readState(activeTomlFile)
				: new AutomicTomlState();

		ParameterCollectionTomlAdapter.applyStringMap(
				distributorParameters,
				activeTomlState.getDistributor().getParameters(),
				true);

		if (activeTomlFile.exists()) {
			String outputRoot = AutomicSharedTomlReader.readOutputRoot(activeTomlFile);
			if (!outputRoot.isEmpty()) {
				distributorParameters.setParameterValue(KEY_EXPERIMENT_PATH, outputRoot);
			}
		}
	}

	private void activateTomlReloadContext(AutomicTomlContext tomlContext) throws IOException {
		activeTomlContext = tomlContext;
		activeTomlFile = tomlContext.getTomlFile();
		activeTomlState = new AutomicTomlReader().readState(activeTomlFile);
		activeTomlReloadCheck = new AutomicTomlReloadCheckResult();
		tomlReloadValidationOnly = false;

		ParameterCollectionTomlAdapter.applyStringMap(
				distributorParameters,
				activeTomlState.getDistributor().getParameters(),
				true);

		String outputRoot = AutomicSharedTomlReader.readOutputRoot(activeTomlFile);
		if (!outputRoot.isEmpty()) {
			distributorParameters.setParameterValue(KEY_EXPERIMENT_PATH, outputRoot);
		}

		AutomicTomlReloadValidator.validateBaseState(
				activeTomlState,
				this.getClass().getName(),
				outputRoot,
				activeTomlReloadCheck);
		AutomicTomlReloadValidator.validateParameterKeys(
				"Job distributor",
				distributorParameters,
				activeTomlState.getDistributor().getParameters(),
				Collections.singleton(KEY_EXPERIMENT_PATH),
				activeTomlReloadCheck);
	}

	private boolean validateTomlReloadConfiguration() {
		if (!isTomlReloadMode() || activeTomlReloadCheck == null) {
			return true;
		}

		JobList.clear();
		jobStepIds.clear();
		microscopeCommander = null;
		tomlReloadValidationOnly = true;
		try {
			microscopeCommander = this.createMicroscopeCommander();
			this.fillJobList();
		} catch (Exception validationException) {
			activeTomlReloadCheck.addIssue("Could not validate TOML_reload state: " + validationException.getMessage());
		} finally {
			tomlReloadValidationOnly = false;
			microscopeCommander = null;
			JobList.clear();
			jobStepIds.clear();
		}
		return activeTomlReloadCheck.isComplete();
	}

	private boolean offerTomlCreateFallbackForIncompleteReload() {
		GenericDialog dialog = new GenericDialog("Incomplete TOML_reload");
		StringBuilder message = new StringBuilder();
		message.append("The selected TOML cannot be used for strict TOML_reload with this distributor.");
		message.append("\n\n");
		if (activeTomlReloadCheck != null && !activeTomlReloadCheck.isComplete()) {
			message.append("Missing or incompatible entries:");
			message.append("\n");
			message.append(activeTomlReloadCheck.formatIssues());
			message.append("\n\n");
		}
		message.append("Press OK to continue with TOML_create using the same TOML as prefill.");
		message.append("\n");
		message.append("Press Cancel to abort.");
		dialog.addMessage(message.toString());
		dialog.showDialog();
		return !dialog.wasCanceled();
	}

	private void switchTomlReloadToCreateMode() throws IOException {
		activateTomlCreateContext(new AutomicTomlContext(AutomicRunMode.TOML_CREATE, activeTomlFile));
	}

	private void persistTomlConfigurationIfNeeded() throws IOException {
		if (!isTomlCreateMode() || activeTomlFile == null) {
			return;
		}

		File parentFile = activeTomlFile.getParentFile();
		if (parentFile != null && !parentFile.exists()) {
			parentFile.mkdirs();
		}

		AutomicTomlState state = new AutomicTomlState();
		AutomicDistributorState distributorState = AutomicTomlStateBuilder.distributorState(
				this.getClass().getName(),
				true,
				distributorParameters);
		distributorState.getParameters().remove(KEY_EXPERIMENT_PATH);
		state.getDistributor().setDescriptorClass(distributorState.getDescriptorClass());
		state.getDistributor().setBootstrapComplete(distributorState.isBootstrapComplete());
		state.getDistributor().setParameters(distributorState.getParameters());

		if (microscopeCommander != null) {
			ParameterCollection commanderParameters = microscopeCommander.createSettings();
			commanderParameters.setUndefinedValuesFromDefaults();
			AutomicCommanderState commanderState = AutomicTomlStateBuilder.commanderState(
					microscopeCommander.getClass().getName(),
					commanderParameters);
			state.getCommander().setCommanderClass(commanderState.getCommanderClass());
			state.getCommander().setParameters(commanderState.getParameters());
		}

		for (Job_Default job : JobList) {
			ParameterCollection jobParameters = job.createJobParameters();
			jobParameters.setUndefinedValuesFromDefaults();
			String stepId = jobStepIds.containsKey(job)
					? jobStepIds.get(job)
					: normaliseStepId(job.getColTag());
			state.putJob(stepId, AutomicTomlStateBuilder.jobState(
					stepId,
					job.getClass().getName(),
					job.getFileTag(),
					job.getColTag(),
					job.getVisFlag(),
					"",
					jobParameters));
		}

		String existingToml = activeTomlFile.exists()
				? new String(Files.readAllBytes(activeTomlFile.toPath()), StandardCharsets.UTF_8)
				: "";
		String withSharedOutputRoot = AutomicSharedTomlWriter.upsertOutputRoot(
				existingToml,
				distributorParameters.getParameterStringValue(KEY_EXPERIMENT_PATH));
		String updatedToml = new AutomicTomlWriter().upsertState(withSharedOutputRoot, state);
		Files.write(activeTomlFile.toPath(), updatedToml.getBytes(StandardCharsets.UTF_8));
		activeTomlState = state;
	}

	private String normaliseStepId(String columnTag) {
		return (columnTag == null) ? "" : columnTag.trim();
	}

	private AutomicJobState getSavedJobState(String stepId) {
		if (activeTomlState == null) {
			return null;
		}
		return activeTomlState.getJobs().get(stepId);
	}

	private AutomicJobState getCompatibleSavedJobState(String stepId, String requestedClassName) {
		AutomicJobState jobState = getSavedJobState(stepId);
		if (jobState == null) {
			return null;
		}
		String savedClassName = jobState.getJobClass();
		if (savedClassName == null || savedClassName.isEmpty() || savedClassName.equals(requestedClassName)) {
			return jobState;
		}
		return null;
	}

	private void copyParameterToCollection(String key, Parameter sourceParameter, ParameterCollection targetCollection) {
		if (sourceParameter instanceof SelectionParameter) {
			Object[] options = ((SelectionParameter) sourceParameter).getOptionsAsList().toArray();
			targetCollection.addSelectionParameter(
					key,
					sourceParameter.getValue(),
					sourceParameter.getDefaultValue(),
					sourceParameter.getType(),
					options);
		}
		else if (sourceParameter instanceof ArrayParameter) {
			targetCollection.addArrayParameter(
					key,
					sourceParameter.getValue(),
					sourceParameter.getDefaultValue(),
					sourceParameter.getType());
		}
		else {
			targetCollection.addParameter(
					key,
					sourceParameter.getValue(),
					sourceParameter.getDefaultValue(),
					sourceParameter.getType());
		}
		targetCollection.setGuiVisibility(key, sourceParameter.getGuiVisibility());
	}

	private ParameterCollection buildJobDialogParameters(
			ParameterCollection jobParameters,
			String fileTag,
			String columnTag) {
		ParameterCollection dialogParameters = new ParameterCollection();
		dialogParameters.addParameter(KEY_JOB_FILE_TAG, fileTag, fileTag, ParameterType.STRING_PARAMETER);
		dialogParameters.addParameter(KEY_JOB_COLUMN_TAG, columnTag, columnTag, ParameterType.STRING_PARAMETER);

		for (String key : jobParameters.getParametersIndetifiers()) {
			copyParameterToCollection(key, jobParameters.getParameterObject(key), dialogParameters);
		}
		return dialogParameters;
	}

	private void applyDialogValuesToJobParameters(ParameterCollection dialogParameters, ParameterCollection jobParameters) {
		for (String key : jobParameters.getParametersIndetifiers()) {
			jobParameters.setParameterValueFromString(key, dialogParameters.getParameterStringValue(key));
		}
	}

	private void initialiseJob(
			Job_Default job,
			String fileTag,
			String columnTag,
			String experimentTag,
			boolean visualize) {
		if (experimentTag == null || experimentTag.isEmpty()) {
			job.initialise(fileTag, columnTag, visualize, microscopeCommander, outputTable, outputTableProcessor);
			return;
		}
		job.initialise(fileTag, columnTag, experimentTag, visualize, microscopeCommander, outputTable, outputTableProcessor);
	}

	private void configureAndAddJob(
			Job_Default job,
			String defaultFileTag,
			String defaultColumnTag,
			String defaultExperimentTag,
			boolean defaultVisualize) throws Exception {
		if (microscopeCommander == null)
			microscopeCommander = this.createMicroscopeCommander();

		ParameterCollection jobParameters = job.createJobParameters();
		jobParameters.setUndefinedValuesFromDefaults();
		String stepId = normaliseStepId(defaultColumnTag);
		AutomicJobState jobState = getCompatibleSavedJobState(stepId, job.getClass().getName());

		if (jobState != null) {
			ParameterCollectionTomlAdapter.applyStringMap(jobParameters, jobState.getParameters(), true);
		}

		if (isTomlReloadMode() && activeTomlReloadCheck != null) {
			AutomicTomlReloadValidator.validateJobState(
					stepId,
					job.getClass().getName(),
					jobParameters,
					getSavedJobState(stepId),
					activeTomlReloadCheck);
		}

		String fileTag = (jobState != null && jobState.getFileTag() != null && !jobState.getFileTag().trim().isEmpty())
				? jobState.getFileTag()
				: defaultFileTag;
		String columnTag = (jobState != null && jobState.getColumnTag() != null && !jobState.getColumnTag().trim().isEmpty())
				? jobState.getColumnTag()
				: defaultColumnTag;
		boolean visualize = (jobState != null) ? jobState.isVisualize() : defaultVisualize;
		String experimentTag = (jobState != null && jobState.getExperimentTag() != null && !jobState.getExperimentTag().trim().isEmpty())
				? jobState.getExperimentTag()
				: defaultExperimentTag;

		if (isTomlReloadMode()) {
			job.parseInputParameterValues(jobParameters);
			if (!tomlReloadValidationOnly) {
				initialiseJob(job, fileTag, columnTag, experimentTag, visualize);
				JobList.add(job);
				jobStepIds.put(job, stepId);
			}
			return;
		}

		if (isTomlCreateMode()) {
			ParameterCollection dialogParameters = buildJobDialogParameters(jobParameters, fileTag, columnTag);
			ParameterGuiManager pgManager = new ParameterGuiManager(dialogParameters);
			try{
				pgManager.refineParametersViaDialog("Parameters for"+job.getClass().getName());
			}catch(Exception _ex){
				new WaitForUserDialog("error in parameter values");
				throw new IncorrectFormatException();
			}
			dialogParameters = pgManager.getParameterCollection();
			applyDialogValuesToJobParameters(dialogParameters, jobParameters);
			job.parseInputParameterValues(jobParameters);
			fileTag = dialogParameters.getParameterStringValue(KEY_JOB_FILE_TAG);
			columnTag = dialogParameters.getParameterStringValue(KEY_JOB_COLUMN_TAG);
		}
		else if (jobParameters.getNumberOfParameters() > 0) {
			ParameterGuiManager pgManager = new ParameterGuiManager(jobParameters);
			try{
				pgManager.refineParametersViaDialog("Parameters for"+job.getClass().getName());
			}catch(Exception _ex){
				new WaitForUserDialog("error in parameter values");
				throw new IncorrectFormatException();
			}
			job.parseInputParameterValues(pgManager.getParameterCollection());
		}

		initialiseJob(job, fileTag, columnTag, experimentTag, visualize);
		JobList.add(job);
		jobStepIds.put(job, stepId);
	}
	
	@Override
	public void run() {
		this.run("");
		
	}
	
	private void showJobDistributorConfiguration() {
		int nJobs=this.JobList.size();
		ResultsTable configurationTable=new ResultsTable(nJobs);

		for (int iJob=0;iJob<nJobs;iJob++) {
			Job_Default thisJob=JobList.get(iJob);
			
			configurationTable.setValue("AutoMic Job", iJob, thisJob.getJobName());
			configurationTable.setValue("Image File Tag", iJob, thisJob.getFileTag());
			configurationTable.setValue("AutoMic Table Tag", iJob, thisJob.getColTag());
			configurationTable.setValue("Visualise", iJob, String.format("%s", thisJob.getVisFlag()));
			
		}
		
		configurationTable.show("JobDistributor configuration table");		
	}
	
	private ParameterCollection createDistributorParameters() {
		ParameterCollection params=new ParameterCollection();
		
		params.addParameter(KEY_FILE_EXTENSION, "lsm", null, ParameterType.STRING_PARAMETER);
		params.addParameter(KEY_CHANGED_FILES, false, null, ParameterType.BOOL_PARAMETER);
		params.addParameter(KEY_SHOW_DEMO, true, null, ParameterType.BOOL_PARAMETER);
		params.addParameter(KEY_SAVE_PARAMETERS, true, null, ParameterType.BOOL_PARAMETER);
		params.addParameter(KEY_EXPERIMENT_PATH, "", null, ParameterType.FOLDERPATH_PARAMETER);
		//params.addParameter(KEY_FILL_JOB_PARAMETERS_FROM_FILE, false, null, ParameterType.BOOL_PARAMETER);
		//params.addParameter(KEY_INPUT_JOB_PARAMETERS, "", null, ParameterType.FILEPATH_PARAMETER);
		params.addParameter(KEY_SHOW_CONFIGURATION, false, null, ParameterType.BOOL_PARAMETER);
		
		Set<String> keySet=microscopeCommanderMap.keySet();
		String[] commanderNames=keySet.toArray(new String[keySet.size()]);
		params.addSelectionParameter(KEY_MICROSCOPE_COMMANDER, commanderNames[0], commanderNames[0], ParameterType.STRING_PARAMETER, commanderNames);
		
		
		
		return params;
	}
	
	

	public JobDistributor_Abstract(){
		super();
		
		
		microscopeCommanderMap=MicroscopeCommanderFactory.identifyCommanders();
		
		distributorParameters=createDistributorParameters();
		
		try{
			ParameterPrefsManager.setParametersFromFijiPrefs(distributorParameters, PREFS_PREFIX);
		}catch (Exception _ex){
			throw new RuntimeException("Can not read parameters from Prefs");
		}

		JobList=new ArrayList<Job_Default>();
		jobStepIds=new HashMap<Job_Default, String>();
		SharedData=new HashMap<String, Object>();


	}
	
	public JobDistributor_Abstract(String _microscopeTag,ParameterCollection _microscopeParameters){
		this();
	}	

	public JobDistributor_Abstract(MicroscopeCommanderInterface _microscopeCommander){
		this();
	}	
	
	
	public void addImageJob(Class<?> _JobClass,String _fileTag,String _colTag,boolean _visual)/*throws Exception*/{
		Job_Default job;
		if ((_JobClass==null)||(!Job_Default.class.isAssignableFrom(_JobClass)))
			Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
		else{
			try{
				job=(Job_Default)_JobClass.newInstance();    //  ();
				configureAndAddJob(job, _fileTag, _colTag, "", _visual);
			}catch (Exception ex){
				if (isTomlReloadMode() && activeTomlReloadCheck != null) {
					activeTomlReloadCheck.addIssue("Could not initialise job for step '" + normaliseStepId(_colTag) + "': " + ex.getMessage());
				}
				else {
					Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
				}
			}
		}
	}
	
	public void addImageJob(Job_Default _job,String _fileTag,String _colTag,boolean _visual)/*throws Exception*/{
		try {
			configureAndAddJob(_job, _fileTag, _colTag, "", _visual);
		} catch (Exception ex) {
			if (isTomlReloadMode() && activeTomlReloadCheck != null) {
				activeTomlReloadCheck.addIssue("Could not initialise job for step '" + normaliseStepId(_colTag) + "': " + ex.getMessage());
			}
			else {
				Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_job.getClass().getName());
			}
		}
	}
	
	//extended for handling of additional experiment tag expTag:
	public void addImageJob(Class<?> _JobClass, String _fileTag, String _colTag, String _expTag, boolean _visual)/*throws Exception*/{
		Job_Default job;
		if ((_JobClass==null)||(!Job_Default.class.isAssignableFrom(_JobClass)))
			Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
		else{
			try{
				job=(Job_Default)_JobClass.newInstance();    //  ();
				configureAndAddJob(job, _fileTag, _colTag, _expTag, _visual);
			}catch (Exception ex){
				if (isTomlReloadMode() && activeTomlReloadCheck != null) {
					activeTomlReloadCheck.addIssue("Could not initialise job for step '" + normaliseStepId(_colTag) + "': " + ex.getMessage());
				}
				else {
					Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
				}
			}
		}
	}
	
	public List<Job_Default> getJobList(){
		return JobList;
	}
	
	public void runDistributor()throws Exception{
		
		ParameterPrefsManager.putParametersToFijiPrefs(distributorParameters, PREFS_PREFIX);
		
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
		try {
			//curImgJob.doJob(0,outputTable,outputTableProcessor,imgFile,true);
			curImgJob.doJob(0,imgFile,true);
		}catch(Exception ex) { // catch any exceptions produced by running the job
			//log and record the job exception first, so that a failure of the
			//decision-file submission below can not mask it
			IJ.log("Exception rased: "+ex.getMessage());
			ewr.addRecord(imgFile.getName(), ex.getMessage());
			//empty positions array: the commander writes a valid decision
			//file without positions or ROIs (explicit "no action")
			this.microscopeCommander.submitJobPixels(imgFile, "", new Point3D[0]);
			except_cnt+=1;
		}
		SharedData=curImgJob.getSharedData();
		
		if ((Boolean)distributorParameters.getParameterValue(KEY_SHOW_DEMO)&&curImgJob.getVisFlag())
			curImgJob.visualise(xvis,yvis);
	}
	
	@Override
	public void runOnNewFile(File file) {
		try{ //In case something goes wrong monitor does not have to crash. Current acquisition will not be recorded in summary file
			String fpth = file.getCanonicalPath();
			IJ.log("New file: " + fpth);
			// replaced the check for the filetag, so that "." can also be part of the search pattern 
			//if (file.isFile() && fpth.substring(fpth.lastIndexOf(".")+1).equals(distributorParameters.getParameterStringValue(KEY_FILE_EXTENSION))){
			if (file.isFile() && fpth.endsWith(distributorParameters.getParameterStringValue(KEY_FILE_EXTENSION))){
			imgFile=file;
				runDistributor();
			}
		}
		catch (Exception e){
			IJ.log("Exception rased: "+e.getMessage());
			ewr.addRecord(file.getName(), e.getMessage());
			except_cnt+=1;
		}
	}

	@Override
	public void runOnChangedFile(File file) {
		if((Boolean)distributorParameters.getParameterValue(KEY_CHANGED_FILES))
			runOnNewFile(file);
	}

	@Override
	public void runOnFileRemove(File file) {}
	
	
    public void startFolderMonitoring() throws Exception {

    	IJ.log("Created microscope commander: "+ microscopeCommander);
    	
		super.startMonitoring();
		ewr=new ExceptionWriter(getWatchpath());
	}
    
    public MicroscopeCommanderInterface createMicroscopeCommander() {
    	IJ.log("Microscope commander key: " + distributorParameters.getParameterStringValue(KEY_MICROSCOPE_COMMANDER));
    	MicroscopeCommanderInterface thisMicroscopeCommander=MicroscopeCommanderFactory.createMicroscopeCommander(microscopeCommanderMap.get(distributorParameters.getParameterStringValue(KEY_MICROSCOPE_COMMANDER)));
		
     	//setting distributor parameters
		ParameterCollection micParameters=thisMicroscopeCommander.createSettings();
		int nParameters=micParameters.getNumberOfParameters();
		micParameters.setUndefinedValuesFromDefaults();
		if (isTomlCreateMode() && activeTomlState != null) {
			String savedCommanderClass = activeTomlState.getCommander().getCommanderClass();
			if (savedCommanderClass == null || savedCommanderClass.isEmpty() || savedCommanderClass.equals(thisMicroscopeCommander.getClass().getName())) {
				ParameterCollectionTomlAdapter.applyStringMap(
						micParameters,
						activeTomlState.getCommander().getParameters(),
						true);
			}
		}
		if (isTomlReloadMode() && activeTomlState != null) {
			if (activeTomlReloadCheck != null) {
				AutomicTomlReloadValidator.validateCommanderState(
						thisMicroscopeCommander.getClass().getName(),
						micParameters,
						activeTomlState.getCommander(),
						activeTomlReloadCheck);
			}
			ParameterCollectionTomlAdapter.applyStringMap(
					micParameters,
					activeTomlState.getCommander().getParameters(),
					true);
			if (nParameters>0) {
				try{
					thisMicroscopeCommander.parseSettings(micParameters);
				}catch(Exception _ex){
					if (activeTomlReloadCheck != null) {
						activeTomlReloadCheck.addIssue("Could not parse microscope commander settings from TOML: " + _ex.getMessage());
					}
				}
			}
		}
		else if (nParameters>0) {
			ParameterGuiManager pgManager=new ParameterGuiManager(micParameters);
			try{
				pgManager.refineParametersViaDialog("Parameters of microscope commander");
			}catch(Exception _ex){
				new WaitForUserDialog("error in microscope commander parameter values");
				throw new IncorrectFormatException();
			}
			
			thisMicroscopeCommander.parseSettings(pgManager.getParameterCollection());
		}
		//
    	return thisMicroscopeCommander;
    }
}
