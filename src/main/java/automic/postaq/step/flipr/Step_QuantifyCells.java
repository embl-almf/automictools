package automic.postaq.step.flipr;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;

public class Step_QuantifyCells implements StepFunctions {
	//input parameters
	
	String	cellsRoiTag;
	String	inputImageTag;
	int		channelIndex;
	String	meanTableTag;
	String	integratedTableTag;

	
	//non-passed parameters
	String cellIdentTag="Cells.Found";
	
	
	Duplicator duplicator;
	//Auto_Local_Threshold localThresholder;
	
	@Override
	public String getStepInformation(){
		return "Quantify cells in time series";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		//parameters without default values
		newParameterCollection.addParameter("Cells Roi Tag",					null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Image Tag", 					null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Input Channel Index", 				null, null, ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Mean Intensity Table Tag",			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Integrated Intensity Table Tag",	null, null, ParameterType.STRING_PARAMETER);
		
		
		//parameters with default values
		
		newParameterCollection.addParameter("Cells Identified Tag",		null, cellIdentTag,	ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		cellsRoiTag=		(String)	_stepParameterCollection.getParameterValue("Cells Roi Tag");
		inputImageTag=		(String)	_stepParameterCollection.getParameterValue("Input Image Tag");
		channelIndex=		(Integer)	_stepParameterCollection.getParameterValue("Input Channel Index");
		
		meanTableTag=		(String)	_stepParameterCollection.getParameterValue("Mean Intensity Table Tag");
		integratedTableTag=	(String)	_stepParameterCollection.getParameterValue("Integrated Intensity Table Tag");
		
		cellIdentTag=		(String)	_stepParameterCollection.getParameterValue("Cells Identified Tag");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		workingProcessor.addFileColumns(meanTableTag, "TXT");
		workingProcessor.addFileColumns(integratedTableTag, "TXT");
		
		duplicator=new Duplicator();
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		if(!workingTable.getBooleanValue(_rowIndex, cellIdentTag))return;
		
		ImagePlus cellImage=TIFProcessorImageJ.openTIFImage(workingTable.getFile(_rowIndex, inputImageTag, "IMG"));

		if ((cellImage.getNChannels()>1)||(channelIndex>1))
			cellImage=duplicator.run(cellImage, channelIndex, channelIndex, 1, cellImage.getNSlices(), 1, cellImage.getNFrames());
			
		int nTimePoints=cellImage.getNFrames();
		
		Roi[] cellRois=ROIManipulator2D.flsToRois(workingTable.getFile(_rowIndex, cellsRoiTag, "ROI"));
		int nCells=cellRois.length;
		
		TableModel meanTable=new TableModel(_data.getAnalysisPath());
		TableModel integratedTable=new TableModel(_data.getAnalysisPath());
		
		
		for (int cellIndex=0;cellIndex<nCells;cellIndex++){
			meanTable.addValueColumn(cellRois[cellIndex].getName(), "NUM");
			integratedTable.addValueColumn(cellRois[cellIndex].getName(), "NUM");
		}
		
		for (int timeIndex=0;timeIndex<nTimePoints;timeIndex++){
			meanTable.addRow();
			integratedTable.addRow();
		}
		
		ImageStack cellStack=cellImage.getImageStack();
		ImageProcessor currentProcessor;
		double meanValue;
		String roiName;
		ImageStatistics currentStatistics;
		for (int timeIndex=0;timeIndex<nTimePoints;timeIndex++){
			currentProcessor=cellStack.getProcessor(timeIndex+1);
			for (int cellIndex=0;cellIndex<nCells;cellIndex++){
				roiName=cellRois[cellIndex].getName();
				currentProcessor.setRoi(cellRois[cellIndex]);
				currentStatistics=currentProcessor.getStatistics();
				meanValue=currentStatistics.mean;
				meanTable.setNumericValue(meanValue, timeIndex, roiName);
				integratedTable.setNumericValue(meanValue*currentStatistics.area, timeIndex, roiName);
			}
		}
		
		String datasetName=String.format("Dataset_%05d",_rowIndex+1);
		workingProcessor.saveTableToTable(_rowIndex, meanTable, meanTableTag, datasetName);
		workingProcessor.saveTableToTable(_rowIndex, integratedTable, integratedTableTag, datasetName);
		
	}
	
//	private String getCellName(int _cellIndex){
//		return String.format("Cell%04d",_cellIndex+1);
//	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,10,2);
	}
}
