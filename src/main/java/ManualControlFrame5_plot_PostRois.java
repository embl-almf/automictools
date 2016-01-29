
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
//import java.awt.event.KeyListener;
import java.io.File;

import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import org.rosuda.JRI.Rengine;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.CompositeImage;
import ij.gui.GenericDialog;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.PointRoi;
import ij.gui.WaitForUserDialog;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;
import ij.process.ImageStatistics;
import ij.io.OpenDialog;
import ij.io.SaveDialog;


@SuppressWarnings("serial")
public class ManualControlFrame5_plot_PostRois extends JFrame implements PlugIn {
	private static final String roi_wd="exp_rois";
	private static final String proi_wd="post_rois";
	
	public static final String nextString="Next>>";
	public static final String prevString="<<prev";
	public static final String saveString="Save";
	public static final String plotString_on="Show plot";
	public static final String plotString_off="Hide plot";
	public static final String plotIdString="Get point";
	public static final String getRoiString="Get post Rois";
	
	private static final String sDefContr="Default contrast";
	private static final String sMinMaxContr="Min-Max contrast";
	private static final String sExpRois="Experimental Rois";
	private static final String sPostRois="PostAcquisition Rois";
	private static final String sDatasetRois="Dataset Rois";
	private static final String sNoRois="No Rois";
	
	
	public static final int HEIGHT = 400;
	
	private static final int AQ_LOC_X=2;
	private static final int AQ_LOC_Y=2;
	private static final int AL_LOC_X=545;
	private static final int AL_LOC_Y=2;
	
	private static final int TR1_LOC_X=1088;
	private static final int TR1_LOC_Y=300;
	private static final int TR2_LOC_X=1248;
	private static final int TR2_LOC_Y=300;
	private static final int RMAN_X=1408;
	private static final int RMAN_Y=200;
	
	
	private static final Dimension butDim=new Dimension(100,20);
	
	private static final double zoom_sz=39.38;
	private static final double corr_factor=3.2587;
	
	private JTable dsets; 
	private JButton nextButton;
	private JButton prevButton;
	private JButton saveButton;
	private JButton plotButton;
	private JButton plotIdButton;
	private JButton getRoiButton;
	
	private JCheckBox chbUseful;
	private JCheckBox chbCompos;
	private JCheckBox chbFitImg;
	private JRadioButton butContrDef;
	private JRadioButton butContrMinMax;
	private JRadioButton butRoiExp;
	private JRadioButton butRoiPost;
	private JRadioButton butRoiDataset;
	private JRadioButton butRoiNo;
	
	
	private int cur_ind=-1;
	private ImageWindow wind_AQ=null;
	private ImageWindow wind_AL=null;
	private ImageWindow wind_TR1=null;
	private ImageWindow wind_TR2=null;
	
	private ImagePlus nimg_AQ=null;
	private ImagePlus nimg_AL=null;
	private ImagePlus nimg_TR1=null;
	private ImagePlus nimg_TR2=null;

	private Roi bl_roi=null;
	
	private static RoiManager rMan;
	

	private String root;
	private String exp_roi_dir=null;
	private String post_roi_dir=null;
	private AutoFRAPTableModel tbModel;
    private Rengine re=null;
    private	double[]  xv,yv;
    
    private boolean fitImg=false;
    
    //for Roi recording
    private int outTblInd=100;
	final String outTblNm="summary_manual_proj_m2_segm.txt";
    private File outRoiFl=null;
    AutoFRAPTableModel outRoiTbModel=null;
    private String endDatasetTag="_pm";
    
    //
    

	@Override
	public void dispose() {
		super.dispose();
	}

	
	class KListener extends KeyAdapter{
		public void keyPressed(KeyEvent e) {
			int key = e.getKeyCode();
			if (key==KeyEvent.VK_U){
				//IJ.log("U pressed");
				chbUseful.setSelected(!chbUseful.isSelected());
			}
			
		}
	
		public void keyReleased(KeyEvent e) {}
		public void keyTyped(KeyEvent e) {}
	}
	
	
	class RadioListener implements ActionListener {
        public void actionPerformed(ActionEvent e){
        	String cm=e.getActionCommand();
        	try{
        	if (cm.equals(sDefContr))
        		setDefContr();
        	if (cm.equals(sMinMaxContr))
        		setMinMaxContr();
        	if (cm.equals(sExpRois))
        		showExpRois();
        	if (cm.equals(sPostRois))
        		showPostRois();
        	if (cm.equals(sDatasetRois))
        		showDatasetRois();
        	
        	if (cm.equals(sNoRois))
        		showNoRois();
        	}catch (Exception ex){}
        }
    }
	private RadioListener rListener=new RadioListener();

	

	class NextListener implements ActionListener {
        public void actionPerformed(ActionEvent e) {
        	int ind=dsets.getSelectedRow()+1;
        	dsets.setRowSelectionInterval(ind, ind);
        }
    }
	
    class PrevListener implements ActionListener {
        public void actionPerformed(ActionEvent e) {
        	int ind=dsets.getSelectedRow()-1;
        	dsets.setRowSelectionInterval(ind, ind);
        }
    }
    
    class SaveListener implements ActionListener {
        public void actionPerformed(ActionEvent e) {
        	//save data to the text file
        	SaveDialog dls=new SaveDialog("Save modified summary file",root,"filtered",".txt");
        	String pth=dls.getDirectory();
        	String fnm=dls.getFileName();
        	if (fnm==null)return;
        	try{
        		tbModel.WriteNew(new File(pth,fnm), true);//RecordFileHandler.WriteFile(new File(fnm), datas);
        	}catch (Exception ex){
        		new WaitForUserDialog("Unable to create a file");
        		return;
        	}
        	IJ.log("Summary file successfully saved");
        	
        	
        }
    }

    class PlotListener implements ActionListener {
        boolean active=false;
    	public void actionPerformed(ActionEvent e) {
			int xind,yind;
    		if (!Rengine.versionCheck()) {
			    IJ.error("** Version mismatch - Java files don't match library version.");
			    return;
			}
    		//show or hide plot
    		if(active){//hide plot
    			plotIdButton.setEnabled(false);
    			plotButton.setText(plotString_on);
    			re.eval("dev.off()");
		        //re.end();
		        //re=null;
    		}else{//show plot
    			String [] cnams=tbModel.getColumnNames();
    			GenericDialog gd_plot=new GenericDialog("Plot settings");
    			gd_plot.addChoice("X values", cnams, cnams[0]);
    			gd_plot.addChoice("Y values", cnams, cnams[0]);
    			
    			gd_plot.showDialog();
    			if (gd_plot.wasCanceled()){
    				IJ.showMessage("Plotting was aborted by user.");
    				return;
    			}
    			xind=gd_plot.getNextChoiceIndex();
    			yind=gd_plot.getNextChoiceIndex();
    			try{
    				xv=tbModel.getDoubColumn(xind);
    				yv=tbModel.getDoubColumn(yind);
    			}catch (Exception ex){
    				IJ.error("Selected columns do not contain numeric valuess");
    				return;
    			}
    			
    			IJ.log("Trying to create a plot");
    			plotButton.setText(plotString_off);
    			if(re==null){	
    				re=new Rengine(new String[0], false, null);
    				if (!re.waitForR()) {
    					IJ.error("Cannot load R");
    					return;
    				}
    			}
    		    plotIdButton.setEnabled(true);
    		        
    		    try{
    		     	//re.eval("library(JavaGD)");
    		     	//re.eval("JavaGD()");
    		     	re.eval("windows()");
    		       	re.assign("xv", xv);
    		       	re.assign("yv", yv);
    		       	re.eval("plot(xv,yv,xlab='"+tbModel.getColumnName(xind)+"',ylab='"+tbModel.getColumnName(yind)+"')");
    		    }catch (Exception ex){
    		       	IJ.error("Failed to plot");
    		        return;
    		    }
    		}
    		active=!active;
        }
    }

    class PlotIdListener implements ActionListener {
        int ind;
    	public void actionPerformed(ActionEvent e) {
    		//identify point
	       	ind=re.eval("identify(xv,yv,n=1,plot=F)").asInt();
	       	IJ.log("Point index is "+ind);
	       	dsets.setRowSelectionInterval(ind-1,ind-1);
        	
        }
    }
    
    class GetRoiListener implements ActionListener {
    	public void actionPerformed(ActionEvent e) {
    		try{
    			getRoisFromManager();
    		}catch (Exception ex){
				IJ.error("Unresolved Problem when Getting Rois");
			}
    	}
    }
    
    private void getRoisFromManager()throws Exception{
   		RoiManager rmo=RoiManager.getInstance();
		if (rmo==null){
			IJ.log("no ROI manager to pick up Rois");
			return;
		}
		Roi[] Rs=rmo.getRoisAsArray();
		if (Rs==null){
			IJ.log("Roi List is empty");
			return;
		}
		if (Rs.length==0){
			IJ.log("Roi List is empty");
			return;
		}
		
		String [] colNms=tbModel.getColumnNames();
		outTblInd++;
		String datasNmNew=tbModel.getStringValue("Dataset", cur_ind)+String.format("%04d", outTblInd)+endDatasetTag;
		if(outRoiFl==null)
			outRoiFl=new File(root,outTblNm);
		if(outRoiTbModel==null)
			outRoiTbModel=new AutoFRAPTableModel(1, root,colNms);
		if (!outRoiFl.exists())
			outRoiTbModel.WriteNew(outRoiFl, false);
		for (String nm:colNms){
			try{
				if(nm.equals("Dataset"))
					outRoiTbModel.setStringValue(datasNmNew, nm, 0);
				else
					outRoiTbModel.setStringValue(tbModel.getStringValue(nm, cur_ind), nm, 0);
			}
			catch (Exception ex){
				IJ.error("Problem when copying data to output table");
			}
		}
		AH_ROIManipulator.svRoisToFl(post_roi_dir, datasNmNew, Rs);
		outRoiTbModel.AddRecToFl(outRoiFl, 0);
		IJ.log(Rs.length+" ROIs successfully saved into dataset "+datasNmNew);
		rmo.runCommand("Reset");
    }
    
    
    class ListHandler implements ListSelectionListener {
    	public void valueChanged(ListSelectionEvent e) { 
    		if (e.getValueIsAdjusting() == false) {
    			cur_ind=dsets.getSelectedRow();
    			dsets.scrollRectToVisible(dsets.getCellRect(cur_ind,0, true));//!!!selected string always visible 
    			if (cur_ind>-1){
    				int succ=tbModel.getSuccess(cur_ind);
    				if (succ==1){
    					chbUseful.setSelected(true);
    				}else if (succ==0){
    					chbUseful.setSelected(false);
    				}else{
    					new WaitForUserDialog("Problem with accessing data usability flag").show();
    				}
    				prevButton.setEnabled(cur_ind>0);
    				nextButton.setEnabled(cur_ind<(tbModel.getRowCount()-1));
    			}
    			try{
    				visualise(cur_ind);
    			}catch (Exception ex){
    				AH_Utils.generErrMsg("Can not run visualisation properly", ex);
    			}
    		}
    	}
    }

    class ChbUseListener implements ItemListener{
    	public void itemStateChanged(ItemEvent e) {
    		if (e.getStateChange()==ItemEvent.SELECTED)
    			tbModel.setSuccess(cur_ind, true);
    		else
    			tbModel.setSuccess(cur_ind, false);
    	}
    }

    class ChbCompListener implements ItemListener{
    	public void itemStateChanged(ItemEvent e) {
    		if (wind_AL==null) return;
    		SwitchImCol(nimg_AL,e.getStateChange()==ItemEvent.SELECTED);
    		nimg_AL.updateAndRepaintWindow();
    	}
    }
    
    class ChbFitListener implements ItemListener{
    	public void itemStateChanged(ItemEvent e) {
    		if (e.getStateChange()==ItemEvent.SELECTED){
    			fitImg=true;
    			fitImages();
    		}else
    			fitImg=false;
    	}
    }
    

    private void SwitchImCol(ImagePlus _img,boolean _compos){
		if (_img==null) return;
		if (!_img.isComposite()) return;
		CompositeImage  cimg=(CompositeImage)_img;
		if (_compos){
			int c=cimg.getC();
			cimg.setMode(CompositeImage.COMPOSITE);
			cimg.setC(1);
			IJ.run(cimg, "Green", "");
			cimg.setC(2);
			IJ.run(cimg, "Red", "");
			cimg.setC(c);
		}else{
			cimg.setMode(CompositeImage.GRAYSCALE);
		}
    	
    }
    
    private void setVisPreferences()throws Exception{
    	SwitchImCol(nimg_AL,chbCompos.isSelected());
    	if(butRoiExp.isSelected())
    		this.showExpRois();
    	if(butRoiPost.isSelected())
    		this.showPostRois();
    	if(butRoiDataset.isSelected())
    		this.showDatasetRois();
    	if(butRoiNo.isSelected())
    		this.showNoRois();
    	if (butContrDef.isSelected())
    		this.setDefContr();
    	if (butContrMinMax.isSelected())
    		this.setMinMaxContr();
    }
    
    
    private void showExpRois()throws Exception{
    	//show Overlays
    	Overlay o_AQ=null;
    	if (nimg_AQ!=null){
    		o_AQ=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(cur_ind, "AQ")));
        	AH_ROIManipulator.remSliceInfo(o_AQ);
    	}
    	Overlay o_AL=null;
    	if (nimg_AL!=null){
    		o_AL=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(cur_ind, "AL")));
        	AH_ROIManipulator.remSliceInfo(o_AL);
    	}

    	
    	Overlay o_TR1=null;
    	Overlay o_TR2=null;
    	if (nimg_TR1!=null) o_TR1=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(cur_ind, "TR1")));
    	if (nimg_TR2!=null) o_TR2=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(cur_ind, "TR2")));
    	if (bl_roi!=null)
    		if (o_TR2!=null)
    			o_TR2.add(bl_roi);
    		else
    			o_TR2=new Overlay(bl_roi);
    	double zmX=tbModel.getZoomX(cur_ind);
    	double zmY=tbModel.getZoomY(cur_ind);
    	if ((zmX>0)&&(zmY>0)){
    		Roi zoomRoi=new Roi(zmX-zoom_sz/2,zmY-zoom_sz/2,zoom_sz,zoom_sz);
    		if (o_AQ==null)
    			o_AQ=new Overlay (zoomRoi);
    		else
    			o_AQ.add(zoomRoi);
    		if (o_AL==null)
    			o_AL=new Overlay (zoomRoi);
    		else
    			o_AL.add(zoomRoi);
    		if(bl_roi!=null){
    			Rectangle blBounds=bl_roi.getBounds();
    			double blx=blBounds.x+blBounds.width/2;
    			double bly=blBounds.y+blBounds.height/2;
    			blx=zmX-zoom_sz/2+blx/corr_factor;
    			bly=zmY-zoom_sz/2+bly/corr_factor;
    			PointRoi proi=new PointRoi(blx,bly);
    			proi.setStrokeColor(Color.red);
    			proi.setStrokeWidth(2);
    			o_AQ.add(proi);
    			o_AL.add(proi);
    		}
    	}
    	if (nimg_AQ!=null) nimg_AQ.setOverlay(o_AQ);
    	if (nimg_AL!=null) nimg_AL.setOverlay(o_AL);
		if (nimg_TR1!=null) nimg_TR1.setOverlay(o_TR1);
		if (nimg_TR2!=null) nimg_TR2.setOverlay(o_TR2);
    	
    }
    
    private void showPostRois()throws Exception{
    	Overlay o_AL=AH_ROIManipulator.flsToOverlay(post_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(cur_ind, "TR2")));
    	if(nimg_AL!=null)  nimg_AL.setOverlay(o_AL);
    	if(nimg_AQ!=null)  nimg_AQ.setOverlay(null);
    	if(nimg_TR1!=null) nimg_TR1.setOverlay(null);
    	if(nimg_TR2!=null) nimg_TR2.setOverlay(null);
    }
    
    private void showDatasetRois(){
    	Overlay o=null;
    	try{
    		o=AH_ROIManipulator.flsToOverlay(post_roi_dir, tbModel.getStringValue("Dataset", cur_ind));
    	}catch (Exception ex){
    		IJ.error("Exception raised by showDatasetRois()");
    	}
		if(nimg_AQ!=null) nimg_AQ.setOverlay(o);
		if(nimg_AL!=null) nimg_AL.setOverlay(o);
		if(nimg_TR1!=null) nimg_TR1.setOverlay(o);
		if(nimg_TR2!=null) nimg_TR2.setOverlay(o);
    }
    
    private void showNoRois(){
    	if(nimg_AQ!=null) nimg_AQ.setOverlay(null);
    	if(nimg_AL!=null) nimg_AL.setOverlay(null);
		if (nimg_TR1!=null) nimg_TR1.setOverlay(null);
		if (nimg_TR2!=null) nimg_TR2.setOverlay(null);
    }
    
    
    private void setDefContr(ImagePlus _img){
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
    
    
    private void setDefContr(){
    	setDefContr(nimg_AQ);
    	setDefContr(nimg_AL);
    	setDefContr(nimg_TR1);
    	setDefContr(nimg_TR2);
    }
    
    private void setMinMaxContr(ImagePlus _img){
    	if (_img==null) return;
    	if ((_img.getType()==ImagePlus.GRAY8)||(_img.getType()==ImagePlus.GRAY16)||(_img.getType()==ImagePlus.GRAY32))
    		IJ.run(_img, "Enhance Contrast...", "saturated=0.5");
       	if (_img.getType()==ImagePlus.COLOR_RGB){
       		ImageStatistics stat=_img.getStatistics();
       		IJ.setMinAndMax(_img,stat.min,stat.max);
       	}
    }
    
    private void setMinMaxContr(){
    	this.setMinMaxContr(nimg_AQ);
    	this.setMinMaxContr(nimg_AL);
    	this.setMinMaxContr(nimg_TR1);
    	this.setMinMaxContr(nimg_TR2);
    }
    
    private void fitImages(){
    	if (nimg_AQ!=null)
    		nimg_AQ.getCanvas().fitToWindow();
    	if (nimg_AL!=null)
    		nimg_AL.getCanvas().fitToWindow();
    	if (nimg_TR1!=null)
    		nimg_TR1.getCanvas().fitToWindow();
    	if (nimg_TR2!=null)
    		nimg_TR2.getCanvas().fitToWindow();
    }
    
    private ImagePlus OpenImgFile(int _ind,String _tag,boolean _withRois,boolean _autoscale)throws Exception{
    	File fl=tbModel.getFile(_ind, _tag);
    	if(fl==null)
    		throw new Exception("OpenImgFile: file is not specified");
    	if (!fl.isFile())
    		throw new Exception("OpenImgFile: file does not exist");
    	String fnm=tbModel.getFileName(_ind, _tag);
    	String ext=fnm.substring(fnm.lastIndexOf("."));
    	
    	ImagePlus img=null;
    	if(ext.equals(".lsm")){
    		img=AH_LSMprocessor.OpenLSM(fl,_withRois,_autoscale);
    	}else if(ext.equals(".tif")){
    		img=AH_TIFprocessor.OpenTIF(fl);
    	}else
    		throw new Exception("Unknown image type");
    	
    	return img;
    }
    
    private ImagePlus OpenImgFile(int _ind,String _tag)throws Exception{
    	return OpenImgFile(_ind,_tag,false,false);
    }
    
    
    private void visualise(int _ind)throws Exception{
    	// process AQ image
    	try{
			nimg_AQ=this.OpenImgFile(_ind, "AQ");
	    	if (wind_AQ==null){//now visualisation window, should be called in the beginning
	    		ImageWindow.setNextLocation(AQ_LOC_X,AQ_LOC_Y);
	    		nimg_AQ.setTitle("AQ Visualisation window");
	    		nimg_AQ.show();
	    		wind_AQ=nimg_AQ.getWindow();
	    	}else{//existing visualisation window, should be called each time new item is selected
	    		wind_AQ.setImage(nimg_AQ);
	    		nimg_AQ.setPosition(1,1,1);

	    	}
    	}catch (Exception e){
			if (wind_AQ!=null){
				nimg_AQ.close();
				wind_AQ=null;
				nimg_AQ=null;
			}
		}
    	
    	// process AL image
       	try{
    		nimg_AL=this.OpenImgFile(_ind, "AL");
    	    if (wind_AL==null){//now visualisation window, should be called in the beginning
    	    	ImageWindow.setNextLocation(AL_LOC_X,AL_LOC_Y);
    	    	nimg_AL.setTitle("AL Visualisation window");
    	    	nimg_AL.show();
    	    	wind_AL=nimg_AL.getWindow();
    	    }else{//existing visualisation window, should be called each time new item is selected
    	    	wind_AL.setImage(nimg_AL);
    	    	nimg_AL.setPosition(1,1,1);
   	    	}
       	}catch (Exception e){
   			if (wind_AL!=null){
   				nimg_AL.close();
   				wind_AL=null;
   				nimg_AL=null;
   			}
   		}
    	
    	if (nimg_AL!=null)
    		chbCompos.setEnabled(nimg_AL.isComposite());
    	else
    		chbCompos.setEnabled(false);

    	// process TR1 image
    	try{
			nimg_TR1=this.OpenImgFile(_ind, "TR1");
	    	if (wind_TR1==null){//now visualisation window, should be called in the beginning
	    		ImageWindow.setNextLocation(TR1_LOC_X,TR1_LOC_Y);
	    		nimg_TR1.setTitle("TR1 Visualisation window");
	    		nimg_TR1.show();
	    		wind_TR1=nimg_TR1.getWindow();
	    	}else{//existing visualisation window, should be called each time new item is selected
	    		wind_TR1.setImage(nimg_TR1);
	    		nimg_TR1.setPosition(1,1,1);

	    	}
    	}catch (Exception e){
			if (wind_TR1!=null){
				nimg_TR1.close();
				wind_TR1=null;
				nimg_TR1=null;
			}
		}
    
    	// process TR2 image
    	bl_roi=null;
    	try{
			nimg_TR2=this.OpenImgFile(_ind, "TR2",true,false);
			if (rMan.getCount()>0)
				bl_roi=rMan.getRoisAsArray()[0];
			if (wind_TR2==null){//now visualisation window, should be called in the beginning
	    		ImageWindow.setNextLocation(TR2_LOC_X,TR2_LOC_Y);
	    		nimg_TR2.setTitle("TR2 Visualisation window");
	    		nimg_TR2.show();
	    		wind_TR2=nimg_TR2.getWindow();
	    	}else{//existing visualisation window, should be called each time new item is selected
	    		wind_TR2.setImage(nimg_TR2);
	    		nimg_TR2.setPosition(1,1,1);
	    	}
    	}catch (Exception e){
    		if (wind_TR2!=null){
    			nimg_TR2.close();
    			wind_TR2=null;
    			nimg_TR2=null;
    		}
		}
		if(fitImg)
			this.fitImages();
    	this.setVisPreferences();
    	this.toFront();
    }
    
    public ManualControlFrame5_plot_PostRois() {
		super("Manual data check tool");
		
	}
    
	public void Initialise(String _abspth) {

		File fl=new File(_abspth);
		if (!fl.exists()){
			IJ.error("Input error", "Wrong summary file name");
			return;
		}
		root=fl.getParent();
		File roi_fdir=new File(root,roi_wd);
		if (roi_fdir.isDirectory())
			exp_roi_dir=roi_fdir.getAbsolutePath();
		roi_fdir=new File(root,proi_wd);
		///!!!!!
		if (!roi_fdir.isDirectory())
			roi_fdir.mkdir();
		post_roi_dir=roi_fdir.getAbsolutePath();
		
			
		
		rMan=AH_ROIManipulator.getEmptyRm();
		rMan.setLocation(RMAN_X, RMAN_Y);
		
		try{
			tbModel=new AutoFRAPTableModel(fl);
		}catch (Exception ex){
			IJ.error("Unable to create Table Model");
			return;
		}
		generateGUI();
		this.setVisible(true);
	}
	
	
	private void generateGUI(){
		KListener Listen=new KListener();
		
		this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        this.setFocusable(true);
        this.addKeyListener(Listen);
        //this.requestFocus();
        //this.setFocusTraversalKeysEnabled(false);
        //this.requestFocusInWindow();
		
		Toolkit kit = Toolkit.getDefaultToolkit();
		this.setLocation( 5,
						 kit.getScreenSize().height - HEIGHT-42);
		this.setSize(kit.getScreenSize().width-5,HEIGHT);
		
		JPanel mainPanel=new JPanel(new BorderLayout(10,10)); //this.getContentPane();//Box mainBox = Box.createVerticalBox();
		
		JPanel upperPanel=new JPanel(new BorderLayout());
		
		dsets=new JTable(tbModel);
		dsets.setPreferredScrollableViewportSize(new Dimension(1800, 200));
		dsets.setFillsViewportHeight(true);
		dsets.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		dsets.setRowSelectionAllowed(true);
		dsets.setColumnSelectionAllowed(false);
		dsets.addKeyListener(Listen);
		dsets.getSelectionModel().addListSelectionListener(new ListHandler());
		JScrollPane scrollPane = new JScrollPane(dsets);
		upperPanel.add(scrollPane, BorderLayout.CENTER);
		
		mainPanel.add(upperPanel, BorderLayout.PAGE_START);
		
		Box parBox=Box.createHorizontalBox();

		JPanel paramPanel = new JPanel(new GridLayout(0,1));// Box.createHorizontalBox();
		chbUseful=new JCheckBox("Use dataset");
		paramPanel.add(chbUseful);
		chbUseful.addItemListener(new ChbUseListener());
		chbCompos=new JCheckBox("Show composite");
		paramPanel.add(chbCompos);
		chbCompos.addItemListener(new ChbCompListener());
		chbFitImg=new JCheckBox("Fit image to the frame");
		paramPanel.add(chbFitImg);
		chbFitImg.addItemListener(new ChbFitListener());
		mainPanel.add(paramPanel,BorderLayout.CENTER);
		parBox.add(paramPanel);
		
		ButtonGroup butGrContr=new ButtonGroup();
		JPanel contrButPanel = new JPanel(new GridLayout(0,1));
		butContrDef=new JRadioButton("Default Contrast (0-255)");
		butContrDef.addActionListener(rListener);
		butContrDef.setActionCommand(sDefContr);
		butGrContr.add(butContrDef);
		contrButPanel.add(butContrDef);
		butContrMinMax=new JRadioButton("Min-max contrast");
		butContrMinMax.addActionListener(rListener);
		butContrMinMax.setActionCommand(sMinMaxContr);
		butGrContr.add(butContrMinMax);
		contrButPanel.add(butContrMinMax);
		parBox.add(contrButPanel);
		
		ButtonGroup butGrRoi=new ButtonGroup();
		JPanel roiButPanel = new JPanel(new GridLayout(0,1));
		butRoiExp=new JRadioButton("Show Experimental Rois");
		butRoiExp.addActionListener(rListener);
		butRoiExp.setActionCommand(sExpRois);
		butGrRoi.add(butRoiExp);
		roiButPanel.add(butRoiExp);

		butRoiPost=new JRadioButton("Show PostAcquisition Rois");
		butRoiPost.addActionListener(rListener);
		butRoiPost.setActionCommand(sPostRois);
		butGrRoi.add(butRoiPost);
		roiButPanel.add(butRoiPost);
		
		butRoiDataset=new JRadioButton("Show Dataset Rois");
		butRoiDataset.addActionListener(rListener);
		butRoiDataset.setActionCommand(sDatasetRois);
		butRoiDataset.setEnabled(tbModel.findColumn("Dataset")>-1);
		butGrRoi.add(butRoiDataset);
		roiButPanel.add(butRoiDataset);
		
		butRoiNo=new JRadioButton("Show no Rois");
		butRoiNo.addActionListener(rListener);
		butRoiNo.setActionCommand(sNoRois);
		butGrRoi.add(butRoiNo);
		roiButPanel.add(butRoiNo);
		parBox.add(roiButPanel);
		mainPanel.add(parBox,BorderLayout.CENTER);
		
		Box buttonBox=Box.createHorizontalBox();
		buttonBox.setAlignmentX(CENTER_ALIGNMENT);
		buttonBox.setAlignmentY(BOTTOM_ALIGNMENT);
		
		buttonBox.add(Box.createGlue());
		
		prevButton = new JButton(prevString);
        prevButton.setActionCommand(prevString);
        prevButton.addActionListener(new PrevListener());
        prevButton.setPreferredSize(butDim);
        prevButton.setEnabled(false);
        buttonBox.add(prevButton);
        buttonBox.add(Box.createHorizontalStrut(5));

		nextButton = new JButton(nextString);
        nextButton.setActionCommand(nextString);
        nextButton.addActionListener(new NextListener());
        nextButton.setPreferredSize(butDim);
        if (tbModel.getRowCount()<2)
        	nextButton.setEnabled(false);
        buttonBox.add(nextButton);
        buttonBox.add(Box.createHorizontalStrut(5));
		
		saveButton = new JButton(saveString);
        saveButton.setActionCommand(saveString);
        saveButton.addActionListener(new SaveListener());
        saveButton.setPreferredSize(butDim);
        buttonBox.add(saveButton);

		plotButton = new JButton(plotString_on);
        plotButton.setActionCommand(plotString_on);
        plotButton.addActionListener(new PlotListener());
        plotButton.setPreferredSize(butDim);
        buttonBox.add(plotButton);

		plotIdButton = new JButton(plotIdString);
        plotIdButton.setActionCommand(plotIdString);
        plotIdButton.addActionListener(new PlotIdListener());
        plotIdButton.setPreferredSize(butDim);
        plotIdButton.setEnabled(false);
        buttonBox.add(plotIdButton);

		getRoiButton = new JButton(getRoiString);
        getRoiButton.setActionCommand(getRoiString);
        getRoiButton.addActionListener(new GetRoiListener());
        getRoiButton.setPreferredSize(butDim);
        buttonBox.add(getRoiButton);
        
        buttonBox.add(Box.createGlue());
        buttonBox.setPreferredSize(new Dimension(WIDTH,40));
        
		mainPanel.add(buttonBox,BorderLayout.PAGE_END);

    	butRoiExp.setSelected(true);
    	butContrDef.setSelected(true);

		dsets.setRowSelectionInterval(0,0);
    	
        this.getContentPane().add(mainPanel);

	}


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
		Class<?> clazz =ManualControlFrame5_plot_PostRois.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		IJ.runPlugIn(clazz.getName(),"");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\28052015_VSVG_timecourse_siRNAs\\summary_manual_proj_m_segm_quant.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\Afrap\\summary_01-tst1_.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\13052015_Sec23-YFP_VSVG-CFP-stacks\\summary_merged.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\Fatima--p150Glu_revision--MayJune2015\\30052014_VSVG_fixedCells stacks\\Fixed samples+VSVG--coverslips\\summary_merged_cond_proj_segm_ch1_CarrTot.txt");
		//IJ.runPlugIn(clazz.getName(),"C:\\Halavatyi_Work\\temp_data\\20052015_p150Glued knockdown\\summary_merged_cond_proj_segm.txt");
		//IJ.runPlugIn(clazz.getName(),"Z:\\halavaty\\New\\17022015__STC1 overexpression__\\summary_post.txt");
	}

}