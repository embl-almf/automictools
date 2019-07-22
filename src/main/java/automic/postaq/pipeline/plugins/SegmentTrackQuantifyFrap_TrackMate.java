package automic.postaq.pipeline.plugins;


import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.parameters.gui.ParameterGuiManager;
import automic.postaq.pipeline.PipelineInput;
import automic.postaq.pipeline.PipelineRunner;
import automic.postaq.pipeline.xml.PipelineXmlReader;
import automic.postaq.step.StepData;
import automic.postaq.step.StepFunctions;

import automic.table.TableModel;
import automic.table.TableProcessor;
import automic.utils.DebugVisualiserSettings;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.logger.ApplicationLogger;
import automic.utils.logger.TextWindowLogger;
import automic.utils.roi.ROIManipulator2D;
import fiji.plugin.trackmate.FeatureModel;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.SelectionModel;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.Spot;
import fiji.plugin.trackmate.TrackMate;
import fiji.plugin.trackmate.TrackModel;
import fiji.plugin.trackmate.detection.DogDetectorFactory;
import fiji.plugin.trackmate.features.FeatureFilter;
import fiji.plugin.trackmate.features.track.TrackBranchingAnalyzer;
import fiji.plugin.trackmate.features.track.TrackDurationAnalyzer;
import fiji.plugin.trackmate.features.track.TrackLocationAnalyzer;
import fiji.plugin.trackmate.features.track.TrackSpotQualityFeatureAnalyzer;
import fiji.plugin.trackmate.tracking.LAPUtils;
import fiji.plugin.trackmate.tracking.sparselap.SparseLAPTrackerFactory;
import fiji.plugin.trackmate.visualization.hyperstack.HyperStackDisplayer;
import fiji.util.gui.GenericDialogPlus;
import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.Prefs;
import ij.gui.OvalRoi;
import ij.gui.Overlay;
import ij.gui.Plot;
import ij.gui.Roi;
import ij.plugin.ChannelSplitter;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;


public class SegmentTrackQuantifyFrap_TrackMate implements PlugIn{
	
	//input parameters
	
	//parameters currently not recordered
	double trackParticleRadius=5;
	double trackparticleQuality=0.6;
	int maxJump=10;
	int minimalTrackDuration=100; //minimal number of frames for the track
	int maxFrameGap=5;
	double qualityPenalty=3;
	double intensityPenalty=10;
	
	String dataPath = "";
	int trackingChannel = 1;
	
	private static  RoiManager rMan;
	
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
	public void run(String arg) {
//		ParameterCollection analysisParameterCollection=createParameterCollection();
//		analysisParameterCollection.setUndefinedValuesFromDefaults();
//		
//		ParameterGuiManager parameterGuiManager=new ParameterGuiManager(analysisParameterCollection);
//		try{
//			parameterGuiManager.refineParametersViaDialog("Processing Parameters");
//		}catch(Exception ex) {
//			new WaitF
//		}
	}
	
	
//	public ParameterCollection createParameterCollection() {
//		ParameterCollection newParameterCollection=new ParameterCollection();
//
//		//parameters with default values
//		newParameterCollection.addParameter("Data Path",				null,dataPath, 				ParameterType.STRING_PARAMETER);
//		newParameterCollection.addParameter("Tracking Channel",			null,trackingChannel, 		ParameterType.INT_PARAMETER);
//		
//		newParameterCollection.addParameter("Expected Particle Radius",	null,trackParticleRadius, 	ParameterType.DOUBLE_PARAMETER);
//		newParameterCollection.addParameter("Particle Quality",			null,trackparticleQuality, 	ParameterType.DOUBLE_PARAMETER);
//		newParameterCollection.addParameter("Maximum Jump",				null,maxJump, 				ParameterType.INT_PARAMETER);
//		newParameterCollection.addParameter("Minimal Track Duration",	null,minimalTrackDuration, 	ParameterType.INT_PARAMETER);
//		newParameterCollection.addParameter("Maximum Track Gap",		null,maxFrameGap, 			ParameterType.INT_PARAMETER);
//		newParameterCollection.addParameter("Quality Penalty",			null,qualityPenalty, 		ParameterType.DOUBLE_PARAMETER);
//		newParameterCollection.addParameter("Intensity Penalty",		null,intensityPenalty, 		ParameterType.DOUBLE_PARAMETER);
//		
//		return newParameterCollection;
//	}
//	
//
//	public void parseInputSettingValues(ParameterCollection _stepParameterCollection){
//		dataPath=				(String)_stepParameterCollection.getParameterValue("Data Path");
//		trackingChannel=		(int)_stepParameterCollection.getParameterValue("Tracking Channel");
//		
//		trackParticleRadius=	(Double)_stepParameterCollection.getParameterValue("Expected Particle Radius");
//		trackparticleQuality=	(Double)_stepParameterCollection.getParameterValue("Particle Quality");
//
//		maxJump=				(int)	_stepParameterCollection.getParameterValue("Maximum Jump");
//		minimalTrackDuration=	(int)	_stepParameterCollection.getParameterValue("Minimal Track Duration");
//		maxFrameGap=			(int)	_stepParameterCollection.getParameterValue("Maximum Track Gap");
//
//		qualityPenalty=			(Double)_stepParameterCollection.getParameterValue("Quality Penalty");
//		intensityPenalty=		(Double)_stepParameterCollection.getParameterValue("Intensity Penalty");
//	}
//
//	public void doWithEachDataset(StepData _data,int _rowIndex)throws Exception{
//		TableProcessor workingProcessor=_data.getWorkingProcessor();
//		
//		if(!(boolean)workingProcessor.getValue(_rowIndex, "Success", "BOOL"))return;
//		
//		String frapImageFileApth;
//		
//		frapImageFileApth=workingProcessor.getFileAbsolutePath(_rowIndex, frapImageTag, "IMG");
//		int outputCode=ProcFlERES(frapImageFileApth, "DS"+String.format("%04d", _rowIndex+1),workingProcessor, _rowIndex, _data);
//		
//		workingProcessor.setValue(getSuccessWord(outputCode), _rowIndex, "Analysis.Result", null);
//	}
//	
//	
//	public DebugVisualiserSettings getDebugVisualiserSettings(){
//		return new DebugVisualiserSettings(3,10,10,2);
//	}
//
//	
//	private int ProcFlERES(String _in_file, String _name, TableProcessor _tableProcessor, int _rowIndex, StepData _data) throws Exception{//currently assume always one channel for simplicity
//		
//		rMan.reset();
//		ImagePlus init=null;
//		try{
//			init=ImageOpenerWithBioformats.openImage(_in_file,false);
//		}catch (Exception e){
//			return NO_EXP_FILE_CODE;
//		}
//		IJ.run(init, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
//		
//		if (init==null)
//			return EMPTY_IMAGEPLUS_CODE;
//		
//		//get the first channel if more than one
//		if (init.getNChannels()>1){
//			int nc=init.getNChannels();
//			ImagePlus[] init_st=ChannelSplitter.split(init);
//			init.close();
//			init=init_st[0];
//			for(int j=1;j<nc;j++)
//				init_st[j].close();
//		}
//		
//		if (init.getNDimensions()!=3){//expect time stack with one channel
//			init.changes=false;
//			init.close();
//			return WRONG_EXP_DIM_CODE;
//		}
//		IJ.run(init, "Grays", "");// convert LUT to gray scale
//
//		int npoints=init.getNFrames();
//		
//		//quantify FRAP region
//		double [] time=new double[npoints];
//		Double [] frap_intens=null;
//		Double [] ref_intens=null;
//				
//		//get time tags
//		try{
//			ImageOpenerWithBioformats.getTimeTags(_in_file, time);
//		}catch (Exception e){
//			init.changes=false;
//			init.close();
//			return TIME_TAGS_ERR_CODE;
//		}
//		
//		//find upper left corner of the region to cut and position of the bleached ROI inside this region
//		Roi bl_roi=ROIManipulator2D.flsToRois(_tableProcessor.getFile(_rowIndex, bleachRoiTag, "ROI"))[0];
//		rMan.reset();
//		
//		
//		TrackMate_FRAP_Tracker mateTracker=new TrackMate_FRAP_Tracker();
//		try{
//			mateTracker.trackAndQuantFrap(init,bl_roi,_data);
//		}catch (Exception ex){
//			init.changes=false;
//			init.close();
//			return TRACK_ERR_CODE;
//		}
//		
//		frap_intens=mateTracker.getFRAPIntensityArray();
//		ref_intens=mateTracker.getReferenceIntensityArray();
//		
//		if(ref_intens!=null){
//			try {
//				_tableProcessor.saveRoisToTable(_rowIndex, mateTracker.getRefRoiArray(),  refTrackRoiTag, _name);
//				TableModel outTable=new TableModel(_tableProcessor.getFolderAbsolutePath(quantRefTableTag, "TXT"));
//				outTable.addValueColumn("Time.s", "NUM");
//				outTable.addValueColumn("Ref", "NUM");
//				for (int i=0;i<npoints;i++){
//					outTable.addRow();
//					outTable.setNumericValue(time[i], i, "Time.s");
//					if(ref_intens[i]!=null)
//						outTable.setNumericValue(ref_intens[i], i, "Ref");
//				}
//				if(_data.getDebugFlag()){
//					Plot plot=new Plot("Quantified reference plot", "Time", "Signal",outTable.getNumericColumn("Time.s"),outTable.getNumericColumn("Ref"));
//					plot.show();
//				}
//				_tableProcessor.saveTableToTable(_rowIndex, outTable, quantRefTableTag, _name);
//			} catch (Exception e) {}
//		}
//		
//		
//		if (frap_intens==null){
//			init.changes=false;
//			init.close();
//			return NO_BL_PARTICLE_CODE;
//		}
//		
//		_tableProcessor.saveRoisToTable(_rowIndex, mateTracker.getFRAPRoiArray(), eresTrackRoiTag, _name);
//		
//		
//		//
//		try {
//			TableModel outTable=new TableModel(_tableProcessor.getFolderAbsolutePath(quantFrapTableTag, "TXT"));
//			outTable.addValueColumn("Time.s", "NUM");
//			outTable.addValueColumn("FRAP", "NUM");
//			for (int i=0;i<npoints;i++){
//				outTable.addRow();
//				outTable.setNumericValue(time[i], i, "Time.s");
//				if(frap_intens[i]!=null)
//					outTable.setNumericValue(frap_intens[i], i, "FRAP");
//			}
//			if(_data.getDebugFlag()){
//				Plot plot=new Plot("Quantified FRAP plot", "Time", "Signal",outTable.getNumericColumn("Time.s"),outTable.getNumericColumn("FRAP"));
//				plot.show();
//			}
//			_tableProcessor.saveTableToTable(_rowIndex, outTable, quantFrapTableTag, _name);
//		} catch (Exception e) {
//			return WRITE_ERR_CODE;
//		}
//
//		rMan.runCommand("Reset");		
//		
//		init.changes=false;
//		init.close();
//
//		return FINE_CODE;
//	}
//	
//
//	
//	class TrackMate_FRAP_Tracker{
//		
//		ImagePlus originalImage32;
//		ImagePlus quantImage;
//		Model trackMateModel;
//		Settings trackMateSettings;
//		List<Roi> frapRoiList=null,refRoiList=null;
//		Integer targetTrackID,referenceTrackID;
//		
//		Double[] frapIntensityArray=null,refIntensityArray=null;
//		
//		public Roi[] getFRAPRoiArray(){
//			if (frapRoiList==null)
//				return null;
//			return frapRoiList.toArray(new Roi[frapRoiList.size()]);
//					
//		}
//		
//		public Roi[] getRefRoiArray(){
//			if (refRoiList==null)
//				return null;
//			return refRoiList.toArray(new Roi[refRoiList.size()]);
//					
//		}
//		
//		public Double[] getFRAPIntensityArray(){
//			return frapIntensityArray;
//		}
//
//		public Double[] getReferenceIntensityArray(){
//			return refIntensityArray;
//		}
//
//		
//		
//		public void trackAndQuantFrap(ImagePlus _originalImage,Roi _bleachRoi,StepData _data)throws Exception{
//			originalImage32=_originalImage.duplicate();
//			
//			IJ.run(originalImage32, "Set Scale...", "distance=0");
//			
//			IJ.run(originalImage32, "32-bit", "");
//			_data.showDebugImage(originalImage32, "Original Image", true,_bleachRoi);
//			
//			
//			//setup model
//			trackMateModel= new Model();
//			trackMateModel.setLogger((_data.getDebugFlag())?Logger.IJ_LOGGER:Logger.VOID_LOGGER);//set logger
//			
//			//setup settings
//			trackMateSettings=new Settings();
//			trackMateSettings.setFrom(originalImage32);
//			trackMateSettings.detectorFactory=new DogDetectorFactory();
//			//put settings
//			trackMateSettings.detectorSettings.put("DO_SUBPIXEL_LOCALIZATION", true);
//			trackMateSettings.detectorSettings.put("RADIUS", trackParticleRadius);
//			trackMateSettings.detectorSettings.put("TARGET_CHANNEL", 1);
//			trackMateSettings.detectorSettings.put("THRESHOLD", trackparticleQuality);
//			trackMateSettings.detectorSettings.put("DO_MEDIAN_FILTERING", true);
//			
//			trackMateSettings.initialSpotFilterValue=trackparticleQuality;
//			
//			//filter on quality - probably redundant
//			FeatureFilter spotFeatureFilter1 = new FeatureFilter("QUALITY", trackparticleQuality, true);
//			trackMateSettings.addSpotFilter(spotFeatureFilter1);
//			
//			//configure tracker
//			trackMateSettings.trackerFactory=new SparseLAPTrackerFactory();//new LAPTrackerFactory();
//			trackMateSettings.trackerSettings=LAPUtils.getDefaultLAPSettingsMap();
//			trackMateSettings.trackerSettings.put("MAX_FRAME_GAP", maxFrameGap);
//			
//			Map<String, Double> trackPenalties=new HashMap<String,Double>();
//			trackPenalties.put("QUALITY", qualityPenalty);
//			trackMateSettings.trackerSettings.put("LINKING_FEATURE_PENALTIES", trackPenalties);
//			trackMateSettings.trackerSettings.put("GAP_CLOSING_FEATURE_PENALTIES", trackPenalties);
//			//trackMateSettings.trackerSettings.put("ALLOW_TRACK_SPLITTING",true);
//			//trackMateSettings.trackerSettings.put("ALLOW_TRACK_MERGING",true);
//			
//			if(_data.getDebugFlag())
//				System.out.println(trackMateSettings);
//			
//			//analyse tracks
//			TrackDurationAnalyzer trackDurationAnalyzer=new TrackDurationAnalyzer();
////			if(Debug){
////				System.out.println(TrackDurationAnalyzer.FEATURE_NAMES);
////				System.out.println(TrackDurationAnalyzer.FEATURES);
////			}
//			trackMateSettings.addTrackAnalyzer(trackDurationAnalyzer);
//			trackMateSettings.addTrackAnalyzer(new TrackLocationAnalyzer());
//			trackMateSettings.addTrackAnalyzer(new TrackBranchingAnalyzer());
//			trackMateSettings.addTrackAnalyzer(new TrackSpotQualityFeatureAnalyzer());
//			
//			
//			FeatureFilter trackSpotNumberFilter=new FeatureFilter("NUMBER_SPOTS", minimalTrackDuration, true);
//			trackMateSettings.addTrackFilter(trackSpotNumberFilter);
//			
//			
//			//initialise trackMate and process
//			TrackMate trackMate=new TrackMate(trackMateModel,trackMateSettings);
//			if(!trackMate.checkInput())
//				throw new Exception("TrackMate Input is incompatible");
//			if(!trackMate.process())
//				throw new Exception("TrackMate processing error");
//			//
//			debugTrackOutput(trackMateModel,_data);
//			targetTrackID=getTargetTrackID(trackMateModel, _bleachRoi);
//			referenceTrackID=getReferenceTrackID(trackMateModel, _bleachRoi, originalImage32.getNFrames());
//			
//			_data.showDebugMessage(String.format("Target track ID %d", targetTrackID));
//			_data.showDebugMessage(String.format("Reference track ID %d", referenceTrackID));
//			
//			quantImage=originalImage32.duplicate();
//			
//			IJ.run(quantImage, "Gaussian Blur...", String.format("sigma=%f stack", gausBlurRadius));
//			
//			frapRoiList=new ArrayList<Roi>();
//			refRoiList=new ArrayList<Roi>();
//			
//			frapIntensityArray=this.quantifyTrack(quantImage, trackMateModel, targetTrackID, originalImage32.getNFrames(),frapRoiList);
//			refIntensityArray=this.quantifyTrack(quantImage, trackMateModel, referenceTrackID, originalImage32.getNFrames(),refRoiList);
//			
//			finalDebugViews(_data);
//			
//		}
//		
//		private void finalDebugViews(StepData _data){
//			if(!_data.getDebugFlag())return;
//			//
//			SelectionModel selectionModel=new SelectionModel(trackMateModel);
//			HyperStackDisplayer displayer=new HyperStackDisplayer(trackMateModel, selectionModel,originalImage32.duplicate());
//			displayer.render();
//			displayer.refresh();
//			_data.showDebugImage(displayer.getImp(), "TrackImage result",false);
//
//			//
//			TrackModel trackModel=trackMateModel.getTrackModel();
//			Set<Integer> trackIDs=trackModel.trackIDs(true);
//			for (Integer trackID:trackIDs){
//				trackMateModel.setTrackVisibility(trackID, trackID.equals(targetTrackID));
//			}
//			SelectionModel selectionModel2=new SelectionModel(trackMateModel);
//			HyperStackDisplayer displayer2=new HyperStackDisplayer(trackMateModel, selectionModel2,originalImage32.duplicate());
//			displayer2.render();
//			displayer2.refresh();
//			_data.showDebugImage(displayer2.getImp(), "TrackImage result 2",false);
//
//			_data.showDebugImage(quantImage, "Smooth image to quantify", true);
//			Overlay o=new Overlay();
//			Roi[] spotRois=getFRAPRoiArray();
//			for (Roi r:spotRois)
//				o.add(r);
//			_data.showDebugImage(quantImage, "Smooth image with track Rois", true, o);
//			
//			IJ.run("Synchronize Windows", "");
//		}
//		
//		private Integer getTargetTrackID(Model _trackMateModel, Roi _bleachRoi){
//			TrackModel trackModel=_trackMateModel.getTrackModel();
//			Set<Integer> trackIDs=trackModel.trackIDs(true);
//			
//			Set<Spot> candidateSpots=new HashSet<Spot>();
//			
//			for (Integer trackID:trackIDs){
//				Set<Spot> spots=trackModel.trackSpots(trackID);
//				
//				Spot prebleachSpot=null;
//				for (Spot spot:spots){
//					//System.out.println((int)Math.round(spot.getFeature("FRAME")));
//					if ((int)Math.round(spot.getFeature("FRAME"))==(nFramesPrebleah-1)){
//						prebleachSpot=spot;
//						break;
//					}
//				}
//				if(prebleachSpot==null)
//					continue;
//				double x=prebleachSpot.getFeature("POSITION_X");
//				double y=prebleachSpot.getFeature("POSITION_Y");
//				if (_bleachRoi.contains((int)x, (int)y))
//					candidateSpots.add(prebleachSpot);
//					//return trackID;
//			}
//			if (candidateSpots.isEmpty())
//				return null;
//
//			double bestQuality=0;
//			Spot bestSpot=null;
//			
//			for (Spot spot:candidateSpots){
//				double trialQuality=spot.getFeature("QUALITY");
//				if(trialQuality>bestQuality){
//					bestQuality=trialQuality;
//					bestSpot=spot;
//				}
//			}
//			
//			return trackModel.trackIDOf(bestSpot);
//		}
//		
//		private Integer getReferenceTrackID(Model _trackMateModel, Roi _bleachRoi,int _minimalNumberOfFrames){
//			TrackModel trackModel=_trackMateModel.getTrackModel();
//			Set<Integer> trackIDs=trackModel.trackIDs(true);
//			FeatureModel featureModel=_trackMateModel.getFeatureModel();
//			
//			Roi enlargedBleachRoi=RoiEnlarger.enlarge(_bleachRoi, exclusionReferenceRadius);
//			
//			List<Integer> candidateTrackIDs =new ArrayList<Integer>();
//			
//			for (Integer trackID:trackIDs){
//				if(featureModel.getTrackFeature(trackID, "NUMBER_SPOTS")<_minimalNumberOfFrames)
//					continue;
//				if(enlargedBleachRoi.contains(featureModel.getTrackFeature(trackID, "TRACK_X_LOCATION").intValue(), (int)featureModel.getTrackFeature(trackID, "TRACK_Y_LOCATION").intValue()))
//					continue;
//				candidateTrackIDs.add(trackID);
//			}
//			if(candidateTrackIDs.isEmpty())
//				return null;
//			
//			double bestQuality=Double.MIN_VALUE;
//			Integer resultID=null;
//			Double currentQuality;
//			for (Integer trackID:candidateTrackIDs){
//				currentQuality=featureModel.getTrackFeature(trackID, "TRACK_MEDIAN_QUALITY");
//				if(currentQuality>bestQuality){
//					bestQuality=currentQuality;
//					resultID=trackID;
//				}
//			}
//			return resultID;
//		}
//		
//		private Double[] quantifyTrack(ImagePlus _imageToQuantify, Model _trackMateModel,Integer _trackID,int _nFrames,List<Roi> _roiListToFill){
//			//quantifRoiList=new ArrayList<Roi>();
//			if(_trackID==null)
//				return null;
//			
//			Double[] resultArray=new Double[_nFrames];
//			for (int i=0;i<_nFrames;i++){
//				resultArray[i]=null;
//			}
//			Set<Spot> spots=_trackMateModel.getTrackModel().trackSpots(_trackID);
//			ImageStack imageStack=_imageToQuantify.getStack();
//			for (Spot spot:spots){
//				int frame=(int)Math.round(spot.getFeature("FRAME"));
//				double x=spot.getFeature("POSITION_X");
//				double y=spot.getFeature("POSITION_Y");
//				resultArray[frame]=quantifySpot(imageStack.getProcessor(frame+1),x,y);
//				Roi spotRoi=new OvalRoi(x-quantificationRadius1, y-quantificationRadius1, 2*quantificationRadius1, 2*quantificationRadius1);
//				spotRoi.setPosition(frame+1);
//				spotRoi.setStrokeColor(Color.PINK);
//				_roiListToFill.add(spotRoi);
//			}
//			
//			return resultArray;
//		}
//		
//		private double quantifySpot(ImageProcessor _processor,double _spotX,double _spotY){
//			Roi roi1=new OvalRoi(_spotX-quantificationRadius1, _spotY-quantificationRadius1, 2*quantificationRadius1, 2*quantificationRadius1);
//			Roi roi2=new OvalRoi(_spotX-quantificationRadius2, _spotY-quantificationRadius2, 2*quantificationRadius2, 2*quantificationRadius2);
//			
//			ImageStatistics stat;
//			double It1,It2, A1,A2;
//			_processor.setRoi(roi1);
//			stat=_processor.getStatistics();
//			A1=stat.area;
//			It1=stat.mean*A1;
//		
//			_processor.setRoi(roi2);
//			stat=_processor.getStatistics();
//			A2=stat.area;
//			It2=stat.mean*A2;
//		
//			_processor.setRoi((Roi)null);
//			return It1-(It2-It1)/(A2-A1)*A1;
//		}
//		
//		private void debugTrackOutput(Model _trackMateModel, StepData _data){
//			if(!_data.getDebugFlag())
//				return;
//			FeatureModel featureModel=_trackMateModel.getFeatureModel();
//			TrackModel trackModel=_trackMateModel.getTrackModel();
//			System.out.println(featureModel.getTrackFeatures());
//			
//			Set<Integer> trackIDs=trackModel.trackIDs(true);
//			System.out.println("My track features:");
//			for (Integer id:trackIDs){
//				double trackDuration=featureModel.getTrackFeature(id, "TRACK_DURATION");
//				double spotNum=featureModel.getTrackFeature(id, "NUMBER_SPOTS");
//				double x=featureModel.getTrackFeature(id, "TRACK_X_LOCATION");
//				double y=featureModel.getTrackFeature(id, "TRACK_Y_LOCATION");
//				_data.showDebugMessage(String.format("ID: %d; Duration: %f; N spots: %f; X: %f; Y: %f;", id,trackDuration,spotNum,x,y));
//			}
//		}
//	
//	}

}
