package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.io.DirectoryChooser;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.gui.ImageWindow;
import ij.gui.WaitForUserDialog;
import ij.gui.ProfilePlot;
import ij.gui.Line;

import java.awt.Color;
import java.awt.Toolkit;
import java.lang.Exception;

import automic.online.jobdistributors.ZeissKeys;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

import embl.almf.RunJythonOnMonitoredFiles;
import embl.almf.Close_all_forced;
//import WindowsRegistry;

//test

//to find line with maximum intensity for autofocus
//no database writing

public class JobDistributor_Java_test_AutofocusMaxFinder extends RunJythonOnMonitoredFiles implements PlugIn {

	private static String pth=null;
	private final Close_all_forced closer=new Close_all_forced();
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){


			if (pth!=null)
				DirectoryChooser.setDefaultDirectory(pth);
			DirectoryChooser dc = new DirectoryChooser ("Set root directory for Online Image Analysis");
			pth = dc.getDirectory();
			if (pth==null){
				IJ.showMessage("No folder specified. Abort Job distributor.");
				return;
			}
			pth=new File(pth).getAbsolutePath();//needed to remove last "\\" that sometimes appears in the path
		}
			
		//monitoring
		try{
			//Start monitoring
			IJ.log("Start monitoring");
			this.setWatchpath(pth);
			try{
				this.startMonitoring();
			}catch (Exception e){
				IJ.log("Unable to start monitoring");
				return;
			}
			new WaitForUserDialog("File Monitor","Press OK to Stop Monitor").show();
			this.stopMonitor();
			IJ.log("Stop monitoring");
		}catch (Exception e){
			IJ.error("Exception raised when trying to monitor files.\nPlugin will stop");
			return;
		}
	}

	public JobDistributor_Java_test_AutofocusMaxFinder(){
		super();
	}
	
	public void RunDistributor(File _fl)throws Exception{
		closer.run("");//IJ.run("Close all forced","");
		IJ.freeMemory();
		IJ.log ("Current memory is: " + IJ.currentMemory());

		ImagePlus img=null;
		img=ImageOpenerWithBioformats.openImage(_fl);


		int swd=Toolkit.getDefaultToolkit().getScreenSize().width;
		ImageWindow.setNextLocation(swd-600,120);//get actual size of the screen
		img.show();

		
		img.setRoi(0,0,img.getWidth(), img.getHeight());
		double [] vals=new ProfilePlot(img,true).getProfile();
		int npoints=vals.length;
		double maxv=0;
		int maxind=-1;
		for (int i=0;i<npoints;i++){
			if (vals[i]>maxv){
				maxind=i;
				maxv=vals[i];
			}
		}
		
		IJ.log("Number of points in the profile: "+npoints);
		IJ.log("Maximal index: "+maxind);
		IJ.log("Maximal value"+maxv);
		
		ZeissKeys.submitCommandsToMicroscope("focus", ""+(img.getWidth()-1)/2.0,"0",""+maxind,"","","","","");
		Line ln=new Line(0,maxind,img.getWidth(),maxind);
		ln.setStrokeColor(Color.ORANGE);
		img.setRoi(ln);
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		rm.addRoi(ln);
		//ovl.add(ln);
		
		//img.setOverlay(ovl);

	}
	
	
	@Override
	public void runOnNewFile(File file) {
		try{ //In case something goes wrong monitor does not have to crash. Current acquisition will not be recorded in summary file
			String fpth = file.getCanonicalPath();
			IJ.log("New file: " + fpth);
			if (file.isFile() && fpth.substring(fpth.lastIndexOf(".")).equals(".lsm"))
				RunDistributor(file);
		}
		catch (Exception e){
			IJ.log("Exception rased: "+e.getMessage());
			ZeissKeys.submitCommandsToMicroscope("nothing", "Exception raised in online image analysis",null,null,null,null,null,null,null);
		}
	}

	@Override
	public void runOnChangedFile(File file) {
		//if(analChange)
		//	runOnNewFile(file);
	}

	@Override
	public void runOnFileRemove(File file) {}
	
	@Override
    public void startMonitoring() throws Exception {
		super.startMonitoring();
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
		Class<?> clazz = JobDistributor_Java_test_AutofocusMaxFinder.class;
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

		// run the plugin
		pth="C:\\Halavatyi_Work\\temp_data\\Afrap";
		IJ.runPlugIn(clazz.getName(),""/*"no dialog"*/);
		//IJ.runPlugIn(clazz.getName(),"");

	}

}
