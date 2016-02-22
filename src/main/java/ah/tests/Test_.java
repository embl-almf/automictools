package ah.tests;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.Roi;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;

public class Test_ implements PlugIn {
	
	@Override
	public void run(String arg) {
		Roi [] rs=null;
		int i=0;
		
		for (Roi r:rs){
			
			IJ.log(""+(i++));
			IJ.log(""+r.contains(1, 1));
		}
		
/*		if (!arg.equals("no dialog")){}
		Map<String, Integer> cMap = new HashMap<String, Integer>();	
		cMap.put("zero", 0);
		cMap.put("one", 1);
		cMap.put("two", 2);
		cMap.put("three", 3);
*/		
		
		/*
			String fnm="tst3_TR2_W0032_P0007_T7445.lsm";
		
			try{	
				IJ.log("Well number "+AutoFRAP_record_CellProfiler_Annotation.getNumTag(fnm, 'W'));
				IJ.log("Position number "+AutoFRAP_record_CellProfiler_Annotation.getNumTag(fnm, 'P'));
				IJ.log("T number "+AutoFRAP_record_CellProfiler_Annotation.getNumTag(fnm, 'T'));

			}catch (Exception e){
				IJ.error("Exception raised ");
				return;
			}
			*/
//			String pth="Z:\\halavaty\\14112014__AutoFRAP__different Sec23 Golgi cell lines\\tst3_AQ_W0001\\tst3_AQ_W0001_P0009";
//			String fnm="tst3_AQ_W0001_P0009_T0001.lsm";
//			ImagePlus img=null;
//			Roi [] tr=null;
//			FRAPCellSegm.Debug=true;
//			try{
//				img=AH_LSMprocessor.OpenLSM(new File(pth,fnm));
//				img.show();
//				tr=FRAPCellSegm.SegmCellsRed(img, 1);
//			}catch (Exception e){
//				IJ.error(e.getMessage());
//				return;
//			}
//			
//			if (tr==null){
//				IJ.showMessage("No ROIs were found");
//				return;
//			}
//			RoiManager rm=RoiManager.getInstance();
//			if(rm==null)
//				new RoiManager();
//			else
//				rm.runCommand("Reset");
//			for (int i=0;i<tr.length;i++)
//				rm.addRoi(tr[i]);

	/*	
			ExceptionWriter ewr=new ExceptionWriter("d:\\Sasha\\testdata\\test1");
			ewr.addRecord("file4.txt", "Exception 1");
			ewr.addRecord("file5.txt", "Exception 2");
			ewr.addRecord("file6.txt", "Exception 3");
			
	*/	
			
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
		Class<?> clazz = Test_.class;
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
		
		//if (DEBUG)
		//	ImageWindow.setNextLocation((int)Toolkit.getDefaultToolkit().getScreenSize().getWidth()-600,120);

		
		//out_pth="Z:\\halavaty\\Sec23 with red 09042014\\Analysis\\FRAP Quantification";
		//this.ProcessData();
		IJ.runPlugIn(clazz.getName(), "no dialog");

	}

}
