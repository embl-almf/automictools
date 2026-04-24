package automic.online.jobdistributors;

import ij.IJ;
import ij.Prefs;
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
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
import automic.online.jobdistributors.toml.AutomicSharedTomlReader;
import automic.online.jobdistributors.toml.AutomicSharedTomlWriter;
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
	private static final String KEY_TOML_MODE="Configuration mode";
	private static final String KEY_TOML_PATH="Experiment TOML";

	private static final String TOML_MODE_CURRENT="Current";
	private static final String TOML_MODE_CREATE="TOML_create";
	private static final String TOML_MODE_RELOAD="TOML_reload";

	private static final String KEY_JOB_FILE_TAG="AutoMic file tag";
	private static final String KEY_JOB_COLUMN_TAG="AutoMic column tag";
	private static final String KEY_JOB_VISUALIZE="Visualize online";
	

	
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
	protected Map<String,Object> SharedData=null;
	protected MicroscopeCommanderInterface microscopeCommander=null;
	private Map<Job_Default,String> jobStepIds=null;
	private AutomicTomlState activeTomlState=null;
	private File activeTomlFile=null;
	private ParameterCollection activeCommanderParameters=null;
	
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
				ParameterGuiManager startupDialog=new ParameterGuiManager(distributorParameters);
				if(!startupDialog.refineParametersViaDialog("JobDistributorParameters")){
					IJ.showMessage("Job distributor was aborted by user.");
					return;
				}
			}
			else{//debug without dialog in run
				this.setDebugConfiguration();
			}

			try {
				ParameterPrefsManager.putParametersToFijiPrefs(distributorParameters, PREFS_PREFIX);
			} catch (Exception _ex) {
				throw new IOException("Unable to persist distributor preferences", _ex);
			}

			loadTomlConfigurationIfEnabled();

			
			
			String experimentFolderPath=distributorParameters.getParameterStringValue(KEY_EXPERIMENT_PATH);
			//Start monitoring
			IJ.log("Start monitoring");
			
			this.setWatchpath(experimentFolderPath);
			activeCommanderParameters = null;
			microscopeCommander = createMicroscopeCommander();

			
			outputTable=this.constructTabModel(experimentFolderPath);
			outputTableProcessor=this.configureTableProcessor(outputTable);
			Job_Default.watchTablePath=experimentFolderPath;
			JobList.clear();
			jobStepIds.clear();

			
			this.fillJobList();
			persistTomlConfigurationIfEnabled();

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
			showMonitoringDialog(experimentFolderPath);
			this.stopMonitor();
			microscopeCommander.stopCommander();
			IJ.log("Stop monitoring");
			IJ.log(this.except_cnt+" exceptions were raised");
		}catch (Exception e){
			Utils.generateErrorMessage("Exception raised when trying to monitor files.\nPlugin will stop", e);
			return;
		}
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

	private void showMonitoringDialog(String watchFolder) {
		GenericDialog monitorDialog = new GenericDialog("Automated analysis running");
		monitorDialog.addMessage(buildMonitoringDialogMessage(watchFolder));
		monitorDialog.setOKLabel("Stop automated analysis");
		monitorDialog.hideCancelButton();
		monitorDialog.showDialog();
	}

	private String buildMonitoringDialogMessage(String watchFolder) {
		StringBuilder builder = new StringBuilder();
		builder.append("Watching folder:").append("\n");
		builder.append((watchFolder == null || watchFolder.trim().isEmpty()) ? "(not set)" : watchFolder.trim());
		builder.append("\n\n");
		builder.append("Active file tags:");

		if (JobList.isEmpty()) {
			builder.append("\n").append("(none)");
			return builder.toString();
		}

		for (Job_Default job : JobList) {
			String stepId = jobStepIds.containsKey(job) ? jobStepIds.get(job) : normaliseStepId(job.getColTag());
			String fileTag = job.getFileTag();
			builder.append("\n");
			builder.append(stepId);
			builder.append(" -> ");
			builder.append((fileTag == null || fileTag.isEmpty()) ? "(empty)" : fileTag);
		}

		return builder.toString();
	}

	private boolean isTomlModeEnabled() {
		return !TOML_MODE_CURRENT.equals(normalizeTomlModeValue(distributorParameters.getParameterStringValue(KEY_TOML_MODE)))
				&& !distributorParameters.getParameterStringValue(KEY_TOML_PATH).trim().isEmpty();
	}

	private boolean isTomlReloadMode() {
		return TOML_MODE_RELOAD.equals(normalizeTomlModeValue(distributorParameters.getParameterStringValue(KEY_TOML_MODE)));
	}

	private boolean shouldShowConfigurationDialogs(boolean hasPersistedState, String logContext) {
		if (!isTomlModeEnabled()) {
			return true;
		}
		if (!isTomlReloadMode()) {
			return true;
		}
		if (!hasPersistedState) {
			IJ.log("No TOML-backed state for " + logContext + "; showing current configuration dialog.");
			return true;
		}
		return false;
	}

	private String normalizeTomlModeValue(String rawValue) {
		if (rawValue == null) {
			return TOML_MODE_CURRENT;
		}

		String trimmedValue = rawValue.trim();
		if (trimmedValue.isEmpty()) {
			return TOML_MODE_CURRENT;
		}

		if (trimmedValue.equals(TOML_MODE_CURRENT)
				|| trimmedValue.equals(TOML_MODE_CREATE)
				|| trimmedValue.equals(TOML_MODE_RELOAD)) {
			return trimmedValue;
		}

		if ("current".equalsIgnoreCase(trimmedValue)) {
			return TOML_MODE_CURRENT;
		}
		if ("toml_bootstrap".equalsIgnoreCase(trimmedValue) || "toml_create".equalsIgnoreCase(trimmedValue)) {
			return TOML_MODE_CREATE;
		}
		if ("toml_reload".equalsIgnoreCase(trimmedValue)) {
			return TOML_MODE_RELOAD;
		}

		return TOML_MODE_CURRENT;
	}

	private void normalizePersistedTomlModeSetting() {
		String prefsKey = ParameterPrefsManager.generatePrefsKey(PREFS_PREFIX, KEY_TOML_MODE);
		String prefsValue = Prefs.get(prefsKey, TOML_MODE_CURRENT);
		String normalizedValue = normalizeTomlModeValue(prefsValue);
		distributorParameters.setParameterValue(KEY_TOML_MODE, normalizedValue);
		Prefs.set(prefsKey, normalizedValue);
	}

	private void loadTomlConfigurationIfEnabled() throws IOException {
		activeTomlState = null;
		activeTomlFile = null;

		if (!isTomlModeEnabled()) {
			return;
		}

		String selectedTomlMode = normalizeTomlModeValue(distributorParameters.getParameterStringValue(KEY_TOML_MODE));
		String selectedTomlPath = distributorParameters.getParameterStringValue(KEY_TOML_PATH);
		String selectedExperimentPath = distributorParameters.getParameterStringValue(KEY_EXPERIMENT_PATH);

		activeTomlFile = new File(distributorParameters.getParameterStringValue(KEY_TOML_PATH));
		activeTomlState = activeTomlFile.exists()
				? new AutomicTomlReader().readState(activeTomlFile)
				: new AutomicTomlState();

		LinkedHashMap<String, String> distributorParametersFromToml = new LinkedHashMap<String, String>(activeTomlState.getDistributor().getParameters());
		distributorParametersFromToml.remove(KEY_TOML_MODE);
		distributorParametersFromToml.remove(KEY_TOML_PATH);
		distributorParametersFromToml.remove(KEY_EXPERIMENT_PATH);
		ParameterCollectionTomlAdapter.applyStringMap(
				distributorParameters,
				distributorParametersFromToml,
				true);

		String outputRoot = activeTomlFile.exists()
				? AutomicSharedTomlReader.readOutputRoot(activeTomlFile)
				: "";
		if (selectedExperimentPath == null || selectedExperimentPath.trim().isEmpty()) {
			if (!outputRoot.isEmpty()) {
				distributorParameters.setParameterValue(KEY_EXPERIMENT_PATH, outputRoot);
			}
		} else {
			distributorParameters.setParameterValue(KEY_EXPERIMENT_PATH, selectedExperimentPath);
		}

		distributorParameters.setParameterValue(KEY_TOML_MODE, selectedTomlMode);
		distributorParameters.setParameterValue(KEY_TOML_PATH, selectedTomlPath);
		try {
			ParameterPrefsManager.putParametersToFijiPrefs(distributorParameters, PREFS_PREFIX);
		} catch (Exception prefsException) {
			throw new IOException("Unable to persist distributor preferences after TOML load", prefsException);
		}
	}

	private void persistTomlConfigurationIfEnabled() throws IOException {
		if (!isTomlModeEnabled() || activeTomlFile == null) {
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
		distributorState.getParameters().remove(KEY_TOML_MODE);
		distributorState.getParameters().remove(KEY_TOML_PATH);
		distributorState.getParameters().remove(KEY_EXPERIMENT_PATH);
		state.getDistributor().setDescriptorClass(distributorState.getDescriptorClass());
		state.getDistributor().setBootstrapComplete(distributorState.isBootstrapComplete());
		state.getDistributor().setParameters(distributorState.getParameters());

		if (microscopeCommander != null) {
			ParameterCollection commanderParameters = activeCommanderParameters;
			if (commanderParameters == null) {
				commanderParameters = microscopeCommander.createSettings();
				commanderParameters.setUndefinedValuesFromDefaults();
			}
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
					job.getExperimentTag(),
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

	private AutomicJobState getJobStateForStep(String stepId) {
		if (activeTomlState == null) {
			return null;
		}
		return activeTomlState.getJobs().get(stepId);
	}

	private boolean matchesRequestedClass(String requestedClassName, String persistedClassName) {
		return persistedClassName == null
				|| persistedClassName.isEmpty()
				|| requestedClassName.equals(persistedClassName);
	}

	private ParameterCollection createJobDialogParameters(
			ParameterCollection jobParameters,
			String fileTag,
			String columnTag,
			boolean visualize) {
		ParameterCollection dialogParameters = new ParameterCollection();
		dialogParameters.addParameter(KEY_JOB_FILE_TAG, fileTag, fileTag, ParameterType.STRING_PARAMETER);
		dialogParameters.addParameter(KEY_JOB_COLUMN_TAG, columnTag, columnTag, ParameterType.STRING_PARAMETER);
		dialogParameters.addParameter(KEY_JOB_VISUALIZE, Boolean.valueOf(visualize), Boolean.valueOf(visualize), ParameterType.BOOL_PARAMETER);

		for (String key : jobParameters.getParametersIndetifiers()) {
			Parameter parameter = jobParameters.getParameterObject(key);
			if (parameter instanceof SelectionParameter) {
				Object[] options = ((SelectionParameter) parameter).getOptionsAsList().toArray();
				dialogParameters.addSelectionParameter(
						key,
						parameter.getValue(),
						parameter.getDefaultValue(),
						parameter.getType(),
						options);
				continue;
			}
			if (parameter instanceof ArrayParameter) {
				dialogParameters.addArrayParameter(
						key,
						parameter.getValue(),
						parameter.getDefaultValue(),
						parameter.getType());
				continue;
			}
			dialogParameters.addParameter(
					key,
					parameter.getValue(),
					parameter.getDefaultValue(),
					parameter.getType());
		}

		return dialogParameters;
	}

	private void applyDialogValuesToJobParameters(ParameterCollection dialogParameters, ParameterCollection jobParameters) {
		for (String key : jobParameters.getParametersIndetifiers()) {
			jobParameters.setParameterValueFromString(key, dialogParameters.getParameterStringValue(key));
		}
	}

	private String[] resolveJobMetadata(
			String defaultFileTag,
			String defaultColumnTag,
			String defaultExperimentTag,
			boolean defaultVisualize,
			AutomicJobState jobState) {
		String resolvedFileTag = defaultFileTag;
		String resolvedColumnTag = defaultColumnTag;
		String resolvedExperimentTag = defaultExperimentTag;
		String resolvedVisualize = String.valueOf(defaultVisualize);

		if (jobState != null) {
			if (!jobState.getFileTag().isEmpty()) {
				resolvedFileTag = jobState.getFileTag();
			}
			if (!jobState.getColumnTag().isEmpty()) {
				resolvedColumnTag = jobState.getColumnTag();
			}
			if (!jobState.getExperimentTag().isEmpty()) {
				resolvedExperimentTag = jobState.getExperimentTag();
			}
			resolvedVisualize = String.valueOf(jobState.isVisualize());
		}

		return new String[] {
				resolvedFileTag,
				resolvedColumnTag,
				resolvedExperimentTag,
				resolvedVisualize
		};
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
		if (microscopeCommander==null)
	    	microscopeCommander = this.createMicroscopeCommander();

		ParameterCollection jobParameters = job.createJobParameters();
		jobParameters.setUndefinedValuesFromDefaults();
		String stepId = normaliseStepId(defaultColumnTag);
		AutomicJobState jobState = getJobStateForStep(stepId);
		boolean hasPersistedJobState = jobState != null
				&& matchesRequestedClass(job.getClass().getName(), jobState.getJobClass());
		if (hasPersistedJobState) {
			ParameterCollectionTomlAdapter.applyStringMap(jobParameters, jobState.getParameters(), true);
		}

		String[] resolvedMetadata = resolveJobMetadata(
				defaultFileTag,
				defaultColumnTag,
				defaultExperimentTag,
				defaultVisualize,
				jobState);
		ParameterCollection dialogParameters = createJobDialogParameters(
				jobParameters,
				resolvedMetadata[0],
				resolvedMetadata[1],
				Boolean.valueOf(resolvedMetadata[3]).booleanValue());

		if (shouldShowConfigurationDialogs(hasPersistedJobState, "job " + stepId)) {
			ParameterGuiManager pgManager=new ParameterGuiManager(dialogParameters);
			try{
				pgManager.refineParametersViaDialog("Parameters for"+job.getClass().getName());
			}catch(Exception _ex){
				new WaitForUserDialog("error in parameter values");
				throw new IncorrectFormatException();
			}
			dialogParameters = pgManager.getParameterCollection();
		}

		applyDialogValuesToJobParameters(dialogParameters, jobParameters);
		job.parseInputParameterValues(jobParameters);

		String fileTag = dialogParameters.getParameterStringValue(KEY_JOB_FILE_TAG);
		String columnTag = dialogParameters.getParameterStringValue(KEY_JOB_COLUMN_TAG);
		boolean visualize = (Boolean) dialogParameters.getParameterValue(KEY_JOB_VISUALIZE);

		initialiseJob(job, fileTag, columnTag, resolvedMetadata[2], visualize);
		JobList.add(job);
		jobStepIds.put(job, stepId);
	}
	
	private ParameterCollection createDistributorParameters() {
		ParameterCollection params=new ParameterCollection();
		String[] tomlModes=new String[] {TOML_MODE_CURRENT, TOML_MODE_CREATE, TOML_MODE_RELOAD};
		
		params.addParameter(KEY_FILE_EXTENSION, "lsm", null, ParameterType.STRING_PARAMETER);
		params.addParameter(KEY_CHANGED_FILES, false, null, ParameterType.BOOL_PARAMETER);
		params.addParameter(KEY_SHOW_DEMO, true, null, ParameterType.BOOL_PARAMETER);
		params.addParameter(KEY_SAVE_PARAMETERS, true, null, ParameterType.BOOL_PARAMETER);
		params.addParameter(KEY_EXPERIMENT_PATH, "", null, ParameterType.FOLDERPATH_PARAMETER);
		params.addSelectionParameter(KEY_TOML_MODE, TOML_MODE_CURRENT, TOML_MODE_CURRENT, ParameterType.STRING_PARAMETER, tomlModes);
		params.addParameter(KEY_TOML_PATH, "", null, ParameterType.FILEPATH_PARAMETER);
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
		normalizePersistedTomlModeSetting();


		JobList=new ArrayList<Job_Default>();
		SharedData=new HashMap<String, Object>();
		jobStepIds=new HashMap<Job_Default, String>();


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
				Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
			}
		}
	}
	
	public void addImageJob(Job_Default _job,String _fileTag,String _colTag,boolean _visual)/*throws Exception*/{
		try {
			configureAndAddJob(_job, _fileTag, _colTag, "", _visual);
		} catch (Exception ex) {
			Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_job.getClass().getName());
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
				Utils.generateErrorMessage("Can not initialise Job", "Can not initialise Job: "+_JobClass.getName());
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
			this.microscopeCommander.submitJobPixels(imgFile, "", (Point3D)null);
			IJ.log("Exception rased: "+ex.getMessage());
			ewr.addRecord(imgFile.getName(), ex.getMessage());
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
		AutomicCommanderState commanderState = (activeTomlState == null) ? null : activeTomlState.getCommander();
		boolean hasPersistedCommanderState = commanderState != null
				&& matchesRequestedClass(thisMicroscopeCommander.getClass().getName(), commanderState.getCommanderClass());
		if (hasPersistedCommanderState) {
			ParameterCollectionTomlAdapter.applyStringMap(
					micParameters,
					commanderState.getParameters(),
					true);
		}
		if (nParameters>0 && shouldShowConfigurationDialogs(hasPersistedCommanderState, "microscope commander")) {
			ParameterGuiManager pgManager=new ParameterGuiManager(micParameters);
			try{
				pgManager.refineParametersViaDialog("Parameters of microscope commander");
			}catch(Exception _ex){
				new WaitForUserDialog("error in microscope commander parameter values");
				throw new IncorrectFormatException();
			}
			
			micParameters = pgManager.getParameterCollection();
		}
		thisMicroscopeCommander.parseSettings(micParameters);
		activeCommanderParameters = micParameters;
		//
    	return thisMicroscopeCommander;
    }
}
