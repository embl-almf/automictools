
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
import java.io.File;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import ij.IJ;
import ij.ImagePlus;
import ij.CompositeImage;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.gui.PointRoi;
import ij.gui.WaitForUserDialog;
import ij.plugin.frame.RoiManager;
import ij.io.SaveDialog;


@SuppressWarnings("serial")
public class ManualControlFrame3_ extends JFrame {
	private static final String roi_wd="exp_rois";
	
	public static final String nextString="Next>>";
	public static final String prevString="<<prev";
	public static final String saveString="Save";
	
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
	private JLabel lbName;
	private JCheckBox chbUseful;
	private JCheckBox chbCompos;
	
	private int cur_ind=-1;
	private ImageWindow wind_AQ=null;
	private ImageWindow wind_AL=null;
	private ImageWindow wind_TR1=null;
	private ImageWindow wind_TR2=null;
	
	private ImagePlus nimg_AQ=null;
	private ImagePlus nimg_AL=null;
	private ImagePlus nimg_TR1=null;
	private ImagePlus nimg_TR2=null;

	
	private static RoiManager rMan;
	
//	private AutoFRAP_record_CellProfiler_Annotation[] datas;

	private String root;
	private String exp_roi_dir=null;
	private AutoFRAPTableModel tbModel;

	
	@Override
	public void dispose() {
		super.dispose();
	}
	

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
        	String fnm=dls.getFileName();
        	if (fnm==null)return;
        	try{
        		tbModel.WriteNew(new File(fnm), true);//RecordFileHandler.WriteFile(new File(fnm), datas);
        	}catch (Exception ex){
        		new WaitForUserDialog("Unable to create a file");
        		return;
        	}
        	IJ.log("Summary file successfully saved");
        	
        	
        }
    }
    
    class ListHandler implements ListSelectionListener {
    	public void valueChanged(ListSelectionEvent e) { 
    		if (e.getValueIsAdjusting() == false) {
    			cur_ind=dsets.getSelectedRow();
    			if (cur_ind>-1){
    				lbName.setText(tbModel.getFileName(cur_ind, "AQ"));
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
    
    class ChbCompListener implements ItemListener{
    	public void itemStateChanged(ItemEvent e) {
    		if (wind_AL==null) return;
    		SwitchImCol(nimg_AL,e.getStateChange()==ItemEvent.SELECTED);
    		nimg_AL.updateAndRepaintWindow();
    	}
    }
    
    
    private void visualise(int _ind)throws Exception{
    	
    	// process AQ image
    	try{
			nimg_AQ=AH_LSMprocessor.OpenLSM(tbModel.getFile(_ind, "AQ"));//IJ.openImage(datas[_ind].getFileAPth("AQ"));//
    	}catch (Exception e){
			new WaitForUserDialog("Unable to run AQ visualisation procedure").show();
			return;
		}
    	if (wind_AQ==null){//now visualisation window, should be called in the beginning
    		ImageWindow.setNextLocation(AQ_LOC_X,AQ_LOC_Y);
    		nimg_AQ.setTitle("AQ Visualisation window");
    		nimg_AQ.show();
    		wind_AQ=nimg_AQ.getWindow();
    	}else{//existing visualisation window, should be called each time new item is selected
    		wind_AQ.setImage(nimg_AQ);
    		nimg_AQ.setPosition(1,1,1);
    	}
    	
    	
    	// process AL image
    	try{
			nimg_AL=AH_LSMprocessor.OpenLSM(tbModel.getFile(_ind, "AL"));
		}catch (Exception e){
			new WaitForUserDialog("Unable to run AL visualisation procedure").show();
			return;
		}
    	chbCompos.setEnabled(nimg_AL.isComposite());
    	SwitchImCol(nimg_AL,chbCompos.isSelected());
    		
    	if (wind_AL==null){//now visualisation window, should be called in the beginning
    		
    		ImageWindow.setNextLocation(AL_LOC_X,AL_LOC_Y);
    		nimg_AL.setTitle("AL Visualisation window");
    		nimg_AL.show();
    		wind_AL=nimg_AL.getWindow();
    		
    	}else{//existing visualisation window, should be called each time new item is selected
    		wind_AL.setImage(nimg_AL);
    		nimg_AL.setPosition(1,1,1);
    	}

    	// process TR1 image
    	try{
			nimg_TR1=AH_LSMprocessor.OpenLSM(tbModel.getFile(_ind, "TR1"));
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
    	Roi bl_roi=null;
    	try{
			nimg_TR2=AH_LSMprocessor.OpenLSM(tbModel.getFile(_ind, "TR2"),true,false);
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
    	
    	//show Overlays
    	Overlay o_AQ=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(_ind, "AQ")));
    	Overlay o_AL=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(_ind, "AL")));
    	Overlay o_TR1=null;
    	Overlay o_TR2=null;
    	if (nimg_TR1!=null) o_TR1=AH_ROIManipulator.flsToOverlay(exp_roi_dir, AH_ROIManipulator.cutExt(tbModel.getFileName(_ind, "TR1")));
    	if (nimg_TR2!=null) o_TR2=new Overlay(bl_roi);
    	double zmX=tbModel.getZoomX(_ind);
    	double zmY=tbModel.getZoomY(_ind);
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
		nimg_AQ.setOverlay(o_AQ);
		nimg_AL.setOverlay(o_AL);
		if (nimg_TR1!=null) nimg_TR1.setOverlay(o_TR1);
		if (nimg_TR2!=null) nimg_TR2.setOverlay(o_TR2);

    	
    	this.toFront();
    }
    
    public ManualControlFrame3_() {
		super("Manual data check tool");
		
	}
    
	public ManualControlFrame3_(String _abspth) {
		super("Manual data check tool");

		File fl=new File(_abspth);
		if (!fl.exists()){
			IJ.error("Input error", "Wrong summary file name");
			return;
		}
		root=fl.getParent();
		File roi_fdir=new File(root,roi_wd);
		if (roi_fdir.isDirectory())
			exp_roi_dir=roi_fdir.getAbsolutePath();
		
		//Open and read file with parameters of experiments
//		try{
//			datas=RecordFileHandler.ReadFile(fl);
//		}catch (Exception ex){
//			IJ.error("Unable to create manual control dialog");
//			return;
//		}
		
		rMan=RoiManager.getInstance();
		if (rMan!=null)
			rMan.runCommand("Reset");
		else
			rMan=new RoiManager();
		rMan.setLocation(RMAN_X, RMAN_Y);
		
		try{
			tbModel=new AutoFRAPTableModel(fl);
		}catch (Exception ex){
			IJ.error("Unable to create Table Model");
			return;
		}
		
		this.generateGUI();
	}
	
	
	private void generateGUI(){
		this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		
//		try {
//			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
//		} catch (Exception e) {
//			e.printStackTrace();
//		}
		
		//this.setResizable(false);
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
		dsets.getSelectionModel().addListSelectionListener(new ListHandler());
		JScrollPane scrollPane = new JScrollPane(dsets);
		upperPanel.add(scrollPane, BorderLayout.CENTER);
		
		mainPanel.add(upperPanel, BorderLayout.PAGE_START);
		
		JPanel paramPanel = new JPanel(new GridLayout(3,2));// Box.createHorizontalBox();
		
		paramPanel.add(new JLabel("Dataset name "));
		lbName=new JLabel("-");
		paramPanel.add(lbName);
		paramPanel.add(new JLabel("Use dataset "));
		chbUseful=new JCheckBox();
		paramPanel.add(chbUseful);
		chbUseful.addItemListener(new ChbUseListener());
		paramPanel.add(new JLabel("Show composite"));
		chbCompos=new JCheckBox();
		paramPanel.add(chbCompos);
		chbCompos.addItemListener(new ChbCompListener());
		mainPanel.add(paramPanel,BorderLayout.CENTER);
		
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
        
        buttonBox.add(Box.createGlue());
        buttonBox.setPreferredSize(new Dimension(WIDTH,40));
        
		mainPanel.add(buttonBox,BorderLayout.PAGE_END);

		dsets.setRowSelectionInterval(0,0);
        this.getContentPane().add(mainPanel);
	}
}
