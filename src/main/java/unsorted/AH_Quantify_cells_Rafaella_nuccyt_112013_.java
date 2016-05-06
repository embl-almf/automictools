package unsorted;
import ij.IJ;
import ij.ImagePlus;
import ij.process.ImageStatistics;
import ij.process.ImageProcessor;
import ij.io.*;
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
import java.text.SimpleDateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

//class is the modified version of "AH_quantify_FA_prot_072013_"

public class AH_Quantify_cells_Rafaella_nuccyt_112013_ implements PlugIn {

	//Parameters of the analysis. To be returned afterwards from menu.
	private static int min_nucl_size=100;			//minimal nucleus size in pixels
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
	private static int ich_nucseg=1;				//channel for segmenting nuclei
	private static int ich_cytseg=2;				//channel for segmenting cytoplasm
	private static String [] headings_chb={"Quantily nucl","Quantify cyto"};//Headings of column checkboxes in menu	
	private static int nchan_nucq=0;				//number of channels to quantify cell
	private static int nchan_cytq=0;				//number of channels to quantify FAs
	private static boolean [] bch_qnuc=null;		//indexes of the channels for quantifying cell intensities
	private static boolean [] bch_qcyt=null;		//indexes of the channels for quantifying FA intensities
	private static char delim_col='\t';				//delimiter for columns in the output files
	private static char delim_dec=' ';				//decimal separator in the output files

	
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
		if (chan_num<2){ //interrupt the plugin if the opened image does not have 2 channels 
			IJ.log("!Input image does not have 3 channels. Plugin will stop now");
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
		DecimalFormat decform= (DecimalFormat) DecimalFormat.getInstance();
		DecimalFormatSymbols decsymb=decform.getDecimalFormatSymbols();
		if(delim_dec==' ')
			delim_dec=decsymb.getDecimalSeparator();
		
		//create new generic dialog and fill-in settings
		GenericDialog gd_in=new GenericDialog("Input parameters for quantifying proteins at FAs");
		gd_in.addNumericField("Minimal nucleus size (pixels): ", min_nucl_size,0);
		gd_in.addNumericField("Maximal nucleus size (pixels): ", max_nucl_size,0);
		//gd_in.addNumericField("Rolling ball radius for subtracting background: ", rolling_ball, 0);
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
	    int [] ichan_qnuc=new int [nchan_nucq];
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
		
		//initial ImageJ settings
		TextRoi.setFont("Times New Roman", 14, 1, true);
		IJ.setForegroundColor(255, 255, 255);
		IJ.setBackgroundColor(0, 0, 0);
		IJ.redirectErrorMessages(true);
		IJ.run("ROI Manager...", "");
		RMan=RoiManager.getInstance();
		RMan.runCommand("Reset");

		//select region to subtract out-of-cell background
		new WaitForUserDialog("Select the region out of any cell for subtracting background").show();
		Roi back_roi=init.getRoi();
		if (back_roi==null){
			IJ.log("!Background ROI was not identified. Plugin will stop now");
			return;
		}
		//subtract background from pixels in each channel
		for (int i=1; i<=chan_num; i++){
			init.setPosition(i, 1, 1);
			init.setRoi(back_roi);
			int bk=(int)init.getStatistics(ImageStatistics.MEAN).mean;
			IJ.run(init, "Select None", "");
			IJ.run(init, "Subtract...", "value="+bk+" slice");
		}

		//get calibration properties
		Calibration calib=init.getCalibration();

		//segment nuclei in the dedicated channel
		IJ.run(init, "Select None", "");
		ImagePlus ichan=new Duplicator().run(init,ich_nucseg,ich_nucseg,1,1,1,1);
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
		RMan.runCommand("Select All");
		RMan.runCommand("Combine");
		Roi allnucs_roi=ichan.getRoi();//all nuclei together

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
		IJ.run(init, "Select None", "");
		ichan=new Duplicator().run(init,ich_cytseg,ich_cytseg,1,1,1,1);
		ImageProcessor ipchan=ichan.getProcessor();
		ichan.show();
		IJ.run(ichan, "Mean...", "radius="+filter_radius);
		//IJ.run(ichan, "Subtract Background...", "rolling="+rolling_ball);

		IJ.run("Threshold...", "");
		IJ.setAutoThreshold(ichan, "Mean dark");
		new WaitForUserDialog("Check threshold for cytoplasm.\n Do not worry that different cells might belong to the same object for a moment, We will split them afterwards.").show();
		IJ.run(ichan, "Analyze Particles...", "size="+min_nucl_size+"-Infinity pixel circularity=0.00-1.00 show=Nothing clear add");
		IJ.resetThreshold(ichan);
		RMan.runCommand("Show None");
		RMan.runCommand("Select All");
		RMan.runCommand("Combine");
		IJ.run("Make Inverse", "");
		ipchan.setColor(Color.black);
		ipchan.fill(ichan.getRoi());
		ichan.updateAndRepaintWindow();
		
		ipchan.setColor(Color.white);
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

		calib=init.getCalibration();						//check calibration properties
		double [] temp_val=new double[n_pairs];				//current evaluation pairs
		DataGrid dg_out=new DataGrid(n_pairs,nchan_nucq+nchan_cytq+3);	//create DataGrid for FA parameters, one additional column is reserved for sizes
		DataGrid.setDelims("\t");							//change delimiter symbol
		
		for (int i=0; i<n_pairs; i++)
			temp_val[i]=i+1;
		dg_out.setHeaderValue(0, "Number");
		dg_out.setColumnValues(0, temp_val);

		for (int i=0; i<n_pairs; i++){
			init.setRoi(sort_nuc_rois[i]);
			vstat=init.getStatistics(ImageStatistics.AREA);
			temp_val[i]=vstat.area;
		}
		dg_out.setHeaderValue(1, "Nuclear area ("+calib.getUnit()+")");
		dg_out.setColumnValues(1, temp_val);

		for (int i=0; i<n_pairs; i++){
			init.setRoi(sort_cyt_rois[i]);
			vstat=init.getStatistics(ImageStatistics.AREA);
			temp_val[i]=vstat.area;
		}
		dg_out.setHeaderValue(2, "Cell area ("+calib.getUnit()+")");
		dg_out.setColumnValues(2, temp_val);
		
		//Quantify intensities
		for (int i=0; i<nchan_nucq; i++){
			IJ.run(init, "Select None", "");
			//copy image in the selected channel
			ichan=new Duplicator().run(init,ichan_qnuc[i],ichan_qnuc[i],1,1,1,1);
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
			IJ.run(init, "Select None", "");
			//copy image in the selected channel
			ichan=new Duplicator().run(init,ichan_qcyt[i],ichan_qcyt[i],1,1,1,1);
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

		
		init.setPosition(ich_nucseg, 1, 1);
		IJ.run(init, "Blue", "");
		init.setPosition(ich_cytseg, 1, 1);
		IJ.run(init, "Green", "");
		IJ.run(init, "Make Composite", "");
		IJ.run("Channels Tool... ", "");
		RMan.runCommand("Show None");

	    
	    IJ.log("!Plugin finished its job. Results of analysis should be stored!");
	    new WaitForUserDialog("!Plugin finished its job. Results of analysis should be stored!\n Check segmented ROIs in the ROI manager and (if needed) delete unappropriate records from output file").show();
	}
	
	private boolean QuantPartWoBack(ImagePlus _img, Roi [] _par_rois, double [] _intens){
		int npar=_intens.length;
		if ((npar<1)|(_par_rois.length<npar)){
			return false;//error if sizes of two arrays are not the same
		}

		//IJ.run("Set Measurements...", "mean redirect=None decimal=3");
		//ResultsTable tab=ResultsTable.getResultsTable();
		for (int i=0; i<npar; i++){
			//IJ.run("Clear Results", "");
			_img.setRoi(_par_rois[i]);
			//IJ.run(_img, "Measure", "");
			//_intens[i]=tab.getValue("Mean", 0);
			_intens[i]=_img.getStatistics(ImageStatistics.MEAN).mean;
		}
		
		return true;
	}
	
//	private boolean RollAnal(ImagePlus _img, Roi [] _fa_rois, double [] _intens){
//		IJ.run(_img, "Subtract Background...", "rolling="+rolling_ball); //subtracting rolling-ball background!!!
//		int nf=_fa_rois.length;
//		if ((nf<1)|(_intens.length!=nf)){
//			return false;
//		}
//		IJ.run("Set Measurements...", "mean redirect=None decimal=3");
//		ResultsTable tab=ResultsTable.getResultsTable();
//		for (int i=0; i<nf; i++){
//			IJ.run("Clear Results", "");
//			_img.setRoi(_fa_rois[i]);
//			IJ.run(_img, "Measure", "");
//			_intens[i]=tab.getValue("Mean", 0);
//		}
//		
//		return true;	
//	}
	
//	private boolean AdvAnal(ImagePlus _img, Roi [] _fa_rois, Roi _cell_wo_FAs, double [] _intens){//advanced analysis method, for each FA defines local background inside the cell
//		int nf=_fa_rois.length;
//		
//		if ((nf<1)|(_intens.length!=nf)){
//			return false;
//		}
//
//		
//		//for the test
//		_img.show();
//		//
//		IJ.run(_img, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");		
//		ImageStatistics tstat;//temporary Image Statistics
//		double tintens;//temporary intensity value
//		OvalRoi oroi; //oval roi for background mask
//		for (int i=0; i<nf; i++){
//			_img.setRoi(_fa_rois[i]);
//			tstat=_img.getStatistics(ImageStatistics.MEAN|ImageStatistics.CENTER_OF_MASS);
//			tintens=tstat.mean;
//			oroi=new OvalRoi((int)tstat.xCenterOfMass-rolling_ball, (int)tstat.yCenterOfMass-rolling_ball, 2*rolling_ball, 2*rolling_ball);
//			RMan.runCommand("Reset");
//			RMan.addRoi(oroi);
//			RMan.addRoi(_cell_wo_FAs);
//			RMan.runCommand("Select All");
//			RMan.runCommand("AND");
//			_intens[i]=tintens-_img.getStatistics().mean;
//			
//		}
//		
//		//
//		_img.hide();
//		//
//		
//		return true;
//	}
	
	
	//calculate average intensity in the selected ROI and selected channel
//	private double CalcAvIntens(ImagePlus _img,int _ich, Roi _troi){
//		_img.setPosition(_ich, 1, 1);
//		_img.setRoi(_troi);
//		return _img.getStatistics().mean; 
//	}

	private void CreateSumFl(File _sumfl) throws IOException {//create summary file if it does not exist, write headerline
	    if(!_sumfl.exists()){
    		_sumfl.createNewFile();
    		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));
    		bufsumfl.write("Condition Name");
    		bufsumfl.write(delim_col);
    		bufsumfl.write("Image Name");
    		bufsumfl.write(delim_col);
    		bufsumfl.write("Date and time");
//    		bufsumfl.write(delim_col);
//    		bufsumfl.write("Cell Area");
//    		bufsumfl.write(delim_col);
//    		bufsumfl.write("Channel number (repeatable)");
//    		bufsumfl.write(delim_col);
//    		bufsumfl.write("Channel intensity (repeatable)");
    		bufsumfl.newLine();
    		bufsumfl.close();
	    }
		return;
	}
	private void WriteSumFL(/*int _ncellchan, int [] _icellchan, double _cellsize, double [] _cellintens*/) throws IOException {//method for writing summary file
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
		
//		bufsumfl.write(delim_col);
//		bufsumfl.write(Double.valueOf(_cellsize).toString());
//		for(int i=0; i<_ncellchan; i++){
//			bufsumfl.write(delim_col);
//			bufsumfl.write(Integer.valueOf(_icellchan[i]).toString());//???not clear why integer does not want to write directly
//			bufsumfl.write(delim_col);
//			bufsumfl.write(Double.valueOf(_cellintens[i]).toString());
//		}
		bufsumfl.newLine();
		bufsumfl.close();
	    
	    return;
	}
}
