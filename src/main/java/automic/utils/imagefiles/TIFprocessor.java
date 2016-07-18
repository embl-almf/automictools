package automic.utils.imagefiles;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;

import java.lang.Exception;
import java.io.File;

public class TIFprocessor {
	
	public TIFprocessor(){}
	
	/**
	 *  Opens the image and returns corresponding ImagePlus.
	 *	Expects that file path corresponds to the full path to only one image
	 *  if '_withRois' is True, puts associated Rois to the Roi list. Opens new RoiManeger if necessary, clears it before adding ROIs
	 */
	private static ImagePlus OpenTIF(File _fl,String _absPth)throws Exception{
		if (!_fl.isFile())
			throw new Exception("AH_TIFprocessor.OpenTIF: file is not found");
		if (!_absPth.substring(_absPth.lastIndexOf(".")).equals(".tif"))
			throw new Exception("AH_TIFprocessor.OpenTIF: file is not TIF");

		ImagePlus img=IJ.openImage(_absPth);
		if (img==null)
			throw new Exception("AH_TIFprocessor.OpenTIF: image is not opened");
		return img;
	}
	
	public static ImagePlus OpenTIF(File _fl)throws Exception{
		return OpenTIF(_fl,_fl.getAbsolutePath());
	}
	
	
	public static ImagePlus OpenTIF(String _absPth)throws Exception{
		return OpenTIF(new File(_absPth),_absPth);
	}
	
	private static void SaveTIF(ImagePlus _img,File _fl,String _absPth,boolean _overWrite)throws Exception{
		if(!_overWrite)
			if (_fl.exists())
				throw new Exception("AH_TIFprocessor.SaveTIF: file already exists, saving vill be aborted");
		if (!_absPth.substring(_absPth.lastIndexOf(".")).equals(".tif"))
			throw new Exception("AH_TIFprocessor.SaveTIF: file is not TIF");
		if (!_fl.getParentFile().isDirectory())
			throw new Exception("AH_TIFprocessor.SaveTIF: dedicated directory does not exist");
		IJ.saveAs(_img, "TIFF", _absPth);
	}

	public static void SaveTIF(ImagePlus _img,File _fl,boolean _overWrite)throws Exception{
		SaveTIF(_img,_fl,_fl.getAbsolutePath(),_overWrite);
	}
	
	public static void SaveTIF(ImagePlus _img,String _absPth,boolean _overWrite)throws Exception{
		SaveTIF(_img,new File(_absPth),_absPth,_overWrite);
	}

	
	public static void SaveTIF(ImagePlus _img,File _fl)throws Exception{
		SaveTIF(_img,_fl,_fl.getAbsolutePath(),false);
	}
	
	public static void SaveTIF(ImagePlus _img,String _absPth)throws Exception{
		SaveTIF(_img,new File(_absPth),_absPth,false);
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
		Class<?> clazz = TIFprocessor.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();

		// path to the test image
		String pth="C:\\Halavatyi_Work\\temp_data\\Test_open_save\\";
		String in_fnm="st3_multipos_AQ_W0008_P0026_T0001.lsm";
		String out_fnm=in_fnm.replaceAll(".lsm", ".tif");
		out_fnm=out_fnm.replaceFirst("AQ", "TR1");
		
		ImagePlus img=null;
		try{
			img=ImageOpenerWithBioformats.openImage(new File(pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Can not open test file");
			return;
		}
		img.show();
		
		try{
			SaveTIF(img,new File(pth,out_fnm));
		}catch (Exception ex){
			IJ.error("Can not save file");
			return;
		}
		
		img.changes=false;
		img.close();
		
		try{
			img=OpenTIF(new File(pth,out_fnm));
		}catch (Exception ex){
			IJ.error("Can not open new file");
			return;
		}
		img.show();
	}
	
	
}
