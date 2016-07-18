package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageStatistics;
import process.cellseg.FRAPCellSegm;
import process.cellseg.GolgiSegm;
import ij.plugin.PlugIn;
import ij.gui.Roi;
import ij.gui.TextRoi;

import java.awt.Color;
import java.lang.Exception;

import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator2D;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;

public class Golgi_Offline_tester implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	
	private static final String test_wd="post_Golgi";
	private static final String res_fnm="GolgiCounts2.txt";

	private static String pth="";
	private static String in_fnm="";
	private static int sm_width=1;
	private static File res_fl=null;
//	private String test_pth=null;
	private AutoFRAPTableModel exp_table=null;
	int ex_cnt;
	
//	private static  RoiManager rMan;

	
	class TestRes{
		private static final String delim="\t";
		
		public String AQ_name;
		public int nfragm;
		public double YFP_range;
		public double Golgi_mean_intens; // mean intensity of Golgi obgects in the cell
		
		public TestRes(){
			this.AQ_name=null;
			this.nfragm=-1;
			this.YFP_range=-1;
			this.Golgi_mean_intens=-1;
			
		}
		
		private void createGFl(File _sumfl) throws Exception{

			_sumfl.createNewFile();
			BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));

			bufsumfl.write("FileName_AQ");
			bufsumfl.write(delim);
			bufsumfl.write("G_frag_num");
			bufsumfl.write(delim);
			bufsumfl.write("YFP_intens_range");
			bufsumfl.write(delim);
			bufsumfl.write("Golgi_mean_intens");

			bufsumfl.close();
			
		}
		
		public void addRecordToGFl(File _fl)throws Exception{
		    _fl.setReadable(true);
		    _fl.setWritable(true);
		    if(!_fl.exists())
		    	createGFl(_fl);
		    BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl,true));
			bufsumfl.newLine();

			bufsumfl.write(AQ_name);
			bufsumfl.write(delim);
			bufsumfl.write(Integer.valueOf(nfragm).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(YFP_range).toString());
			bufsumfl.write(delim);
			bufsumfl.write(Double.valueOf(Golgi_mean_intens).toString());
			
			bufsumfl.close();
		}
	}
	
	@Override
	public void run(String arg) {

	    //initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		Roi.setColor(Color.ORANGE);
		
		//Open and read file with parameters of experiments
		try{
			exp_table=new AutoFRAPTableModel(new File(pth,in_fnm));
		}catch (Exception ex){
			IJ.error("Unable to load summary file");
			return;
		}
		int dt_num=exp_table.getRowCount();
		IJ.log("Summary file is loaded. It contains information about "+dt_num+" datasets");
		
		File test_ffl=new File(pth,test_wd);
		//create ROI folder if it does not exist
		if(!test_ffl.isDirectory()){
			if(!test_ffl.mkdir()){
				IJ.error("Unable to create directory for test results");
				return;
			}
		}
//		test_pth=test_ffl.getAbsolutePath();
		res_fl=new File(test_ffl,res_fnm);
		
		ex_cnt=0;
		for (int idat=0;idat<dt_num;idat++){
			try{
				IJ.log("Analysing dataset "+(idat+1));
				this.ProcessDataset(idat);
			}catch (Exception ex){
				IJ.log("!Exception raised on the dataset "+(idat+1));
				ex_cnt++;
			}
			
		}
		IJ.log("Analysis finished. "+ex_cnt+" exceptions were raised.");
		
		
	}

	private void ProcessDataset(int _indat)throws Exception{
		//open AQ file
		ImagePlus imAQ,imAL;
		Roi [] segm_cells;
		TestRes res=null;
		imAQ=ImageOpenerWithBioformats.openImage(exp_table.getFile(_indat, "AQ"));
		segm_cells=FRAPCellSegm.SegmCellsRed(imAQ, 1);
		imAQ.changes=false;
		imAQ.close();

		if (segm_cells==null)
			return;
		int cell_num=segm_cells.length;
		if (cell_num==0)
			return;
		
		//open AL file
		imAL=ImageOpenerWithBioformats.openImage(exp_table.getFile(_indat, "AL"));
		IJ.run(imAL, "Select None", "");
		IJ.run(imAL,"Gaussian Blur...", "sigma="+sm_width+" stack");//IJ.run is used as an example here. Can be any other command or list of commands

		ImageStatistics stat;
		Roi[] golgiSegs;
		Roi golgiTot;
		for (int cind=0;cind<cell_num;cind++){
			res=new TestRes();
			res.AQ_name=exp_table.getFileName(_indat, "AQ");
			imAL.setRoi(segm_cells[cind]);
			imAL.setPosition(1, 1, 1);
			stat=imAL.getStatistics(ImageStatistics.MIN_MAX);
			res.YFP_range=stat.max-stat.min;
			IJ.run(imAL, "Select None", "");
			golgiSegs=GolgiSegm.SegGolgi(imAL, segm_cells[cind], 2, 1);			
			if (golgiSegs==null)
				res.nfragm=0;
			else
				res.nfragm=golgiSegs.length;
			if(res.nfragm>0){
				golgiTot=ROIManipulator2D.RoiUnion(golgiSegs);
				imAL.setPosition(2, 1, 1);
				imAL.setRoi(golgiTot);
				res.Golgi_mean_intens=imAL.getStatistics(ImageStatistics.MEAN).mean;
			}
			res.addRecordToGFl(res_fl);
		}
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
		Class<?> clazz = Golgi_Offline_tester.class;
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
		pth="Z:\\halavaty\\Sec23+Golgi cell lines\\AutoFRAP\\04122014__AutoFRAP__different Sec23 Golgi cell lines";
		in_fnm="summary_tst2_unique_6wells.txt";
		IJ.runPlugIn(clazz.getName(), "no dialog");
	}
}
