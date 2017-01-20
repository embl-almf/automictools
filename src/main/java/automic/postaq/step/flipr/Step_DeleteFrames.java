package automic.postaq.step.flipr;

import java.io.File;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.process.ImageProcessor;

public class Step_DeleteFrames implements StepFunctions {
	//default parameters values
	private final String DEFAULT_RAW_IMAGE_TAG=	"Extracted.Series";
	private final String DEFAULT_SLICE_INDEXES_TAG="Removed.Slices";
	private final String DEFAULT_OUTPUT_IMAGE_TAG="Extracted.Series.Cut";
	private final int	 DEFAULT_SUBTRACT_VALUE=1;
	private final double DEFAULT_EMPTINESS_VALUE=0.5;
	
	//input parameters
	
	String 	rawImageTag;
	int 	channelIndex;
	int 	subtractValue;
	double 	emptinessValue;
	String 	removedSlicesTag;
	String 	outputImageTag;
	
	Duplicator duplicator;
	
	@Override
	public String getStepInformation(){
		return "Remove empty slices";
	}
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		//parameters without default values
		
		//parameters with default values
		newParameterCollection.addParameter("Raw Image Tag", 		null, DEFAULT_RAW_IMAGE_TAG, 		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Channel Index",		null, null, 						ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Subtract Value",		null, DEFAULT_SUBTRACT_VALUE, 		ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Emptiness Value",		null, DEFAULT_EMPTINESS_VALUE, 		ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Removed slices tag",	null, DEFAULT_SLICE_INDEXES_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Output Image Tag", 	null, DEFAULT_OUTPUT_IMAGE_TAG, 	ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		
		rawImageTag=		(String)_stepParameterCollection.getParameterValue("Raw Image Tag");
		channelIndex=		(int)	_stepParameterCollection.getParameterValue("Channel Index");
		subtractValue=		(int)	_stepParameterCollection.getParameterValue("Subtract Value");
		emptinessValue=		(double)_stepParameterCollection.getParameterValue("Emptiness Value");
		removedSlicesTag=	(String)_stepParameterCollection.getParameterValue("Removed slices tag");
		outputImageTag=		(String)_stepParameterCollection.getParameterValue("Output Image Tag");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor tableProcessor=_data.getWorkingProcessor();
		
		tableProcessor.addFileColumns(outputImageTag, "IMG");
		tableProcessor.addValueColumn(removedSlicesTag, null);
		
		duplicator=new Duplicator();
	}

	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		final String outputFileName=String.format("Dataset %05d", _rowIndex+1);
		
		File inputFile=workingProcessor.getFile(_rowIndex, rawImageTag, "IMG");
		
		ImagePlus inputImage=ImageOpenerWithBioformats.openImage(inputFile);
		
		ImageStack channelImageStack=duplicator.run(inputImage, channelIndex, channelIndex, 1, 1, 1, inputImage.getNFrames()).getStack();
		long critical0=(int)(inputImage.getWidth()*inputImage.getHeight()*emptinessValue);
		String indexString="";
		ImageProcessor currentProcessor;
		for (int frameIndex=inputImage.getNFrames();frameIndex>0;frameIndex--){
			currentProcessor=channelImageStack.getProcessor(frameIndex);
			currentProcessor.subtract(subtractValue);
			if(currentProcessor.getHistogram()[0]>critical0){
				inputImage.setT(frameIndex);
				IJ.run(inputImage, "Delete Slice", "delete=frame");
				indexString=String.format(" %d;%s", frameIndex,indexString);
			}
		}
		workingProcessor.setValue(indexString, _rowIndex, removedSlicesTag, null);
		workingProcessor.saveImageToTable(_rowIndex, inputImage, outputImageTag, outputFileName);
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}

	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
