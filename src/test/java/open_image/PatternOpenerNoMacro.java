package open_image;

import ij.ImagePlus;

import automic.utils.imagefiles.PatternOpenerWithBioformats;
import ij.ImageJ;

public abstract class PatternOpenerTempFile {
	
	
	
	//static String pathRegExp="C:\\tempDat\\STC1_project_(FV)\\emt--test--subset--fv\\raw_data\\Medium_119_3d_1dmedium_Ecad1568_Ncad488--W00015--P00001--Z00002--T00000--A568.tif";
	static String testPattern="X:/group/ALMFstuff/Aliaksandr/test_data/patternFormationTest/image--L0000--S00--U00--V00--J52--E02--O00--X03--Y00--T0000--Z<00-20>--C0<0-1>.ome.tif";
	

	public static void main(String[] args)throws Exception{
		
		
		new ImageJ();
		
		ImagePlus img=PatternOpenerWithBioformats.openImageTempFile(testPattern, false);
		
		System.out.println(img);
		img.show();
	}
}
