package automic.postaq.step.cell;

import automic.parameters.ParameterType;
import automic.postaq.step.AbstractStep;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import process.segment.ParticleSegmentor;

public class Step_SegmentDapi extends AbstractStep {
	//input parameters
	
	String segmentedNucleiTag;
	String dapiImageTag;
	
	//non-passed parameters
	double nucMinSize=3000;
	double nucFilterSize=20;
	double nucThresh=10000;
	
	
	//?variables referenced by different functions
	ImagePlus yfpImage=null;
	ImagePlus dapiImage=null;
	Roi [] nucRois=null;
	
	
	public String getStepName(){
		return "Segment nuclei";
	}

	@Override
	public void addNewColumnsToTableProcessor()throws Exception{
		TableProcessor workingProcessor=this.getWorkingProcessor();
		workingProcessor.addFileColumns(segmentedNucleiTag, "ROI");
	}
	
	@Override
	public void specifyParameters() {
		//parameters without default values
		super.addParameter("Segmented Nuclei Roi Tag", 	null, null, ParameterType.STRING_PARAMETER);
		super.addParameter("DAPI Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		
		super.addParameter("Minimal nucleus size", 	null, nucMinSize, 	ParameterType.DOUBLE_PARAMETER);
		super.addParameter("Filter Size Nucleus",	null, nucFilterSize,ParameterType.DOUBLE_PARAMETER);
		super.addParameter("Nucleus Threshold",		null, nucThresh,	ParameterType.DOUBLE_PARAMETER);

	}

	
	@Override
	public void parseInputSettingValue(String _key, Object _value){
		switch(_key){
			case "Segmented Nuclei Roi Tag":	segmentedNucleiTag=(String)_value;	break;
			case "DAPI Image Tag":				dapiImageTag=(String)_value;		break;
			
			case "Minimal nucleus size": 	nucMinSize=			(Double)_value;	break;
			case "Filter Size Nucleus": 	nucFilterSize=		(Double)_value;	break;
			case "Nucleus Threshold": 		nucThresh=			(Double)_value;	break;
			default: throw new RuntimeException("Parameter with unknown key");
		}
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets()throws Exception{}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableModel workingTable=this.getWorkingTable();
		TableProcessor workingProcessor=this.getWorkingProcessor();
		
		dapiImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, dapiImageTag, "IMG"));
		//dapiImage.show();
		
		nucRois=segmentNuclei(dapiImage);
		
		if (ROIManipulator2D.isEmptyRoiArr(nucRois)){
			workingTable.setBooleanValue(false, _rowIndex, "Success");
		}else{
			workingTable.setBooleanValue(true, _rowIndex, "Success");
			workingProcessor.saveRoisToTable(_rowIndex, nucRois, segmentedNucleiTag, String.format("Dataset_%05d", _rowIndex+1));
		}
		
		
		
		return;
	}
	
	private Roi[] segmentNuclei(ImagePlus _rawDapiMaxImage)throws Exception{
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		
		//IJ.run(_rawDapiMaxImage, "Subtract...", "value="+back_DAPIMax);
		IJ.run(_rawDapiMaxImage, "Median...", "radius="+nucFilterSize);
		
		
		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
		/*ImagePlus nucMaskImg=*/nucSegm.SegSliceThreshold(_rawDapiMaxImage, ParticleAnalyzer.SHOW_MASKS, true, nucThresh);
		
		nucRois=rMan.getRoisAsArray();
			
		
		return nucRois;
	}
	
	@Override
	public void showDebug()throws Exception{
		
		if (dapiImage!=null){
			dapiImage.show();
			dapiImage.setOverlay(ROIManipulator2D.roisToOverlay(nucRois));
		}
	}	
}
