package automic.postaq.step.cargo;


import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepConfiguration;
import automic.postaq.step.StepFunctions;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.plugin.HyperStackConverter;
import ij.plugin.ZProjector;

public class Step_GetStackMaxProjection2Col implements StepFunctions {
	
	//input parameters
	String inputImageTag;
	String outputImageTag;
	double filterRadius;
	
	Duplicator duplicator=null;
	ZProjector maxProjector=null;
	
	@Override
	public String getStepInformation(){
		return "Get stack max projections in 2 colours";
	}

	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		newParameterCollection.addParameter("Input Image Tag", 	null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Output Image Tag", null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Filter radius", 	null, null, ParameterType.DOUBLE_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		inputImageTag=	(String)_stepParameterCollection.getParameterValue("Input Image Tag");
		outputImageTag=	(String)_stepParameterCollection.getParameterValue("Output Image Tag");
		filterRadius=	(double)_stepParameterCollection.getParameterValue("Filter radius");
	}
	
	@Override
	public void doBeforeIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		TableProcessor tableProcessor=_configuration.getWorkingProcessor();
		tableProcessor.addFileColumns(outputImageTag, "IMG");

		duplicator=new Duplicator();
		maxProjector=new ZProjector();
		maxProjector.setMethod(ZProjector.MAX_METHOD);
	}
	

	
	@Override
	public void doWithEachDataset(StepConfiguration _configuration,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_configuration.getWorkingProcessor();
		
		ImagePlus inputImage,outputImage;
		
		final String fileName=String.format("Dataset_%05d", _rowIndex+1);
		
		inputImage=ImageOpenerWithBioformats.openImage(workingProcessor.getFile(_rowIndex, inputImageTag, "IMG"));

		int nSlices=inputImage.getNSlices();
		if((inputImage.getNDimensions()!=4)||(inputImage.getNFrames()!=1)||(inputImage.getNChannels()!=2))
			throw new Exception("Wrong format of input images");
		
		IJ.run(inputImage, "32-bit", "");
		IJ.run(inputImage, "Gaussian Blur...", "sigma="+filterRadius+" stack");
		
		
		ImageStack mergeStack=new ImageStack(inputImage.getWidth(),inputImage.getHeight());
		nSlices=inputImage.getNSlices();
		
		//Get Max projection channel 1
		maxProjector.setImage(duplicator.run(inputImage, 1, 1, 1, nSlices, 1, 1));
		maxProjector.doProjection();
		ImagePlus cfpImg=maxProjector.getProjection();
		
		//Get Max projection channel 2
		maxProjector.setImage(duplicator.run(inputImage, 2, 2, 1, nSlices, 1, 1));
		maxProjector.doProjection();
		ImagePlus yfpImg=maxProjector.getProjection();
		
		//getMergedImage
		mergeStack.addSlice("CFP",cfpImg.getProcessor());
		mergeStack.addSlice("YFP",yfpImg.getProcessor());
		ImagePlus mergeImg=new ImagePlus("maxProjectorStack",mergeStack);
		outputImage=HyperStackConverter.toHyperStack(mergeImg, 2, 1, 1, "default", "Composite");
		outputImage.setC(1);
		IJ.run(outputImage, "Magenta", "");
		outputImage.setC(2);
		IJ.run(outputImage, "Green", "");
		
		workingProcessor.saveImageToTable(_rowIndex, outputImage, outputImageTag, fileName);
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepConfiguration _configuration) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
