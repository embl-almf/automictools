package automic.postaq.step.cell;


import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.AbstractStep;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.IJ;
import ij.ImagePlus;
import ij.plugin.Duplicator;
import ij.plugin.ZProjector;

public class Step_GetStackMaxProjection extends AbstractStep {
	//private final String[] outputRoiTags={"Zoom.Roi","Bleach.Roi","Eres.LZ.Position"}; 
	
	//input parameters
	String inputImageTag;
	String outputImageTag;
	int channelIndex;
	int timeIndex;
	
	Duplicator duplicator=null;
	ZProjector maxProjector=null;
	
	
	public String getStepName(){
		return "Get stack max projection";
	}

	@Override
	public void addNewColumnsToTableProcessor()throws Exception{
		TableProcessor tableProcessor=getWorkingProcessor();
		tableProcessor.addFileColumns(outputImageTag, "IMG");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(){
		duplicator=new Duplicator();
		maxProjector=new ZProjector();
		maxProjector.setMethod(ZProjector.MAX_METHOD);
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		newParameterCollection.addParameter("Input Image Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Output Image Tag", null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Channel Index", 	null, null, ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Time Index", 		null, null, ParameterType.INT_PARAMETER);
		
		return newParameterCollection;
	}

	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		inputImageTag=	(String)_stepParameterCollection.getParameterValue("Input Image Tag");
		outputImageTag=	(String)_stepParameterCollection.getParameterValue("Output Image Tag");
		channelIndex=	(int)	_stepParameterCollection.getParameterValue("Channel Index");
		timeIndex=		(int)	_stepParameterCollection.getParameterValue("Time Index");
	}

	
	@Override
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableProcessor workingProcessor=getWorkingProcessor();
		
		ImagePlus inputImage,outputImage;
		
		final String fileName=String.format("Dataset_%05d", _rowIndex+1);
		
		inputImage=ImageOpenerWithBioformats.openImage(workingProcessor.getFile(_rowIndex, inputImageTag, "IMG"));

		int nSlices=inputImage.getNSlices();
		if(inputImage.getNDimensions()>3)
			inputImage=duplicator.run(inputImage, channelIndex, channelIndex, 1, nSlices, timeIndex, timeIndex);
		
		IJ.run(inputImage, "32-bit", "");
		
		maxProjector.setImage(inputImage);
		maxProjector.setStartSlice(1);
		maxProjector.setStopSlice(nSlices);
		maxProjector.doProjection();
		outputImage=maxProjector.getProjection();
		
		workingProcessor.saveImageToTable(_rowIndex, outputImage, outputImageTag, fileName);
	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
