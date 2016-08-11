package automic.table.browser;

import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.BevelBorder;

import automic.table.TableModel;
import automic.table.browser.AutomicBrowser.ChbFitListener;
import automic.table.browser.AutomicBrowser.ChbRepaintListener;
import automic.table.browser.AutomicBrowser.ChbShowOvlListener;
import automic.table.browser.AutomicBrowser.ChbUseListener;
import automic.table.browser.AutomicBrowser.GetRoiListener;
import automic.table.browser.AutomicBrowser.KListener;
import automic.table.browser.AutomicBrowser.ListHandler;
import automic.table.browser.AutomicBrowser.NextListener;
import automic.table.browser.AutomicBrowser.PlotIdListener;
import automic.table.browser.AutomicBrowser.PlotListener;
import automic.table.browser.AutomicBrowser.PrevListener;
import automic.table.browser.AutomicBrowser.SaveListener;
import automic.utils.Utils;

@SuppressWarnings("serial")
public class MainWindow extends JFrame{
	private static final String nextString="Next>>";
	private static final String prevString="<<prev";
	private static final String saveString="Save";
	private static final String plotString_on="Show plot";
//	private static final String plotString_off="Hide plot";
	private static final String plotIdString="Get point";
	private static final String getRoiString="Get post Rois";
	
	private final String[] contrastOptions={"No adjustment","Default range","Min_max"}; 
//	private static final String sDefContr="Default contrast";
//	private static final String sMinMaxContr="Min-Max contrast";
	
	/**hight of frame in pixels when it is created*/
	public static final int FrameHEIGHT = 400;
	
	private JButton nextButton;
	private JButton prevButton;
	private JButton saveButton;
	private JButton plotButton;
	private JButton plotIdButton;
	private JButton getRoiButton;
	
//	private JCheckBox chbUseful;
	private JCheckBox chbFitImg;
	private JCheckBox chbRepaintWindows;
	private JCheckBox chbShowOvl;
	private JCheckBox chbRemRoiPos;
//	private JRadioButton butContrDef;
//	private JRadioButton butContrMinMax;
	private JComboBox<String> comboContrast;


	private JTable tablePanel;
	private TableModel tableModel;
	
	private JPanel statusBar;
	private JLabel statusBarLabel;
	
	private static final Dimension butDim=new Dimension(100,20);
	
	class ImgRoiPanel extends JPanel{
		int nPostRois;
	    JCheckBox chbShImg;
	    JCheckBox [] chbsShowRois;
	    	
	    public ImgRoiPanel(String _imgNm, String[] _postRoiNms){
	    	super(new GridLayout(0,1));
	    	chbShImg=new JCheckBox(_imgNm,true);
	    	Font ofont=chbShImg.getFont();
	    	Font ifont=new Font(ofont.getName(),Font.BOLD,ofont.getSize());
	    	Font rfont=new Font(ofont.getName(),Font.ITALIC,ofont.getSize());
	    		
	    	chbShImg.setFont(ifont);
	    	chbShImg.addItemListener(chbImgListener);
	    	this.add(chbShImg);
	    		
	    	nPostRois=_postRoiNms.length;
	    	chbsShowRois=new JCheckBox[nPostRois+1];//last checkbox reserved for experimental ROIs
	    	for (int i=0;i<nPostRois;i++){
	    		chbsShowRois[i]=new JCheckBox(_postRoiNms[i],false);
	    		chbsShowRois[i].setFont(rfont);
	    		chbsShowRois[i].addItemListener(chbRoiListener);
	       		this.add(chbsShowRois[i]);
	    	}
			chbsShowRois[nPostRois]=new JCheckBox("Exp ROIs",false);
			chbsShowRois[nPostRois].setFont(rfont);
			chbsShowRois[nPostRois].addItemListener(chbRoiListener);
	    	this.add(chbsShowRois[nPostRois]);

	    }
	    	
	    	public JCheckBox getchbImg(){
	    		return chbShImg;
	    	}
	    	
	    	public JCheckBox getchbRoi(int _rind){
	    		return chbsShowRois[_rind];
	    	}
	    	
	    	public void setchbRoiEnabled(boolean _state){
	    		for (JCheckBox chb:chbsShowRois)
	    			chb.setEnabled(_state);
	    	}
	    }
	
	ImgRoiPanel[] ImgPanels;
	
	public MainWindow(){
		super("AutoMic Data Browser");
    	Utils.checkJavaVersion(1.7);
    	
    	generateGUI();
	}
	
	private void generateGUI(){
		KListener Listen=new KListener();
		
		this.setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        this.setFocusable(true);
        this.addKeyListener(Listen);
		
		Toolkit kit = Toolkit.getDefaultToolkit();
		this.setLocation( 5,
						 kit.getScreenSize().height - FrameHEIGHT-42);
		this.setSize(kit.getScreenSize().width-5,FrameHEIGHT);
		
		JPanel mainPanel=new JPanel(new BorderLayout(10,10)); //this.getContentPane();//Box mainBox = Box.createVerticalBox();
		
		JPanel upperPanel=new JPanel(new BorderLayout());
		
		tablePanel=new JTable();
		tablePanel.setPreferredScrollableViewportSize(new Dimension(1800, 100));
		tablePanel.setFillsViewportHeight(true);
		tablePanel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tablePanel.setRowSelectionAllowed(true);
		tablePanel.setColumnSelectionAllowed(false);
		tablePanel.addKeyListener(Listen);
		tablePanel.getSelectionModel().addListSelectionListener(new ListHandler());
		JScrollPane scrollPane = new JScrollPane(tablePanel);
		upperPanel.add(scrollPane, BorderLayout.CENTER);
		
		mainPanel.add(upperPanel, BorderLayout.PAGE_START);//
		
		Box parBox=Box.createHorizontalBox();
//
		Box paramBox = Box.createVerticalBox();//new JPanel(new GridLayout(0,1));// Box.createHorizontalBox();
//		chbUseful=new JCheckBox("Use dataset");
//		paramBox.add(chbUseful);
//		chbUseful.setAlignmentX(Box.LEFT_ALIGNMENT);
//		chbUseful.addItemListener(new ChbUseListener());
//		chbUseful.setEnabled(tbModel.hasValueTag(successWord, "BOOL"));
//		if (chbUseful.isEnabled())
//			chbUseful.addItemListener(new ChbUseListener());
		chbFitImg=new JCheckBox("Fit image to the frame");
		paramBox.add(chbFitImg);
		chbFitImg.setAlignmentX(Box.LEFT_ALIGNMENT);
		chbFitImg.addItemListener(new ChbFitListener());
		chbRepaintWindows=new JCheckBox("Repaint image windows each time");
		paramBox.add(chbRepaintWindows);
		chbRepaintWindows.setAlignmentX(Box.LEFT_ALIGNMENT);
		chbRepaintWindows.addItemListener(new ChbRepaintListener());
		chbShowOvl=new JCheckBox("Show overlays",true);
		paramBox.add(chbShowOvl);
		chbShowOvl.setAlignmentX(Box.LEFT_ALIGNMENT);
		chbShowOvl.addItemListener(new ChbShowOvlListener());
		chbRemRoiPos=new JCheckBox("Remove ROI stack position",false);
		paramBox.add(chbRemRoiPos);
		chbRemRoiPos.setAlignmentX(Box.LEFT_ALIGNMENT);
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
		paramBox.add(Box.createVerticalGlue());
		Box contrastBox=Box.createHorizontalBox();
		
		contrastBox.setAlignmentX(LEFT_ALIGNMENT);
		contrastBox.setPreferredSize(new Dimension(200,30));

		contrastBox.add(Box.createHorizontalStrut(3));
		contrastBox.add(new JLabel("Image contrast"),BorderLayout.WEST);
		comboContrast=new JComboBox<String>(contrastOptions);
		comboContrast.addActionListener(contrListener);
		contrastBox.add(Box.createHorizontalStrut(5));
		contrastBox.add(comboContrast,BorderLayout.CENTER);
		contrastBox.add(Box.createHorizontalStrut(20));
		paramBox.add(contrastBox);
		
		parBox.add(paramBox);
//
		ImgPanels=new ImgRoiPanel[nImg];
		for (int i=0;i<nImg;i++){
			ImgPanels[i]=new ImgRoiPanel(ImgTags[i],PostRoiTags);
			parBox.add(ImgPanels[i]);
		}
		
		parBox.setPreferredSize(new Dimension(WIDTH,150));
		mainPanel.add(parBox,BorderLayout.CENTER);//
//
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
        
        
		mainPanel.add(buttonBox,BorderLayout.PAGE_END);//


		
		comboContrast.setSelectedIndex(0);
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
	
	public void setTable(TableModel _tableModel){
		tableModel=_tableModel;
		tablePanel.setModel(tableModel);
    	if (tableModel.getRowCount()>0)
			tablePanel.setRowSelectionInterval(0,0);
    	nextButton.setEnabled(tableModel.getRowCount()>1);
 
        	
    	writeStatusBarLabel();
    	
	}
	
	private void writeStatusBarLabel(){
		statusBarLabel.setText(String.format("RootPath: %s; Table index(0 based): %d", tableModel.getRootPath(),tablePanel.getSelectedRow()));
	}


}
