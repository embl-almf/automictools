package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.plugin.PlugIn;

import java.io.File;


public class PostAcq_SummFile_Generator_New implements PlugIn {
	
	public static String root_pth="";
	public static String ExperDirectory="";
	public static String Summ_Name="";
	public static String exp_tag="";
	public static int[]  positions;
	public static int[]  wells;
	
	@Override
	public void run(String arg) {
		if (!arg.equals("no dialog")){}
		File sum_fl=new File(root_pth,Summ_Name);
		if (sum_fl.exists()){
			IJ.error("File with a given summary name already exists. Plugin will stop");
			return;
		}
		File ExpFl;
		if (ExperDirectory.equals(""))
			ExpFl=new File(root_pth);
		else
			ExpFl=new File(root_pth, ExperDirectory);
		if(!ExpFl.exists()){
			IJ.error("Specified Experiment Folder does not exist. Plugin will stop");
			return;
		}
		
		
		AutoFRAPTableModel tb_mod=new AutoFRAPTableModel(1,root_pth);
		String sub_fld;
		String fnm;
		String pstr,wstr;
		File dfl;
		int ex_cnt=0;
		IJ.log(" Summary file creation started");
		try{
			tb_mod.WriteNew(sum_fl, false);
		}catch (Exception ex){
			IJ.error("Can't create summary file");
			return;
		}
		for (int wl:wells){
			for (int pos:positions){
				try{
					pstr=String.format("%04d", pos);
					wstr=String.format("%04d", wl);
					sub_fld=exp_tag+"_DE_W"+wstr+"_P"+pstr;
					fnm=exp_tag+"_DE_2_W"+wstr+"_P"+pstr+"_T0001.lsm";
					dfl=new File(new File(ExpFl,sub_fld),fnm);
					tb_mod.setFileApth(0, dfl, "AQ");

					fnm=exp_tag+"_DE_3_W"+wstr+"_P"+pstr+"_T0001.lsm";
					dfl=new File(new File(ExpFl,sub_fld),fnm);
					tb_mod.setFileApth(0, dfl, "AL");

					/*fnm=exp_tag+"_DE_4_W"+wstr+"_P"+pstr+"_T0001.lsm";
					dfl=new File(new File(ExpFl,sub_fld),fnm);
					tb_mod.setFileApth(0, dfl, "TR1");
				*/
					tb_mod.setSuccess(0, true);
					tb_mod.AddRecToFl(sum_fl, 0);
				}catch(Exception ex){
					ex_cnt++;
				}
			}
		}
		IJ.log("File creation finished. Number of Raised exceptions is "+ex_cnt);
		
		//validation
		//ValidateTabModel.Validate(sum_fl,ExpFl);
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
		Class<?> clazz = PostAcq_SummFile_Generator_New.class;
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
		
		root_pth="C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\01062015--p150KD--stacks";
		ExperDirectory="73--99h_2";
		Summ_Name=ExperDirectory+".txt";
		int [] pss={1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20/*,21,22,23,24,25,26,27,28,29,30*/};
		int [] wls={1/*,2,3,4,5,6,7,8,9,10/*,11,12/*,13,14,15/*,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30*/};
		positions=pss;
		wells=wls;
		exp_tag="gr1";
		
		//Summ_Name="summary_merged.txt";
		//Validate(new File(root_pth,Summ_Name));
		
		IJ.runPlugIn(clazz.getName(), "no dialog");

	}

}
