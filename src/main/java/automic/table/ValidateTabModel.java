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


public class ValidateTabModel implements PlugIn {

	private static String summ_pth="";
	private static String summ_fnm="";
	private static String img_pth="";
	
	/**
	 * method is called by ImageJ GUI. Appearing dialogs specify locations of summary file
	 * and folder with the images
	 */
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
	
	/**
	 * runs validation procedure. Writes results to the ImageJ log window. Currently only counts LSM files and checks associated pathes.
	 * @param _sumFl	Specifies location of the text file that contains data
	 * @param _imgFld	Folder in which images are located
	 * @throws Exception
	 */
	public static void Validate(File _sumFl, File _imgFld)throws Exception{
		if ((_sumFl==null))
		IJ.log("Validation started");

		//count lsm files in the folder
		IJ.log("Specified Experimental folder contains "+countFilesLsm(_imgFld)+" .lsm files");

		//load table model from the file
		TableModel tb_mod;
		tb_mod=new TableModel(_sumFl);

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
	
	/**
	 * Counts files with the given extension in the given directory and its subdirectories.
	 * @param _rootFl	path to the root directory
	 * @param _ext		extension without dot
	 * @return number of found files
	 */
	public static int countFilesExt(File _rootFl, String _ext){
	    final String dext="."+_ext;
		int count =0;
		File[] files = _rootFl.listFiles();
	    for (File file: files) {
	        if (file.isFile()) {
	            if(file.getName().endsWith(dext))
	            	count++;
	        } else {
	            count+=countFilesExt(file, dext);
	        }
	    }
		
		return count;
	}
	
	/**
	 * 
	 * @param _rootFl
	 * @return number of found files
	 */
	@Deprecated
	public static int countFilesLsm(File _rootFl){
		return countFilesExt(_rootFl, "lsm");
	}
	

	
	/**
	 * Main method for debugging.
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
		
		summ_pth="C:\\tempDat\\FRAP tests for book chapter 2015\\11092015--FRAP--tests--book--chapter\\ARF1 GFP live NLO\\Processing 18012016";
		img_pth="C:\\tempDat\\FRAP tests for book chapter 2015\\11092015--FRAP--tests--book--chapter\\ARF1 GFP live NLO";

		summ_fnm="summary.txt";
		
		IJ.runPlugIn(clazz.getName(), /*"no dialog"*/"");

	}

}
