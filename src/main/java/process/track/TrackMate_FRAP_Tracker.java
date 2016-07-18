package process.track;

import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


import automic.table.TableModel;
import automic.utils.DebugVisualiser;
import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.OvalRoi;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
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
import fiji.plugin.trackmate.tracking.LAPUtils;
import fiji.plugin.trackmate.tracking.oldlap.LAPTrackerFactory;
import fiji.plugin.trackmate.tracking.sparselap.SparseLAPTrackerFactory;
import fiji.plugin.trackmate.visualization.hyperstack.HyperStackDisplayer;

public class TrackMate_FRAP_Tracker{
	public boolean Debug=false;
	DebugVisualiser DebugVis=null;
	
	public double gausBlurRadius=1;
	public int nFramesPrebleah=10;
	public double particleRadius=2;
	public double particleQuality=0.6;
	public int minimalTrackDuration=100; //minimal number of frames for the track
	public int maxFrameGap=5;
	public double qualityPenalty=3;
	public double intensityPenalty=3;
	
	public double radiusQuant1=5.0;
	public double radiusQuant2=10.0;
	
	ImagePlus originalImage32;
	ImagePlus quantImage;
	Model trackMateModel;
	Settings trackMateSettings;
	List<Roi> quantifRoiList=null;
	Integer targetTrackID;
	
	public Roi[] getFRAPRoiArray(){
		if (quantifRoiList==null)
			return null;
		return quantifRoiList.toArray(new Roi[quantifRoiList.size()]);
				
	}
	
	private void showDebug(ImagePlus _image,String _title,boolean _copy,Overlay _overlay){
		if (!Debug)
			return;
		if(DebugVis==null)
			DebugVis=new DebugVisualiser(3,10,10,2);

		if(_overlay==null)
			DebugVis.addImage(_image, _title, _copy);
		else
			DebugVis.addImage(_image, _title, _copy,_overlay);
	}
	
	
	public Double[] trackAndQuantFrap(ImagePlus _originalImage,Roi _bleachRoi)throws Exception{
		originalImage32=_originalImage.duplicate();
		
		IJ.run(originalImage32, "Set Scale...", "distance=0");
		
		IJ.run(originalImage32, "32-bit", "");
		this.showDebug(originalImage32, "Original Image", true,new Overlay(_bleachRoi));
		
		
		//setup model
		trackMateModel= new Model();
		trackMateModel.setLogger((Debug)?Logger.IJ_LOGGER:Logger.VOID_LOGGER);//set logger
		
		//setup settings
		trackMateSettings=new Settings();
		trackMateSettings.setFrom(originalImage32);
		trackMateSettings.detectorFactory=new DogDetectorFactory();
		//put settings
		trackMateSettings.detectorSettings.put("DO_SUBPIXEL_LOCALIZATION", true);
		trackMateSettings.detectorSettings.put("RADIUS", this.particleRadius);
		trackMateSettings.detectorSettings.put("TARGET_CHANNEL", 1);
		trackMateSettings.detectorSettings.put("THRESHOLD", particleQuality);
		trackMateSettings.detectorSettings.put("DO_MEDIAN_FILTERING", true);
		
		trackMateSettings.initialSpotFilterValue=particleQuality;
		
		//filter on quality - probably redundant
		FeatureFilter spotFeatureFilter1 = new FeatureFilter("QUALITY", particleQuality, true);
		trackMateSettings.addSpotFilter(spotFeatureFilter1);
		
		//configure tracker
		trackMateSettings.trackerFactory=new SparseLAPTrackerFactory();//new LAPTrackerFactory();
		trackMateSettings.trackerSettings=LAPUtils.getDefaultLAPSettingsMap();
		trackMateSettings.trackerSettings.put("MAX_FRAME_GAP", maxFrameGap);
		
		Map<String, Double> trackPenalties=new HashMap<String,Double>();
		trackPenalties.put("QUALITY", qualityPenalty);
		trackMateSettings.trackerSettings.put("LINKING_FEATURE_PENALTIES", trackPenalties);
		trackMateSettings.trackerSettings.put("GAP_CLOSING_FEATURE_PENALTIES", trackPenalties);
		//trackMateSettings.trackerSettings.put("ALLOW_TRACK_SPLITTING",true);
		//trackMateSettings.trackerSettings.put("ALLOW_TRACK_MERGING",true);
		
		if(Debug)
			System.out.println(trackMateSettings);
		
		//analyse tracks
		TrackDurationAnalyzer trackDurationAnalyzer=new TrackDurationAnalyzer();
//		if(Debug){
//			System.out.println(TrackDurationAnalyzer.FEATURE_NAMES);
//			System.out.println(TrackDurationAnalyzer.FEATURES);
//		}
		trackMateSettings.addTrackAnalyzer(trackDurationAnalyzer);
		trackMateSettings.addTrackAnalyzer(new TrackLocationAnalyzer());
		trackMateSettings.addTrackAnalyzer(new TrackBranchingAnalyzer());
		
		FeatureFilter trackSpotNumberFilter=new FeatureFilter("NUMBER_SPOTS", minimalTrackDuration, true);
		trackMateSettings.addTrackFilter(trackSpotNumberFilter);
		
		
		//initialise trackMate and process
		TrackMate trackMate=new TrackMate(trackMateModel,trackMateSettings);
		if(!trackMate.checkInput())
			throw new Exception("TrackMate Input is incompatible");
		if(!trackMate.process())
			throw new Exception("TrackMate processing error");
		//
		debugTrackOutput(trackMateModel);
		targetTrackID=getTargetTrackID(trackMateModel, _bleachRoi);
		
		if (Debug)System.out.println(String.format("Target track ID %d", targetTrackID));
		
		quantImage=originalImage32.duplicate();
		
		IJ.run(quantImage, "Gaussian Blur...", String.format("sigma=%f stack", gausBlurRadius));
		
		
		Double[] frapIntensityArray=this.quantifyFrapTrack(quantImage, trackMateModel, targetTrackID, originalImage32.getNFrames());
		
		finalDebugViews();
		return frapIntensityArray;
	}
	
	private void finalDebugViews(){
		if(!Debug)return;
		//
		SelectionModel selectionModel=new SelectionModel(trackMateModel);
		HyperStackDisplayer displayer=new HyperStackDisplayer(trackMateModel, selectionModel,originalImage32.duplicate());
		displayer.render();
		displayer.refresh();
		showDebug(displayer.getImp(), "TrackImage result",false,null);

		//
		TrackModel trackModel=trackMateModel.getTrackModel();
		Set<Integer> trackIDs=trackModel.trackIDs(true);
		for (Integer trackID:trackIDs){
			trackMateModel.setTrackVisibility(trackID, trackID.equals(targetTrackID));
		}
		SelectionModel selectionModel2=new SelectionModel(trackMateModel);
		HyperStackDisplayer displayer2=new HyperStackDisplayer(trackMateModel, selectionModel2,originalImage32.duplicate());
		displayer2.render();
		displayer2.refresh();
		showDebug(displayer2.getImp(), "TrackImage result 2",false,null);

		
		
		showDebug(quantImage, "Smooth image to quantify", true, null);
		Overlay o=new Overlay();
		Roi[] spotRois=getFRAPRoiArray();
		for (Roi r:spotRois)
			o.add(r);
		showDebug(quantImage, "Smooth image with track Rois", true, o);
		
		IJ.run("Synchronize Windows", "");
	}
	
/*	private void saveDebug(ImagePlus _imageToSave){
		
	}
*/	
	
	private Integer getTargetTrackID(Model _trackMateModel, Roi _bleachRoi){
		TrackModel trackModel=_trackMateModel.getTrackModel();
		Set<Integer> trackIDs=trackModel.trackIDs(true);
		
		Set<Spot> candidateSpots=new HashSet<Spot>();
		
		for (Integer trackID:trackIDs){
			Set<Spot> spots=trackModel.trackSpots(trackID);
			
			Spot prebleachSpot=null;
			for (Spot spot:spots){
				//System.out.println((int)Math.round(spot.getFeature("FRAME")));
				if ((int)Math.round(spot.getFeature("FRAME"))==(nFramesPrebleah-1)){
					prebleachSpot=spot;
					break;
				}
			}
			if(prebleachSpot==null)
				continue;
			double x=prebleachSpot.getFeature("POSITION_X");
			double y=prebleachSpot.getFeature("POSITION_Y");
			if (_bleachRoi.contains((int)x, (int)y))
				candidateSpots.add(prebleachSpot);
				//return trackID;
		}
		if (candidateSpots.isEmpty())
			return null;

		double bestQuality=0;
		Spot bestSpot=null;
		
		for (Spot spot:candidateSpots){
			double trialQuality=spot.getFeature("QUALITY");
			if(trialQuality>bestQuality){
				bestQuality=trialQuality;
				bestSpot=spot;
			}
		}
		
		return trackModel.trackIDOf(bestSpot);
	}
	
	private Double[] quantifyFrapTrack(ImagePlus _imageToQuantify, Model _trackMateModel,Integer _trackID,int _nFrames){
		quantifRoiList=new ArrayList<Roi>();
		if(_trackID==null)
			return null;
		
		Double[] resultArray=new Double[_nFrames];
		for (int i=0;i<_nFrames;i++){
			resultArray[i]=null;
		}
		Set<Spot> spots=_trackMateModel.getTrackModel().trackSpots(_trackID);
		ImageStack imageStack=_imageToQuantify.getStack();
		for (Spot spot:spots){
			int frame=(int)Math.round(spot.getFeature("FRAME"));
			double x=spot.getFeature("POSITION_X");
			double y=spot.getFeature("POSITION_Y");
			resultArray[frame]=quantifySpot(imageStack.getProcessor(frame+1),x,y);
			Roi spotRoi=new OvalRoi(x-radiusQuant1, y-radiusQuant1, 2*radiusQuant1, 2*radiusQuant1);
			spotRoi.setPosition(frame+1);
			spotRoi.setStrokeColor(Color.PINK);
			quantifRoiList.add(spotRoi);
		}
		
		return resultArray;
	}
	
	private double quantifySpot(ImageProcessor _processor,double _spotX,double _spotY){
		Roi roi1=new OvalRoi(_spotX-radiusQuant1, _spotY-radiusQuant1, 2*radiusQuant1, 2*radiusQuant1);
		Roi roi2=new OvalRoi(_spotX-radiusQuant2, _spotY-radiusQuant2, 2*radiusQuant2, 2*radiusQuant2);
		
		ImageStatistics stat;
		double It1,It2, A1,A2;
		_processor.setRoi(roi1);
		stat=_processor.getStatistics();
		A1=stat.area;
		It1=stat.mean*A1;
	
		_processor.setRoi(roi2);
		stat=_processor.getStatistics();
		A2=stat.area;
		It2=stat.mean*A2;
	
		_processor.setRoi((Roi)null);
		return It1/*-(It2-It1)/(A2-A1)*A1*/;
	}
	
	private void debugTrackOutput(Model _trackMateModel){
		if(!Debug)
			return;
		FeatureModel featureModel=_trackMateModel.getFeatureModel();
		TrackModel trackModel=_trackMateModel.getTrackModel();
		System.out.println(featureModel.getTrackFeatures());
		
		Set<Integer> trackIDs=trackModel.trackIDs(true);
		System.out.println("My track features:");
		for (Integer id:trackIDs){
			double trackDuration=featureModel.getTrackFeature(id, "TRACK_DURATION");
			double spotNum=featureModel.getTrackFeature(id, "NUMBER_SPOTS");
			double x=featureModel.getTrackFeature(id, "TRACK_X_LOCATION");
			double y=featureModel.getTrackFeature(id, "TRACK_Y_LOCATION");
			System.out.println(String.format("ID: %d; Duration: %f; N spots: %f; X: %f; Y: %f;", id,trackDuration,spotNum,x,y));
		}
	}
	

	/**
	 * for the test
	 * @param args
	 * @throws Exception
	 */
	public static void main(String[] args)throws Exception{
		new ImageJ();
		
		String tablePath="D:/tempDat/AFRAP CHX/26012016-AutoFRAP-Sec23-CHX/Analysis-20062016";
		String tableName="analysisSummary_Segment track quantify FRAP_step2.txt";
		String imageFileTag="FRAP.YFP";
		String roiFileTag="Bleach.Roi";
		int datasetIndex=6;
		
		TableModel table=new TableModel(new File(tablePath,tableName));
		File imageFile=table.getFile(datasetIndex, imageFileTag, "IMG");
		ImagePlus image=null;
		try{
			image=ImageOpenerWithBioformats.openImage(imageFile);//getTestImage(imageFile);
		}catch (Exception ex){
			Utils.generateErrorMessage("Exception raised when loading test file", ex);
		}
		//ImagePlus image=IJ.openImage(imageFile.getAbsolutePath());
		
		File roiFile=table.getFile(datasetIndex, roiFileTag, "ROI");
		Roi bleachRoi=ROIManipulator2D.flsToRois(roiFile)[0];
		
		TrackMate_FRAP_Tracker tracker=new TrackMate_FRAP_Tracker();
		tracker.Debug=true;
		try{
			tracker.trackAndQuantFrap(image,bleachRoi);
		}catch (Exception ex){
			Utils.generateErrorMessage("Exception raised by TrackMate FRAP tracker", ex);
		}
		
	}
}
