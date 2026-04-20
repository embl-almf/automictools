package automic.utils;

import ij.ImagePlus;
import ij.WindowManager;
import ij.gui.ImageWindow;
import ij.plugin.frame.RoiManager;

/**
 * Class to define basic operations with image windows in ImageJ Fiji environment
 */
public abstract class ImageWindowUtils {
	/**
	 * Closes all opened image windows and cleans the content of RoiManager if it is opened.
	 * Originally developed by Christian Tischer.
	 * Code here is adapted from: https://github.com/ssgpers/java-utils-embl/blob/master/src/main/java/de/embl/cba/utils/ij/Close_all_forced.java
	 */
	public static void closeAllForced() {
		int[] list = WindowManager.getIDList();
		if (list==null)
			return;

		for (int imageId:list) {
			ImagePlus img = WindowManager.getImage(imageId);
			if (img!=null) {
				img.changes = false;
				ImageWindow win = img.getWindow();
				if (win!=null)
					win.close();
			}
		}
		
		RoiManager rm=RoiManager.getInstance();
		if (rm != null)
			rm.runCommand("reset");

	}
}
