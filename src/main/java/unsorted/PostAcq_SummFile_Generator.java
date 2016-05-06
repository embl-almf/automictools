package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.plugin.PlugIn;

import java.io.File;


public class PostAcq_SummFile_Generator implements PlugIn {
	
	public static String root_pth="";
	public static String Summ_Name="";
	public static String exp_tag="";
	public static int wnum=-1;
	public static int pnum=-1;
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){}
		File sum_fl=new File(root_pth,Summ_Name);
		if (sum_fl.exists()){
			IJ.error("File with a given summary name already exists. Plugin will stop");
			return;
		}
		AutoFRAPTableModel tb_mod=new AutoFRAPTableModel(1,root_pth);
		String sub_fld;
		String fnm;
		String wstr;
		String pstr;
		File dfl;
		IJ.log("File creation started");
		try{
			tb_mod.WriteNew(sum_fl, false);
		}catch (Exception ex){
			IJ.error("Can't create summary file");
			return;
		}
		int ex_cnt=0;
		for (int iw=1;iw<=wnum;iw++){
			wstr=String.format("%04d", iw);
			for (int ip=1;ip<=pnum;ip++){
				pstr=String.format("%04d", ip);
				try{
					sub_fld=exp_tag+"_AQ_W"+wstr+"\\st3_multipos_AQ_W"+wstr+"_P"+pstr;
					fnm=exp_tag+"_AQ_W"+wstr+"_P"+pstr+"_T0001.lsm";
					dfl=new File(new File(root_pth,sub_fld),fnm);
					tb_mod.setFileApth(0, dfl, "AQ");
					
					sub_fld=sub_fld.replace("_AQ_","_AL_");
					fnm=fnm.replace("_AQ_","_AL_");
					dfl=new File(new File(root_pth,sub_fld),fnm);
					tb_mod.setFileApth(0, dfl, "AL");
					tb_mod.setSuccess(0, true);
					tb_mod.AddRecToFl(sum_fl, 0);
				}catch(Exception ex){
					ex_cnt++;
				}
			}
		}
		IJ.log("File creation finished. Number of Raised exceptions is "+ex_cnt);
		
		//validation
		IJ.log("Validation started");
		int fnum=0;
		int rnum=0;
		File test_fl;
		try{
			tb_mod=new AutoFRAPTableModel(sum_fl);
		}catch (Exception ex){
			IJ.log("Summary file can not be loaded. Plugin will stop.");
			return;
		}
		final String[] tags={"AQ","AL","TR1","TR2"};
		int ntags=tags.length;
		
		int ndat=tb_mod.getRowCount();
		for (int i=0;i<ndat;i++){
			for (int j=0;j<ntags;j++){
				fnm=tb_mod.getFileName(i, tags[j]);
				if (!fnm.equals(AutoFRAPTableModel.NullString)){
					fnum++;
					test_fl=tb_mod.getFile(i, tags[j]);
					if(test_fl.isFile()){
						rnum++;
					}
				}
			}
		}
		IJ.log("Validation finished.\n"+
				"Summary file contains information about "+ndat+" datasets.\n"+
				fnum+" files were tested.\n"+
				rnum+" files exist in reality.");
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
		Class<?> clazz = PostAcq_SummFile_Generator.class;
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
		root_pth="Z:\\halavaty\\New\\17022015__STC1 overexpression__";
		Summ_Name="summary_post.txt";
		wnum=8;
		pnum=30;
		exp_tag="st3_multipos";
		
		IJ.runPlugIn(clazz.getName(), "no dialog");

	}

}
