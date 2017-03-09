package automic.postaq.step.flipr;

import java.awt.Color;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import de.embl.cmci.registration.MultiStackReg_;
import ij.CompositeImage;
import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.RGBStackMerge;
import ij.plugin.ZProjector;
import ij.plugin.filter.RankFilters;
import ij.plugin.filter.ThresholdToSelection;
//import ij.process.LUT;

public class Step_AlignTime implements StepFunctions {
	private static final String tempAlignmentFileName="tempAlignment.txt";
	//default parameters values
	private final String DEFAULT_RAW_IMAGE_TAG=	"Extracted.Series.Cut";
	private final String DEFAULT_OUTPUT_IMAGE_TAG="Aligned.Series";
	
	//input parameters
	
	String 	rawImageTag;
	int 	referenceChannelIndex;
	String 	outputImageTag;
	String rejectionRoiTag;
	
	Duplicator duplicator;
	MultiStackReg_ stackRegistrator;
	ZProjector minProjector;
	RankFilters outlierFilter;
	
	String tempFileFullString;
	Path tempFileFullPath;
	
	@Override
	public String getStepInformation(){
		return "Align time series";
	}
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();
		
		//parameters without default values
		
		//parameters with default values
		newParameterCollection.addParameter("Raw Image Tag", 		null, DEFAULT_RAW_IMAGE_TAG, 		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Reference Channel Index",	null, null, 					ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Output Image Tag", 	null, DEFAULT_OUTPUT_IMAGE_TAG, 	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Rejection Roi Tag", 	null, null, 						ParameterType.STRING_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		
		rawImageTag=		(String)_stepParameterCollection.getParameterValue("Raw Image Tag");
		referenceChannelIndex=(int)	_stepParameterCollection.getParameterValue("Reference Channel Index");
		outputImageTag=		(String)_stepParameterCollection.getParameterValue("Output Image Tag");
		
		rejectionRoiTag=	(String)_stepParameterCollection.getParameterStringValue("Rejection Roi Tag");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepData _data)throws Exception{
		TableProcessor tableProcessor=_data.getWorkingProcessor();
		
		tableProcessor.addFileColumns(outputImageTag, "IMG");
		tableProcessor.addFileColumns(rejectionRoiTag, "ROI");
		
		duplicator=new Duplicator();
		minProjector=new ZProjector();
		minProjector.setMethod(ZProjector.MIN_METHOD);
		outlierFilter=new RankFilters();
		
		tempFileFullPath=Paths.get(_data.getWorkingTable().getRootPath(),tempAlignmentFileName);
		tempFileFullString=tempFileFullPath.toString();
		//stackRegistrator.setLoadPath(rootPath);
		//stackRegistrator.setSavePath(rootPath);
		
		//stackRegistrator.setLoadFile(tempAlignmentFileName);
		//stackRegistrator.setSaveFile(tempAlignmentFileName);
	}

	@Override
	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_data.getWorkingProcessor();
		
		IJ.freeMemory();
		
		
		File inputFile=workingProcessor.getFile(_rowIndex, rawImageTag, "IMG");
		
		
		final String outputFileName=FileUtils.cutExtension(inputFile.getName());//String.format("Dataset %05d", _rowIndex+1);

		_data.showDebugMessage(String.format("%35s %10d","Memory before",IJ.currentMemory()));

		ImagePlus inputImage=ImageOpenerWithBioformats.openImage(inputFile);
		
		int nChannels=inputImage.getNChannels();
		int nTimePoints=inputImage.getNFrames();
		
		_data.showDebugMessage(String.format("%35s %10d","Data opened",IJ.currentMemory()));
		
		ImagePlus[] channelImages=new ImagePlus[nChannels];
		//LUT[] originalLuts=inputImage.getLuts();
		//LUT[] originalLuts=new LUT[nChannels];
		for (int channelIndex=1;channelIndex<=nChannels;channelIndex++){
			//originalLuts[channelIndex-1]=inputImage.getChannelProcessor();
			channelImages[channelIndex-1]=duplicator.run(inputImage, channelIndex, channelIndex, 1, 1, 1, nTimePoints);
			//originalLuts[channelIndex-1]=channelImages[channelIndex-1].getProcessor().getLut();
		}

		_data.showDebugMessage(String.format("%35s %10d","Channels duplicated",IJ.currentMemory()));
		
		
		ImagePlus referenceImage=channelImages[referenceChannelIndex-1].duplicate();
		//_data.showDebugImage(referenceImage, "Original reference image", true);
		
		_data.showDebugMessage(String.format("%35s %10d","Reference channel duplicated",IJ.currentMemory()));
		
		ImageStack referenceStack=referenceImage.getStack();
		int nTimeFrames=referenceStack.getSize();
		for (int tIndex=1; tIndex<=nTimeFrames;tIndex++){
			referenceStack.getProcessor(tIndex).add(5);
		}
		//_data.showDebugImage(referenceImage, "Reference image with offset", true);
		

		stackRegistrator=new MultiStackReg_();
		stackRegistrator.setTransformation(MultiStackReg_.TRANSLATION);
		stackRegistrator.setLoadPath("");
		stackRegistrator.setSavePath("");
		
		stackRegistrator.setSaveTransform(true);
		stackRegistrator.setSrcAction("Align");
		stackRegistrator.setTgtAction("");
		
		stackRegistrator.setSrcImg(referenceImage);
		stackRegistrator.core(tempFileFullString, "");
		
		//_data.showDebugImage(referenceImage, "Reference image with offset aligned", true);
		_data.showDebugMessage(String.format("%35s %10d","Reference channel aligned",IJ.currentMemory()));

		for (int channelIndex=0;channelIndex<nChannels;channelIndex++){
			//if (channelIndex==referenceChannelIndex-1) continue;

			stackRegistrator=new MultiStackReg_();
			stackRegistrator.setLoadPath("");
			stackRegistrator.setSavePath("");
			
			stackRegistrator.setSaveTransform(false);
			stackRegistrator.setSrcAction("Ignore");
			stackRegistrator.setTgtAction("Load Transformation File");
			stackRegistrator.setTransformation(MultiStackReg_.TRANSLATION);
			
			stackRegistrator.setTgtImg(channelImages[channelIndex]);
			stackRegistrator.setSrcImg(referenceImage);
			stackRegistrator.core("",tempFileFullString);
			
		}
		
		_data.showDebugMessage(String.format("%35s %10d","All channels aligned",IJ.currentMemory()));
		
		ImagePlus outputImage=(CompositeImage)RGBStackMerge.mergeChannels(channelImages, false);
		
//		if(nChannels>1)
//			((CompositeImage)outputImage).setLuts(originalLuts);
//		else
//			outputImage.setLut(originalLuts[0]);

		//outputImage.setDisplayMode(IJ.COLOR);		
		outputImage.setDisplayMode(IJ.GRAYSCALE);
		
		workingProcessor.saveImageToTable(_rowIndex, outputImage, outputImageTag, outputFileName);
		Files.delete(tempFileFullPath);
		
		_data.showDebugMessage(String.format("%35s %10d","Output image formed and stored",IJ.currentMemory()));
		
		//create rejection region
		//---- first remove dark outliers
		referenceStack=referenceImage.getStack();
		for (int tIndex=1; tIndex<=nTimeFrames;tIndex++){
			outlierFilter.rank(referenceStack.getProcessor(tIndex), 1, RankFilters.MEDIAN);
		}
		
		minProjector.setImage(referenceImage);
		minProjector.doProjection();
		ImagePlus referenceImageMin=minProjector.getProjection();
		IJ.setThreshold(referenceImageMin,0, 0);
		Roi rejectionRoi=ThresholdToSelection.run(referenceImageMin);
		if(rejectionRoi!=null){
			rejectionRoi.setStrokeColor(Color.pink);
			workingProcessor.saveRoiToTable(_rowIndex, rejectionRoi, rejectionRoiTag, outputFileName);
		}
		
		_data.showDebugMessage(String.format("%35s %10d","Rejection ROI formed and stored",IJ.currentMemory()));
	}
	
	@Override
	public void doAfterIteratingThroughDatasets(StepData _data) throws Exception{}

	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return new DebugVisualiserSettings(-1,10,10,2);
	}
}
