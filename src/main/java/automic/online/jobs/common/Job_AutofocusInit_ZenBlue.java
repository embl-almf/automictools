package automic.online.jobs.common;

import java.io.File;
import java.util.concurrent.TimeUnit;

import automic.geom.Point3D;
import automic.online.jobs.Job_Default;
import automic.online.microscope.ZeissLSM800;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Line;
import ij.gui.Overlay;
import ij.gui.ProfilePlot;
import ij.gui.Roi;
import imagescience.transform.Turn;
import imagescience.image.Image;

public class Job_AutofocusInit_ZenBlue  extends Job_Default{
	//private static final Roi nullRoi=null;
	private ImagePlus img=null;
	int maxind=-1;
	Boolean isLineScan=null;
	
	@Override
	protected void cleanIterOutput(){
		img=null;
		isLineScan=null;
	}
	
	@Override
	protected void preProcessOnline()throws Exception{
		super.clearSharedData();
		currentTable.cleanRecord(curDInd);
		//change the root path of the table to experiment folder
		currentTable.setRootPath(newImgFile.getParentFile().getParent());
		//
		currentTable.setFileAbsolutePath(newImgFile, curDInd, imgColumnNm, "IMG");
		
		String Exper_nm=newImgFile.getName();
		Exper_nm=Exper_nm.substring(0, Exper_nm.indexOf(fileTag));
		this.setSharedValue("Experiment Name", Exper_nm);
		TimeUnit.MILLISECONDS.sleep(1000);
		img=ImageOpenerWithBioformats.openImage(newImgFile);
		isLineScan=(img.getWidth()==1)||(img.getHeight()==1);
	}
	
	@Override
	protected void preProcessOffline()throws Exception{
		//img=ImageOpenerWithBioformats.openImage(currentTable.getFile(curDInd, imgColumnNm, "IMG"));
		img=ImageOpenerWithBioformats.openImage(newImgFile);
	}
	
	
	@Override
	protected boolean runProcessing()throws Exception{
		//find focus and send to the microscope macro
		//img.setRoi(0,0,img.getWidth(), img.getHeight());
		//double [] vals=new ProfilePlot(img,true).getProfile();
		//img.setRoi((Roi)null);
		//int npoints=vals.length;

		/*
		double maxv=0;
		maxind=-1;
		
		ImageStack stack=img.getStack();
		int nSlices=stack.getSize();
		
		double currentValue;
		for (int i=0;i<nSlices;i++){
			currentValue=stack.getProcessor(i+1).getStatistics().mean;
			if (currentValue>maxv){
				maxind=i;
				maxv=currentValue;
			}
		}
		
		//ln=new Line(0,maxind,img.getWidth(),maxind);
		//ln.setStrokeColor(Color.ORANGE);
		*/
		
		
		//find focus and send to the microscope macro
		img.setRoi(0,0,img.getWidth(), img.getHeight());
		double [] vals=new ProfilePlot(img,true).getProfile();
		img.setRoi((Roi)null);
		int npoints=vals.length;
		double maxv=0;
		maxind=-1;
		for (int i=0;i<npoints;i++){
			if (vals[i]>maxv){
				maxind=i;
				maxv=vals[i];
			}
		}

		return true;
		
	}
	
	@Override
	protected Overlay createOverlay(){
		Overlay o=new Overlay();
		
		//if(isLineScan&&(maxind>0))
		if(maxind>0)
			o.add(new Line(0, maxind, img.getWidth()-1, maxind));
		return o;
	}
	
	@Override 
	public void visualise(int _xvis, int _yvis){
		this.visualiseImg(img, getOverlay(), _xvis, _yvis);
		/*
		if (isLineScan) {
			ImagePlus transformedImage=new Turn().run(Image.wrap(img), 0, 0, 1).imageplus();//img.duplicate();
			IJ.run(transformedImage, "TransformJ Turn", "z-angle=0 y-angle=0 x-angle=90");
			this.visualiseImg(transformedImage, getOverlay(), _xvis, _yvis);
		}else{
			this.visualiseImg(img, getOverlay(), _xvis, _yvis);
			if (maxind>0)
				img.setSlice(maxind);

		}
		*/
	}
	
	
	@Override
	public void  postProcessSuccess()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", new Point3D(null,null,(double)maxind));
		Roi[] rs=getOverlay().toArray();
		if (!ROIManipulator2D.isEmptyRoiArr(rs))
			saveRoisForImage(newImgFile,rs);
	}

	@Override
	public void  postProcessOffline()throws Exception{
		ZeissLSM800.submitJobPixels(newImgFile, "spindle-LZ", new Point3D(null,null,(double)maxind));
		Roi[] rs=getOverlay().toArray();
		if (!ROIManipulator2D.isEmptyRoiArr(rs))
			saveRoisForImage(newImgFile,rs);
	}

	
	/**
	 * offline debugging
	 * @param args unsused
	 */
	public static void main(String[] args)throws Exception{
		// start ImageJ
		new ImageJ();
		
		Job_AutofocusInit_ZenBlue testJob=new Job_AutofocusInit_ZenBlue();
		testJob.initialise(null, "AFocus", false);
		testJob.testImageFile(new File("X:\\group\\Aliaksandr\\test-Tobias-auto-20200724\\20200724-150541\\AF\\AF--W0000--P0001-T0001.czi"));
		//testJob.testJobMicTable(0, tblPth, tblFnm);
	}
	
}
