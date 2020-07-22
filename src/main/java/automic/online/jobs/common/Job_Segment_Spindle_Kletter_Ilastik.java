package automic.online.jobs.common;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import automic.online.jobs.Job_Default;
import automic.online.microscope.ZeissLSM800;
import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.utils.DebugVisualiserSettings;
import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.ImageCalculator;
import ij.plugin.RoiEnlarger;
import ij.plugin.ZProjector;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
//import inra.ijpb.binary.BinaryImages;
//import inra.ijpb.binary.ChamferWeights;
//import inra.ijpb.morphology.Morphology;
//import inra.ijpb.morphology.Reconstruction;
//import inra.ijpb.morphology.strel.DiskStrel;
//import inra.ijpb.plugins.MorphologicalFilterPlugin;
//import inra.ijpb.watershed.ExtendedMinimaWatershed;
import loci.plugins.BF;
import loci.plugins.in.ImporterOptions;

//ilastik imports
import org.ilastik.ilastik4ij.executors.AbstractIlastikExecutor.PixelPredictionType;
import org.ilastik.ilastik4ij.executors.PixelClassification;

//IJ2 imports
import net.imagej.ImageJ;
import net.imagej.ImgPlus;
import net.imagej.legacy.LegacyService;
import net.imglib2.img.Img;
import net.imglib2.img.display.imagej.ImageJFunctions;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.real.FloatType;






public class Job_Segment_Spindle_Kletter_Ilastik extends Job_Default{
	public static final String INPUT_IMG_TAG="Select";
	public static String FRAP_IMG_TAG="FRAP";
	
	private boolean selectionMade=false;
	

	public static final String KEY_CHANNEL_INDEX="Channel index";
	public static final String KEY_REGION_RADIUS="Region radius";
	public static final String KEY_AREA_ISOLATED="Area isolated";
	public static final String KEY_ILASTIK_PATH="Ilastik path";
	public static final String KEY_ILASTIK_SEGMENTATION_PATH="Ilastik segmentation project path";


	
	
	private ImagePlus inImg;
	ImagePlus maxProjectedImage;
	

	//PIPELINE PARAMETERS
	private int chanelIndex=1;
	private int regionRadius=10;
	
	//max area for an isolated MN
	double maxMNarea_isolated = 1000;
	
	
	//Ilastik executable
	String ilastikPath = "C:\\Program Files\\ilastik-1.3.3post3\\run-ilastik.bat";
	
	//Ilastik segmentation project path
	String ilastikSegmentationProjectPath = "D:\\Development\\micronuclei_segmentation\\ilastik\\2020-04-27_nuclei-segmentation-simple.ilp";
	
	
	Roi[] identifiedRois;
	double[] xPositions;
	double[] yPositions;
	double[] radiusValues;

	
	
	/**
	 * initialise all service classes and structures
	 */
	public	Job_Segment_Spindle_Kletter_Ilastik(){
		super();
	}
	
	@Override
	protected void cleanIterOutput(){
		selectionMade=false;
		identifiedRois=null;
		xPositions=null;
		yPositions=null;
		radiusValues=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		super.clearSharedData();
		currentTable.cleanRecord(curDInd);

		
		inImg=ImageOpenerWithBioformats.openSingleChannel(newImgFile,0,chanelIndex,false);
		//selectedRoiManager= new SelectionManadgement();
		
		String Exper_nm=newImgFile.getName();
		Exper_nm=Exper_nm.substring(0, Exper_nm.indexOf(fileTag));
		this.setSharedValue("Experiment Name", Exper_nm);
		super.preProcessOnline();
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		inImg=ImageOpenerWithBioformats.openSingleChannel(currentTable.getFile(curDInd, INPUT_IMG_TAG, "IMG"),0,chanelIndex,false);
		//selectedRoiManager= new SelectionManadgement();
	}


	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	@Override
	protected boolean runProcessing()throws Exception{
		
		
		// removing scale to count everything in pixels
		IJ.run(inImg, "Set Scale...", "distance=0");
		
		showDebug(inImg, "OriginalImage", true);

		//Duplicate only first channel
		ImagePlus inImgCh1=new Duplicator().run(inImg, 1, 1, 1, inImg.getNSlices(), 1, inImg.getNFrames());
		
		//Z projection (if needed)
		if (inImg.getNSlices() > 1) {
			
			ZProjector projector=new ZProjector();
			projector.setMethod(ZProjector.MAX_METHOD);
			projector.setImage(inImgCh1);
			projector.doProjection();
			maxProjectedImage = projector.getProjection();
					
		} else {
			maxProjectedImage = inImgCh1;
		}
		showDebug(maxProjectedImage, "Max Projected Image", true);
		
		
		//I L A S T I K   S E G M E N T A T I O N 
		LegacyService legacyService=LegacyService.getInstance();
		
		//create PixelClassificator
		final PixelClassification pixelClassificator = new PixelClassification(
                new File(ilastikPath),
                new File(ilastikSegmentationProjectPath),
                legacyService.log(),
                legacyService.status(),
                4,
                4096
        );
		
		Img<? extends RealType<?>> realImg = ImageJFunctions.wrapReal(maxProjectedImage);
		
		
		//run pixel classification
		final ImgPlus<FloatType> segmentedImageIJ2 = pixelClassificator.classifyPixels(new ImgPlus(realImg), PixelPredictionType.Probabilities);
		ImagePlus segmentedImage = ImageJFunctions.wrap(segmentedImageIJ2, "ilastik segmented image");
		
		showDebug(segmentedImage, "Classified Pixels", true);
		
		
		/*
		//manipulate segmentation to get mask, fill holes, kill borders
		IJ.run(segmentedImage, "8-bit", "");
		IJ.setThreshold(segmentedImage, 0, 50);
		ImageProcessor maskImagePixels = segmentedImage.createThresholdMask();
		ImagePlus maskImage = new ImagePlus("mask image", maskImagePixels);
		IJ.run(maskImage, "Fill Holes", "");
		maskImage = new ImagePlus("Kill Borders", Reconstruction.killBorders(maskImage.getProcessor())); 
		
		showDebug(maskImage, "Thresholded and filled holes", true);
		
		
		
		//DistanceTransformWatershed from MorpholibJ with API
		ImageProcessor maskProcessor=maskImage.getProcessor();
		ImageProcessor distanceProcessor=BinaryImages.distanceMap(maskProcessor, ChamferWeights.BORGEFORS.getShortWeights(), true);
		distanceProcessor.invert();
		ImageProcessor watershedProcessor=ExtendedMinimaWatershed.extendedMinimaWatershed(distanceProcessor, maskProcessor, 3,8,32,false);
		
		ImagePlus watershedImage=new ImagePlus("Watershed image", watershedProcessor);
		showDebug(watershedImage, "Distance Transform Watershed", true);
		
		
		
		//create ROIs (connected component analysis) from watershed image
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		IJ.setThreshold(watershedImage, 1, 65535);
		
		int part_opt=ParticleAnalyzer.SHOW_MASKS|ParticleAnalyzer.EXCLUDE_EDGE_PARTICLES|ParticleAnalyzer.ADD_TO_MANAGER;
		ParticleAnalyzer PartAn=new ParticleAnalyzer(part_opt,0,null,maxMNarea_isolated,Double.MAX_VALUE,0,1);		//0->maxMNarea
		PartAn.setHideOutputImage(true);
		PartAn.analyze(watershedImage,watershedImage.getProcessor());
		ImagePlus watershedMask=PartAn.getOutputImage();
		
		showDebug(watershedMask, "Watershed mask", true);
		
		
		
		//Enlarge-shrink rois
		Roi[] watershedRois= rm.getRoisAsArray();
		List<Double> perims = new ArrayList<Double>();
		rm.runCommand("Reset");

		showDebug(watershedImage, "Watershed with ROIs", true,ROIManipulator2D.roisToOverlay(watershedRois));
		int nRois=watershedRois.length; 
		for (int iRoi=0;iRoi<nRois;iRoi++) {
			Roi r=watershedRois[iRoi];
			double perim = r.getLength();
			double scaling = (perim*0.069597) -1.67192;
			
			if (scaling > scaling_limit) {
				scaling = scaling_limit;
			}
			perims.add(perim);
			//System.out.println(iRoi+"\t\t"+perim+"\t\t"+scaling);
			r=RoiEnlarger.enlarge(r, -scaling);
			watershedRois[iRoi]=RoiEnlarger.enlarge(r, scaling);
		}
		watershedImage.setRoi((Roi)null);
		showDebug(watershedImage, "Watershed with smooth ROIs", true,ROIManipulator2D.roisToOverlay(watershedRois));
		
		ImagePlus smoothMask=ROIManipulator2D.roisToMask(watershedRois, watershedImage);
		
		showDebug(smoothMask, "Smooth mask", true);
		
	
		
		//extract nuclear protrusions and micronuclei
		//logic to extract MNI mask
		ImageCalculator ic=new ImageCalculator();
		ImagePlus resultMask = ic.run("XOR create", maskImage, smoothMask);   //"Subtract create"
		resultMask=new MorphologicalFilterPlugin().process(resultMask, Morphology.Operation.OPENING, DiskStrel.fromDiameter(1));   //fromDiameter(1)
		
		showDebug(resultMask, "Result mask", true);
		
		
		
		//extract ROIs from MNI mask
		rm.runCommand("Reset");
		IJ.run(resultMask, "Options...", "iterations=1 count=1 black do=Nothing");
		ImageProcessor resultProcessor=resultMask.getProcessor();
		resultProcessor.setThreshold(127, 255, resultProcessor.getLutUpdateMode());
		IJ.setThreshold(resultMask, 127, 255);
		part_opt=ParticleAnalyzer.SHOW_NONE|ParticleAnalyzer.INCLUDE_HOLES|ParticleAnalyzer.EXCLUDE_EDGE_PARTICLES|ParticleAnalyzer.ADD_TO_MANAGER;
		PartAn=new ParticleAnalyzer(part_opt,0,null,Double.MIN_VALUE,Double.MAX_VALUE,0,1);
		PartAn.setHideOutputImage(true);
		PartAn.analyze(resultMask,resultProcessor);
		
		Roi[] segmentedRois=rm.getRoisAsArray();
		rm.runCommand("Reset");

		showDebug(maxProjectedImage, "segmented regions", true,ROIManipulator2D.roisToOverlay(segmentedRois));

		
		
		// X G B O O S T   C L A S S I F I C A T I O N
		FileUtils.createCleanFolder(new File(tmpFolder));
		
		//save input images for python script
		IJ.saveAs(maxProjectedImage, "tiff", new File(tmpFolder,"maxProjectedImg.tiff").getAbsolutePath());
		IJ.saveAs(resultMask, "tiff", new File(tmpFolder,"mniSegm.tiff").getAbsolutePath());
		IJ.saveAs(smoothMask, "tiff", new File(tmpFolder,"nucleiSegm.tiff").getAbsolutePath());
		
		
		//Building the command line arguments
		List<String> commandLineArgs = new ArrayList<>();

		commandLineArgs.add(anacondaActivationCommand);
		if (anacondaActivationCommand != "") {
			commandLineArgs.add(" && ");
		}
		commandLineArgs.add(pythonPath);
		commandLineArgs.add(scriptPath);
		commandLineArgs.add("-i "+new File(tmpFolder,"maxProjectedImg.tiff").getAbsolutePath());
		commandLineArgs.add("-m "+new File(tmpFolder,"mniSegm.tiff").getAbsolutePath());
		commandLineArgs.add("-n "+new File(tmpFolder,"nucleiSegm.tiff").getAbsolutePath());
        commandLineArgs.add("-c "+classifierPath);
        commandLineArgs.add("-o "+new File(tmpFolder,"classificationOutput").getAbsolutePath());
        commandLineArgs.add("-p");
        
        String commandLine = String.join(" ", commandLineArgs);
        //print the final command line
        System.out.println(commandLine);
        
        
        //run the python script and print to console
        Process process = Runtime.getRuntime().exec(commandLine);
        
        BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String read;
        while ((read = br.readLine()) != null) {
           //System.out.println(read);
           IJ.log(read);
        }
        br.close();
        
        
        //open output image
        //image is saved as .tf2 because of Big-TIFF format (64 bit-depth)
        //this way Bioformats automatically opens it correctly as Big-TIFF
        //Split channels is set to true, so the image opens as an ImagePlus array
        //channels: maxprojection, mni-cca, nuclei-cca, probability-map
        
        //set importer options
        String id = new File(tmpFolder,"classificationOutput.tf2").getAbsolutePath();
		ImporterOptions options = new ImporterOptions();
		options.setId(id);
		options.setAutoscale(false);
		options.setSplitChannels(true);
		
		//open image
		ImagePlus[] classifiedMNI = BF.openImagePlus(options);
		
		List<String> classifiedMNIoutput = Arrays.asList("maxProjection", "cca-mni", "cca-nuclei", "probability map");
		for (int i =0; i < classifiedMNI.length; i++) {
			showDebug(classifiedMNI[i], classifiedMNIoutput.get(i), true);
		}
		
		
		//threshold on probability
		ImagePlus predictions= classifiedMNI[3];
		float predProbThresh = (float) 0.5;
		IJ.setThreshold(predictions, predProbThresh, 1);
		ImageProcessor MNImaskPixels = predictions.createThresholdMask();
		ImagePlus MNImask = new ImagePlus("MNI mask image", MNImaskPixels);
		
		showDebug(MNImask, "MNI mask image", true);
		
		//E N D   O F   X G B O O S T   C L A S S I F I C A T I O N
		
		
		//Run particle analyzer to collect MNI ROIs
		rm.runCommand("Reset");
		
		part_opt=ParticleAnalyzer.SHOW_NONE|ParticleAnalyzer.INCLUDE_HOLES|ParticleAnalyzer.EXCLUDE_EDGE_PARTICLES|ParticleAnalyzer.ADD_TO_MANAGER;
		PartAn=new ParticleAnalyzer(part_opt,0,null,maxMNarea_isolated,Double.MAX_VALUE,0,1);
		PartAn.setHideOutputImage(true);
		PartAn.analyze(MNImask,MNImaskPixels);
		
		Roi[] MNI_ROIs=rm.getRoisAsArray();
		
		rm.runCommand("Reset");
		
		showDebug(maxProjectedImage, "segmented MNI rois", true,ROIManipulator2D.roisToOverlay(MNI_ROIs));
		

		
		//SELECTING RANDOM ROIS
		if (ROIManipulator2D.isEmptyRoiArr(MNI_ROIs)) {
			return false;
		}
		List<Roi> MNI_ROIs_List=new ArrayList<Roi>();
		for (Roi fr:MNI_ROIs) {
			MNI_ROIs_List.add(fr);

		}
		
		Random rnd=new Random();
		while (MNI_ROIs_List.size()>10){
			MNI_ROIs_List.remove(rnd.nextInt(MNI_ROIs_List.size()));
		}

		MNI_ROIs=MNI_ROIs_List.toArray(new Roi[MNI_ROIs_List.size()]);
		
		
		selectionMade=true;
		identifiedRois=MNI_ROIs;
		
		int nRoi=MNI_ROIs.length;
		xPositions=new double[nRoi];
		yPositions=new double[nRoi];
		radiusValues=new double[nRoi];
		
		for (int roiIndex=0;roiIndex<nRoi;roiIndex++) {
			Roi r=MNI_ROIs[roiIndex];
			xPositions[roiIndex]=r.getXBase()+r.getFloatWidth()/2;
			yPositions[roiIndex]=r.getYBase()+r.getFloatHeight()/2;
			//radiusValues[roiIndex]=regionRadius;
			
			//adjust radius size to cell size
			maxProjectedImage.setRoi(r);
			double area=maxProjectedImage.getStatistics(ImageStatistics.AREA).area;
			int radius = (int) Math.sqrt(area/Math.PI);   //add little more to account elliptical shape
			radius = (int) (radius+(radius*0.10));
			radiusValues[roiIndex]=radius;
			
		}
		*/
		
		return true;
	}
	
	
	@Override
	protected Overlay createOverlay(){
		Overlay o=new Overlay();
		if(!ROIManipulator2D.isEmptyRoiArr(identifiedRois))
			for (Roi r:identifiedRois)
				o.add(r);
		
		
		
		
		return o;
	}
	

	
	/**
	 * visualises results of image analysis
	 */
	@Override
	public void visualise(int _xvis,int _yvis){
		this.visualiseImg(maxProjectedImage, getOverlay(), _xvis, _yvis);

		//if (selPoint==null) return;
	}
	
	/**
	 * submits command to the microscope
	 */
	@Override
	public void postProcessSuccess()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", null, null, null,xPositions,yPositions,radiusValues);
		
		/*
		selectedRoiManager.updateCommandStrings();
		ZeissKeys.submitCommandsToMicroscope("trigger1",""+(inImg.getWidth()/2.0-1),""+(inImg.getHeight()/2.0-1),"0",selectedRoiManager.roiTypeCommandString,selectedRoiManager.roiAimCommandString, selectedRoiManager.xCommandString, selectedRoiManager.yCommandString,"");
		IJ.log(String.format("Launcing photomanipulation imaging job with %d selected regions", this.selectedRoiManager.selectedRegions.size()));
		
		int nRois=selectedRoiManager.selectedRegions.size();
		if (nRois>0) {
			Roi[] selectedRegionsArray=selectedRoiManager.selectedRegions.toArray(new Roi[nRois]);
		
			saveRoisForImage(newImgFile, selectedRegionsArray);
		}
		*/
		
		
	}
	
	@Override
	public void postProcessFail()throws Exception{
		//super.postProcessFail();
		ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", null, null, null,xPositions,yPositions,radiusValues);

		IJ.log("No region was selected. Continue with selection imaging job");

	}

	@Override
	public void postProcessOffline(){
		//ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", null, null, null,xPositions,yPositions);

		IJ.log("Selection made "+selectionMade);
		//if (selectionMade)
		//	IJ.log("Number of selected ROIs " + this.selectedRoiManager.selectedRegions.size());
		
		this.visualise(1000, 120);
	}
	
	public ParameterCollection createJobParameters(){
		ParameterCollection jobCollection=new ParameterCollection();
		
		jobCollection.addParameter(KEY_CHANNEL_INDEX, null, chanelIndex, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_REGION_RADIUS, null, regionRadius, ParameterType.INT_PARAMETER);
		jobCollection.addParameter(KEY_AREA_ISOLATED, null, maxMNarea_isolated, ParameterType.DOUBLE_PARAMETER);
		
		jobCollection.addParameter(KEY_ILASTIK_PATH, null, ilastikPath, ParameterType.STRING_PARAMETER);
		jobCollection.addParameter(KEY_ILASTIK_SEGMENTATION_PATH, null, ilastikSegmentationProjectPath, ParameterType.STRING_PARAMETER);
		
		return jobCollection;
	}

	@Override
	public void parseInputParameterValues(ParameterCollection _jobParameterCollection){

		this.chanelIndex=(Integer)_jobParameterCollection.getParameterValue(KEY_CHANNEL_INDEX);
		this.regionRadius=(Integer)_jobParameterCollection.getParameterValue(KEY_REGION_RADIUS);
		this.maxMNarea_isolated=(Double)_jobParameterCollection.getParameterValue(KEY_AREA_ISOLATED);
		
		this.ilastikPath=(String)_jobParameterCollection.getParameterValue(KEY_ILASTIK_PATH);
		this.ilastikSegmentationProjectPath=(String)_jobParameterCollection.getParameterValue(KEY_ILASTIK_SEGMENTATION_PATH);
		
		
		
		
	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		 return new DebugVisualiserSettings(-3, 10,10,3);
	}

	
	
	
	public static void main(String[] args)throws Exception{
		// start ImageJ
		//plugin directory needed for certain MorphoLibJ operations, such as Distance Transform Watershed

		//final String pluginDir="D:\\Alex_work\\running_soft\\Fiji.app_2019\\plugins";
		final String pluginDir="/home/cosenza/Programs/fiji-linux64/Fiji.app/plugins";
		
		//final String tblAPth="D:\\tempDat\\Marco_Cosenza\\test-micronuclei-identification\\summary_manual.txt";
		final String tblAPth="/data/eclipse-workspace/automictools-zenblue-marco-cosenza/ilastik/summary.txt";

		//Images with detectable MNI are:
		//"MIP_6_Select--W0000--P0006-T0001.tif"
		//"MIP_8_Select--W0000--P0008-T0001.tif"
		final String imgFnm="MIP_6_Select--W0000--P0006-T0001.tif";
		
		System.getProperties().setProperty("plugins.dir", pluginDir);
		
		new ImageJ().ui().showUI();
		
		//new ImageJ();
		
		Job_Segment_Spindle_Kletter_Ilastik testJob=new Job_Segment_Spindle_Kletter_Ilastik();
		testJob.initialise(null, INPUT_IMG_TAG, false);
		testJob.testJobMicTable(imgFnm, INPUT_IMG_TAG, new File(tblAPth));
	}
	

}
