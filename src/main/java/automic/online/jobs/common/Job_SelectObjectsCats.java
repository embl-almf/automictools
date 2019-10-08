package automic.online.jobs.common;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.List;
import java.util.concurrent.TimeUnit;

import automic.online.jobs.Job_Default;
import automic.online.microscope.ZeissLSM800;
import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.ZProjector;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import process.segment.ParticleSegmentor;
import de.embl.cba.cats.CATS;
import de.embl.cba.cats.results.ResultExportSettings;

public class Job_SelectObjectsCats  extends Job_Default{
	public static final String KEY_IMAGE_OEPNING_DELLAY="Image opening delay";
	public static final String KEY_CHANNEL_INDEX="Channel index";
	public static final String KEY_CLASSIFIER_PATH="CATS classifier path";
	public static final String KEY_TARGET_CLASS="Target class";
	public static final String KEY_PROBABALITY_THRESHOLD="Probability threshold";
	public static final String KEY_MINIMAL_SIZE="Minimal size";
	

	
	//private static final Roi nullRoi=null;
	private int imageOpeningDelay=1000;
	private int channelIndex=1;
	private String classifierPath="C:\\tempDat\\Tobias_Kletter\\CATS_spindles.classifier";
	private String targetClass="foreground";
	private double probalilityThreshold=220;
	private int minimalSize=10;
	
	private ImagePlus img=null;
	private ImagePlus maxImage=null;
	private Roi[] objectRois=null;
	private double[] xPositions=null;
	private double[] yPositions=null;
	
	
	
	@Override
	protected void cleanIterOutput(){
		img=null;
		maxImage=null;
		objectRois=null;
		xPositions=null;
		yPositions=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		super.clearSharedData();
		currentTable.setFileAbsolutePath(newImgFile, curDInd, imgColumnNm, "IMG");
		
		String Exper_nm=newImgFile.getName();
		Exper_nm=Exper_nm.substring(0, Exper_nm.indexOf(fileTag));
		this.setSharedValue("Experiment Name", Exper_nm);
		TimeUnit.MILLISECONDS.sleep(imageOpeningDelay);
		img=ImageOpenerWithBioformats.openImage(newImgFile);

		
		
		
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		img=ImageOpenerWithBioformats.openImage(newImgFile);


	}
	
	private CATS getCatsWithClassifier(String _classifierPath) {
	    CATS cats=new CATS();
	    cats.loadClassifier(_classifierPath);

	    return cats;
	}
	
	
	@Override
	protected boolean runProcessing()throws Exception{
		if(img.getNChannels()>1)
			img=new Duplicator().run(img, channelIndex, channelIndex, 1, img.getNSlices(), 1,1);
		
		
		ZProjector maxProjector=new ZProjector();
		maxProjector.setMethod(ZProjector.MAX_METHOD);
		maxProjector.setImage(img);
		maxProjector.doProjection();
		maxImage=maxProjector.getProjection();
		
		showDebug(maxImage, "MaxImage", true);
		
		long timeStart=System.currentTimeMillis();
		CATS cats=getCatsWithClassifier(classifierPath);
		// apply classifier
        cats.setInputImage(maxImage);
        cats.setResultImageRAM();
        System.out.println(String.format("Time to load classifier: %d", System.currentTimeMillis()-timeStart));
        
        timeStart=System.currentTimeMillis();
        cats.applyClassifierWithTiling();
        System.out.println(String.format("Time to apply classifier: %d", System.currentTimeMillis()-timeStart));
             
        
        // export results
        timeStart=System.currentTimeMillis();
        ResultExportSettings resultExportSettings = new ResultExportSettings();
        resultExportSettings.exportType = ResultExportSettings.GET_AS_IMAGEPLUS_ARRAYLIST;
        resultExportSettings.classNames = cats.getClassNames();
        resultExportSettings.directory = classifierPath; //THIS TO BE REMOVED AFTER tISCHI FIXES THE BUGS
        resultExportSettings.inputImagePlus = cats.getInputImage();
        resultExportSettings.resultImage = cats.getResultImage();
        resultExportSettings.timePointsFirstLast = new int[]{0, 0};

        List<ImagePlus> classImages=cats.getResultImage().exportResults(resultExportSettings);
        for (ImagePlus classImage:classImages) {
        	showDebug(classImage, classImage.getTitle(), true);
        }
         
         //get output images
        List<String> classNames=cats.getClassNames();
        
        int targetClassIndex=classNames.indexOf(targetClass);

        if (targetClassIndex<0)
        	return false;

        ImagePlus classifiedImage=classImages.get(targetClassIndex);
        System.out.println(String.format("Time to get classifier output: %d", System.currentTimeMillis()-timeStart));
        
        
        showDebug(classifiedImage, "Classified image", true);
        
        //segment classifiedImage
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		
		
		ParticleSegmentor nucSegm=new ParticleSegmentor(minimalSize);
		nucSegm.SegSliceThreshold(classifiedImage, ParticleAnalyzer.SHOW_MASKS, true, probalilityThreshold);
		
		objectRois=rMan.getRoisAsArray();
		rMan.runCommand("Reset");

		if (ROIManipulator2D.isEmptyRoiArr(objectRois)) return false;
		
		//prepare for visualisation
		ROIManipulator2D.removeSliceInfo(objectRois);
		for (Roi rnuc:objectRois){
			rnuc.setStrokeColor(Color.yellow);
		}
		
		int nRois=objectRois.length;
		xPositions=new double[nRois];
		yPositions=new double[nRois];
		
		for (int iPos=0;iPos<nRois;iPos++) {
			Rectangle r=objectRois[iPos].getBounds();
			xPositions[iPos]=r.getCenterX();
			yPositions[iPos]=r.getCenterY();
		}
		
        return true;
	}
	
	@Override
	protected Overlay createOverlay(){
		Overlay o=new Overlay();
		if (!ROIManipulator2D.isEmptyRoiArr(objectRois)) {
			for (Roi r:objectRois) {
				o.add(r);
			}
		}
		return o;
		
	}
	
	@Override 
	public void visualise(int _xvis, int _yvis){
		ImageWindow.setNextLocation(_xvis, _yvis);
		if(maxImage!=null) {
			maxImage.setOverlay(getOverlay());
			maxImage.show();
		}
			
	}
	
	
	@Override
	public void  postProcessSuccess()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "AFHighZoom", xPositions, yPositions, null);
		
		saveRoisForImage(newImgFile, objectRois);

	}

	@Override
	public void  postProcessFail()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "AFHighZoom", null, null, null);

	}

	
	@Override
	public void  postProcessOffline()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "AFHighZoom", xPositions, yPositions, null);
		//saveRoiForImage(newImgFile,ln);
	}

	
	
	
	
	@Override
	public ParameterCollection createJobParameters(){
		ParameterCollection jobCollection=new ParameterCollection();
		jobCollection.addParameter(KEY_IMAGE_OEPNING_DELLAY,null, imageOpeningDelay,	ParameterType.INT_PARAMETER);		
		jobCollection.addParameter(KEY_CHANNEL_INDEX,		null, channelIndex,			ParameterType.INT_PARAMETER);		
		jobCollection.addParameter(KEY_CLASSIFIER_PATH,		null, classifierPath, 		ParameterType.STRING_PARAMETER);
		jobCollection.addParameter(KEY_TARGET_CLASS,		null, targetClass, 			ParameterType.STRING_PARAMETER);
		jobCollection.addParameter(KEY_PROBABALITY_THRESHOLD,null, probalilityThreshold,ParameterType.DOUBLE_PARAMETER);
		jobCollection.addParameter(KEY_MINIMAL_SIZE,		null, 	minimalSize, 		ParameterType.INT_PARAMETER);

		
		return jobCollection;
	}

	@Override
	public void parseInputParameterValues(ParameterCollection _jobParameterCollection){
		this.imageOpeningDelay=		(Integer)_jobParameterCollection.getParameterValue(KEY_IMAGE_OEPNING_DELLAY);
		this.channelIndex=			(Integer)_jobParameterCollection.getParameterValue(KEY_CHANNEL_INDEX);
		this.classifierPath=		(String)_jobParameterCollection.getParameterValue(KEY_CLASSIFIER_PATH);
		this.targetClass=			(String)_jobParameterCollection.getParameterValue(KEY_TARGET_CLASS);
		this.probalilityThreshold=	(Double)_jobParameterCollection.getParameterValue(KEY_PROBABALITY_THRESHOLD);
		this.minimalSize=			(Integer)_jobParameterCollection.getParameterValue(KEY_MINIMAL_SIZE);
	}

	
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		 return new DebugVisualiserSettings(-3, 10,10,2);
	}
	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		System.getProperties().setProperty("plugins.dir", "C:\\Halavatyi_Work\\running_soft\\Fiji.app_new\\plugins");

		
		// start ImageJ
		new ImageJ();
		
		String tblPth="C:\\tempDat\\AutoMic_test";
		String tblFnm="summary_.txt";
		Job_SelectObjectsCats testJob=new Job_SelectObjectsCats();
		testJob.initialise(null, "LowZoom", false);
		testJob.testJobMicTable(0, tblPth, tblFnm);
	}
	
}
