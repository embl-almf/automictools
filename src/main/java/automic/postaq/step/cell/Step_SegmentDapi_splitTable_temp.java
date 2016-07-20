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

public class Step_SegmentDapi_splitTable_temp extends AbstractStep {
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
	
	public String getStepName(){
		return "Merge, move and condition table(s)";
	}

	@Override
	public void addNewColumnsToTableProcessor()throws Exception{}
	
	@Override
	public void specifyParameters() {
		//parameters without default values
		super.addParameter("Segmented Cells Roi Tag", 	null, null, ParameterType.STRING_PARAMETER);
		super.addParameter("DAPI Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		super.addParameter("YFP Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		
		super.addParameter("Minimal nucleus size", 	null, nucMinSize, 	ParameterType.DOUBLE_PARAMETER);
		super.addParameter("Filter Size Nucleus",	null, nucFilterSize,ParameterType.DOUBLE_PARAMETER);
		super.addParameter("Nucleus Threshold",		null, nucThresh,	ParameterType.DOUBLE_PARAMETER);

	}
	
	@Override
	public void parseInputSettingValue(String _key, Object _value){
		switch(_key){
			case "Segmented Cells Roi Tag":	segmentedCellsTag=	(String)_value;	break;
			case "DAPI Image Tag":			yfpImageTag=		(String)_value;	break;
			case "YFP Image Tag": 			dapiImageTag=		(String)_value;	break;
			
			case "Minimal nucleus size": 	nucMinSize=			(Double)_value;	break;
			case "Filter Size Nucleus": 	nucFilterSize=		(Double)_value;	break;
			case "Nucleus Threshold": 		nucThresh=			(Double)_value;	break;
			
			default: throw new RuntimeException("Parameter with unknown key");
		}
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets()throws Exception{
		TableModel imageTable=this.getWorkingTable();
		
		segmentedCellTable=new TableModel(imageTable.getRootPath());
		
		segmentedCellTable.addColumns(imageTable.getColumnNames());
		
		segmentedCellTableProcessor=new TableProcessor(segmentedCellTable);
		segmentedCellTableProcessor.addFileColumns(segmentedCellsTag, "ROI");
		
		cellCounter=0;
	}
	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableModel workingTable=this.getWorkingTable();
		
		dapiImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, dapiImageTag, "IMG"));
		//dapiImage.show();
		
		nucRois=segmentNuclei(dapiImage);
		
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
	
	private Roi[] segmentNuclei(ImagePlus _rawDapiMaxImage)throws Exception{
		RoiManager rMan=ROIManipulator2D.getEmptyRm();
		
		//IJ.run(_rawDapiMaxImage, "Subtract...", "value="+back_DAPIMax);
		IJ.run(_rawDapiMaxImage, "Median...", "radius="+nucFilterSize);
		
		
		ParticleSegmentor nucSegm=new ParticleSegmentor((int)nucMinSize);
		/*ImagePlus nucMaskImg=*/nucSegm.SegSliceThreshold(_rawDapiMaxImage, ParticleAnalyzer.SHOW_MASKS, true, nucThresh);
		
		nucRois=rMan.getRoisAsArray();
			
		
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
	public void showDebug()throws Exception{
		
		if (dapiImage!=null){
			dapiImage.show();
			dapiImage.setOverlay(ROIManipulator2D.roisToOverlay(nucRois));
		}
	}	

	@Override
	public void doAfterIteratingThroughDatasets()throws Exception{
		this.setWorkingTable(segmentedCellTable);
	}
}
