package unsorted;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.process.ImageStatistics;
import ij.process.ImageProcessor;
import ij.io.*;
import ij.plugin.HyperStackConverter;
import ij.plugin.PlugIn;
import ij.plugin.Duplicator;
import ij.plugin.frame.RoiManager;
import ij.gui.GenericDialog;
import ij.gui.Roi;
import ij.gui.TextRoi;
import ij.gui.WaitForUserDialog;
import ij.measure.Calibration;

import java.awt.Color;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.util.Date;

import automic.table.ManualControlFrame;
import automic.utils.Utils;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.text.SimpleDateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

//class is the modified version of "AH_quantify_FA_prot_072013_"

public class AH_Quantify_cells_Rafaella_nuccyt_112015_ implements PlugIn {

	//Parameters of the analysis. To be returned afterwards from menu.
	private static int min_nucl_size=1000;			//minimal nucleus size in pixels
	private static int max_nucl_size=5000;			//minimal nucleus size in pixels
	
	//private static int rolling_ball=30;			//radius of rolling ball for subtracting background
	private static double filter_radius=1.0;		//radius of mean filter
	
	private static String out_pth="";				//output path
	private static String exn="_";					//adding to the output file names
	private static String sumflnm="summary.txt";	//name of the summary file
	private static String outfnm="";				//output file name
	private static String condnm="Control";			//condition name
	//private static int meth_ind=1;					//index of the analysis method


	private static  int chan_num=0;					//number of channels for the current image
	private static int ich_nucseg=3;				//channel for segmenting nuclei
	private static int ich_cytseg=1;				//channel for segmenting cytoplasm
	private static String [] headings_chb={"Quantily nucl","Quantify cyto"};//Headings of column checkboxes in menu	
	private static int nchan_nucq=0;				//number of channels to quantify nuclei
	private static int [] ichan_qnuc;				//indexes of channels to quantify nuclear signal
	private static int nchan_cytq=0;				//number of channels to quantify cell cytoplasm
	private static int [] ichan_qcyt;
	
	private static boolean [] bch_qnuc=null;		//indexes of the channels for quantifying cell intensities
	private static boolean [] bch_qcyt=null;		//indexes of the channels for quantifying FA intensities
	private static char delim_col='\t';				//delimiter for columns in the output files
	private static char delim_dec=' ';				//decimal separator in the output files

	
	private static RoiManager RMan;
	private static DecimalFormat decform=(DecimalFormat) DecimalFormat.getInstance();;
	private static final Duplicator Dupl=new Duplicator();
	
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
		if ((chan_num<2)||(init.getNDimensions()!=3)){ //interrupt the plugin if the opened image does not have 2 channels 
			IJ.log("!Input image should have at least two channels, 1 z slice and 1 time frame. Plugin will stop now");
			return;
		}
		if(bch_qnuc==null)
			bch_qnuc=new boolean[chan_num];
		if(bch_qnuc.length!=chan_num)
			bch_qnuc=new boolean[chan_num];
		if(bch_qcyt==null)
			bch_qcyt=new boolean[chan_num];
		if(bch_qcyt.length!=chan_num)
			bch_qcyt=new boolean[chan_num];

		String [] ch_names=new String[chan_num];		//channel names
		boolean [] bch_qmenu=new boolean[2*chan_num];	//array for menu
		String [] ch_names_menu=new String[2*chan_num];	//channel names
		
		for (int i=0; i<chan_num; i++){
			ch_names[i]="Channel "+(i+1);
			
			bch_qmenu[2*i]=bch_qnuc[i];
			bch_qmenu[2*i+1]=bch_qcyt[i];
			ch_names_menu[2*i]=ch_names[i];
			ch_names_menu[2*i+1]=ch_names[i];
		}

		//read current decimal separator
		decform= (DecimalFormat) DecimalFormat.getInstance();
		DecimalFormatSymbols decsymb=decform.getDecimalFormatSymbols();
		if(delim_dec==' ')
			delim_dec=decsymb.getDecimalSeparator();
		
		//create new generic dialog and fill-in settings
		GenericDialog gd_in=new GenericDialog("Input parameters for quantifying proteins at FAs");
		gd_in.addNumericField("Minimal nucleus size (pixels): ", min_nucl_size,0);
		gd_in.addNumericField("Maximal nucleus size (pixels): ", max_nucl_size,0);
		gd_in.addNumericField("Radius of mean filter: ", filter_radius, 1);
		gd_in.addStringField("Adding to the output file names: ", exn);
		gd_in.addStringField("Name of the summary file: ", sumflnm);
		gd_in.addStringField("Condition identifier: ", condnm);

		//String [] lmeth=new String[2];
		//lmeth[0]="Rolling ball-based (fast)";
		//lmeth[1]="Method 2 (more accurate)";
		//gd_in.addChoice("Analysis Method",lmeth,lmeth[meth_ind]);

		gd_in.addMessage("Input image contains "+chan_num+" channels. Please specify how these channels will be used for quantification");
		gd_in.addNumericField("Channel index for nuclei segmentation ", ich_nucseg,0);
		gd_in.addNumericField("Channel index for cytoplasm segmentation ", ich_cytseg,0);
		gd_in.addCheckboxGroup(chan_num, 2, ch_names_menu, bch_qmenu, headings_chb);  // this checkbox group is chan_num*2 matrix of checkboxes to determine in which channels cell and FAs have to be quantified.
		gd_in.addStringField("Decimal separator: ", Character.toString(delim_dec));
		
		gd_in.showDialog();
	    if (gd_in.wasCanceled()){
	    	IJ.log("Plugin is aborted by user.");
	    	return;
	    }
	    
	    min_nucl_size=(int)gd_in.getNextNumber();
	    max_nucl_size=(int)gd_in.getNextNumber();
	    //rolling_ball=(int)gd_in.getNextNumber();
	    filter_radius=gd_in.getNextNumber();
	    exn=gd_in.getNextString();
	    sumflnm=gd_in.getNextString();
	    condnm=gd_in.getNextString();
	    //meth_ind=gd_in.getNextChoiceIndex();
	    ich_nucseg=(int)gd_in.getNextNumber();
	    ich_cytseg=(int)gd_in.getNextNumber();
	    for (int i=0; i<chan_num; i++){
	    	bch_qnuc[i]=gd_in.getNextBoolean();
			bch_qcyt[i]=gd_in.getNextBoolean();
	    }
	    
	    if ((ich_nucseg<1)||(ich_nucseg>chan_num)/*||(ich_cytseg<1)||(ich_cytseg>chan_num)*/){
	    	IJ.log("!Input error. Segmentation channels are not specified correctly. Plugin will stop now");
			return;
	    }
	   
	    //Create required data structures
	    nchan_nucq=0;
	    nchan_cytq=0;
	    for (int i=0; i<chan_num; i++){
	    	if (bch_qnuc[i])
	    		nchan_nucq++;
	    	if (bch_qcyt[i])
	    		nchan_cytq++;
	    }
	    ichan_qnuc=new int [nchan_nucq];
		int k=0;
	    for (int i=0; i<nchan_nucq; i++){
	    	while(!bch_qnuc[k])
	    		k++;
	    	ichan_qnuc[i]=k+1;//positions in the arrays are counted from 0, but channels are counted from 1
	    	k++;
	    }
	    int [] ichan_qcyt=new int [nchan_cytq];
	    k=0;
	    for (int i=0; i<nchan_cytq; i++){
	    	while(!bch_qcyt[k])
	    		k++;
	    	ichan_qcyt[i]=k+1;//positions in the arrays are counted from 0, but channels are counted from 1
	    	k++;
	    }
	    
	    //set correct decimal separator
	    delim_dec=gd_in.getNextString().charAt(0);
	    decsymb.setDecimalSeparator(delim_dec);
	    decform.setDecimalFormatSymbols(decsymb);
	    decform.setGroupingUsed(false);
	    
	    
	    //Set output folder
		if((out_pth=="")||(out_pth==null)){
			FileInfo finf=init.getOriginalFileInfo();
			if (finf!=null)
				out_pth=finf.directory;
			else
				out_pth=null;
		}
		if (out_pth!=null)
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
	    IJ.log("Minimal nucleus size (pixels): "+ min_nucl_size);
	    IJ.log("Maximal nucleus size (pixels): "+ max_nucl_size);
	    //IJ.log("Rolling ball radius for subtracting background: "+ rolling_ball);
	    IJ.log("Radius of mean filter: "+ filter_radius);
	    IJ.log("Adding to the output file names: "+ exn);
	    IJ.log("Name of the summary file: "+ sumflnm);
	    IJ.log("Condition identifier: "+ condnm);
	    //IJ.log("Selected analysis method: "+ lmeth[meth_ind]);
	    IJ.log("Index of channel for segmenting nuclei: "+ ich_nucseg);
	    IJ.log("Index of channel for segmenting cytoplasm: "+ ich_cytseg);

	    String ich_qnucs="";
	    String ich_qcyts="";
	    for (int i=0; i<nchan_nucq; i++)
	    	ich_qnucs=ich_qnucs+ichan_qnuc[i]+";";
	    for (int i=0; i<nchan_cytq; i++)
	    	ich_qcyts=ich_qcyts+ichan_qcyt[i]+";";
	 
	    IJ.log("Indexes of channels for quantifying nuclei: "+ ich_qnucs);
	    IJ.log("Indexes of channels for quantifying cytoplasm: "+ ich_qcyts);
	    IJ.log("Number of channels to quantify nuclei intensities: "+ nchan_nucq);
	    IJ.log("Number of channels to quantify cytoplasm intensities: "+ nchan_cytq);
	    IJ.log("Delimeter of decimal numbers: "+ delim_dec);
	    IJ.log("*******");
	    //

		IJ.log("!Analysis is started. Please wait and follow the instructions....");
		IJ.log("*******");
	    
	    try{
	    	ProcessImage(init);
	    }catch (Exception ex){
	    	Utils.generateErrorMessage("Unexpected error in the algorithm when processing this image.", ex);
	    }


	}
	
	private static void ProcessImage(ImagePlus _init)throws Exception{
		if ((chan_num<2)||(_init.getNDimensions()!=3)) //interrupt the plugin if the opened image does not have 2 channels 
			throw new Exception("!Input image should have at least two channels, 1 z slice and 1 time frame. Plugin will stop now");
		
		//initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		IJ.redirectErrorMessages(true);
		RMan=ROIManipulator2D.getEmptyRm();

		//select region to subtract out-of-cell background
		new WaitForUserDialog("Select the region out of any cell for subtracting background").show();
		Roi back_roi=_init.getRoi();
		if (back_roi==null){
			IJ.log("!Background ROI was not identified. Plugin will stop now");
			return;
		}
		//subtract background from pixels in each channel
		for (int i=1; i<=chan_num; i++){
			_init.setPosition(i, 1, 1);
			_init.setRoi(back_roi);
			int bk=(int)_init.getStatistics(ImageStatistics.MEAN).mean;
			IJ.run(_init, "Select None", "");
			IJ.run(_init, "Subtract...", "value="+bk+" slice");
		}

		//get calibration properties
		Calibration calib=_init.getCalibration();

		//segment nuclei in the dedicated channel
		IJ.run(_init, "Select None", "");
		ImagePlus ichan=Dupl.run(_init,ich_nucseg,ich_nucseg,1,1,1,1);
		IJ.run(ichan, "Mean...", "radius="+filter_radius);
		//IJ.run(ichan, "Subtract Background...", "rolling="+rolling_ball);
		ichan.show();
		
		IJ.run("Threshold...", "");
		IJ.setAutoThreshold(ichan, "Otsu dark");
		new WaitForUserDialog("Check threshold for nuclei").show();
		IJ.run(ichan, "Analyze Particles...", "size="+min_nucl_size+"-"+max_nucl_size+" pixel circularity=0.00-1.00 show=Nothing clear include add");
		IJ.resetThreshold(ichan);
		RMan.runCommand("Show None");
		
		//new WaitForUserDialog("Check segmented nuclei. Delete unnecessary particles from ROI manager").show();
		Roi [] nuc_rois=RMan.getRoisAsArray();
		int n_nucs=nuc_rois.length;
	
		//get all nuclei as one ROI - for further analysis
		Roi allnucs_roi=ROIManipulator2D.RoiUnion(nuc_rois);//all nuclei together

		//measure centers of ROIs in pixels
		IJ.run(ichan, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");		
		ImageStatistics vstat;
		int [] x_nucs=new int[n_nucs];
		int [] y_nucs=new int[n_nucs];
		for (int i=0; i<n_nucs; i++){
			ichan.setRoi(nuc_rois[i]);
			vstat=ichan.getStatistics(ImageStatistics.CENTER_OF_MASS);
			x_nucs[i]=(int)vstat.xCenterOfMass ;
			y_nucs[i]=(int)vstat.yCenterOfMass ;
		}
		
		ichan.changes=false;
		ichan.close();

		//now segment cell bodies
		IJ.run(_init, "Select None", "");
		ichan=Dupl.run(_init,ich_cytseg,ich_cytseg,1,1,1,1);
		ImageProcessor ipchan=ichan.getProcessor();
		ichan.show();
		IJ.run(ichan, "Mean...", "radius="+filter_radius);
		//IJ.run(ichan, "Subtract Background...", "rolling="+rolling_ball);

		IJ.run("Threshold...", "");
		IJ.setAutoThreshold(ichan, "Mean dark");
		new WaitForUserDialog("Check threshold for cytoplasm.\n Do not worry that different cells might belong to the same object for a moment, We will split them afterwards.").show();
		IJ.run(ichan, "Analyze Particles...", "size="+min_nucl_size+"-Infinity pixel circularity=0.00-1.00 show=Nothing clear add");
		IJ.resetThreshold(ichan);
		Roi[] cytoRois=RMan.getRoisAsArray();
		Roi mergeCyto=ROIManipulator2D.RoiUnion(cytoRois);
		ipchan.setValue(0);
		//ipchan.setColor(Color.black);
		ipchan.fillOutside(mergeCyto);
		ichan.updateAndRepaintWindow();
		
		ipchan.setValue(5*ipchan.getStatistics().max);
		//ipchan.setColor(Color.white);
		ipchan.fill(allnucs_roi);
		ichan.updateAndRepaintWindow();
		
		//draw bounding rectangle to exclude cells touching the border 
		ipchan.setLineWidth(1);
		ipchan.draw(new Roi(0,0,ipchan.getWidth()-1,ipchan.getHeight()-1));
		ichan.updateAndRepaintWindow();
		
		
		IJ.setThreshold(ichan, 1, ichan.getStatistics(ImageStatistics.MIN_MAX).max);
		IJ.run(ichan, "Find Maxima...", "noise="+min_nucl_size+" output=[Segmented Particles] above");
		ImagePlus icellmask=IJ.getImage();
		IJ.resetThreshold(ichan);
		IJ.run(icellmask, "Analyze Particles...", "size="+min_nucl_size+"-Infinity pixel circularity=0.00-1.00 show=Nothing exclude clear add");
		RMan.runCommand("Show None");
		Roi [] cyt_rois=RMan.getRoisAsArray();
		int n_cyts=cyt_rois.length;
		
		//make pairs of nuclei and cytoplasmic ROIs
		Roi [] sort_cyt_rois=new Roi[n_cyts];
		Roi [] sort_nuc_rois=new Roi[n_cyts];
		int n_pairs=0;
		RMan.runCommand("Reset");
		Roi rcyt,rnuc;
		//IJ.log("n_nucs="+n_nucs+"; n_cyts="+n_cyts);
		for (int i=0; i<n_cyts; i++){
			//ichan.setRoi(cyt_rois[i]);
			for (int j=0; j<n_nucs; j++){
				//IJ.log("i="+i+"; j="+j);
				if (cyt_rois[i].contains(x_nucs[j], y_nucs[j])){

					rnuc=nuc_rois[j];
					rnuc.setStrokeColor(Color.blue);
					rnuc.setName("Nuc"+(n_pairs+1));
					sort_nuc_rois[n_pairs]=rnuc;
					RMan.addRoi(rnuc);
					
					rcyt=cyt_rois[i];
					rcyt.setStrokeColor(Color.green);
					rcyt.setName("Cyt"+(n_pairs+1));
					sort_cyt_rois[n_pairs]=rcyt;
					RMan.addRoi(rcyt);

					n_pairs++;
					break;
				}
			}
		}

		IJ.log("Results of segmentation");
		IJ.log(n_nucs+" nuclei");
		IJ.log(n_cyts+" cell areas");
		IJ.log(n_pairs+" matched pairs");
		IJ.log("*******");
		
		ichan.changes=false;
		ichan.close();
		icellmask.changes=false;
		icellmask.close();
		
		//perform all quantifications
		//first areas
		//measure sizes of nuclei in calibrated units

		calib=_init.getCalibration();						//check calibration properties
		double [] temp_val=new double[n_pairs];				//current evaluation pairs
		DataGrid dg_out=new DataGrid(n_pairs,nchan_nucq+nchan_cytq+3);	//create DataGrid for FA parameters, one additional column is reserved for sizes
		DataGrid.setDelims("\t");							//change delimiter symbol
		
		for (int i=0; i<n_pairs; i++)
			temp_val[i]=i+1;
		dg_out.setHeaderValue(0, "Number");
		dg_out.setColumnValues(0, temp_val);

		for (int i=0; i<n_pairs; i++){
			_init.setRoi(sort_nuc_rois[i]);
			vstat=_init.getStatistics(ImageStatistics.AREA);
			temp_val[i]=vstat.area;
		}
		dg_out.setHeaderValue(1, "Nuclear area ("+calib.getUnit()+")");
		dg_out.setColumnValues(1, temp_val);

		for (int i=0; i<n_pairs; i++){
			_init.setRoi(sort_cyt_rois[i]);
			vstat=_init.getStatistics(ImageStatistics.AREA);
			temp_val[i]=vstat.area;
		}
		dg_out.setHeaderValue(2, "Cell area ("+calib.getUnit()+")");
		dg_out.setColumnValues(2, temp_val);
		
		//Quantify intensities
		for (int i=0; i<nchan_nucq; i++){
			IJ.run(_init, "Select None", "");
			//copy image in the selected channel
			ichan=Dupl.run(_init,ichan_qnuc[i],ichan_qnuc[i],1,1,1,1);
			//quantify intensities of nuclei
			if (!QuantPartWoBack(ichan,sort_nuc_rois, temp_val)){
				new WaitForUserDialog("!Problem with quantification of intensities.\n Plugin will stop now. Data are not stored").show();
				return;
			}
			//and put intensities to the dedicated column of datagrid
			dg_out.setHeaderValue(i+3, String.format("Mean nucl intens Chan %d", ichan_qnuc[i]));
			dg_out.setColumnValues(i+3, temp_val);
			ichan.close();

		}
		
		for (int i=0; i<nchan_cytq; i++){
			IJ.run(_init, "Select None", "");
			//copy image in the selected channel
			ichan=Dupl.run(_init,ichan_qcyt[i],ichan_qcyt[i],1,1,1,1);
			//quantify intensities of cell
			if(!QuantPartWoBack(ichan,sort_cyt_rois, temp_val)){
				new WaitForUserDialog("!Problem with quantification of intensities.\n Plugin will stop now. Data are not stored").show();
				return;
			}
			//and put intensities to the dedicated column of datagrid
			dg_out.setHeaderValue(i+nchan_nucq+3, String.format("Mean cell intens Chan %d", ichan_qcyt[i]));
			dg_out.setColumnValues(i+nchan_nucq+3, temp_val);
			ichan.close();

		}

		//now we export all measurements (save table) into the text file for further processing
		DataGrid.setDecForm(decform);
		try {
			dg_out.writeToFile(new File(out_pth,outfnm));
		} catch (IOException e) {
			IJ.log("!Storage of the output file failed!");
			return;
		}
	    //save cell parameters to the summary file
	    try{
	    	WriteSumFL(/*nchan_cellq, ichan_qcell, cell_area, cell_intens*/);
	    }catch (IOException e) {
			IJ.log("!Summary file can not be written. Plugin will stop!");
			return;
		}

		
		_init.setPosition(ich_nucseg, 1, 1);
		IJ.run(_init, "Blue", "");
		_init.setPosition(ich_cytseg, 1, 1);
		IJ.run(_init, "Green", "");
		IJ.run(_init, "Make Composite", "");
		IJ.run("Channels Tool... ", "");
		RMan.runCommand("Show None");

	    
	    IJ.log("!Plugin finished its job. Results of analysis should be stored!");
	    new WaitForUserDialog("!Plugin finished its job. Results of analysis should be stored!\n Check segmented ROIs in the ROI manager and (if needed) delete unappropriate records from output file").show();
	}
	
	private static boolean QuantPartWoBack(ImagePlus _img, Roi [] _par_rois, double [] _intens){
		int npar=_intens.length;
		if ((npar<1)|(_par_rois.length<npar)){
			return false;//error if sizes of two arrays are not the same
		}

		for (int i=0; i<npar; i++){
			_img.setRoi(_par_rois[i]);
			_intens[i]=_img.getStatistics(ImageStatistics.MEAN).mean;
		}
		return true;
	}
	


	private static void CreateSumFl(File _sumfl) throws IOException {//create summary file if it does not exist, write headerline
	    if(!_sumfl.exists()){
    		_sumfl.createNewFile();
    		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));
    		bufsumfl.write("Condition Name");
    		bufsumfl.write(delim_col);
    		bufsumfl.write("Image Name");
    		bufsumfl.write(delim_col);
    		bufsumfl.write("Date and time");

    		bufsumfl.newLine();
    		bufsumfl.close();
	    }
		return;
	}
	private static void WriteSumFL(/*int _ncellchan, int [] _icellchan, double _cellsize, double [] _cellintens*/) throws IOException {//method for writing summary file
	    File sumfl=new File(out_pth,sumflnm);
	    sumfl.setReadable(true);
	    sumfl.setWritable(true);
	    CreateSumFl(sumfl);
	    BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(sumfl,true));
		bufsumfl.write(condnm);
		bufsumfl.write(delim_col);
	    bufsumfl.write(outfnm);
		bufsumfl.write(delim_col);
		
		SimpleDateFormat date_format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");//date format specification for writing in summary file
		bufsumfl.write(date_format.format(new Date()));//write date and time following the specified pattern
		
		bufsumfl.newLine();
		bufsumfl.close();
	    
	    return;
	}
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args){
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz =ManualControlFrame.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		String testPath="C:\\tempDat\\Raffaella cell quant\\November 2015\\Images Test Rafaella\\1h post Latrunculin B\\11029_20151110_22600 PM\\Stack11029.tif";
		out_pth="C:\\tempDat\\Raffaella cell quant\\November 2015\\test output";
		ImagePlus img=null;
		
		ichan_qnuc=new int[]{2};
		ichan_qcyt=new int[]{2};
		nchan_nucq=ichan_qnuc.length;
		nchan_cytq=ichan_qcyt.length;
		
		
		try{
			img=TIFProcessorImageJ.openTIFImage(testPath);
		}catch (Exception ex){
		}
		ImagePlus img2=HyperStackConverter.toHyperStack(img, 3, 1, 1, "Default", "Grayscale");
		img2.show();
		chan_num=img2.getNChannels();
		try{
			ProcessImage(img2);
		}catch (Exception ex){
			Utils.generateErrorMessage("Exception generated by image processing procedure", ex);
			return;
		}			
		
		
		//IJ.runPlugIn(clazz.getName(),"");
		//IJ.runPlugIn(clazz.getName(),"C:\\tempDat\\AFRAP CHX\\20112015--AutoFRAP--+-CHX\\Analysis November 2015\\summary_gr1_Form3_PostRois_FRAPQ.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\Afrap\\summary_01-tst1_.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\13052015_Sec23-YFP_VSVG-CFP-stacks\\summary_merged.txt");
		//IJ.runPlugIn(clazz.getName(),"Z:\\halavaty\\New\\17022015__STC1 overexpression__\\summary_post.txt");
	}
}
