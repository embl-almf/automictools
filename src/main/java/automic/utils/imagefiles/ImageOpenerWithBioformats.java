package automic.utils.imagefiles;

import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.frame.RoiManager;
import loci.plugins.BF;
import loci.plugins.util.ROIHandler;
import loci.formats.ImageReader;
import loci.formats.MetadataTools;
import loci.formats.meta.IMetadata;

import loci.plugins.in.ImporterOptions;

import java.lang.Exception;

import automic.utils.Utils;

import java.io.File;

public class ImageOpenerWithBioformats {
	private static RoiManager rMan;
	
	public ImageOpenerWithBioformats(){}
	
	private static ImagePlus[] openImageSeries(String _fpth,File _fl,boolean _withRois,boolean _autoscale)throws Exception{
		if (!_fl.isFile())
			throw new Exception("ImageOpenerWithBioformats.openImageSeries: file is not found");

		ImagePlus [] imgs=null;
		ImporterOptions options = new ImporterOptions();
		options.setAutoscale(_autoscale);
		options.setId(_fpth);
		options.setOpenAllSeries(true);

		imgs=BF.openImagePlus(options);
			
		if (_withRois){
			rMan=RoiManager.getInstance();
			if (rMan!=null)
				rMan.runCommand("Reset");
			else
				rMan=new RoiManager();
			ImageReader reader = new ImageReader();
			IMetadata omeMeta = MetadataTools.createOMEXMLMetadata();
			reader.setMetadataStore(omeMeta);
			try{
				reader.setId(_fpth);
			}catch (Exception e){
				reader.close();
				throw new Exception();
			}

			ROIHandler.openROIs(omeMeta, imgs);
			reader.close();
		}
		
		return imgs;		
	}
	
	public static ImagePlus[] openImageSeries(File _fl,boolean _withRois,boolean _autoscale)throws Exception{
		return openImageSeries(_fl.getAbsolutePath(),_fl,_withRois,_autoscale);
	}
	
	public static ImagePlus[] openImageSeries(String _fpth,boolean _withRois,boolean _autoscale)throws Exception{
		return openImageSeries(_fpth,new File(_fpth),_withRois,_autoscale);
	}
	
	public static ImagePlus[] openImageSeries(File _fl)throws Exception{
		return openImageSeries(_fl,false,false);
	}
	
	public static ImagePlus[] openImageSeries(String _fpth)throws Exception{
		return openImageSeries(_fpth,false,false);
	}
	
	/**
	 *  Opens the image and returns corresponding ImagePlus.
	 *	Expects that file path corresponds to the full path to only one image
	 *  if '_withRois' is True, puts associated Rois to the Roi list. Opens new RoiManeger if necessary, clears it before adding ROIs
	 */
	private static ImagePlus openImage(String _fpth,File _fl,boolean _withRois,boolean _autoscale)throws Exception{
		ImagePlus[] imageSeries= openImageSeries(_fpth, _fl, _withRois, _autoscale);
		if (imageSeries==null)return null;
		if(imageSeries.length>1)
			Utils.generateWarningMessage("Only first image from multi-image file will be opened");
		return imageSeries[0];
	}
	
	public static ImagePlus openImage(File _fl,boolean _withRois,boolean _autoscale)throws Exception{
		return openImage(_fl.getAbsolutePath(),_fl,_withRois,_autoscale);
	}
	
	
	public static ImagePlus openImage(String _fpth,boolean _withRois,boolean _autoscale)throws Exception{
		return openImage(_fpth,new File(_fpth),_withRois,_autoscale);
	}
	
	public static ImagePlus openImage(File _fl)throws Exception{
		return openImage(_fl,false,false);
	}
	
	public static ImagePlus openImage(String _fpth)throws Exception{
		return openImage(_fpth,false,false);
	}

	public static Roi [] getImageRois(String _apth)throws Exception{
		ImagePlus img=openImage(_apth,true,false);
		img.changes=false;
		img.close();
		return rMan.getRoisAsArray();
	}
	
	
	public static void getTimeTags(String _fpth,double [] _ttags)throws Exception{
		/**
		 * 	prefills created array if image exists and if size of array matches number of timesteps for the image
		 *  throws exception, if something fails
		 *	if array is not specified, throws an exception
		 */
		
		if (_ttags==null) throw new Exception();
		
		ImageReader reader = new ImageReader();
		IMetadata omeMeta = MetadataTools.createOMEXMLMetadata();
		reader.setMetadataStore(omeMeta);
		try{
			reader.setId(_fpth);
		}catch (Exception e){
			reader.close();
			throw new Exception();
		}
		
		int n_tpoints=omeMeta.getPixelsSizeT(0).getValue();
		if (_ttags.length!=n_tpoints){
			reader.close();
			throw new Exception();
		}
		
		if (n_tpoints==1){
			_ttags[0]=0;
			reader.close();
			return;
		}
		for (int m=0; m<n_tpoints; m++)
			_ttags[m]=omeMeta.getPlaneDeltaT(0,reader.getIndex(0,0,m)).value().doubleValue();
		reader.close();
		return;
	}
}
