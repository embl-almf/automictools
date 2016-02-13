package automic.onlinejobs;

import ij.ImagePlus;
import javafx.geometry.Point3D;
import mcib3d.geom.Object3D;
import mcib3d.geom.Objects3DPopulation;

public class Job_GetERESFRAP implements JobInterface{
	private ImagePlus inImg;
	
	Objects3DPopulation segPop=null; //population of segmented objects
	boolean[] filtInds;				 //flags for objects that pass filters
	int selInd;						 //index of the object selected for FRAP
	
	Point3D selPoint;
	
	
	
	/**
	 * calculation of 3d ERES position for bleaching in pixel coordinates
	 */
	public void runJob(){
		//segment ERES 3D
		//filter  ERES 3D by intensity
		//filter ERES 3D by position relative to XY borders
		//filter ERES 3D by being in focus
		//select random ERES from remaining structures
		//calculate focus point in 3D 
	}
	
	/**
	 * visualises results of image analysis
	 */
	public void visualise(){
		//convert objects to overlay: selected object yellow; remaining filtered - cyan; remaining unfiltered - red? 
		//put overlay to the input image
		//show input image
	}
	
	/**
	 * submits command to the microscope
	 */
	public void submitCommands(){
		
	}
	
	public void setInputImg(ImagePlus _img){
		inImg=_img;
	}
	
	public void set3DSegmentor(){
		
	}

}
