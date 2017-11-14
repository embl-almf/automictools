package automic.utils.imagefiles;

import ij.IJ;
import ij.ImagePlus;

//import loci.plugins.BF;
//import loci.plugins.in.ImporterOptions;

import java.lang.Exception;

public class PatternOpenerWithBioformats {
	
	public PatternOpenerWithBioformats(){}
	
	public static ImagePlus openImage(String _filePathPattern,boolean _autoscale)throws Exception{
		//TODO: check if pattern is valid
		//if (!_fl.isFile())
		//	throw new Exception("GroupOpenerWithBioformats.openImage: file is not found");

		ImagePlus img=null;
//		ImporterOptions options = new ImporterOptions();
//		options.setAutoscale(_autoscale);
//		options.setId(_filePathPattern);
//		options.setGroupFiles(true);
//
//		img=BF.openImagePlus(options)[0];
		
		IJ.run("Bio-Formats",String.format("%s color_mode=Default group_files view=Hyperstack stack_order=XYCZT contains=[] name=%s",_autoscale?"autoscale":"",_filePathPattern));
		img=IJ.getImage();
		
		return img;		
	}
	
	
	public static ImagePlus openImage(String _fpth)throws Exception{
		return openImage(_fpth,false);
	}
}
