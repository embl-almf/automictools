package automic.online.jobs.common;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import automic.geom.Point3D;
import automic.online.jobs.Job_Default;
import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.utils.ArrIndUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.macro.Interpreter;
import ij.measure.ResultsTable;
import ij.plugin.frame.RoiManager;
import loci.plugins.in.ImporterOptions;

public class Job_GetMultipleImagingPositions_Script_Commander extends Job_Default{
	public static final String INPUT_IMG_TAG="Selection";
	//public static String FRAP_IMG_TAG="PA";
	
	
	
	
	
	public static final String KEY_TIME_DELAY="Time delay";

	public static final String KEY_SCRIPT_PATH="Script path";
	public static final String KEY_X_COLUMN_NAME="X position column";
	public static final String KEY_Y_COLUMN_NAME="Y position column";
	
	public static final String KEY_POSITION_MAX_COUNT="Maximal number of positions to select";
	
	
	private ImagePlus inImg;
	private Roi[] identifiedObjectRois;
	private Point3D[] identifiedPoints;
	private Point3D[] selectedPoints;

	private Roi[] bleachRois;
	int timeDelay=1000;

	private String scriptPath="";
	private String xColumn="X";
	private String yColumn="Y";
	//private String zColumn="Z";
	
	private int positionMaxCount=3;


	
	
	//String xRoisString;
	//String yRoisString;
	


	
	/**
	 * initialise all service classes and structures
	 */
	public	Job_GetMultipleImagingPositions_Script_Commander(){
		super();
	}
	
	@Override
	protected void cleanIterOutput(){
		inImg=null;
		identifiedObjectRois=null;
		identifiedPoints=null;
		selectedPoints=null;
		bleachRois=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		//super.clearSharedData();
		
		ImageOpenerWithBioformats.colorMode=ImporterOptions.COLOR_MODE_COMPOSITE;
		TimeUnit.MILLISECONDS.sleep(timeDelay);
		inImg=ImageOpenerWithBioformats.openImage(newImgFile);
		
		//String Exper_nm=newImgFile.getName();
		//Exper_nm=Exper_nm.substring(0, Exper_nm.indexOf(fileTag));
		//this.setSharedValue("Experiment Name", Exper_nm);
		super.preProcessOnline();
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		ImageOpenerWithBioformats.colorMode=ImporterOptions.COLOR_MODE_COMPOSITE;
		inImg=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, INPUT_IMG_TAG, "IMG"));
	}

	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	@Override
	protected boolean runProcessing()throws Exception{
		
		this.showDebug(inImg, "original image", true);

		RoiManager rm=ROIManipulator2D.getEmptyRm();
		final String macro = readFile( scriptPath );
		System.out.println(macro);
		new Interpreter().runBatchMacro( macro, inImg );
		
		identifiedObjectRois=rm.getRoisAsArray();
		if (identifiedObjectRois.length<1)
			return false;

		ResultsTable rt=ResultsTable.getResultsTable();

		double x,y;
		identifiedPoints=new Point3D[rt.size()];
		for(int iRow=0;iRow<rt.size();iRow++) {
			x=rt.getValueAsDouble(rt.getColumnIndex(xColumn), iRow);
			y=rt.getValueAsDouble(rt.getColumnIndex(yColumn), iRow);
			identifiedPoints[iRow]=new Point3D(x, y, null);
		}
		
		rt.reset();
		
		if (identifiedPoints.length<=positionMaxCount){
			selectedPoints=identifiedPoints;
		}
		else{
			int[] selectedIndexes=ArrIndUtils.getRandomIndexes(identifiedPoints.length, positionMaxCount);
			selectedPoints=new Point3D[positionMaxCount];
			for (int i=0;i<positionMaxCount;i++)
				selectedPoints[i]=identifiedPoints[selectedIndexes[i]];
		}
		
		
		
		return true;
	}
	
	private static String readFile( String filePath )
	   {
	      StringBuilder contentBuilder = new StringBuilder();

	      try ( Stream<String> stream = Files.lines( Paths.get(filePath), StandardCharsets.UTF_8))
	      {
	         stream.forEach(s -> contentBuilder.append(s).append("\n"));
	      }
	      catch ( IOException e)
	      {
	         e.printStackTrace();
	      }

	      return contentBuilder.toString();
	   }
	
	
	private static Roi[] convertSelectedPointArrayToBleachRoiArray(Point3D[] _selectedPointArray) {
		Roi[] overlayRoiArray=new Roi[_selectedPointArray.length];
		for (int i=0;i<_selectedPointArray.length;i++) {
			overlayRoiArray[i]=new PointRoi(_selectedPointArray[i].getX(),_selectedPointArray[i].getY());
		}
		
		return overlayRoiArray;
	}

	@Override
	protected Overlay createOverlay(){
		Overlay o=new Overlay();
		if (selectedPoints!=null)
			o=ROIManipulator2D.roisToOverlay(convertSelectedPointArrayToBleachRoiArray(selectedPoints));
		
		
		return o;
		
	}
	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		this.visualiseImg(inImg, getOverlay(), _xvis, _yvis);
	}
	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess()throws Exception{
		
		this.microscopeCommander.submitJobPixels(newImgFile, "", selectedPoints);
		
		int nPositions=bleachRois.length;
		IJ.log(String.format("Launcing HighZoom imaging job with %d selected regions", nPositions));
		
		
		Roi[] overlayRoiArray=getOverlay().toArray();
		if(!ROIManipulator2D.isEmptyRoiArr(overlayRoiArray)) {
			saveRoisForImage(newImgFile, overlayRoiArray);
		}
	}
	
	@Override
	public void postProcessFail()throws Exception{
		super.postProcessFail();
		this.microscopeCommander.submitJobPixels(newImgFile, "", new Point3D[0]);

		//ZeissLSM800.submitJobPixels(newImgFile, null, null, null, null,selectedRoiManager.xPositions,selectedRoiManager.yPositions,selectedRoiManager.radiusValues);


		IJ.log("No region was selected. Continue with selection imaging job");
	}

	@Override
	public void postProcessOffline(){
		boolean selectionMade=!ROIManipulator2D.isEmptyRoiArr(bleachRois);
		IJ.log("Selection made: "+selectionMade);
		if (selectionMade)
			IJ.log("Number of selected bleach ROIs " + bleachRois.length);
		
		this.visualise(1000, 120);
	}
	
	public ParameterCollection createJobParameters(){
		ParameterCollection jobCollection=new ParameterCollection();
		
		jobCollection.addParameter(KEY_TIME_DELAY, null, timeDelay, ParameterType.INT_PARAMETER);
		
		jobCollection.addParameter(KEY_SCRIPT_PATH, null, scriptPath, ParameterType.FILEPATH_PARAMETER);
		jobCollection.addParameter(KEY_X_COLUMN_NAME, null, xColumn, ParameterType.STRING_PARAMETER);
		jobCollection.addParameter(KEY_Y_COLUMN_NAME, null, yColumn, ParameterType.STRING_PARAMETER);
		
		jobCollection.addParameter(KEY_POSITION_MAX_COUNT,null, positionMaxCount, ParameterType.INT_PARAMETER);
		
		
		return jobCollection;
	}

	@Override
	public void parseInputParameterValues(ParameterCollection _jobParameterCollection){
		this.timeDelay=(Integer)_jobParameterCollection.getParameterValue(KEY_TIME_DELAY);
		
		this.scriptPath=(String)_jobParameterCollection.getParameterValue(KEY_SCRIPT_PATH);
		this.xColumn=(String)_jobParameterCollection.getParameterValue(KEY_X_COLUMN_NAME);
		this.yColumn=(String)_jobParameterCollection.getParameterValue(KEY_Y_COLUMN_NAME);
		
		this.positionMaxCount=(Integer)_jobParameterCollection.getParameterValue(KEY_POSITION_MAX_COUNT);
		
	}
	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		final String tblAPth="X:\\group\\ALMFstuff\\Aliaksandr\\test_Feedback_LSM900_Sanjana\\20200204-084938\\summary_.txt";
		final String imgFnm="LowZoom--W0000--P0002-T0001.czi";
		Job_GetMultipleImagingPositions_Script_Commander testJob=new Job_GetMultipleImagingPositions_Script_Commander();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(imgFnm, INPUT_IMG_TAG, new File(tblAPth));
	}

}
