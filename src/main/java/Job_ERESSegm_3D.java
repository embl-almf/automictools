import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.ImageCanvas;
import ij.gui.ImageWindow;
import ij.gui.Roi;
import ij.plugin.Duplicator;
import ij.plugin.PlugIn;
import ij.plugin.RoiEnlarger;
import ij.plugin.filter.ParticleAnalyzer;
import ij.plugin.frame.RoiManager;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import mcib3d.geom.Object3D;
import mcib3d.image3d.ImageByte;
import mcib3d.image3d.ImageFloat;
import mcib3d.image3d.ImageHandler;
import mcib3d.image3d.ImageInt;
import mcib3d.image3d.Segment3DSpots;
import mcib3d.image3d.processing.FastFilters3D;
import mcib3d.utils.ThreadUtil;
import mcib_plugins.tools.RoiManager3D_2;

import java.awt.Point;
import java.io.File;
import java.lang.Exception;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

import org.apache.commons.io.FileUtils;

import ah.utils.LSMprocessor;
import automic.table.AutoMicTableModel;


public class Job_ERESSegm_3D implements PlugIn {
	private static boolean Debug=false;
	private static int visInd=0;
	static int w=0,h=0;
	
	private static float sm_xy=1.0f;			//median filter to remove noise
	private static float sm_z=1.0f;

	private static float sm_back_xy=10.0f;		//median filter to create background
	private static float sm_back_z=4.0f;
	
	private static float lmax_xy=3.0f;									//local maximum filter to create seeds
	private static float lmax_z=2.0f;
	
	private static int seedThr=50;
	private static int vMin=10;
	private static int vMax=1000;
	
	private static int _maxRad=10;
	private static double _sd=1.285;
	
	
	@Override
	public void run(String arg){
		ImagePlus im=IJ.getImage();
		//RoiManager rm=RoiManager.getInstance();
		//Roi [] oRois=null;
		//if (rm!=null){
		//	oRois=rm.getRoisAsArray();
		//}

		
		//Roi[] ERES_rois=null;
		try{
			SetParams(1,1,10.0,4.0,3.0,2.0);
			Seg3D(im);
			//ERES_rois=SegFiltERES(im,2);
		}
		catch (Exception ex){
			String msg=ex.getMessage();
			if(msg==null)
				msg="null";
			IJ.error("ERES segmentation: exception raised", msg);
		}
		
//		rm=AH_ROIManipulator.getEmptyRm();
//		if (ERES_rois==null){
//			IJ.showMessage("No ERES were found");
//		}
//		else{
//			int nr=ERES_rois.length;
//			for (int i=0;i<nr;i++){
//				ERES_rois[i].setName("ERES "+ (i+1));
//				rm.addRoi(ERES_rois[i]);
//			}
//		}
//		if (oRois!=null)
//			for (int i=0;i<oRois.length;i++)
//				rm.addRoi(oRois[i]);
//		int zpos=ERES_rois[0].getPosition();
//		im.setZ(zpos);
//				
	}
	
	
	public static void SetParams(double _smXY,double _smZ, double _backXY, double _backZ, double _maxXY,double _maxZ){
		sm_xy=(float)_smXY;
		sm_z=(float)_smZ;
		
		sm_back_xy=(float)_backXY;
		sm_back_z=(float)_backZ;
		
		lmax_xy=(float)_maxXY;
		lmax_z=(float)_maxZ;
	}
	
//	protected void setSegLocalMean(Segment3DSpots _seg, double _r0,double _r1, double _r2, double _weigth){
//		_seg.setMethodLocal(Segment3DSpots.LOCAL_MEAN);
//		_seg.setRadiusLocalMean((float)_r0, (float)_r1, (float)_r2, _weigth);
//	}
//	
//	protected void setSegLocGaus(Segment3DSpots _seg, int _maxRad,double _sd){
//		_seg.setMethodLocal(Segment3DSpots.LOCAL_GAUSS);
//        _seg.setGaussPc(_sd);
//        _seg.setGaussMaxr(_maxRad);
//	}
	
	protected static void ShowDebug(ImagePlus _img){
		final int zoomIter=3;
		int inX=10;
		int inY=10;
		int windPerCol=2;
		
		ImageWindow wind=null;
		
		ImageCanvas canv=null;
		
		_img.resetDisplayRange();
		if (_img.getWindow()==null){
			_img.show();
		}else{
			//_img.updateAndRepaintWindow();
		}
		
		for(int i=0;i<zoomIter;i++)
			IJ.run(_img,"In [+]", "");
		_img.updateAndRepaintWindow();
		wind=_img.getWindow();
		wind.setLocation(inX+(visInd / windPerCol)*w,inY+(visInd % windPerCol)*h);
		
		
		if(visInd==0){
			w=wind.getWidth();
			h=wind.getHeight();
			
		}
		

		visInd++;
	}
	
	public static ArrayList<Object3D> Seg3D(ImagePlus _img) throws Exception{
		int ncpu=ThreadUtil.getNbCpus();
		
		int ndim=_img.getNDimensions();
		if (ndim!=3) throw new Exception("Job_ERESSegm_3D.Seg3D:wrong dimensions of input image");
		int nZ=_img.getNSlices();
		if (nZ<2) throw new Exception("Job_ERESSegm_3D.Seg3D:wrong dimensions of input image");
		ShowDebug(_img);
		ImageFloat HandOrig=new ImageByte(_img).convertToFloat(true);
		ImageFloat HandSmooth=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.MEDIAN, sm_xy,sm_xy, sm_z, ncpu,false);//.filterIntImage(HandOrig, FastFilters3D.MEDIAN, sm_xy, sm_z, ncpu,false);
		ImagePlus imgSmooth=HandSmooth.getImagePlus();
		ShowDebug(imgSmooth);
		ImageFloat HandBack=FastFilters3D.filterFloatImage(HandOrig, FastFilters3D.MEDIAN, sm_back_xy,sm_back_xy, sm_back_z, ncpu,false);//.filterIntImage(HandOrig, FastFilters3D.MEDIAN, sm_xy, sm_z, ncpu,false);
		ShowDebug(HandBack.getImagePlus());
		ImageFloat HandClean=(ImageFloat)HandSmooth.addImage(HandBack, 1, -1);
		ShowDebug(HandClean.getImagePlus());
		
		ImageFloat HandSeed=FastFilters3D.filterFloatImage(HandClean,FastFilters3D.MAXLOCAL,lmax_xy,lmax_xy,lmax_z,ncpu,false);
		ShowDebug(HandSeed.getImagePlus());
		//segmentation
		
		Segment3DSpots SegSpots=new Segment3DSpots(HandClean,HandSeed);
		SegSpots.show=false;//Debug;
		SegSpots.setSeedsThreshold(seedThr);
		SegSpots.setLocalThreshold(0);// check want this parameter means exactly
		SegSpots.setWatershed(true);
		SegSpots.setVolumeMin(vMin);
		SegSpots.setVolumeMax(vMax);
		
		SegSpots.setMethodLocal(Segment3DSpots.LOCAL_GAUSS);
		SegSpots.setGaussPc(_sd);
		SegSpots.setGaussMaxr(_maxRad);
		
		SegSpots.segmentAll();
		
		 ArrayList<Object3D> Objects = SegSpots.getObjects();
		
		IJ.log("Number of segmented spots is "+ Objects.size());
		
		ImagePlus segImg=new ImagePlus("Segmentation results", SegSpots.getLabelImage().getImageStack());
		ShowDebug(segImg);
		
		 RoiManager3D_2 roimanager = new RoiManager3D_2();
         //roimanager.addObjects3D(Objects);
		 roimanager.setVisible(false);
         
		 for (Object3D obj:Objects)
			 roimanager.addObject3D(obj);

		 roimanager.setVisible(true);
		 return Objects;
	}
	
	public static void Measure_3D(){
		
	}
	

	
	
	
	public static void testFile(File _Fl){
		ImagePlus img=null;
		try{
			img=LSMprocessor.OpenLSM(_Fl,true,false);
		}catch (Exception ex){
			IJ.error("Can not open test image");
			return;
		}
			img.show();
			Debug=true;
	}	

	public static void testFilePath(){
		// path to the test image
		String in_pth="C:\\Halavatyi_Work\\temp_data\\Afrap";
		String in_fnm="gr1_TR1_1_W0001_P0024_T0001.lsm";
		testFile(new File (in_pth,in_fnm));
	}
	
	public static void testFileName()throws Exception{
		File targFl=null;
		String[] extensions = {"lsm"};
		//final String dirPth="D:/tempDat/2colExp/22122015-AutoFRAP-2col-control";
		final String dirPth="C:/tempDat/2colExp/Jan-Feb2016/22012016-AutoFRAP-2col-siRNA";
		String imFnm="gr1_TR1_1_W0001_P0133_T0001.lsm";
		
		Collection<File> files = FileUtils.listFiles(new File(dirPth), extensions,true);
		for (Iterator<File> iterator = files.iterator(); iterator.hasNext();) {
            File fl = (File) iterator.next();
            if (fl.getName().equals(imFnm)){
            	targFl=fl;
            	break;
            }
        }
		
		if(targFl==null)
			IJ.log("TestFile is not found");
		else
			testFile(targFl);
	}
	
	public static void testMicTable()throws Exception{
		
		final String tblAPth="C:/tempDat/2colExp/22122015-AutoFRAP-2col-siRNA/Analysis Dec2015/summary_gr1_mov_HZRois.txt";
		final String imgTag="HZ.YFP";
		final String fileNm="gr1_TR1_1_W0001_P0001_T0001.lsm";
		
		AutoMicTableModel tbl=new AutoMicTableModel(new File(tblAPth));
		final int dind=tbl.getDIndByFnm(fileNm, imgTag, "IMG");
		testFile(tbl.getFile(dind, imgTag, "IMG"));
	}
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args)throws Exception{
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = Job_ERESSegm_3D.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		
		//if (DEBUG)
		//	ImageWindow.setNextLocation((int)Toolkit.getDefaultToolkit().getScreenSize().getWidth()-600,120);
		
//		testFilePath();
		testFileName();
//		testMicTable();
		
		Debug=true;
		IJ.runPlugIn(clazz.getName(), "no dialog");
	}

}
