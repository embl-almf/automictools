package automic.postaq.step.cell;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpener;
import automic.utils.roi.ROIManipulator2D;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.ZProjector;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import mcib3d.image3d.ImageFloat;
import mcib3d.image3d.ImageShort;
import mcib3d.image3d.processing.FastFilters3D;
import mcib3d.utils.ThreadUtil;
import process.segment.ParticleSegmentor;

public class Step_SegmentDapi_3D implements StepFunctions {
	//input parameters
	
	String segmentedNucleiTag;
	String dapiImageTag;
	
	//non-passed parameters
	double nucMinSize=3000;
	//double nucFilterSize=10;
	double nucThresh=500;
	
	// local-only parameters
	int dapiChannelIndex=1;
	
	int opening_radius_xy=3;
	int opening_radius_z=2;
	int median_radius_xy=3;
	int median_radius_z=3;
	
	
	//?variables referenced by different functions
	//ImagePlus inputImage=null;
	//Roi [] nucRois=null;
	
	Duplicator duplicator;
	ImageOpener imageOpener;
	ZProjector maxProjector;
	
	@Override
	public String getStepInformation(){
		return "Segment nuclei 3D";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Segmented Nuclei Roi Tag", null, null, 		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("DAPI Image Tag", 			null, null, 		ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		
		newParameterCollection.addParameter("Minimal nucleus size", 	null, nucMinSize, 	ParameterType.DOUBLE_PARAMETER);
		//newParameterCollection.addParameter("Filter Size Nucleus",		null, nucFilterSize,ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Nucleus Threshold",		null, nucThresh,	ParameterType.DOUBLE_PARAMETER);
		
		return newParameterCollection;
	}
	
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		segmentedNucleiTag=	(String)_stepParameterCollection.getParameterValue("Segmented Nuclei Roi Tag");
		dapiImageTag=		(String)_stepParameterCollection.getParameterValue("DAPI Image Tag");
			
		nucMinSize=			(Double)_stepParameterCollection.getParameterValue("Minimal nucleus size");
		//nucFilterSize=		(Double)_stepParameterCollection.getParameterValue("Filter Size Nucleus");
		nucThresh=			(Double)_stepParameterCollection.getParameterValue("Nucleus Threshold");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		duplicator=new Duplicator();
		imageOpener=new ImageOpener();
		maxProjector=new ZProjector();
		maxProjector.setMethod(ZProjector.MAX_METHOD);
		
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedNucleiTag, "ROI");
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		ImagePlus inputImage=imageOpener.openImage(workingTable.getFile(_rowIndex, dapiImageTag, "IMG"));
		int nSlices=inputImage.getNSlices();
		if(inputImage.getNDimensions()>3)
			inputImage=duplicator.run(inputImage, dapiChannelIndex, dapiChannelIndex, 1, nSlices, 1, 1);
		
		//dapiImage.show();
		
		Roi[] nucRois=segmentNuclei3D(inputImage,_data);
		
		if (ROIManipulator2D.isEmptyRoiArr(nucRois)){
			workingTable.setBooleanValue(false, _rowIndex, "Success");
		}else{
			workingTable.setBooleanValue(true, _rowIndex, "Success");
			workingProcessor.saveRoisToTable(_rowIndex, nucRois, segmentedNucleiTag, String.format("Dataset_%05d", _rowIndex+1));
		}
		return;
	}
	
	private Roi[] segmentNuclei3D(ImagePlus _dapiStackImage,StepData _data)throws Exception{

		_data.showDebugImage(_dapiStackImage, "Original image", true, null);
		
		int ncpu=ThreadUtil.getNbCpus();
		
		ImageFloat HandOrig=new ImageShort(_dapiStackImage).convertToFloat(true);
		//ImageFloat HandOpened=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.OPENGRAY, opening_radius_xy,opening_radius_xy, opening_radius_z, ncpu,false);
		//ImagePlus openedImage=HandOpened.getImagePlus();

		//_data.showDebugImage(openedImage, "Opening result", true, null);

		//ImageFloat HandClosed=FastFilters3D.filterFloatImage(HandOpened, FastFilters3D.CLOSEGRAY, opening_radius_xy,opening_radius_xy, opening_radius_z, ncpu,false);
		//ImagePlus closedImage=HandClosed.getImagePlus();
	
		
		//_data.showDebugImage(closedImage, "Closing result", true, null);
		
		ImageFloat HandMedian=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.TOPHAT, median_radius_xy,median_radius_xy, median_radius_z, ncpu,false);
		ImagePlus medianImage=HandMedian.getImagePlus();

		_data.showDebugImage(medianImage, "Median result", true, null);
		
		maxProjector.setImage(medianImage);
		maxProjector.doProjection();
		
		ImagePlus projectedImage=maxProjector.getProjection();
		
		_data.showDebugImage(projectedImage, "Projecting result", true, null);
		
		
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		//_data.showDebugMessage("nucFilterSize="+nucFilterSize);
		_data.showDebugMessage("nucMinSize="+nucMinSize);
		_data.showDebugMessage("nucThresh="+nucThresh);
		
		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
		nucSegm.SegSliceThreshold(projectedImage, ParticleAnalyzer.SHOW_NONE, true, nucThresh);
		
		Roi[] nucRois=rMan.getRoisAsArray();
		ROIManipulator2D.removeSliceInfo(nucRois);
			
		_data.showDebugImage(_dapiStackImage, "Filtered image with overlay", true, ROIManipulator2D.roisToOverlay(nucRois));
		
		return nucRois;
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,300,1);
	}
}
