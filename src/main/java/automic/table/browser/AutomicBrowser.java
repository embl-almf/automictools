package automic.table.browser;

//import java.awt.BorderLayout;
//import java.awt.Container;
//import java.awt.Dimension;
//import java.awt.Font;
//import java.awt.GridLayout;
import java.awt.Point;
//import java.awt.Toolkit;
import java.awt.event.ActionEvent;
//import java.awt.event.ActionListener;
//import java.awt.event.ItemEvent;
//import java.awt.event.ItemListener;
//import java.awt.event.KeyAdapter;
//import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.jfree.ui.RefineryUtilities;

//import javax.swing.Box;
//import javax.swing.BoxLayout;
//import javax.swing.JButton;
//import javax.swing.JCheckBox;
//import javax.swing.JComboBox;
//import javax.swing.JPanel;
//import javax.swing.JScrollPane;
//import javax.swing.JFrame;
//import javax.swing.JLabel;
//import javax.swing.JTable;
//import javax.swing.ListSelectionModel;
//import javax.swing.SwingConstants;
//import javax.swing.border.BevelBorder;
//import javax.swing.event.ListSelectionEvent;
//import javax.swing.event.ListSelectionListener;

import automic.table.TableModel;
import automic.utils.FileUtils;
import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpener;
import automic.utils.imagefiles.ImageOpenerInterface;
import automic.utils.logger.DialogWindowsLogger;
import automic.utils.logger.IJLogLogger;
import automic.utils.logger.Logger;
import automic.utils.roi.ROIManipulator;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.GenericDialog;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
//import ij.gui.Roi;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.process.ImageStatistics;
import ij.io.DirectoryChooser;
import ij.io.OpenDialog;

/**
 * This plugin represents an interface to visualise the results of Automated Microscopy experiments.
 * <p>
 * WARNING: Java 1.7 or later is required. 
 * <p>
 * Last update: 16/08/2016
 * @author Aliaksandr Halavatyi
 */

@SuppressWarnings("serial")
public class AutomicBrowser implements PlugIn {
	
	MainWindow mainWindow;
	
	/**tag for the BOOL column used in combination with the data quality control checkbox*/
	//public static final String successWord="Success";
	
	private int nImg;
	private int nPostRoi;
	
	private String[] ImgTags;
	private String[] PostRoiTags;
	
	private boolean [] VisImg;
	private boolean[][] VisRoi;
	
	private Point[] Img_Loc;
	
	private ImageWindow[] WindImg;
	private	ImagePlus [] Img;
	
	private static final int RMAN_X=1408;
	private static final int RMAN_Y=200;
	
	
	private int datasetIndex=-1;

	private static RoiManager rMan;

	private TableModel tableModel;
	
	private ImageOpenerInterface imageOpener;
	private BrowserSettings browserSettings;
	private List<BrowserAction> browserActionList;
	
	private Logger logger;
	private Logger errorLogger;
	
	private String defaultOutputTableName="UpdatedTable.txt";
	
	//actions are defined as inner classes to have an access to local class fields
    class SaveTableAction extends BrowserAction{
    	public SaveTableAction(){
    		super("Save Table",
    			  "Saves current table as a file at the Root path with the provided name",
    			  BrowserAction.DATA_MANIPULATION);
    	}
    	
    	@Override
    	public void actionPerformed(ActionEvent _event){
        	//save data to the text file
        	GenericDialog gd=new GenericDialog("Save current table");
        	gd.addStringField("Output FileName", defaultOutputTableName);
        	gd.showDialog();
            if (gd.wasCanceled()) return;
            defaultOutputTableName= gd.getNextString();
        	if (defaultOutputTableName==null)return;
        	try{
        		tableModel.writeNewFile(defaultOutputTableName, true);
        	}catch (Exception ex){
        		errorLogger.sendExceptionMessage(String.format("AutomicBrowser error.\n Unable to create a file %s",defaultOutputTableName),ex);
        		return;
        	}
        	logger.sendMessage("Summary file saved");
    	}
    }
    
    class ChangeRootPathDeepAction extends BrowserAction{
    	public ChangeRootPathDeepAction(){
    		super("Change Root Path",
    			  "Updates all PathNames in accordance with new root path in the table.\n Neither changes nor moves any data files.",
    			  BrowserAction.DATA_MANIPULATION);
    	}
    	
    	@Override
    	public void actionPerformed(ActionEvent _event){
    		DirectoryChooser.setDefaultDirectory(tableModel.getRootPath());
    		DirectoryChooser directoryChooser=new DirectoryChooser("Select new root path directory");
    		String newRootPath=directoryChooser.getDirectory();
    		
    		if(newRootPath==null)
    			return;
    		try{
    			tableModel.setRootPathDeep(newRootPath);
    		}catch(Exception ex){
        		errorLogger.sendExceptionMessage("AutomicBrowser error.\n Unable to change root path",ex);
        		return;
    		}
    		logger.sendMessage("Root path changed to "+ newRootPath);
    	}
    }
    
    class StartInteractiveScatterPlot extends BrowserAction{
    	public StartInteractiveScatterPlot(){
    		super("Scatter Plot",
    			  "Starts interactive Scatter plot to visualise dependencies between two numeric parameters and to navigate through datasets by clicking on data points.",
    			  BrowserAction.START_EXTENSION);
    	}
    	
    	@Override
    	public void actionPerformed(ActionEvent _event){
    		String[] numTags=tableModel.getColumnSpecification().getValueTags("NUM");
    		String[] factTags=tableModel.getColumnSpecification().getValueTags("FACT");
    		String[] boolTags=tableModel.getColumnSpecification().getValueTags("BOOL");
    		
    		if(numTags.length==0){
    			logger.sendMessage("AutomicBrowser: no numeric columns in the current table to create plot");
    			return;
    		}
    		
    		GenericDialog settingDialog=new GenericDialog("Scatter Plot Settings");
    		
    		settingDialog.addChoice("X axis", numTags, numTags[0]);
    		settingDialog.addChoice("Y axis", numTags, numTags[0]);
    		settingDialog.addChoice("Group Factor", factTags, null/*(factTags.length>0)?factTags[0]:null*/);
    		settingDialog.addChoice("Show Flag", boolTags, null/*(boolTags.length>0)?boolTags[0]:null*/);
    		
    		settingDialog.showDialog();
            if (settingDialog.wasCanceled()) return;
            
            String xTag=settingDialog.getNextChoice();
            String yTag=settingDialog.getNextChoice();
            String symbolTag=settingDialog.getNextChoice();
            String showTag=settingDialog.getNextChoice();
            
            ScatterPlot scatterPlot=null;
            
            try{
            	scatterPlot=new ScatterPlot(tableModel, xTag, yTag, symbolTag, showTag);
            }catch(Exception ex){
        		errorLogger.sendExceptionMessage("AutomicBrowser error.\n Unable to create plot",ex);
        		return;
    		}
            
            scatterPlot.pack();
            RefineryUtilities.centerFrameOnScreen(scatterPlot);
            scatterPlot.addDatasetEventListener(new PlotDatasetEventListener());
            scatterPlot.setVisible(true);
            
            
    	}
    }    
	
	//for Roi recording
    //private int outTblInd=0;
	//private static final String outRoiTg="ManualOVL";
	//private String outRoiApth=null;

    
    //
    
    /**
     * Constructs empty ManualControlFrame object without any associated data.
     * Needed to run as a plugin from ImageJ/Fiji menu
     * Use other constructors if called explicitly 
     */
    public AutomicBrowser() {
    	imageOpener=new ImageOpener();
    	browserSettings=new BrowserSettings();
	}
    
    /**
     * constructor based on previously created model
     * @param _tableModel TableModel that contains relevant data
     */
    public AutomicBrowser(TableModel _tableModel) {
    	this();
    	this.Initialise(_tableModel);
    }    

    /**
     * Constructs table model from the text file in which data are saved.
     * Creates TableModel from these data.
     * @param _absoluteTableFilePath Absolute path to this file 
     */
    public AutomicBrowser(String _absoluteTableFilePath) {
    	this();
    	this.Initialise(_absoluteTableFilePath);
    }    

    /**
     * Runs dispose method of the parent class to destroy main window and release associated memory.
     * Closes all associated image windows if any.
     */
    public void dispose() {
		for (int i=0;i<nImg;i++){
			if (WindImg[i]!=null){
				WindImg[i].dispose();
				WindImg[i]=null;
			}
		}

		mainWindow.dispose();
	}
    
    /**
     * Runs initialisation with provided data
     * @param _tableModel created TableModel
     */
	protected void Initialise(TableModel _tableModel) {
		tableModel=_tableModel;
		
		//create form event listeners
		//chbImgListener=new ChbShImgListener();
		//chbRoiListener=new ChbShRoiListener();
		
		//get tags for images and ROIs
		ImgTags=tableModel.getFileTags("IMG");
		PostRoiTags=tableModel.getFileTags("ROI");
		nImg=(ImgTags==null)?0:ImgTags.length;
		nPostRoi=(PostRoiTags==null)?0:PostRoiTags.length;
		
		//create arrays and fill in predefined values
		VisImg=new boolean[nImg];
		Img_Loc=new Point[nImg];
		WindImg=new ImageWindow[nImg];
		Img=new ImagePlus[nImg];
		
		VisRoi=new boolean[nImg][];
		for(int i=0;i<nImg;i++){
			Img[i]=null;
			WindImg[i]=null;
			VisImg[i]=true;
			Img_Loc[i]=new Point(2+200*i,2);
			
			VisRoi[i]=new boolean[nPostRoi+1];		//reserve one for experimental Rois
			for (int j=0;j<=nPostRoi;j++)
				VisRoi[i][j]=false;
		}
		
		rMan=ROIManipulator2D.getEmptyRm();
		rMan.setLocation(RMAN_X, RMAN_Y);

		browserActionList=new ArrayList<BrowserAction>();
		browserActionList.add(new SaveTableAction());
		browserActionList.add(new ChangeRootPathDeepAction());
		browserActionList.add(new StartInteractiveScatterPlot());
		
		
		mainWindow=new MainWindow(_tableModel,browserActionList);
		mainWindow.addDatasetEventListener(new MainDatasetEventListener());
		mainWindow.addShowIndexesEventListener(new MainShowIndexesEventListener());
		if(_tableModel.getRowCount()>0)
			mainWindow.setSelectedDataset(0);
		
		logger=new IJLogLogger();//set another logger
		errorLogger=new DialogWindowsLogger();
	}
	
	/**
	 * Runs initialisation with the data stored in a text file.
	 * @param _absoluteTableFilePath absolute path to the text file with the data
	 */
	protected void Initialise(String _absoluteTableFilePath) {
		File tableFile=new File(_absoluteTableFilePath);
		if (!tableFile.exists()){
			IJ.error("Input error", this.getClass().getSimpleName()+": Wrong summary file name");
			return;
		}
		
		try{
			this.Initialise(new TableModel(tableFile));
		}catch (Exception ex){
			IJ.error(this.getClass().getSimpleName()+": can not initialise plugin");
			return;
		}
	}
	
	class MainDatasetEventListener implements DatasetEventListener{
		public void selectDatasetEventTriggered(DatasetEvent _event){
			datasetIndex=_event.getDatasetIndex();
			visualise(datasetIndex);
		}
	}

	class PlotDatasetEventListener implements DatasetEventListener{
		public void selectDatasetEventTriggered(DatasetEvent _event){
			datasetIndex=_event.getDatasetIndex();
			mainWindow.setSelectedDataset(datasetIndex);
		}
	}
	
	class MainShowIndexesEventListener implements ShowIndexesEventListener{
		public void showImageEventTriggered(ShowImageEvent _event){
			VisImg[_event.getImageIndex()]=_event.getImageVisible();
			visualise(datasetIndex);
		}
		
		public void showRoiEventTriggered(ShowRoiEvent _event){
			int imageIndex=_event.getImageIndex();
			VisRoi[imageIndex][_event.getRoiIndex()]=_event.getRoiVisible();
			showRois(imageIndex);
		}
	}
	
//	class KListener extends KeyAdapter{
//		public void keyPressed(KeyEvent e) {
//			int key = e.getKeyCode();
//			if (key==KeyEvent.VK_U){
//				//IJ.log("U pressed");
//				chbUseful.setSelected(!chbUseful.isSelected());
//			}
//		}
//	
//		public void keyReleased(KeyEvent e) {}
//		public void keyTyped(KeyEvent e) {}
//	}
	
//	class ContrastListener implements ActionListener {
//        public void actionPerformed(ActionEvent e){
//        	setContrast();
//        }
//    }
//	private ContrastListener contrListener=new ContrastListener();

	

//	class NextListener implements ActionListener {
//        public void actionPerformed(ActionEvent e) {
//        	int ind=dsets.getSelectedRow()+1;
//        	dsets.setRowSelectionInterval(ind, ind);
//        }
//    }
//	
//    class PrevListener implements ActionListener {
//        public void actionPerformed(ActionEvent e) {
//        	int ind=dsets.getSelectedRow()-1;
//        	dsets.setRowSelectionInterval(ind, ind);
//        }
//    }
//    
//    class PlotListener implements ActionListener {
//        boolean active=false;
//    	public void actionPerformed(ActionEvent e) {
//    		/* TO DO: reimplement plot listener with JFreeChart*/
//			int xind,yind;
//    		if (!Rengine.versionCheck()) {
//			    IJ.error("** Version mismatch - Java files don't match library version.");
//			    return;
//			}
//    		//show or hide plot
//    		if(active){//hide plot
//    			plotIdButton.setEnabled(false);
//    			plotButton.setText(plotString_on);
//    			re.eval("dev.off()");
//		        //re.end();
//		        //re=null;
//    		}else{//show plot
//    			String [] cnams=tbModel.getValTags("NUM");
//    			GenericDialog gd_plot=new GenericDialog("Plot settings");
//    			gd_plot.addChoice("X values", cnams, cnams[0]);
//    			gd_plot.addChoice("Y values", cnams, cnams[0]);
//    			
//    			gd_plot.showDialog();
//    			if (gd_plot.wasCanceled()){
//    				IJ.showMessage("Plotting was aborted by user.");
//    				return;
//    			}
//    			xind=gd_plot.getNextChoiceIndex();
//    			yind=gd_plot.getNextChoiceIndex();
//    			try{
//    				xv=tbModel.getDoubColumn(cnams[xind]);
//    				yv=tbModel.getDoubColumn(cnams[yind]);
//    			}catch (Exception ex){
//    				IJ.error("Selected columns do not contain numeric valuess");
//    				return;
//    			}
//    			
//    			IJ.log("Trying to create a plot");
//    			plotButton.setText(plotString_off);
//    			if(re==null){	
//    				re=new Rengine(new String[0], false, null);
//    				if (!re.waitForR()) {
//    					IJ.error("Cannot load R");
//    					return;
//    				}
//    			}
//    		    plotIdButton.setEnabled(true);
//    		        
//    		    try{
//    		     	//re.eval("library(JavaGD)");
//    		     	//re.eval("JavaGD()");
//    		     	re.eval("windows()");
//    		       	re.assign("xv", xv);
//    		       	re.assign("yv", yv);
//    		       	re.eval("plot(xv,yv,xlab='"+tbModel.getColumnName(xind)+"',ylab='"+tbModel.getColumnName(yind)+"')");
//    		    }catch (Exception ex){
//    		       	IJ.error("Failed to plot");
//    		        return;
//    		    }
//    		}
//    		active=!active;
//       }
//    }

//    class PlotIdListener implements ActionListener {
//        int ind;
//    	public void actionPerformed(ActionEvent e) {
    		//identify point
    		/*reimplement Identifying point with JFreeChart */
//	       	ind=re.eval("identify(xv,yv,n=1,plot=F)").asInt();
//	       	IJ.log("Point index is "+ind);
//	       	dsets.setRowSelectionInterval(ind-1,ind-1);
        	
//       }
//    }
    
//    class GetRoiListener implements ActionListener {
//    	public void actionPerformed(ActionEvent e) {
//    		try{
//    			getRoisFromManager();
//    		}catch (Exception ex){
//				IJ.error("Unresolved Problem when Getting Rois");
//			}
//    	}
//    }

//    private void getRoisFromManager()throws Exception{
//    	//RoiManager rmo=RoiManager.getInstance();
//   		if (rMan==null){
//			IJ.log("no ROI manager to pick up Rois");
//			return;
//		}
//		Roi[] Rs=rMan.getRoisAsArray();
//		if (Rs==null){
//			IJ.log("Roi List is empty");
//			return;
//		}
//		if (Rs.length==0){
//			IJ.log("Roi List is empty");
//			return;
//		}
//		
//		//generate structures for saving ROIs
//		File roiFldFl=new File(tbModel.getRootPath(),outRoiTg);
//		if (!roiFldFl.isDirectory())
//			roiFldFl.mkdir();
//		outRoiApth=roiFldFl.getAbsolutePath();
//		if(!tbModel.hasFileTag(outRoiTg, "ROI")){
//			tbModel.addFileColumns(outRoiTg, "ROI");//tbModel.AddCols(adColsR);
//		}
//		//remove position tags if required
//		if (this.chbRemRoiPos.isSelected())
//			ROIManipulator2D.removeSliceInfo(Rs);
//		
//		String fnmNoExt=null;
//		File rfl=null;
//		
//		do{
//			outTblInd++;
//			fnmNoExt=String.format("ManRois_%04d", outTblInd);
//			rfl=new File(outRoiApth,fnmNoExt+".zip");
//		}while (rfl.exists());
//		
//		tbModel.setFileAbsolutePath(rfl, datasetIndex, outRoiTg, "ROI");
//		ROIManipulator2D.saveRoisToFile(outRoiApth, fnmNoExt, Rs);
//		rMan.runCommand("Reset");
//    }

//    class ChbUseListener implements ItemListener{
//    	public void itemStateChanged(ItemEvent e) {
//    		try{
//    			tbModel.setBooleanValue((e.getStateChange()==ItemEvent.SELECTED),cur_ind, successWord);
//    		}catch (Exception ex){
//				Utils.generateErrorMessage("ManualMicControlFrame_.ChbUseListener:Unable to change success flag",ex);
//			}
//    	}
//    }

//    class ChbFitListener implements ItemListener{
//    	public void itemStateChanged(ItemEvent e) {
//    		if (e.getStateChange()==ItemEvent.SELECTED){
//    			fitImg=true;
//    			fitImages();
//    		}else
//    			fitImg=false;
//    	}
//    }
    
//    class ChbRepaintListener implements ItemListener{
//    	public void itemStateChanged(ItemEvent e) {
//    		if (e.getStateChange()==ItemEvent.SELECTED){
//    			repaintImg=true;
//    			visualise(cur_ind);
//    		}else
//    			repaintImg=false;
//    	}
//    }
    
//    class ChbShowOvlListener implements ItemListener{
//    	public void itemStateChanged(ItemEvent e) {
//    		boolean state=(e.getStateChange()==ItemEvent.SELECTED);
//    		for (ImageRoiPanel pn:ImgPanels)
//    			pn.setRoiCheckBoxEnabled(state);
//    		visRois();
//    	}
//    }

    private void showRois(){
    	if (!browserSettings.showOverlays/*chbShowOvl.isSelected()*/){
    		this.clearOverlays();
        	//clear RoiManager
        	rMan.runCommand("Reset");
    		return;
    	}
    	
    	Overlay[] PostOvls=new Overlay[nPostRoi];
    	boolean needOvls[]=new boolean[nPostRoi+1];
    	
    	//check which overlays are needed to be opened
    	for (int i=0;i<=nPostRoi;i++){
    		needOvls[i]=false;
    		for (int j=0;j<nImg;j++){
    			if (!VisImg[j])continue;
    			if (VisRoi[j][i]){
    				needOvls[i]=true;
    				break;
    			}
    		}
    	}
    	
    	//open Post Overlays that are required
    	for (int i=0;i<nPostRoi;i++){
    		if(needOvls[i]){
    			try{
    				PostOvls[i]=ROIManipulator.flsToOverlay(tableModel.getFile(datasetIndex, PostRoiTags[i], "ROI"));
    			}catch(Exception ex){
    				PostOvls[i]=new Overlay();
    			}
    		}
    		else{
    			PostOvls[i]=new Overlay();
    		}
    	}
    	
    	//put Overlays on images after combining and adding experimental Rois if necessary
    	Overlay imOvl,experOvl;
    	for (int j=0;j<nImg;j++){
    		if (Img[j]==null) continue;
    		if(!VisImg[j]) continue;
    		imOvl=new Overlay();
    		for (int i=0;i<nPostRoi;i++)
    			if(VisRoi[j][i])
    				try{
    					ROIManipulator2D.addOvlToOvl(imOvl,PostOvls[i]);
    				}catch(Exception ex){
    					Utils.generateErrorMessage("ManualMicControlFrame_:visRois", ex);
    				}
    		if (VisRoi[j][nPostRoi]&&(Img[j]!=null)){
    			experOvl=this.getExpOverlay(j);
    			if (experOvl!=null){
    				try{
    					ROIManipulator2D.addOvlToOvl(imOvl,experOvl);
    				}catch(Exception ex){
    					Utils.generateErrorMessage("ManualMicControlFrame_:visRois", ex);
    				}
    			}

    		}
    		Img[j].setOverlay(imOvl);
    	}
    	//clear RoiManager
    	rMan.runCommand("Reset");
    	
    }
    
    private void showRois(int _imageIndex){//changeOverlay for Only one image
    	if (!browserSettings.showOverlays/*chbShowOvl.isSelected()*/){
    		this.clearOverlays();
        	//clear RoiManager
        	rMan.runCommand("Reset");
    		return;
    	}
    	if(Img[_imageIndex]==null)return;
    	
    	//put Overlays on images after combining and adding experimental Rois if necessary
    	Overlay imOvl,experOvl,postOvl;
    	imOvl=new Overlay();
    	for (int i=0;i<nPostRoi;i++)
    		if(VisRoi[_imageIndex][i])
    			try{
    				postOvl=ROIManipulator.flsToOverlay(tableModel.getFile(datasetIndex, PostRoiTags[i], "ROI"));
    				ROIManipulator2D.addOvlToOvl(imOvl,postOvl);
    			}catch(Exception ex){}
    	if (VisRoi[_imageIndex][nPostRoi]){
    		experOvl=this.getExpOverlay(_imageIndex);
    		if (experOvl!=null)
				try{
					ROIManipulator2D.addOvlToOvl(imOvl,experOvl);
				}catch(Exception ex){
					Utils.generateErrorMessage("ManualMicControlFrame_:visRois", ex);
				}
    	}
   		Img[_imageIndex].setOverlay(imOvl);
    	//clear RoiManager
    	rMan.runCommand("Reset");
    }
    
//    private void setContrast(){
//    	switch (comboContrast.getSelectedIndex()){
//    		case 0://"No adjustment"
//    			break; 
//    		case 1://"Default range"
//    			this.setDefContr();
//    			break;
//    		case 2://"Min_max"
//    			this.setMinMaxContr();
//    			break;
//    		default:
//            	Utils.generateErrorMessage("Uknown contrast adjustment method", "Can not process contract preference opotion");
//    }
//    	
//    	if (butContrDef.isSelected())
//    		this.setDefContr();
//    	if (butContrMinMax.isSelected())
//    		this.setMinMaxContr();
//   }
    
    /**
     * loads file with experimental ROIs and creates overlay from them
     * @param _imageIndex	index of image to create overlay
     * @return 				resulting overlay (null if file does not exist)
     */
    private Overlay getExpOverlay(int _imageIndex){
    	//show Overlays
    	Overlay o=null;
    	File fl;
    	
    	try{
    		fl=tableModel.getFile(datasetIndex, ImgTags[_imageIndex], "IMG");
    		o=ROIManipulator.flsToOverlay(fl.getParent(), FileUtils.cutExtension(fl.getName()));
    	}catch(Exception ex){
    			//AH_Utils.generErrMsg("ManualMicControlFrame_.getExpOverlay: problem with getting correct path", ex);
    	}
    	return o;
    }
    
    private void clearOverlays(){
    	for (int i=0; i<nImg;i++)
    		if(Img[i]!=null)
    			Img[i].setOverlay(null);
    }
    
    private void setDefaultContrast(ImagePlus _img){
    	int mxlev;
    	if (_img==null) return;
    	if ((_img.getType()==ImagePlus.GRAY8)||(_img.getType()==ImagePlus.COLOR_RGB))
    		mxlev=255;
    	else if (_img.getType()==ImagePlus.GRAY16)
    		mxlev=65535;
    	else if (_img.getType()==ImagePlus.GRAY32)// assume normalised images
    		mxlev=65535;//1;
    	else
    		return;
    	IJ.setMinAndMax(_img,0,mxlev);
    }
    
    private void setDefaultContrast(){
    	for (int i=0;i<nImg;i++)
    		if (VisImg[i])
    			setDefaultContrast(Img[i]);
    }
    
    private void setMinMaxContrast(ImagePlus _img){
    	if (_img==null) return;
    	if ((_img.getType()==ImagePlus.GRAY8)||(_img.getType()==ImagePlus.GRAY16)||(_img.getType()==ImagePlus.GRAY32))
    		IJ.run(_img, "Enhance Contrast...", "saturated=0.5");
       	if (_img.getType()==ImagePlus.COLOR_RGB){
       		ImageStatistics stat=_img.getStatistics();
       		IJ.setMinAndMax(_img,stat.min,stat.max);
       	}
    }
    
    private void setMinMaxContrast(){
    	for (int i=0;i<nImg;i++)
    		if (VisImg[i])
    			setMinMaxContrast(Img[i]);

    }
    
    private void fitImagesToWindow(){
    	for (int i=0;i<nImg;i++)
    		if (VisImg[i]&&Img[i]!=null)
    			Img[i].getCanvas().fitToWindow();
    }
    

    private ImagePlus openImageFile(int _datasetIndex,String _imageFileTag)throws Exception{
    	File fl=tableModel.getFile(_datasetIndex, _imageFileTag,"IMG");
    	if(fl==null)
    		throw new Exception("ManualControlFrame.openImageFile: file is not specified");
    	if (!fl.isFile())
    		throw new Exception("ManualControlFrame.openImageFile: file does not exist");
    	
    	ImagePlus img=null;
    	img=imageOpener.openImage(fl);

    	return img;
    }
    
    
    private void visualise(int _datasetIndex){
    	for (int i=0;i<nImg;i++){
    		if (!VisImg[i]){//if image not visualisable: close if image was opened before and continue
    			closeImg(i);
    			continue;
    		}
    		if (browserSettings.repaintImages)
    			closeImg(i);
    		
    		try{
    			Img[i]=this.openImageFile(_datasetIndex,ImgTags[i]);
    			if (WindImg[i]==null){//now visualisation window, should be called in the beginning
    				ImageWindow.setNextLocation(Img_Loc[i]);
    	    		Img[i].setTitle(ImgTags[i]+" Visualisation window");
    	    		Img[i].show();
    	    		WindImg[i]=Img[i].getWindow();
    			}else{//existing visualisation window, should be called each time new item is selected
    				Img[i].setPosition(1,1,1);
    				WindImg[i].setImage(Img[i]);
    			}
    		}catch (Exception e){//exception will be also thrown when there is no image 
    			closeImg(i);
    		}
    		mainWindow.setRoiCheckboxesEnabled(i,Img[i]!=null);
    	}

    	if(browserSettings.fitImages)
			this.fitImagesToWindow();
    	this.showRois();
//    	this.setContrast();
    	mainWindow.toFront();
    	mainWindow.writeStatusBarLabel();
    }
    
    private void closeImg(int _imInd){
		if (WindImg[_imInd]!=null){
			Img_Loc[_imInd].setLocation(WindImg[_imInd].getLocation());
			Img[_imInd].close();
			WindImg[_imInd]=null;
			Img[_imInd]=null;
		}
    }

    public void show(){
    	mainWindow.setVisible(true);
    	//for(int i=0;i<nImg;i++)
    	//	this.visualise(i);
    }
    
    /**
     * method is called when class used as Fiji/ImageJ plugin via GUI.
     * Opens dialog for selecting data file and creates frame with the data
     *  
     */
    @Override
    public void run(String arg) {
		if (arg!=""){//test mode
			this.Initialise(arg);
		}else{//normal mode
			//select input file and folder
			OpenDialog dlo = new OpenDialog ("Choose text file with experiment summary", null);
			String abs_pth=dlo.getPath();
			if (abs_pth==null) return;
			this.Initialise(abs_pth);
		}
		this.show();
	}
	
    /**
     * Main method for debugging.
     * @param args unused
     * @throws Exception if one is generated by the class instance during test
     */
	public static void main(String[] args)throws Exception{
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz =AutomicBrowser.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		//IJ.runPlugIn(clazz.getName(),"");

		IJ.runPlugIn(clazz.getName(),"C:/tempDat/Cell_stacks_drug_Fatima_Summer2016/siRNA--Sec23-YFP/Summary analysis 2 replicates 04112016 and 05112016/summary_merged_filtered6 neg9 and control 68h no threshold.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\tempDat\\AFRAP CHX\\20112015--AutoFRAP--+-CHX\\Analysis November 2015\\summary_gr1_Form3_PostRois_FRAPQ.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\Afrap\\summary_gr1_.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\tempDat\\2colExp\\02122015-AutoFRAP-2col-control\\Analysis Dec2015\\summary_1p1_mov_LZ_proj.txt");
		//IJ.runPlugIn(clazz.getName(),"C:/tempDat/2colExp/Latest WT/23012015__AutoFRAP__Sec23 Golgi A1 low/Analysis_November_2015/summary_tst8_withOldFit_final.txt");
		
//		String svPath="C:/tempDat/";
//		String svNm="testTable.txt";
//		TableModel tbModel=new TableModel(svPath);
//
//
//		tbModel.addFileColumns("DAPI","IMG");
//		tbModel.addFileColumns("CellMask","IMG");
//		tbModel.addFileColumns("SegSpots","ROI");
//		
//		tbModel.addValColumn("Count", "NUM");
//		tbModel.addValColumn("QualControl", "BOOL");
//		
//		tbModel.addColumn("RegExp");
//		
//		
//		ManualControlFrame frame=new ManualControlFrame(tbModel);
//		frame.setVisible(true);
//		
//		tbModel.addRow();
//		tbModel.addRow();
//		
//		tbModel.setFileAPth("C:/tempDat/DAPI1.tif",0,"DAPI","IMG");
//		//tbModel.setFileAPth("C:/tempDat/kaka*kuku.tif",0,"DAPI","IMG");
//		tbModel.setValue("kaka*kuku", 0, "RegExp");
//		
//		tbModel.setNumVal(33, 0, "Count");
//		tbModel.setBoolVal(false, 1, "QualControl");
//		tbModel.writeNew(svNm,true);
	}
}