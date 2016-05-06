package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.io.*;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.gui.GenericDialog;
import ij.gui.TextRoi;
import ij.gui.Line;
import ij.gui.WaitForUserDialog;

import java.io.IOException;
import java.io.File;

public class AH_HURP_spindle_072014_ implements PlugIn {

	private static double filter_radius=0.5;		//radius of mean filter
	
	private static String out_pth="";				//output path
	private static String exn="_";					//adding to the output file names
	private static String outfnm="";				//output file name

	
	private static  int t_num=0;					//number of time points for the current image
	private static  int chan_num=0;					//number of channels for the current image
	private static int ich_hurp=1;					//
	private static int ich_tub=2;					//
	private static int im_aver=1;					//
	private static int pt_aver=1;					//
	private static int lwidth=5;					//line width
	private static int llength=0;					//line length (pixels)
	private static int nprebl=1;					// number of prebleach time points.	

//	private static char delim='\t';					//delimiter in the output files

	
	private static RoiManager RMan;
	
	@Override
	public void run(String arg) {

		// check ImageJ version
		if (IJ.getVersion().compareTo("1.45")<0){
			IJ.showMessage("Version Error", "Your imageJ version is too old. Update ImageJ to the version 1.45 or later and re-run the plugin");
			return;
		}
		
		//check for the opened image
		ImagePlus init=IJ.getImage();
		chan_num=init.getNChannels();
		if (chan_num!=2){ //interrupt the plugin if the opened image does not have 2 channels 
			IJ.log("!Input image does not have 2 channels. Plugin will stop now");
			return;
		}
		t_num=init.getNFrames();
		IJ.log("Image contains: "+t_num+" timepoints");
	
		//create new generic dialog and fill-in settings
		GenericDialog gd_in=new GenericDialog("Input parameters for quantifying spindle");
		gd_in.addNumericField("Radius of mean filter: ", filter_radius, 1);
		gd_in.addNumericField("Image averages: ", im_aver, 0);
		gd_in.addNumericField("Point averages: ", pt_aver, 0);
		gd_in.addMessage("Input image contains "+chan_num+" channels. Please specify how these channels will be used for quantification");
		gd_in.addNumericField("HURP channel ", ich_hurp,0);
		gd_in.addNumericField("Tubulin channel ", ich_tub,0);
		gd_in.addNumericField("Line width: ", lwidth,0);
		gd_in.addNumericField("Number of prebleach time points: ", nprebl,0);
		gd_in.addStringField("Adding to the output file names: ", exn);
		
		gd_in.showDialog();
	    if (gd_in.wasCanceled()){
	    	IJ.log("Plugin is aborted by user.");
	    	return;
	    }
	    
	    filter_radius=gd_in.getNextNumber();
	    im_aver=(int)gd_in.getNextNumber();
	    pt_aver=(int)gd_in.getNextNumber();
	    ich_hurp=(int)gd_in.getNextNumber();
	    ich_tub=(int)gd_in.getNextNumber();
	    lwidth=(int)gd_in.getNextNumber();
	    nprebl=(int)gd_in.getNextNumber();
	    exn=gd_in.getNextString();
	    
	    if ((ich_hurp<1)||(ich_hurp>chan_num)||(ich_tub<1)||(ich_tub>chan_num)){
	    	IJ.log("!Input error. Segmentation channels are not specified correctly. Plugin will stop now");
			return;
	    }
	    
	    //Set output folder
		//if((out_pth=="")||(out_pth==null)){
		//	FileInfo finf=init.getOriginalFileInfo();
		//	out_pth=finf.directory;
		//}
		DirectoryChooser.setDefaultDirectory(out_pth);
		DirectoryChooser dc = new DirectoryChooser ("Set directory for Analysis results");
		out_pth=dc.getDirectory();
		if(out_pth==null){
			IJ.log("!Plugin is aborted and will stop now. Analysis results haven't been stored!");
			out_pth="";
			return;
		}
		//set output file name
		outfnm=init.getTitle()+exn+".txt";

	    
	    //check specified settings
	    IJ.log("Input parameters");
	    IJ.log("Radius of mean filter: "+ filter_radius);
	    IJ.log("Image averages: "+ im_aver);
	    IJ.log("Point averages: "+ pt_aver);
	    IJ.log("HURP channel "+ ich_hurp);
	    IJ.log("Tubulin channel "+ ich_tub);
	    IJ.log("Line width: "+ lwidth);
	    IJ.log("Number of prebleach time points: "+ nprebl);
	    IJ.log("Adding to the output file names: "+ exn);

	    IJ.log("*******");
	    //

		IJ.log("!Analysis is started. Please wait and follow the instructions....");
		IJ.log("*******");
		
		//initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		IJ.redirectErrorMessages(true);
		IJ.run("ROI Manager...", "");
		RMan=RoiManager.getInstance();
		RMan.runCommand("Reset");
		Line.setWidth(lwidth);

		//image preprocessing (filtering, averaging, alignment)
		IJ.run(init, "Mean...", "radius="+filter_radius+" stack");
		
		//!!!alignment
//		int im_width=init.getWidth();
//		int im_height=init.getHeight();
//		ImagePlus target_im=new Duplicator().run(init,ich_tub,ich_tub,1,1,1,1);
//		double[][] anchorPoints = new double[3][3];
//		anchorPoints[0][0] = (double)(im_width / 2);
//		anchorPoints[0][1] = (double)(im_height / 2);
//		anchorPoints[0][2] = 1.0;
//		anchorPoints[1][0] = (double)(im_width / 2);
//		anchorPoints[1][1] = (double)(im_height / 4);
//		anchorPoints[1][2] = 1.0;
//		anchorPoints[2][0] = (double)(im_width / 2);
//		anchorPoints[2][1] = (double)((3 * im_height) / 4);
//		anchorPoints[2][2] = 1.0;
		
		
//		if (im_aver>1){//!!! Implement, account for prebleach image
//			IJ.run(init, "Grouped Z Project...", "projection=[Average Intensity] group="+naver);
//			init.close();
//			init=IJ.getImage();
//		}

		
		//now determine line
		new WaitForUserDialog("Define line").show();
		Line line_roi=(Line)init.getRoi();
		if (line_roi==null){
			IJ.log("!Line for the profiles was not identified. Plugin will stop now");
			return;
		}
		RMan.addRoi(line_roi);
	    IJ.log("Line length: "+ line_roi.getLength());
	    IJ.log("Line length in pixels: "+ line_roi.getRawLength());
	    llength=(int)Math.round(line_roi.getRawLength());
	    
		DataGrid dg_out=new DataGrid(llength,2*t_num);		//create DataGrid for FA parameters, one additional column is reserved for sizes
		DataGrid.setDelims("\t");							//change delimiter symbol
		double [] intens_profl;								//temporary array for profile intensities 
		for (int i=0; i<t_num; i++){
			init.setPosition(ich_hurp, 1, i+1);
			intens_profl=line_roi.getPixels();
			dg_out.setHeaderValue(2*i, "HURP"+(i+1));
			dg_out.setColumnValues(2*i, intens_profl);
			
			init.setPosition(ich_tub, 1, i+1);
			intens_profl=line_roi.getPixels();
			dg_out.setHeaderValue(2*i+1, "Tub"+(i+1));
			dg_out.setColumnValues(2*i+1, intens_profl);
		}
		
		
		//now we export all measurements (save table) into the text file for further processing
		try {
			dg_out.writeToFile(new File(out_pth,outfnm));
		} catch (IOException e) {
			IJ.log("!Storage of the output file failed!");
			return;
		}
		
		IJ.log("!Plugin finished its job. Results of analysis should be stored!");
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
		Class<?> clazz = AH_HURP_spindle_072014_.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		//IJ.runPlugIn(clazz.getName(), "Z:\\halavaty\\Manual FRAP\\FRAP Sec23 11092013\\summary_manual_11092013.txt");
		IJ.runPlugIn(clazz.getName(), "");
	}

	

}
