package eres_frap;

import java.io.File;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import process.cellseg.FRAPCellSegm;

public abstract class TestSec31CellSegmentation {
	
	
	public static void main(String[] args) throws Exception{

		// start ImageJ
		new ImageJ();


		// path to the test image
		String root_pth="Z:/halavaty/temp/ttt_201711218";
		String exp_name="tst2";
		int wnum=1;
		int pnum=1;

		
		String tag1="_W"+String.format("%04d", wnum);
		String tag2=tag1+"_P"+String.format("%04d", pnum);
		String in_pth=root_pth/*+"\\"+exp_name+"_DE"+tag1*/+"\\"+exp_name+"_DE"+tag2;
		String in_fnm=exp_name+"_DE_2"+tag2+"_T0001.lsm";
		ImagePlus img=null;
		
		System.out.println(in_pth);
		System.out.println(in_fnm);
		
		try{
			img=ImageOpenerWithBioformats.openImage(new File(in_pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		FRAPCellSegm.Debug=true;
		Roi[] cellRois=FRAPCellSegm.SegmCellsYfp_Stack(img, 1);
		Overlay o=ROIManipulator2D.roisToOverlay(cellRois);
		img.setOverlay(o);
		img.show();
	}
}
