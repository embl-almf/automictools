package automic.postaq.step.cell;


import java.io.File;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.FileUtils;
import automic.utils.roi.ROIManipulator;
import automic.utils.roi.ROIManipulator2D;
import ij.gui.Roi;
import ij.gui.ShapeRoi;

public class Step_SelectOverlappingNucleus implements StepFunctions {
	//input parameters
	//String analysisPath;
	String singleCellRoiTag;
	String nucleiRoiTag;
	String singleNucleusRoiTag;
	String processFlagTag;
	
	
	TableModel newTable;
	TableProcessor newTableProcessor;
	String[] oldTableColumnNames;
	
	@Override
	public String getStepInformation(){
		return "Expand table by creating individual row for each object.";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		//parameters without default values
		newParameterCollection.addParameter("Single Cell Roi Tag",	 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Nuclei Roi Tag",					null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Selected Nucleus Roi Tag",			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Process Flag Tag",					null, null, ParameterType.STRING_PARAMETER);
		
		//parameters with default values
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		singleCellRoiTag=			(String)_stepParameterCollection.getParameterValue("Single Cell Roi Tag");
		nucleiRoiTag=				(String)_stepParameterCollection.getParameterValue("Nuclei Roi Tag");
		singleNucleusRoiTag=		(String)_stepParameterCollection.getParameterValue("Selected Nucleus Roi Tag");
		processFlagTag=				(String)_stepParameterCollection.getParameterValue("Process Flag Tag");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{

		TableProcessor workingProcessor=_data.getWorkingProcessor();
		workingProcessor.addFileColumns(singleNucleusRoiTag, "ROI");
	}
	
	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableModel workingTable=_data.getWorkingTable();
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		
		boolean processFlag=workingTable.getBooleanValue(_rowIndex, processFlagTag);
		if (!processFlag){
			return;
		}
		
		File cellRoiFile=workingTable.getFile(_rowIndex, singleCellRoiTag, "ROI");
		Roi cellRoi=ROIManipulator2D.flsToRois(cellRoiFile)[0];
		Roi[] nucleiRois=ROIManipulator2D.flsToRois(workingTable.getFile(_rowIndex, nucleiRoiTag, "ROI"));
		for (Roi nuRoi:nucleiRois){
			
			if(!ROIManipulator2D.isEmptyRoi(new ShapeRoi(cellRoi).and(new ShapeRoi(nuRoi))) ){//cellRoi.contains((int)nuRoi.getXBase(), (int)nuRoi.getYBase())
				workingProcessor.saveRoiToTable(_rowIndex, nuRoi, singleNucleusRoiTag, FileUtils.cutExtension(cellRoiFile.getName()));
				break;
			}
		}
			
	}
	
	
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{
		_data.setWorkingTable(newTable);
	}

	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-2,10,10,2);
	}

}
