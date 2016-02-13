package automic.table;
import ij.IJ;
import ij.ImageJ;
import ij.io.DirectoryChooser;
import ij.io.OpenDialog;
import ij.plugin.PlugIn;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import ah.utils.Utils;


public class ValidateMicTabModel implements PlugIn {

//	public final static String[] tags={"AQ","AL","TR1","TR2"};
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
		try{
			Validate(sumFl,imgFld);
		}catch (Exception ex){
			Utils.generErrMsg("ValidateTabModel_new method exception", ex);
		}
	}
	
	public static void Validate(File _sumFl, File _imgFld)throws Exception{
		if ((_sumFl==null))
		IJ.log("Validation started");

		//count lsm files in the folder
		IJ.log("Specified Experimental folder contains "+countFilesLsm(_imgFld)+" .lsm files");

		//load table model from the file
		AutoMicTableModel tb_mod;
		tb_mod=new AutoMicTableModel(_sumFl);

		int ndat=tb_mod.getRowCount();
		final String[] imgTags=tb_mod.getFileTags("IMG");
		
		IJ.log("- Summary file contains:\n- "+
				ndat+" datasets;\n- "+
				imgTags.length+" image tags:");
		for (String tg:imgTags)
			IJ.log("-- "+tg);
		
		IJ.log("Validation started");		
		int fnum=0;
		int fnum_unique;
		int rnum=0;
		int drnum=0;
		File test_fl;
		List<String> filePathes=new ArrayList<String>();
		for (int i=0;i<ndat;i++){
			for (String tg:imgTags){
				test_fl=tb_mod.getFile(i, tg, "IMG");
				if (test_fl==null)continue;
				fnum++;
				filePathes.add(test_fl.getAbsolutePath());
				if(test_fl.isFile()){
					rnum++;
					if(test_fl.getAbsolutePath().startsWith(_imgFld.getAbsolutePath()));
						drnum++;
				}
			}
		}

		fnum_unique=new HashSet<String>(filePathes).size();
		
		//log output
		IJ.log("Validation finished:\n"+
				"- "+
				fnum+" file pathes are found;\n- "+
				fnum_unique+" file pathes are unique;\n- "+
				rnum+" file pathes correspond to files;\n- "+
				drnum+" file pathes correspond to files in specified experimental folder.");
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
		Class<?> clazz = ValidateMicTabModel.class;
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
		
		summ_pth="C:\\tempDat\\FRAP tests for book chapter 2015\\11092015--FRAP--tests--book--chapter\\ARF1 GFP live NLO\\Processing 18012016";
		img_pth="C:\\tempDat\\FRAP tests for book chapter 2015\\11092015--FRAP--tests--book--chapter\\ARF1 GFP live NLO";

		summ_fnm="summary.txt";
		
		IJ.runPlugIn(clazz.getName(), /*"no dialog"*/"");

	}

}
