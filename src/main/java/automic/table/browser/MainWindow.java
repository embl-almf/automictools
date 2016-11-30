package automic.table.browser;

import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
//import javax.swing.JButton;
import javax.swing.JCheckBox;
//import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
//import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.BevelBorder;
import javax.swing.event.EventListenerList;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import automic.table.TableModel;
//import automic.table.browser.AutomicBrowser.ChbFitListener;
//import automic.table.browser.AutomicBrowser.ChbRepaintListener;
//import automic.table.browser.AutomicBrowser.ChbShowOvlListener;
//import automic.table.browser.AutomicBrowser.ChbUseListener;
//import automic.table.browser.AutomicBrowser.GetRoiListener;
//import automic.table.browser.AutomicBrowser.KListener;
//import automic.table.browser.AutomicBrowser.ListHandler;
//import automic.table.browser.AutomicBrowser.NextListener;
//import automic.table.browser.AutomicBrowser.PlotIdListener;
//import automic.table.browser.AutomicBrowser.PlotListener;
//import automic.table.browser.AutomicBrowser.PrevListener;
//import automic.table.browser.AutomicBrowser.SaveListener;
import automic.utils.Utils;

@SuppressWarnings("serial")
public class MainWindow extends JFrame{
	  protected EventListenerList listenerList = new EventListenerList();
	
//	private static final String nextString="Next>>";
//	private static final String prevString="<<prev";
//	private static final String saveString="Save";
//	private static final String plotString_on="Show plot";
//	private static final String plotString_off="Hide plot";
//	private static final String plotIdString="Get point";
//	private static final String getRoiString="Get post Rois";
	
//	private final String[] contrastOptions={"No adjustment","Default range","Min_max"}; 
//	private static final String sDefContr="Default contrast";
//	private static final String sMinMaxContr="Min-Max contrast";
	
	/**hight of frame in pixels when it is created*/
	public static final int FrameHEIGHT = 400;
	
//	private JButton nextButton;
//	private JButton prevButton;
//	private JButton saveButton;
//	private JButton plotButton;
//	private JButton plotIdButton;
//	private JButton getRoiButton;
	
//	private JCheckBox chbUseful;
//	private JCheckBox chbFitImg;
//	private JCheckBox chbRepaintWindows;
//	private JCheckBox chbShowOvl;
//	private JCheckBox chbRemRoiPos;
//	private JRadioButton butContrDef;
//	private JRadioButton butContrMinMax;
//	private JComboBox<String> comboContrast;


	private JTable tablePanel;
	private TableModel tableModel;
	
	private JPanel statusBar;
	private JLabel statusBarLabel;
	
	String [] imageTags;
	String [] postRoiTags;
	
	int nImages;
	int nRois;
	
//	private static final Dimension butDim=new Dimension(100,20);

	public void addDatasetEventListener(DatasetEventListener listener) {
		listenerList.add(DatasetEventListener.class, listener);
	}

	public void addShowIndexesEventListener(ShowIndexesEventListener listener) {
		listenerList.add(ShowIndexesEventListener.class, listener);
	}
	
	public void removeDatasetEventListener(DatasetEventListener listener) {
		listenerList.remove(DatasetEventListener.class, listener);
	}

	public void removeShowIndexesEventListener(ShowIndexesEventListener listener) {
		listenerList.remove(ShowIndexesEventListener.class, listener);
	}
	
	private void fireShowImageEvent(int _imageIndex,boolean _setVisible) {
		Object[] listeners = listenerList.getListenerList();
		for (int i = 0; i < listeners.length; i = i+2) {
			if (listeners[i] == ShowIndexesEventListener.class) {
				((ShowIndexesEventListener) listeners[i+1]).showImageEventTriggered(new ShowImageEvent(this, _imageIndex, _setVisible));
		    }
		}
	}

	private void fireShowRoiEvent(int _imageIndex,int _roiIndex, boolean _setRoiVisible) {
		Object[] listeners = listenerList.getListenerList();
		for (int i = 0; i < listeners.length; i = i+2) {
			if (listeners[i] == ShowIndexesEventListener.class) {
				((ShowIndexesEventListener) listeners[i+1]).showRoiEventTriggered(new ShowRoiEvent(this, _imageIndex, _roiIndex, _setRoiVisible));
		    }
		}
	}
	
	private void fireSelectDatasetEvent(int _datasetIndex) {
		Object[] listeners = listenerList.getListenerList();
		for (int i = 0; i < listeners.length; i = i+2) {
			if (listeners[i] == DatasetEventListener.class) {
				((DatasetEventListener) listeners[i+1]).selectDatasetEventTriggered(new DatasetEvent(this, _datasetIndex));
		    }
		}
	}
	
    class ChbShImgListener implements ItemListener{
    	public void itemStateChanged(ItemEvent e) {
    		Object source=e.getSource();
    		
    		for (int i=0;i<nImages;i++){
    			if (source==imagePanels[i].getImageCheckBox()){
    				fireShowImageEvent(i,e.getStateChange()==ItemEvent.SELECTED);
    				return;
    			}
    		}
    	}
    }
    
    class ChbShRoiListener implements ItemListener{
    	public void itemStateChanged(ItemEvent e) {
    		Object source=e.getSource();
    		for (int j=0;j<nImages;j++)
    			for (int i=0;i<nRois;i++)
    				if (source==imagePanels[j].getRoiCheckBox(i)){
    					fireShowRoiEvent(j,i,e.getStateChange()==ItemEvent.SELECTED);
    					return;
    				}
    	}
    }

    class ListHandler implements ListSelectionListener {
    	public void valueChanged(ListSelectionEvent e) { 
    		if (e.getValueIsAdjusting() == false) {
    			int selectedIndex=tablePanel.getSelectedRow();
    			tablePanel.scrollRectToVisible(tablePanel.getCellRect(selectedIndex,0, true));//!!!selected string always visible 
    			fireSelectDatasetEvent(selectedIndex);
    			//if ((cur_ind>-1)&&(chbUseful.isEnabled())){
    				//try{
    				//	chbUseful.setSelected(tbModel.getBooleanValue(cur_ind, successWord));
    				//}catch (Exception ex){
    				//	Utils.generateErrorMessage("ManualMicControlFrame_.ListHandler:Problem with accessing data usability flag",ex);
    				//}
    				//prevButton.setEnabled(cur_ind>0);
    				///nextButton.setEnabled(cur_ind<(tbModel.getRowCount()-1));
    			//}
    			//visualise(cur_ind);
    		}
    	}
    }


    
    ChbShImgListener checkboxImageListener;
    ChbShRoiListener checkboxRoiListener;

	
	class ImageRoiPanel extends JPanel{
		int nRois;
	    JCheckBox checkboxShowImage;
	    JCheckBox [] checkboxesShowRois;
	    
	    public ImageRoiPanel(String _imageName, String[] _postRoiNames){
	    	super(new GridLayout(0,1));
	    	checkboxShowImage=new JCheckBox(_imageName,true);
	    	Font ofont=checkboxShowImage.getFont();
	    	Font ifont=new Font(ofont.getName(),Font.BOLD,ofont.getSize());
	    	Font rfont=new Font(ofont.getName(),Font.ITALIC,ofont.getSize());
	    		
	    	checkboxShowImage.setFont(ifont);
	    	checkboxShowImage.addItemListener(checkboxImageListener);
	    	this.add(checkboxShowImage);
	    		
	    	nRois=_postRoiNames.length+1;//last checkbox reserved for experimental ROIs
	    	checkboxesShowRois=new JCheckBox[nRois];
	    	for (int i=0;i<nRois-1;i++){
	    		checkboxesShowRois[i]=new JCheckBox(_postRoiNames[i],false);
	    		checkboxesShowRois[i].setFont(rfont);
	    		checkboxesShowRois[i].addItemListener(checkboxRoiListener);
	       		this.add(checkboxesShowRois[i]);
	    	}
			checkboxesShowRois[nRois-1]=new JCheckBox("Exp ROIs",false);
			checkboxesShowRois[nRois-1].setFont(rfont);
			checkboxesShowRois[nRois-1].addItemListener(checkboxRoiListener);
	    	this.add(checkboxesShowRois[nRois-1]);

	    }
	    	
	    	public JCheckBox getImageCheckBox(){
	    		return checkboxShowImage;
	    	}
	    	
	    	public JCheckBox getRoiCheckBox(int _rind){
	    		return checkboxesShowRois[_rind];
	    	}
	    	
	    	public void setRoiCheckBoxEnabled(boolean _state){
	    		for (JCheckBox chb:checkboxesShowRois)
	    			chb.setEnabled(_state);
	    	}
	    }
	
	ImageRoiPanel[] imagePanels;
	
	public MainWindow(TableModel _table,List<BrowserAction> _eventActions){
		super("AutoMic Data Browser");
    	Utils.checkJavaVersion(1.7);
    	checkboxImageListener=new ChbShImgListener();
    	checkboxRoiListener=new ChbShRoiListener();
    	setTable(_table);
    	generateGUI(_eventActions);
	}
	
	private void generateGUI(List<BrowserAction> _eventActions){
		
		
		//KListener Listen=new KListener();
		
		this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        this.setFocusable(true);
        //this.addKeyListener(Listen);
		
		Toolkit kit = Toolkit.getDefaultToolkit();
		this.setLocation( 5,
						 kit.getScreenSize().height - FrameHEIGHT-42);
		this.setSize(kit.getScreenSize().width-5,FrameHEIGHT);
	
		this.setJMenuBar(this.createMenuBar(_eventActions));
		
		JPanel mainPanel=new JPanel(new BorderLayout(10,10)); //this.getContentPane();//Box mainBox = Box.createVerticalBox();
		
		JPanel upperPanel=new JPanel(new BorderLayout());
		
		tablePanel=new JTable(tableModel);
		tablePanel.setPreferredScrollableViewportSize(new Dimension(1800, 100));
		tablePanel.setFillsViewportHeight(true);
		tablePanel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tablePanel.setRowSelectionAllowed(true);
		tablePanel.setColumnSelectionAllowed(false);
		//tablePanel.addKeyListener(Listen);
		tablePanel.getSelectionModel().addListSelectionListener(new ListHandler());
		JScrollPane scrollPane = new JScrollPane(tablePanel);
		upperPanel.add(scrollPane, BorderLayout.CENTER);
		
		mainPanel.add(upperPanel, BorderLayout.PAGE_START);//
		
		Box parBox=Box.createHorizontalBox();
//
//		Box paramBox = Box.createVerticalBox();//new JPanel(new GridLayout(0,1));// Box.createHorizontalBox();
//		chbUseful=new JCheckBox("Use dataset");
//		paramBox.add(chbUseful);
//		chbUseful.setAlignmentX(Box.LEFT_ALIGNMENT);
//		chbUseful.addItemListener(new ChbUseListener());
//		chbUseful.setEnabled(tbModel.hasValueTag(successWord, "BOOL"));
//		if (chbUseful.isEnabled())
//			chbUseful.addItemListener(new ChbUseListener());
//		chbFitImg=new JCheckBox("Fit image to the frame");
//		paramBox.add(chbFitImg);
//		chbFitImg.setAlignmentX(Box.LEFT_ALIGNMENT);
//		chbFitImg.addItemListener(new ChbFitListener());
//		chbRepaintWindows=new JCheckBox("Repaint image windows each time");
//		paramBox.add(chbRepaintWindows);
//		chbRepaintWindows.setAlignmentX(Box.LEFT_ALIGNMENT);
//		chbRepaintWindows.addItemListener(new ChbRepaintListener());
//		chbShowOvl=new JCheckBox("Show overlays",true);
//		paramBox.add(chbShowOvl);
//		chbShowOvl.setAlignmentX(Box.LEFT_ALIGNMENT);
//		chbShowOvl.addItemListener(new ChbShowOvlListener());
//		chbRemRoiPos=new JCheckBox("Remove ROI stack position",false);
//		paramBox.add(chbRemRoiPos);
//		chbRemRoiPos.setAlignmentX(Box.LEFT_ALIGNMENT);
//		JPanel contrButPanel = new JPanel(new GridLayout(0,1));
//		ButtonGroup butGrContr=new ButtonGroup();
//		butContrDef=new JRadioButton("Default Contrast (0-255)");
//		butContrDef.addActionListener(rListener);
//		butContrDef.setActionCommand(sDefContr);
//		butGrContr.add(butContrDef);
//		paramPanel.add(butContrDef);
//		butContrMinMax=new JRadioButton("Min-max contrast");
//		butContrMinMax.addActionListener(rListener);
//		butContrMinMax.setActionCommand(sMinMaxContr);
//		butGrContr.add(butContrMinMax);
//		paramPanel.add(butContrMinMax);
		
		//replacing Button Group with ComboBox
//		paramBox.add(Box.createVerticalGlue());
//		Box contrastBox=Box.createHorizontalBox();
		
//		contrastBox.setAlignmentX(LEFT_ALIGNMENT);
//		contrastBox.setPreferredSize(new Dimension(200,30));

//		contrastBox.add(Box.createHorizontalStrut(3));
//		contrastBox.add(new JLabel("Image contrast"),BorderLayout.WEST);
//		comboContrast=new JComboBox<String>(contrastOptions);
//		comboContrast.addActionListener(contrListener);
//		contrastBox.add(Box.createHorizontalStrut(5));
//		contrastBox.add(comboContrast,BorderLayout.CENTER);
//		contrastBox.add(Box.createHorizontalStrut(20));
//		paramBox.add(contrastBox);
		
//		parBox.add(paramBox);
//
		
		
		
		imagePanels=new ImageRoiPanel[nImages];
		for (int i=0;i<nImages;i++){
			imagePanels[i]=new ImageRoiPanel(imageTags[i],postRoiTags);
			parBox.add(imagePanels[i]);
		}
		
		parBox.setPreferredSize(new Dimension(WIDTH,150));
		mainPanel.add(parBox,BorderLayout.CENTER);//
//
//		Box buttonBox=Box.createHorizontalBox();
//		buttonBox.setAlignmentX(CENTER_ALIGNMENT);
//		buttonBox.setAlignmentY(BOTTOM_ALIGNMENT);
//		
//		buttonBox.add(Box.createGlue());
//		
//		prevButton = new JButton(prevString);
//        prevButton.setActionCommand(prevString);
//        prevButton.addActionListener(new PrevListener());
//        prevButton.setPreferredSize(butDim);
//        prevButton.setEnabled(false);
//        buttonBox.add(prevButton);
//        buttonBox.add(Box.createHorizontalStrut(5));
//
//		nextButton = new JButton(nextString);
//        nextButton.setActionCommand(nextString);
//        nextButton.addActionListener(new NextListener());
//        nextButton.setPreferredSize(butDim);
//        buttonBox.add(nextButton);
//        buttonBox.add(Box.createHorizontalStrut(5));
//		
//		saveButton = new JButton(saveString);
//        saveButton.setActionCommand(saveString);
//        saveButton.addActionListener(new SaveListener());
//        saveButton.setPreferredSize(butDim);
//        buttonBox.add(saveButton);
//
//		plotButton = new JButton(plotString_on);
//        plotButton.setActionCommand(plotString_on);
//        plotButton.addActionListener(new PlotListener());
//        plotButton.setPreferredSize(butDim);
//        buttonBox.add(plotButton);
//
//		plotIdButton = new JButton(plotIdString);
//        plotIdButton.setActionCommand(plotIdString);
//        plotIdButton.addActionListener(new PlotIdListener());
//        plotIdButton.setPreferredSize(butDim);
//        plotIdButton.setEnabled(false);
//        buttonBox.add(plotIdButton);
//
//		getRoiButton = new JButton(getRoiString);
//        getRoiButton.setActionCommand(getRoiString);
//        getRoiButton.addActionListener(new GetRoiListener());
//        getRoiButton.setPreferredSize(butDim);
//        buttonBox.add(getRoiButton);
//        
//        buttonBox.add(Box.createGlue());
//        buttonBox.setPreferredSize(new Dimension(WIDTH,40));
//        
//        
//		mainPanel.add(buttonBox,BorderLayout.PAGE_END);//


		
//		comboContrast.setSelectedIndex(0);
		//butContrDef.setSelected(true);

    	
        Container contPane=this.getContentPane();
    	contPane.add(mainPanel, BorderLayout.CENTER);
        
        //add Status Bar to display RootPath. TO DO later - update if RootPath is changed
		this.statusBar=new JPanel();
		statusBar.setBorder(new BevelBorder(BevelBorder.LOWERED));
		statusBar.setPreferredSize(new Dimension(WIDTH,20));
		statusBar.setLayout(new BoxLayout(statusBar, BoxLayout.X_AXIS));
		statusBarLabel = new JLabel();
		statusBarLabel.setHorizontalAlignment(SwingConstants.LEFT);
		statusBar.add(statusBarLabel);

		
		contPane.add(statusBar,BorderLayout.PAGE_END);//,BorderLayout.PAGE_END
	}
	
	private JMenuBar createMenuBar(List<BrowserAction> _eventActions){
		JMenuBar newMenuBar=new JMenuBar();
		
		//crate menus
		JMenu dataMenu=new JMenu("Data");
		JMenu settingsMenu=new JMenu("Image_Settings");
		JMenu extentionsMenu=new JMenu("Extensions");
		
		//populate menus with actions
		for (BrowserAction _eventAction:_eventActions){
			switch(_eventAction.getActionType()){
				case BrowserAction.DATA_MANIPULATION:						 dataMenu.add(_eventAction); 	  break;
				case BrowserAction.SET_IMAGE_CHOISE_VISUALISATION_SETTINGS:
				case BrowserAction.SET_IMAGE_BOOLEAN_VISUALISATION_SETTINGS: settingsMenu.add(_eventAction);  break;
				case BrowserAction.START_EXTENSION:					 		 extentionsMenu.add(_eventAction);break;
			}
		}
		
		//add menus to the menu bar
		newMenuBar.add(dataMenu);
		newMenuBar.add(settingsMenu);
		newMenuBar.add(extentionsMenu);
		
		return newMenuBar;
	}
	
	public void setTable(TableModel _tableModel){
		tableModel=_tableModel;
		
		imageTags=tableModel.getFileTags("IMG");
		nImages=imageTags.length;
		
		postRoiTags=tableModel.getColumnSpecification().getFileTags("ROI");
		nRois=postRoiTags.length+1;

		//	nextButton.setEnabled(tableModel.getRowCount()>1);
	}
	
	public void writeStatusBarLabel(){
		statusBarLabel.setText(String.format("RootPath: %s;        Dataset index(0 based): %d", tableModel.getRootPath(),tablePanel.getSelectedRow()));
	}
	
	public void setRoiCheckboxesEnabled(int _imageIndex,boolean _state){
		imagePanels[_imageIndex].setRoiCheckBoxEnabled(_state);
	}
	
	public void setSelectedDataset(int _datasetIndex){
		if((_datasetIndex<0)||(_datasetIndex>tableModel.getRowCount()-1))
			return;
		tablePanel.setRowSelectionInterval(_datasetIndex, _datasetIndex);
	}
}
