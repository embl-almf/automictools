package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.gui.Roi;
import ij.gui.WaitForUserDialog;
import ij.plugin.Duplicator;
import ij.plugin.HyperStackConverter;
import ij.plugin.ZProjector;
import ij.plugin.PlugIn;
import ij.process.ImageStatistics;

import java.io.File;


public class GenerateNicePanels2chan implements PlugIn {

	private static boolean Debug=false;
	private Duplicator Dupl=null;
	private ZProjector MaxProj=null;
	
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){}
		IJ.open(arg);
		IJ.resetMinAndMax(IJ.getImage());
		if (Dupl==null) Dupl=new Duplicator();
		if (MaxProj==null){
			MaxProj=new ZProjector();
			MaxProj.setMethod(ZProjector.MAX_METHOD);
		}
		new WaitForUserDialog("Define background Roi").show();
		getNicePictures();
		
	}
	

	private void getNicePictures(){
		ImagePlus inImg=IJ.getImage();
		int znum=inImg.getSlice();
		int znTot=inImg.getNSlices();
		Roi backRoi=inImg.getRoi();
		IJ.run(inImg, "Select None", "");
		if (backRoi==null){
			IJ.error("Background ROI is not defined");
			return;
		}

		//process Slice
		ImagePlus imSliceYFP=Dupl.run(inImg, 1, 1, znum, znum, 1, 1);
		ImagePlus imSliceCFP=Dupl.run(inImg, 3, 3, znum, znum, 1, 1);
		makePanel(imSliceYFP,imSliceCFP,40000,40000,backRoi,1);
		imSliceYFP.changes=false;
		imSliceYFP.close();
		imSliceCFP.changes=false;
		imSliceCFP.close();
		
		//process max projections
		ImagePlus imgStackYFP=Dupl.run(inImg, 1, 1, 1, znTot, 1, 1);
		MaxProj.setImage(imgStackYFP);
		MaxProj.doProjection();
		imSliceYFP=MaxProj.getProjection();
		
		ImagePlus imgStackCFP=Dupl.run(inImg, 3, 3, 1, znTot, 1, 1);
		MaxProj.setImage(imgStackCFP);
		MaxProj.doProjection();
		imSliceCFP=MaxProj.getProjection();
		
		makePanel(imSliceYFP,imSliceCFP,50000,50000,backRoi,1);
		imgStackYFP.changes=false;
		imgStackYFP.close();
		imgStackCFP.changes=false;
		imgStackCFP.close();
		imSliceYFP.changes=false;
		imSliceYFP.close();
		imSliceCFP.changes=false;
		imSliceCFP.close();

	}
	
	private void makePanel(ImagePlus _img1,ImagePlus _img2,double _vmax1,double _vmax2,Roi _backRoi, double _smoothRad){
		if(Debug){
			_img1.show();
			_img2.show();
		}
		prepImg(_img1,_backRoi,_smoothRad, _vmax1);
		prepImg(_img2,_backRoi,_smoothRad, _vmax2);
		
		ImageStack panelStack=new ImageStack(_img1.getWidth(),_img1.getHeight());
		panelStack.addSlice(_img1.getProcessor());
		panelStack.addSlice(_img2.getProcessor());
		ImagePlus panelImg=new ImagePlus("Panel Image",panelStack);
		if (Debug)
			panelImg.show();
		IJ.run(panelImg, "Grays", "");

		ImagePlus panelImg2=HyperStackConverter.toHyperStack(panelImg, 2, 1, 1, "default", "Composite");
		panelImg2.setTitle("Panel Image 2");
		if (Debug)
			panelImg2.show();
		panelImg2.setC(1);
		IJ.run(panelImg2, "Green", "");
		panelImg2.setC(2);
		IJ.run(panelImg2, "Magenta", "");
		
		IJ.run(panelImg, "RGB Color", "");
		panelImg2.flattenStack();
		panelStack=panelImg.getStack();
		panelStack.addSlice("merged", panelImg2.getProcessor());
		panelImg.updateAndRepaintWindow();
		
		panelImg2.changes=false;
		panelImg2.close();
		
		IJ.run(panelImg, "Make Montage...", "columns=1 rows=3 scale=1 first=1 last=3 increment=1 border=1 font=12");
		
		panelImg.changes=false;
		panelImg.close();
		
	
	}
	
	private void prepImg(ImagePlus _img, Roi _backRoi,double _smoothRad, double _vmax){
		IJ.run(_img, "Grays", "");
		_img.setRoi(_backRoi);
		double backSignal=_img.getStatistics(ImageStatistics.MEAN).mean;
		IJ.run(_img, "Select None", "");
		IJ.run(_img, "Subtract...", "value="+backSignal);
		IJ.run(_img, "Gaussian Blur...", "sigma="+_smoothRad);
		IJ.setMinAndMax(_img, 0, _vmax);
		IJ.run(_img, "8-bit", "");
		IJ.setMinAndMax(_img, 0, 255);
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
		Class<?> clazz = GenerateNicePanels2chan.class;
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
		
		Debug=true;
		
		String apth="C:\\Halavatyi_Work\\temp_data\\13052015_Sec23-YFP_VSVG-CFP-stacks\\images to visualise";
		String fnm="12h--60min--p13.tif";
		
		//IJ.runPlugIn(clazz.getName(), /*"no dialog"*/"");
		IJ.runPlugIn(clazz.getName(), new File(apth,fnm).getAbsolutePath());
	}

}
