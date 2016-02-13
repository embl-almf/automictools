import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.plugin.filter.ThresholdToSelection;
import ij.process.ByteProcessor;
import mcib3d.geom.Object3D;
import mcib3d.geom.Objects3DPopulation;

import java.awt.Color;
import java.awt.Rectangle;
import java.io.File;

import ah.utils.TIFprocessor;



/**
 * static methods for manipulating 3d ROIs. Uses 3d ImageJ suite (mcib3d) as a major dependency
 * @author Aliaksandr Halavatyi
 *
 */
public class AH_ROIManipulator3D {
	final static String fileExt=".zip";
	
	public static Objects3DPopulation flToPopul(String _pth, String _fileNmNoExt){
		Objects3DPopulation r3pop=new Objects3DPopulation();
		r3pop.loadObjects( new File(_pth,_fileNmNoExt+fileExt).getAbsolutePath());
		return r3pop;
	}
	
	/**
	 * Based on mcib_plugins.tools.RoiManager3D_2.computeRois()
	 * @param _pth
	 * @param _fileNmNoExt
	 */
	public static Overlay populToOvl(Objects3DPopulation _r3pop, int [] _selInd, Color _col/*, int _width, int _height*/){
		Overlay ovl=new Overlay();
		if (_r3pop==null||_r3pop.getNbObjects()<1) return ovl;

		//Object3D[] objs=r3pop.getObjectsArray();
		int nObj=_r3pop.getNbObjects();//objs.length;
		
		int zmin,zmax;
		
		Object3D tempObj;
		Roi tempRoi=null;
		for (int i=0;i<nObj;i++){
			tempObj=_r3pop.getObject(i);//objs[i];
			zmin=tempObj.getZmin();
			zmax=tempObj.getZmax();
			for (int z=zmin;z<=zmax;z++){
				tempRoi=createRoi(tempObj,z);//tempObj.createRoi(z+1);
				tempRoi.setPosition(0, z+1, 0);
				tempRoi.setPosition(z+1);
				tempRoi.setColor(_col);
				ovl.add(tempRoi);
			}
		}
			
				
				
		return ovl;
	}
	
	/**
	 * copied from Object3DVoxels and modified. Code in mcib seems to be outdated for this function
	 * @param z
	 * @return
	 */
    public static Roi createRoi(Object3D _obj,int _z) {
        // IJ.write("create roi " + z);
        int sx =_obj.getXmax()+1;// _obj.getXmax() - _obj.getXmin() + 1;
        int sy =_obj.getYmax()+1;//  _obj.getYmax() -_obj.getYmin() + 1;
        ByteProcessor mask = new ByteProcessor(sx, sy);
        // object black on white
        //mask.invert();
        _obj.draw(mask, _z, 255);
        if (mask.getStatistics().max<2) return null;
        mask.setThreshold(1, 255, mask.getLutUpdateMode());
        ImagePlus maskPlus = new ImagePlus("mask " + _z, mask);
        //maskPlus.show();
        //IJ.run("Create Selection");
       
        ThresholdToSelection tts = new ThresholdToSelection();
        tts.setup("", maskPlus);
        tts.run(mask);
        //maskPlus.updateAndDraw();
        // IJ.write("sel=" + maskPlus.getRoi());
        //maskPlus.hide();
        Roi roi = maskPlus.getRoi();
        //Rectangle rect = roi.getBounds();
        //rect.x += _obj.getXmin();
        //rect.y += _obj.getYmin();
        
        
        
        
        
        return roi;
    }
	
	
	
	
	public static void RoisToFl(String _pth, String _fileNmNoExt,Objects3DPopulation _r3pop){
		_r3pop.saveObjects(new File(_pth,_fileNmNoExt+fileExt).getAbsolutePath());
		
	}
	
	
	
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = TIFprocessor.class;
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
			imgMask=TIFprocessor.OpenTIF(new File(pth,inImgMaskFnm)); 
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		imgMask.show();
		
		
		System.out.println(imgMask.getNChannels());
		System.out.println(imgMask.getNSlices());
		System.out.println(imgMask.getNFrames());
		
		IJ.resetMinAndMax(imgMask);
		
		Overlay ovl=populToOvl(flToPopul(pth, inRoi3Fnm),null,Color.WHITE/*, imgMask.getWidth(),imgMask.getHeight()*/);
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
