package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.gui.Plot;
import ij.gui.Roi;
import ij.gui.TextRoi;

import ij.io.OpenDialog;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public class OpenAndPlotFRAP implements PlugIn {

//	private static boolean DEBUG=false;
	
	private static String imPth;
	private static String imFnm;

	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		
		if (!arg.equals("no dialog")){//initialise with dialog
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose FRAP  image LSM file", null);
			imPth=dlo.getDirectory();
			imFnm=dlo.getFileName();
		}
		
		//perform quantifications
		try{
			visualise(new File(imPth,imFnm));
		}catch (Exception ex){
			Utils.generateErrorMessage("", ex);
		}
		IJ.log("Plugin finished");
	}
	
	private static void visualise(File _imFl) throws Exception{//expects that all initialisations are done
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		ParticleQuantifier Pq=new ParticleQuantifier();
		
		if (!_imFl.isFile())throw new Exception("Input file does not exists");
		
		ImagePlus img=ImageOpenerWithBioformats.openImage(_imFl, true, false);
		img.show();
		Roi bRoi=rm.getRoi(0);
		
		int n_fr=img.getNFrames();
		double [] time=new double[n_fr];
		double [] intens=new double[n_fr];
		//get time tags
		ImageOpenerWithBioformats.getTimeTags(_imFl.getAbsolutePath(), time);
		intens=Pq.MeasureStackFixed(img, bRoi,null, null);
		
		Plot plt=new Plot("FRAP plot","Time","Intens",time,intens);
		plt.show();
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
		Class<?> clazz = OpenAndPlotFRAP.class;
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

		// run the plugin
		imPth="C:/tempDat/FRAP tests for book chapter 2015/26082015--FRAP_tests_for book chapter/ARF1 GFP living";
		
		imFnm="FRAP1.2 5iter.lsm";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "no dialog");
	}
}
