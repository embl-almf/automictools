package process.track;

import java.io.File;

import automic.table.TableModel;
import automic.utils.DebugVisualiser;
import automic.utils.Utils;
import automic.utils.imagefiles.LSMprocessor;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import fiji.plugin.trackmate.Logger;
import fiji.plugin.trackmate.Model;
import fiji.plugin.trackmate.Settings;
import fiji.plugin.trackmate.TrackMate;
import fiji.plugin.trackmate.detection.DogDetectorFactory;
import fiji.plugin.trackmate.features.FeatureFilter;

public class TrackMate_FRAP_Tracker{
	public boolean Debug=false;
	DebugVisualiser DebugVis=null;
	
	public double particleRadius=2;
	public double particleQuality=5;
	
	private void showDebug(ImagePlus _image,String _title,boolean _copy,Overlay _overlay){
		if (!Debug)
			return;
		if(DebugVis==null)
			DebugVis=new DebugVisualiser(3,10,10,2);
		DebugVis.addImage(_image, _title, _copy,_overlay);
		
	}
	
	
	void track(ImagePlus _originalImage,Roi _bleachRoi)throws Exception{
		ImagePlus originalImage32=_originalImage.duplicate();
		
		IJ.run(originalImage32, "Set Scale...", "distance=0");
		
		IJ.run(originalImage32, "32-bit", "");
		this.showDebug(originalImage32, "Original Image", true,new Overlay(_bleachRoi));
		
		//setup model
		Model trackMateModel= new Model();
		trackMateModel.setLogger((Debug)?Logger.IJ_LOGGER:Logger.VOID_LOGGER);//set logger
		
		//setup settings
		Settings trackMateSettings=new Settings();
		trackMateSettings.setFrom(originalImage32);
		//trackMateSettings.detectorFactory=new DogDetectorFactory();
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
		trackMateSettings.trackerFactory=
		
		
		System.out.println(trackMateSettings);
		
		
		
		//initialise trackMate and process
		TrackMate trackMate=new TrackMate(trackMateModel,trackMateSettings);
		if(!trackMate.checkInput())
			throw new Exception("TrackMate Input is incompatible");
		if(!trackMate.process())
			throw new Exception("TrackMate processing error");
		
	}
	
	/**
	 * for the test
	 * @param args
	 * @throws Exception
	 */
	public static void main(String[] args)throws Exception{
		new ImageJ();
		
		String tablePath="C:/tempDat/AFRAP CHX/26012016-AutoFRAP-Sec23-CHX/Analysis-20062016";
		String tableName="analysisSummary_Segment track quantify FRAP_step2.txt";
		String imageFileTag="FRAP.YFP";
		String roiFileTag="Bleach.Roi";
		int datasetIndex=6;
		
		TableModel table=new TableModel(new File(tablePath,tableName));
		File imageFile=table.getFile(datasetIndex, imageFileTag, "IMG");
		ImagePlus image=LSMprocessor.openLSM(imageFile);
		//ImagePlus image=IJ.openImage(imageFile.getAbsolutePath());
		
		File roiFile=table.getFile(datasetIndex, roiFileTag, "ROI");
		Roi bleachRoi=ROIManipulator2D.flsToRois(roiFile)[0];
		
		TrackMate_FRAP_Tracker tracker=new TrackMate_FRAP_Tracker();
		tracker.Debug=true;
		try{
			tracker.track(image,bleachRoi);
		}catch (Exception ex){
			Utils.generErrMsg("Exception raised by TrackMate FRAP tracker", ex);
		}
		
	}
}
