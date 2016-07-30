package automic.postaq.step.cell;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepConfiguration;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import process.segment.ParticleSegmentor;

public class Step_SegmentDapi_splitTable_temp implements StepFunctions {
	//input parameters
	
	String segmentedCellsTag;
	String yfpImageTag;
	String dapiImageTag;
	
	//non-passed parameters
	double nucMinSize=2000;
	double nucFilterSize=10;
	double nucThresh=10000;
	
	
	//?variables referenced by different functions
	ImagePlus yfpImage=null;
	ImagePlus dapiImage=null;
	Roi [] nucRois=null;
	int cellCounter=0;
	
	TableModel segmentedCellTable;
	TableProcessor segmentedCellTableProcessor;
	
	@Override
	public String getStepInformation(){
		return "Merge, move and condition table(s)";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Segmented Cells Roi Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("DAPI Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("YFP Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		
		newParameterCollection.addParameter("Minimal nucleus size", 	null, nucMinSize, 	ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Filter Size Nucleus",		null, nucFilterSize,ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Nucleus Threshold",		null, nucThresh,	ParameterType.DOUBLE_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		segmentedCellsTag=	(String)_stepParameterCollection.getParameterValue("Segmented Cells Roi Tag");
		dapiImageTag=		(String)_stepParameterCollection.getParameterValue("DAPI Image Tag");
		yfpImageTag=		(String)_stepParameterCollection.getParameterValue("YFP Image Tag");
			
		nucMinSize=			(Double)_stepParameterCollection.getParameterValue("Minimal nucleus size");
		nucFilterSize=		(Double)_stepParameterCollection.getParameterValue("Filter Size Nucleus");
		nucThresh=			(Double)_stepParameterCollection.getParameterValue("Nucleus Threshold");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		TableModel imageTable=_configuration.getWorkingTable();
		
		segmentedCellTable=new TableModel(imageTable.getRootPath());
		
		segmentedCellTable.addColumns(imageTable.getColumnNames());
		
		segmentedCellTableProcessor=new TableProcessor(segmentedCellTable);
		segmentedCellTableProcessor.addFileColumns(segmentedCellsTag, "ROI");
		
		cellCounter=0;
	}
	
	@Override
	public void doWithEachDataset(StepConfiguration _configuration,int _rowIndex)throws Exception{
		TableModel workingTable=_configuration.getWorkingTable();
		
		dapiImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, dapiImageTag, "IMG"));
		//dapiImage.show();
		
		nucRois=segmentNuclei(dapiImage,_configuration);
		
		int newRowIndex;
		if (ROIManipulator2D.isEmptyRoiArr(nucRois)){
			newRowIndex=createTableStringWithCopiedValues(segmentedCellTable, workingTable,_rowIndex);
			segmentedCellTable.setBooleanValue(false, newRowIndex, "Success");
		}else{
			for(Roi r:nucRois){
				cellCounter++;
				newRowIndex=createTableStringWithCopiedValues(segmentedCellTable, workingTable,_rowIndex);
				segmentedCellTable.setBooleanValue(true, newRowIndex, "Success");
				segmentedCellTableProcessor.saveRoiToTable(newRowIndex, r, segmentedCellsTag, String.format("Cell_%05d", cellCounter));
			}
		}
		
		yfpImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, yfpImageTag, "IMG"));
		//yfpImage.show();
		
		return;
	}
	
	private Roi[] segmentNuclei(ImagePlus _rawDapiMaxImage,StepConfiguration _configuration)throws Exception{
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		_configuration.showDebugImage(_rawDapiMaxImage, "Original image", true, null);
		//IJ.run(_rawDapiMaxImage, "Subtract...", "value="+back_DAPIMax);
		IJ.run(_rawDapiMaxImage, "Median...", "radius="+nucFilterSize);
		_configuration.showDebugImage(_rawDapiMaxImage, "Filtered image", true, null);
		
		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
		/*ImagePlus nucMaskImg=*/nucSegm.SegSliceThreshold(_rawDapiMaxImage, ParticleAnalyzer.SHOW_MASKS, true, nucThresh);
		
		nucRois=rMan.getRoisAsArray();
		
		_configuration.showDebugImage(_rawDapiMaxImage, "Filtered image with overlay", true, ROIManipulator2D.roisToOverlay(nucRois));
			
		return nucRois;
	}
	
	private int createTableStringWithCopiedValues(TableModel _targetTable, TableModel _sourceTable, int _sourceRowIndex)throws Exception{
		int targetRowIndex=_targetTable.getRowCount();
		_targetTable.addRow();
		
		int copyColumnCount=_sourceTable.getColumnCount();
		
		for (int columnIndex=0;columnIndex<copyColumnCount;columnIndex++){
			Object value=_sourceTable.getValueAt(_sourceRowIndex, columnIndex);
			_targetTable.setValueAt(value, targetRowIndex, columnIndex);
		}
		return targetRowIndex;
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		_configuration.setWorkingTable(segmentedCellTable);
	}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,10,2);
	}	
}
