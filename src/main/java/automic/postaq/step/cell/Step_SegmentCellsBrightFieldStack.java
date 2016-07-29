package automic.postaq.step.cell;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.AbstractStep;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
//import automic.utils.imagefiles.TIFprocessor;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.Duplicator;
//import ij.plugin.filter.ParticleAnalyzer;
//import ij.plugin.frame.RoiManager;
//import process.segment.ParticleSegmentor;

public class Step_SegmentCellsBrightFieldStack extends AbstractStep {
	//input parameters
	
	String segmentedNucleiTag;
	String brightFieldImageTag;
	String segmentedCellsTag;
	int brightFieldChannelIndex;
	
	//non-passed parameters
	//double nucMinSize=3000;
	//double nucFilterSize=20;
	//double nucThresh=10000;
	
	
	//?variables referenced by different functions
	ImagePlus brightImageStack=null;
	Roi [] nucRois=null;
	Duplicator duplicator;
	
	
	public String getStepName(){
		return "Segment cells brightField";
	}

	@Override
	public void addNewColumnsToTableProcessor()throws Exception{
		TableProcessor workingProcessor=this.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedCellsTag, "ROI");
	}
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Segmented Nuclei Roi Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Segmented Cells Roi Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bright Field Image Tag", 		null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bright Field Channel Index",	null, null, ParameterType.INT_PARAMETER);
		
		//parameters with default values
		
		return newParameterCollection;

	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		segmentedNucleiTag=		(String)_stepParameterCollection.getParameterValue("Segmented Nuclei Roi Tag");
		segmentedCellsTag=		(String)_stepParameterCollection.getParameterValue("Segmented Cells Roi Tag");
		brightFieldImageTag=	(String)_stepParameterCollection.getParameterValue("Bright Field Image Tag");
		brightFieldChannelIndex=(int)	_stepParameterCollection.getParameterValue("Bright Field Channel Index");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets()throws Exception{
		duplicator=new Duplicator();
	}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableModel workingTable=this.getWorkingTable();
		//TableProcessor workingProcessor=this.getWorkingProcessor();
		
		if(!workingTable.getBooleanValue(_rowIndex, "Success")) return;
		
		brightImageStack=ImageOpenerWithBioformats.openImage(workingTable.getFile(_rowIndex, brightFieldImageTag, "IMG"));
		if(brightImageStack.getNDimensions()>3)
			brightImageStack=duplicator.run(brightImageStack, brightFieldChannelIndex, brightFieldChannelIndex, 1, brightImageStack.getNSlices(), 1, 1);
			
		IJ.run(brightImageStack, "Grays", "");
		showDebugImage(brightImageStack, "Original image in gray", true, null);
		
		showDebugImage(brightImageStack, "Original image in gray with nucRois", true, ROIManipulator2D.roisToOverlay(nucRois));
		
		//IJ.run(brightImageStack, "Bandpass Filter...", "filter_large=5 filter_small=1 suppress=None tolerance=5 autoscale process");
		
		//dapiImage.show();
		
//		nucRois=segmentNuclei(dapiImage);
//		
//		if (ROIManipulator2D.isEmptyRoiArr(nucRois)){
//			workingTable.setBooleanValue(false, _rowIndex, "Success");
//		}else{
//			workingTable.setBooleanValue(true, _rowIndex, "Success");
//			workingProcessor.saveRoisToTable(_rowIndex, nucRois, segmentedNucleiTag, String.format("Dataset_%05d", _rowIndex+1));
//		}
//		
//		
		
		return;
	}
	
//	private Roi[] segmentNuclei(ImagePlus _rawDapiMaxImage)throws Exception{
//		RoiManager rMan=ROIManipulator2D.getEmptyRm();
//		
//		//IJ.run(_rawDapiMaxImage, "Subtract...", "value="+back_DAPIMax);
//		IJ.run(_rawDapiMaxImage, "Median...", "radius="+nucFilterSize);
//		
//		
//		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
//		/*ImagePlus nucMaskImg=*/nucSegm.SegSliceThreshold(_rawDapiMaxImage, ParticleAnalyzer.SHOW_MASKS, true, nucThresh);
//		
//		nucRois=rMan.getRoisAsArray();
//			
//		
//		return nucRois;
//	}
//	

	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-2,10,10,2);
	}
}
