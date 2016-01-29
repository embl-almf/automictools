import ij.IJ;
import ij.ImageJ;
import ij.io.DirectoryChooser;
import ij.io.OpenDialog;
import ij.plugin.PlugIn;

import java.io.File;


public class ValidateTabModel implements PlugIn {

	public final static String[] tags={"AQ","AL","TR1","TR2"};
	public static String summ_pth="";
	public static String summ_fnm="";
	public static String img_pth="";
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose tested summary file", null);
			summ_pth=dlo.getDirectory();
			summ_fnm=dlo.getFileName();
			if (summ_fnm==null){
				return; //stop if input file was not selected 
			}
			DirectoryChooser.setDefaultDirectory(summ_pth);
			DirectoryChooser drc=new DirectoryChooser("Select the folder with experimental files");
			img_pth=drc.getDirectory();
			if(img_pth==null)
				return;
		}
		File sumFl=new File(summ_pth,summ_fnm);
		File imgFld=new File(img_pth);
		Validate(sumFl,imgFld);
	}
	
	public static void Validate(File _sumFl, File _imgFld){
		if ((_sumFl==null))
		IJ.log("Validation started");

		//count lsm files in the folder
		IJ.log("Specified Experimental folder contains "+countFilesLsm(_imgFld)+" .lsm files");

		//load table model from the file
		AutoFRAPTableModel tb_mod;
		try{
			tb_mod=new AutoFRAPTableModel(_sumFl);
		}catch (Exception ex){
			IJ.log("Summary file can not be loaded. Plugin will stop.");
			return;
		}
		int ndat=tb_mod.getRowCount();

		
		int fnum=0;
		int rnum=0;
		int drnum=0;
		File test_fl;
		String fnm;
		final String img_apth=_imgFld.getAbsolutePath();
		for (int i=0;i<ndat;i++){
			for (String tg:tags){
				fnm=tb_mod.getFileName(i, tg);
				if (!fnm.equals(AutoFRAPTableModel.NullString)){
					fnum++;
					test_fl=tb_mod.getFile(i, tg);
					if(test_fl!=null){
						if(test_fl.isFile()){
							rnum++;
							if(test_fl.getAbsolutePath().startsWith(img_apth))
								drnum++;
						}
					}
				}
			}
		}

		//log output
		IJ.log("Validation finished:\n"+
				"- Summary file contains information about "+ndat+" datasets;\n- "+
				fnum+" files were tested;\n- "+
				rnum+" files exist;\n- "+
				drnum+" files exist in specified experimental folder.");
	}
	
	public static int countFilesExt(File _rootFl, String _ext){
	    int count =0;
		File[] files = _rootFl.listFiles();
	    for (File file: files) {
	        if (file.isFile()) {
	            if(file.getName().endsWith(_ext))
	            	count++;
	        } else {
	            count+=countFilesExt(file, _ext);
	        }
	    }
		
		return count;
	}
	
	public static int countFilesLsm(File _rootFl){
		return countFilesExt(_rootFl, ".lsm");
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
		Class<?> clazz = ValidateTabModel.class;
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
		
		summ_pth="C:\\Halavatyi_Work\\temp_data\\13052015_Sec23-YFP_VSVG-CFP-stacks";
		img_pth=summ_pth;

		summ_fnm="summary_merged.txt";
		
		IJ.runPlugIn(clazz.getName(), /*"no dialog"*/"");

	}

}
