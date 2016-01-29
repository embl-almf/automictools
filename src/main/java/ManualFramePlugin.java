import ij.io.OpenDialog;
import ij.plugin.PlugIn;
import ij.IJ;
import ij.ImageJ;

//@SuppressWarnings("serial")
public class ManualFramePlugin  implements PlugIn {

	@Override
	public void run(String arg) {
		ManualControlFrame3_ frame;
		if (arg!=""){//test mode
			frame = new ManualControlFrame3_(arg);
		}else{//normal mode
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose text file with experiment summary", null);
			String abs_pth=dlo.getPath();
			if (abs_pth==null) return;
			frame = new ManualControlFrame3_(abs_pth);
		}
		
		//frame.pack();
		frame.setVisible(true);
		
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
		Class<?> clazz = ManualFramePlugin.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		//IJ.runPlugIn(clazz.getName(), "Z:\\halavaty\\Sec31 with red 02052014\\summary_tst5.txt");
		IJ.runPlugIn(clazz.getName(),"Z:\\halavaty\\27112014__AutoFRAP__different Sec23 Golgi cell lines\\summary_tst6_merge.txt");
	}

}