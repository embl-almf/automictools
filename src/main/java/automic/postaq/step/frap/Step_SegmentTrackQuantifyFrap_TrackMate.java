package automic.postaq.step.frap;


import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.postaq.step.StepConfiguration;
import automic.postaq.step.StepFunctions;

//import java.awt.Color;

import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
//import ij.ImageStack;
import ij.gui.Roi;
//import ij.gui.ShapeRoi;
import ij.plugin.ChannelSplitter;
//import ij.plugin.Duplicator;
//import ij.plugin.RoiEnlarger;
//import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
//import ij.process.ImageProcessor;
//import ij.process.ShortProcessor;
//import mcib3d.geom.Objects3DPopulation;
//import mcib3d.image3d.ImageShort;
//import process.segment.ParticleSegmentor;
//import process.spotseg.ERESSegm_3D;
//import process.track.ParticleTracker;
import process.track.TrackMate_FRAP_Tracker;
//import unsorted.ParticleQuantifier;


public class Step_SegmentTrackQuantifyFrap_TrackMate implements StepFunctions {
	
	//input parameters
	String frapImageTag;
	String bleachRoiTag;
	int nPrebleach;
	int maxEresJump=10;
	double quantificationRadius1=2;
	double quantificationRadius2=4;

	//output parameters
	String eresTrackRoiTag="Bleached.Eres.Track";
	String refTrackRoiTag="Ref.Eres.Track";
	String trackMaskTag="Track.Mask.Image";
	String quantFrapTableTag="Quant.FRAP.Table";
	String quantRefTableTag="Quant.Ref.Table";
	
	private static  RoiManager rMan;
	//private static ParticleSegmentor PSegm=null;
	//private static ParticleTracker PTrack=null;
	//ParticleQuantifier PQuant;
	
	//Analysis Exit codes
	public static final int FINE_CODE=0;
	public static final int EMPTY_IMAGEPLUS_CODE=1;
	public static final int NO_BL_PARTICLE_CODE=2;
	public static final int NO_TRACK_CODE=4;
	public static final int UNKNOWN_EXCEPTION_CODE=8;
	public static final int NO_EXP_FILE_CODE=16;
	public static final int WRONG_EXP_DIM_CODE=32;
	public static final int TIME_TAGS_ERR_CODE=64;
	public static final int SEGM_ERR_CODE=128;
	public static final int TRACK_ERR_CODE=256;
	public static final int QUANT_ERR_CODE=512;
	public static final int WRITE_ERR_CODE=1024;
	
	public String getSuccessWord(int _succCode){
		switch (_succCode){
		case FINE_CODE:
			return "Fine";
		case EMPTY_IMAGEPLUS_CODE:
			return "Empty Image";
		case NO_BL_PARTICLE_CODE:
			return "No bleached particle";
		case NO_TRACK_CODE:
			return "No continous FRAP track";
		case UNKNOWN_EXCEPTION_CODE:
			return "Unknown exception";
		case NO_EXP_FILE_CODE:
			return "No experimental file found";
		case WRONG_EXP_DIM_CODE:
			return "Wrong experimental dimensions";
		case TIME_TAGS_ERR_CODE:
			return "Failed extracting time tags";
		case SEGM_ERR_CODE:
			return "Segmentation error";
		case TRACK_ERR_CODE:
			return "Tracking error";
		case QUANT_ERR_CODE:
			return "Quantification error";
		case WRITE_ERR_CODE:
			return "Export analysis error";

			
		default:
			return "Unknown code";
		}
	}
	
	@Override
	public String getStepInformation(){
		return "Segment track quantify FRAP";
	}
	
	
	@Override
	public ParameterCollection createParameterCollection() {
		ParameterCollection newParameterCollection=new ParameterCollection();

		//parameters without default values
		newParameterCollection.addParameter("FRAP Image Tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Bleach ROI tag", 			null, null, ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Number of prebleach images",null, null, ParameterType.INT_PARAMETER);
		
		
		//parameters with default values
		newParameterCollection.addParameter("ERES Track Roi Tag",		null,eresTrackRoiTag,	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Reference Track Roi Tag",	null,refTrackRoiTag,	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Track Mask Image Tag",		null,trackMaskTag,		ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Quant FRAP Table Tag",		null,quantFrapTableTag,	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Quant Reference Table Tag",null,quantRefTableTag,	ParameterType.STRING_PARAMETER);
		newParameterCollection.addParameter("Maximum ERES Jump",		null,maxEresJump, 		ParameterType.INT_PARAMETER);
		newParameterCollection.addParameter("Quantification radius 1",	null,quantificationRadius1,ParameterType.DOUBLE_PARAMETER);
		newParameterCollection.addParameter("Quantification radius 2",	null,quantificationRadius2,ParameterType.DOUBLE_PARAMETER);
		
		return newParameterCollection;
	}
	
	@Override
	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
		frapImageTag=		(String)_stepParameterCollection.getParameterValue("FRAP Image Tag");
		bleachRoiTag=		(String)_stepParameterCollection.getParameterValue("Bleach ROI tag");
		nPrebleach=			(int)	_stepParameterCollection.getParameterValue("Number of prebleach images");
			
		eresTrackRoiTag=	(String)_stepParameterCollection.getParameterValue("ERES Track Roi Tag");
		refTrackRoiTag=		(String)_stepParameterCollection.getParameterValue("Reference Track Roi Tag");
		trackMaskTag=		(String)_stepParameterCollection.getParameterValue("Track Mask Image Tag");
		quantFrapTableTag=	(String)_stepParameterCollection.getParameterValue("Quant FRAP Table Tag");
		quantRefTableTag=	(String)_stepParameterCollection.getParameterValue("Quant Reference Table Tag");
		maxEresJump=		(int)	_stepParameterCollection.getParameterValue("Maximum ERES Jump");
		quantificationRadius1=(double)_stepParameterCollection.getParameterValue("Quantification radius 1");
		quantificationRadius2=(double)_stepParameterCollection.getParameterValue("Quantification radius 2");
	}

	@Override
	public void doBeforeIteratingThroughDatasets(StepConfiguration _configuration)throws Exception{
		TableProcessor tableProcessor=_configuration.getWorkingProcessor();
		
		tableProcessor.addFileColumns(this.trackMaskTag, "IMG");
		tableProcessor.addFileColumns(eresTrackRoiTag, "ROI");
		tableProcessor.addFileColumns(refTrackRoiTag, "ROI");
		tableProcessor.addFileColumns(quantFrapTableTag, "TXT");
		tableProcessor.addFileColumns(quantRefTableTag, "TXT");
		tableProcessor.addValueColumn("Analysis.Result", null);

		
		rMan=ROIManipulator2D.getEmptyRm();
		//PSegm=new ParticleSegmentor(0,5);
		//PTrack=new ParticleTracker(/*out_pth*/null,this.maxEresJump,false);
		//PQuant=new ParticleQuantifier(this.quantificationRadius1,this.quantificationRadius2);
	}

	
	@Override
	public void doWithEachDataset(StepConfiguration _configuration,int _rowIndex)throws Exception{
		TableProcessor workingProcessor=_configuration.getWorkingProcessor();
		
		if(!(boolean)workingProcessor.getValue(_rowIndex, "Success", "BOOL"))return;
		
		String frapImageFileApth;
		
		frapImageFileApth=workingProcessor.getFileAbsolutePath(_rowIndex, frapImageTag, "IMG");
		int outputCode=ProcFlERES(frapImageFileApth, "DS"+String.format("%04d", _rowIndex+1),workingProcessor, _rowIndex);
		
		workingProcessor.setValue(getSuccessWord(outputCode), _rowIndex, "Analysis.Result", null);
	}
	
	private int ProcFlERES(String _in_file, String _name, TableProcessor _tableProcessor, int _rowIndex) throws Exception{//currently assume always one channel for simplicity
		
		rMan.reset();
		ImagePlus init=null;
		try{
			init=ImageOpenerWithBioformats.openImage(_in_file, true,false);
		}catch (Exception e){
			return NO_EXP_FILE_CODE;
		}
		IJ.run(init, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		
		if (init==null)
			return EMPTY_IMAGEPLUS_CODE;
		
		//get the first channel if more than one
		if (init.getNChannels()>1){
			int nc=init.getNChannels();
			ImagePlus[] init_st=ChannelSplitter.split(init);
			init.close();
			init=init_st[0];
			for(int j=1;j<nc;j++)
				init_st[j].close();
		}
		
		if (init.getNDimensions()!=3){//expect time stack with one channel
			init.changes=false;
			init.close();
			return WRONG_EXP_DIM_CODE;
		}
		IJ.run(init, "Grays", "");// convert LUT to gray scale

		int npoints=init.getNFrames();
		
		//quantify FRAP region
		double [] time=new double[npoints];
		Double [] frap_intens=null;
				
		//get time tags
		try{
			ImageOpenerWithBioformats.getTimeTags(_in_file, time);
		}catch (Exception e){
			init.changes=false;
			init.close();
			return TIME_TAGS_ERR_CODE;
		}
		
		//find upper left corner of the region to cut and position of the bleached ROI inside this region
		Roi bl_roi=ROIManipulator2D.flsToRois(_tableProcessor.getFile(_rowIndex, bleachRoiTag, "ROI"))[0];
		rMan.reset();
		
		
		TrackMate_FRAP_Tracker mateTracker=new TrackMate_FRAP_Tracker();
		try{
			frap_intens=mateTracker.trackAndQuantFrap(init,bl_roi);
		}catch (Exception ex){
			init.changes=false;
			init.close();
			return TRACK_ERR_CODE;
		}
		
		if (frap_intens==null){
			init.changes=false;
			init.close();
			return NO_BL_PARTICLE_CODE;
		}
		
		_tableProcessor.saveRoisToTable(_rowIndex, mateTracker.getFRAPRoiArray(), eresTrackRoiTag, _name);
			
//		ImagePlus iseg=null;
//		try{
//			iseg=this.segmentEresStack(init);//PSegm.segstack(init, null, false, ParticleAnalyzer.SHOW_ROI_MASKS, "TopHat");
//		}catch (Exception ex){
//			init.changes=false;
//			init.close();
//			return SEGM_ERR_CODE;
//		}
//		
//		//
//		//iseg.duplicate().show();
//		//IJ.run(iseg, "Enhance Contrast...", "saturated=0.3");
//		//
//		
//		//tracking - get transformed file
//		try{
//			PTrack.matchstack(iseg, _name);
//		}catch (Exception ex){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return TRACK_ERR_CODE;
//		}
//		
//		ImageStack sseg=iseg.getStack();
//		
//		_tableProcessor.saveImageToTable(_rowIndex, iseg, this.trackMaskTag, _name);
//		
//		//get reference track
//		ShapeRoi unBleachedRoi=new ShapeRoi(new Roi(0,0,iseg.getWidth(),iseg.getHeight()));
//		unBleachedRoi=unBleachedRoi.not(new ShapeRoi(RoiEnlarger.enlarge(bl_roi, 10)));
//		int refInd=0;
//		ShortProcessor startProcessor=(ShortProcessor)sseg.getProcessor(1);
//		ShortProcessor endProcessor=(ShortProcessor)sseg.getProcessor(npoints);
//		for (int ind=1;ind<=sseg.getProcessor(1).getStatistics().max;ind++){
//			if ((PTrack.getRoiByValue(startProcessor, ind,unBleachedRoi)!=null)&&(PTrack.getRoiByValue(endProcessor, ind,unBleachedRoi)!=null)){
//				refInd=ind;
//				break;
//			}
//		}
//		if(refInd>0){
//			Roi[] ref_tr_rois=new Roi[npoints];
//			Roi refRoi;
//			for (int j=0;j<npoints;j++){
//				refRoi=PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), refInd);
//				if(refRoi!=null){
//					refRoi.setPosition(j+1);
//					refRoi.setStrokeColor(Color.ORANGE);
//					refRoi.setName(String.format("Ref%d", (j+1)));
//				}
//				ref_tr_rois[j]=refRoi;
//			}
//			_tableProcessor.saveRoisToTable(_rowIndex, ref_tr_rois, this.refTrackRoiTag, _name);
//			double[] refIntens=PQuant.MeasureStackMov(init, ref_tr_rois, ref_tr_rois[0], null, null);
//			TableModel refTable=new TableModel(_tableProcessor.getFolderAbsolutePath(quantRefTableTag, "TXT"));
//			refTable.addValueColumn("Time.s", "NUM");
//			refTable.addValueColumn("Ref", "NUM");
//			for (int i=0;i<npoints;i++){
//				refTable.addRow();
//				refTable.setNumericValue(time[i], i, "Time.s");
//				refTable.setNumericValue(refIntens[i], i, "Ref");
//			}
//			_tableProcessor.saveTableToTable(_rowIndex, refTable, quantRefTableTag, _name);
//		}
//		
//		
//		//
//		
//		//find if the particle inside bleached roi at bleached time point
//		//iseg.setRoi(bl_roi);
//		
//		ShortProcessor cproc=(ShortProcessor)sseg.getProcessor(nPrebleach);
//		ShapeRoi[] cand=PTrack.CntMasksToSRois(cproc,new ShapeRoi(bl_roi));
//		ShapeRoi eroi=PTrack.ClosestSRoi(new ShapeRoi(bl_roi), cand);
//		int eind=PTrack.getRoiValue(cproc, eroi);
//		if ((eroi==null)||(eind==0)){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return NO_BL_PARTICLE_CODE;
//		}
//		
//		//get and save tracked Rois
//		Roi[] tr_rois=new Roi[npoints];
//		Roi frapRoi;
//		for (int j=0;j<npoints;j++){
//			frapRoi=PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(j+1), eind);
//			if(frapRoi!=null){
//				frapRoi.setPosition(j+1);
//				frapRoi.setStrokeColor(Color.ORANGE);
//				frapRoi.setName(String.format("FRAP%d", (j+1)));
//			}
//			tr_rois[j]=frapRoi;
//			
//		}
//		_tableProcessor.saveRoisToTable(_rowIndex, tr_rois, eresTrackRoiTag, _name);
//		
//		
//		//check if the particle exists on the first and on the last frame
//		/**
//		 * change code in order to get parts of the tracks as well
//		 */
//		if ((PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(1), eind)==null)||(PTrack.getRoiByValue((ShortProcessor)sseg.getProcessor(npoints), eind)==null)){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return NO_TRACK_CODE;
//		}
//		
//		
//		
//		IJ.run(init, "Gaussian Blur...", "sigma=1 stack");
//		
//		frap_intens=PQuant.MeasureStackMov(init, tr_rois, tr_rois[0], null, null);//QuantTrack(init,npoints,tr_rois);
//		if (frap_intens==null){
//			init.changes=false;
//			init.close();
//			iseg.changes=false;
//			iseg.close();
//			return QUANT_ERR_CODE;
//		}
//		ImageProcessor pinit=init.getStack().getProcessor(1);
//		pinit.setRoi(tr_rois[0]);
		
		//
		try {
			TableModel outTable=new TableModel(_tableProcessor.getFolderAbsolutePath(quantFrapTableTag, "TXT"));
			outTable.addValueColumn("Time.s", "NUM");
			outTable.addValueColumn("FRAP", "NUM");
			for (int i=0;i<npoints;i++){
				outTable.addRow();
				outTable.setNumericValue(time[i], i, "Time.s");
				if(frap_intens[i]!=null)
					outTable.setNumericValue(frap_intens[i], i, "FRAP");
			}
			_tableProcessor.saveTableToTable(_rowIndex, outTable, quantFrapTableTag, _name);
		} catch (Exception e) {
			return WRITE_ERR_CODE;
		}

		rMan.runCommand("Reset");		
		
		init.changes=false;
		init.close();
//		iseg.changes=false;
//		iseg.close();

		return FINE_CODE;
	}
	
//	private ImagePlus segmentEresStack(ImagePlus _originalImage)throws Exception{
//		if(_originalImage==null)
//			throw new Exception("Input can not be null");
//		if(_originalImage.getNDimensions()!=3)
//			throw new Exception("Input image has to be a stack (nDimensions=3)");
//		_originalImage.setRoi((Roi)null);
//		
//		int nSlices=_originalImage.getStackSize();
//		Duplicator duplicator=new Duplicator();
//		ImageStack outputStack=new ImageStack(_originalImage.getWidth(),_originalImage.getHeight());
//		ImagePlus sliceImage/*,maskImage*/;
//
//		ERESSegm_3D EresSegmentor=new ERESSegm_3D();
//		EresSegmentor.setFiltParams(1,0,10.0,0,5.0,0);//put as parameters
//		
//		
//		ImageShort emptyShortHandler=new ImageShort("Empty short image", _originalImage.getWidth(),_originalImage.getHeight(),1);
//		Objects3DPopulation segmentedObjects;
//		ImageShort maskHandler;
//
//		for (int i=0;i<nSlices;i++){
//			
//			EresSegmentor.setSegLocalGauss(10,1.285,4,50,45,0);//.setSegLocalGauss();
//
//			sliceImage=duplicator.run(_originalImage, i+1, i+1);
//			//sliceImage.show();
//			segmentedObjects=EresSegmentor.segment2D(sliceImage,true);
//			maskHandler=emptyShortHandler.duplicate();
//			segmentedObjects.draw(maskHandler);
//			//maskImage=EresSegmentor.getMaskImage();
//			//maskImage.duplicate().show();
//			outputStack.addSlice("timestep "+(i+1),maskHandler.getImagePlus().getProcessor());//maskImage.getProcessor().duplicate());
//			//this.clear2DImage(maskImage);
//		}
//
//		ImagePlus outputImage=new ImagePlus("mask stack",outputStack);
//		IJ.run(outputImage, "Grays", "");// convert LUT to gray scale
//		return outputImage;
//		
//	}
	
	//private void addObjectsinImafeHandler()
//	
//	private void clear2DImage(ImagePlus _image){
//		_image.setRoi(new Roi(0,0,_image.getWidth(),_image.getHeight()));
//		IJ.run(_image, "Clear", "");
//		_image.setRoi((Roi)null);
//	}

	@Override
	public void doAfterIteratingThroughDatasets(StepConfiguration _configuration) throws Exception{}
	
	@Override
	public DebugVisualiserSettings getDebugVisualiserSettings(){
		return null;
	}

}
