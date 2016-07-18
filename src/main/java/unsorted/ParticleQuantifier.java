package unsorted;
import java.io.File;

import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.plugin.RoiEnlarger;
import ij.plugin.ZProjector;
import ij.plugin.frame.RoiManager;

/**
 * Particle quantification tools 
 * @author Aliaksandr Halavatyi
 *
 */



public class ParticleQuantifier{
	private double dil1;
	private double dil2;
	
	
	public ParticleQuantifier(double _dil1,double _dil2){
		this.dil1=_dil1;
		this.dil2=_dil2;
	}
	
	public ParticleQuantifier(){
		this(-1,-1);
	}
	
	public double MeasurePart(ImageProcessor _ip,Roi _pRoi, ShapeRoi _allRoi, ShapeRoi _cRoi)throws Exception{
		if (_pRoi==null)
			throw new Exception("ParticleQuantifier.MeasurePart: particle is not defined");

		if ((dil1>0)&&(dil2>0)){//calculate with subtracting cyto signal
			ShapeRoi pr1=new ShapeRoi(RoiEnlarger.enlarge(_pRoi, dil1));
			ShapeRoi pr2=new ShapeRoi(RoiEnlarger.enlarge(_pRoi, dil2));

			if (_cRoi!=null){
				pr1.and(_cRoi);
				pr2.and(_cRoi);
			}
			
			if (_allRoi!=null){
				ShapeRoi aRoi=(ShapeRoi)_allRoi.clone();
				aRoi.not(new ShapeRoi(_pRoi));
				pr1.not(aRoi);
				pr2.not(aRoi);
			}
			
			ImageStatistics stat;
			double It1,It2, A1,A2;
			_ip.setRoi(pr1);
			stat=_ip.getStatistics();
			A1=stat.area;
			It1=stat.mean*A1;
		
			_ip.setRoi(pr2);
			stat=_ip.getStatistics();
			A2=stat.area;
			It2=stat.mean*A2;
		
			return It1-(It2-It1)/(A2-A1)*A1;
		}else{//calculate without subtracting cyto signal
			_ip.setRoi(_pRoi);
			return _ip.getStatistics().mean;
		}
	}
	
	public double [] MeasureMultPart(ImageProcessor _ip,Roi [] _pRois, ShapeRoi _allRoi, ShapeRoi _cRoi)throws Exception{
		if (_pRois==null)
			throw new Exception("ParticleQuantifier.MeasureMultPart: particles are not defined");
		int ndat=_pRois.length;
		double [] res=new double[ndat];
		for(int i=0;i<ndat;i++)
			res[i]=MeasurePart(_ip, _pRois[i], _allRoi, _cRoi);
		return res;
	}
	
	public double [] MeasureStackFixed(ImagePlus _img, Roi _pRoi, ShapeRoi _allRoi, ShapeRoi _cRoi)throws Exception{
		if(_img.getNDimensions()!=3)
			throw new Exception("ParticleQuantifier.MeasureStackFixed: image is not a stack");
		ImageStack stk=_img.getStack();
		int np=stk.getSize();
		double[] res=new double[np];
		for (int i=0;i<np;i++){
			res[i]=this.MeasurePart(stk.getProcessor(i+1),_pRoi,_allRoi,_cRoi);
		}
		return res;
	}

	
	public double [] MeasureStackArr(ImagePlus _img, Roi[] _pRois, ShapeRoi _allRoi, ShapeRoi _cRoi)throws Exception{
		if(_img.getNDimensions()!=3)
			throw new Exception("ParticleQuantifier.MeasureStackArr: image is not a stack");
		ImageStack stk=_img.getStack();
		int np=stk.getSize();
		if(_pRois.length!=np)
			throw new Exception("ParticleQuantifier.MeasureStackArr: array dimensions do not agree");
		double[] res=new double[np];
		for (int i=0;i<np;i++){
			res[i]=this.MeasurePart(stk.getProcessor(i+1),_pRois[i],_allRoi,_cRoi);
		}
	
		return res;
	}

	public double [] MeasureStackMov(ImagePlus _img, Roi[] _pRois,Roi _refRoi, ShapeRoi _allRoi, ShapeRoi _cRoi)throws Exception{
		if(_img.getNDimensions()!=3)
			throw new Exception("ParticleQuantifier.MeasureStackMov: image is not a stack");
		ImageStack stk=_img.getStack();
		int np=stk.getSize();
		double[] res=new double[np];
		ImageProcessor pr=stk.getProcessor(1);
		pr.setRoi(_refRoi);
		ImageStatistics stat=pr.getStatistics();
		double xRefCent=stat.xCentroid;
		double yRefCent=stat.yCentroid;
		double xRoiCent,yRoiCent;
		Roi testR;
		Overlay testO=new Overlay();
		for (int i=0;i<np;i++){
			testO.clear();
			pr=stk.getProcessor(i+1);
			if (_pRois[i]==null){
				res[i]=Double.NaN;
			}else{
				pr.setRoi(_pRois[i]);
				stat=pr.getStatistics();
				xRoiCent=stat.xCentroid;
				yRoiCent=stat.yCentroid;
				testR=(Roi)_refRoi.clone();
				testO.add(testR);
				testO.translate(xRoiCent-xRefCent, yRoiCent-yRefCent);
				res[i]=this.MeasurePart(pr,testR,_allRoi,_cRoi);
			}
		}
		
		
		
		return res;
	}

	
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = ERES_SteadyState_Analyzer.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		

		// path to the test image
		String im_pth="C:\\Halavatyi_Work\\temp_data\\steady_state_test\\";
		String im_fnm="st5_multpos_AQ_W0007_P0001_T0001.lsm";
		String cellr_pth="C:\\Halavatyi_Work\\temp_data\\steady_state_test\\";
		String cellr_fnm="rois";
		String sr_pth="C:\\Halavatyi_Work\\temp_data\\steady_state_test\\";
		String sr_fnm="srois";
		
		ImagePlus img=null;
		try{
			img=ImageOpenerWithBioformats.openImage(new File(im_pth,im_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		img.show();
		
		ZProjector zProj=new ZProjector(img);
		zProj.setMethod(ZProjector.MAX_METHOD);
		zProj.doProjection();
		ImagePlus projImg=zProj.getProjection();
		projImg.show();
		
		Roi [] rs=null;
		try{
			rs=ROIManipulator2D.flsToRois(cellr_pth, cellr_fnm);
		}catch (Exception ex){
			Utils.generateErrorMessage("ParticleQuantifier.main", ex);
			return;
		}
		
		Roi cell_roi=rs[0];
		cell_roi.setName("Cell");
		
		Roi [] spot_rs=null;
		try{
			spot_rs=ROIManipulator2D.flsToRois(sr_pth, sr_fnm);
		}catch (Exception ex){
			Utils.generateErrorMessage("ParticleQuantifier.main", ex);
			return;
		}
		
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		for (int i=0;i<spot_rs.length;i++){
			spot_rs[i].setName("Spot"+(i+1));
			rm.addRoi(spot_rs[i]);
		}
		for (int i=0;i<rs.length;i++){
			rm.addRoi(rs[i]);
		}
		double[] res=null;
		ParticleQuantifier pq=new ParticleQuantifier(1,3);
		try{
			Roi allRoi=ROIManipulator2D.RoiUnion(spot_rs);
			res=pq.MeasureMultPart(projImg.getProcessor(),spot_rs,new ShapeRoi(allRoi), new ShapeRoi(cell_roi));
		}catch (Exception ex){
			IJ.error("Exception raised when running quantification procedure");
			return;
		}
		for(int i=0;i<res.length;i++)
			IJ.log(""+(i+1)+"    "+res[i]);
	}
}
