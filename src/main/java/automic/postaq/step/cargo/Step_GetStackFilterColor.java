package automic.postaq.step.cargo;


import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.AbstractStep;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import ij.IJ;
import ij.CompositeImage;
import ij.ImagePlus;
import ij.plugin.Duplicator;
import ij.plugin.ZProjector;

public class Step_GetStackFilterColor extends AbstractStep {
	//private final String[] outputRoiTags={"Zoom.Roi","Bleach.Roi","Eres.LZ.Position"}; 
	
	//input parameters
	String inputImageTag;
	String outputImageTag;
	double filterRadius;
	
	Duplicator duplicator=null;
	ZProjector maxProjector=null;
	
	
	public String getStepName(){
		return "Get stack in 2 colours composite";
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
	public void doWithEachDataset(int _rowIndex)throws Exception{
		TableProcessor workingProcessor=getWorkingProcessor();
		
		ImagePlus inputImage,outputImage;
		
		final String fileName=String.format("Dataset_%05d", _rowIndex+1);
		
		inputImage=ImageOpenerWithBioformats.openImage(workingProcessor.getFile(_rowIndex, inputImageTag, "IMG"));

		IJ.run(inputImage, "32-bit", "");
		IJ.run(inputImage, "Gaussian Blur...", "sigma="+filterRadius+" stack");
		
		//getMergedImage
		outputImage=new CompositeImage(inputImage,IJ.COMPOSITE);
		
		outputImage.setC(1);
		IJ.run(outputImage, "Magenta", "");
		outputImage.setC(2);
		IJ.run(outputImage, "Green", "");
		
		
		workingProcessor.saveImageToTable(_rowIndex, outputImage, outputImageTag, fileName);
	}
	
	@Override
	protected DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}
}
