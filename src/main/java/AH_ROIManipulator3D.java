import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;


import mcib3d.geom.Object3D;
import mcib3d.geom.Objects3DPopulation;

import java.io.File;



/**
 * static methods for manipulating 3d ROIs. Uses 3d ImageJ suite (mcib3d) as a major dependency
 * @author Aliaksandr Halavatyi
 *
 */
public class AH_ROIManipulator3D {
	final static String fileExt=".zip";
	
	public static Objects3DPopulation flToRois(String _pth, String _fileNmNoExt){
		Objects3DPopulation r3pop=new Objects3DPopulation();
		r3pop.loadObjects( new File(_pth,_fileNmNoExt+fileExt).getAbsolutePath());
		return r3pop;
	}
	
	/**
	 * Based on mcib_plugins.tools.RoiManager3D_2.computeRois()
	 * @param _pth
	 * @param _fileNmNoExt
	 */
	public static Overlay flToOvl(String _pth, String _fileNmNoExt){
		Overlay ovl=new Overlay();
		Objects3DPopulation r3pop=flToRois(_pth, _fileNmNoExt);
		if (r3pop==null||r3pop.getNbObjects()<1) return ovl;

		//Object3D[] objs=r3pop.getObjectsArray();
		int nObj=r3pop.getNbObjects();//objs.length;
		
		int zmin=Integer.MAX_VALUE;
		int zmax=0;
		
		Object3D tempObj;
		int tempMin,tempMax;
		for (int i=0;i<nObj;i++){
			tempObj=r3pop.getObject(i);//objs[i];
			tempMin=tempObj.getZmin();
			if(tempMin<zmin)
				zmin=tempMin;
			tempMax=tempObj.getZmax();
			if(tempMax<zmax)
				zmax=tempMax;
		}
			
				
				
		return ovl;
	}
	
	
	public static void toisToFl(String _pth, String _fileNmNoExt,Objects3DPopulation _r3pop){
		_r3pop.saveObjects(new File(_pth,_fileNmNoExt+fileExt).getAbsolutePath());
		
	}
	
	
	
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = AH_TIFprocessor.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();

		// path to the test folder
		String pth="C:/tempDat/3DRoiTests";
		String inRoi3Fnm="testROIs3D";
		String inImgMaskFnm="test16mask.tif";

		ImagePlus imgMask=null;
		try{
			imgMask=AH_TIFprocessor.OpenTIF(new File(pth,inImgMaskFnm)); 
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		imgMask.show();
		IJ.resetMinAndMax(imgMask);
		
		Overlay ovl=flToOvl(pth, inRoi3Fnm);
		imgMask.setOverlay(ovl);
		
//		try{
//			SaveTIF(img,new File(pth,out_fnm));
//		}catch (Exception ex){
//			IJ.error("Can not save file");
//			return;
//		}
		
//		img.changes=false;
//		img.close();
		
//		try{
//			img=OpenTIF(new File(pth,out_fnm));
//		}catch (Exception ex){
//			IJ.error("Can not open new file");
//			return;
//		}
//		img.show();
	}
}
