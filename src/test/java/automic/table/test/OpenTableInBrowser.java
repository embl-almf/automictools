package automic.table.test;


import java.io.File;

import automic.table.ManualControlFrame;
import automic.table.TableModel;
import ij.ImageJ;

public abstract class OpenTableInBrowser {
	
	
	//static String fileLocation="X:/group/ALMFstuff/Aliaksandr/test_data/patternFormationTest";
	
	public static void main(String[] args)throws Exception{
		
		new ImageJ();
		
		//TableModel tbl=new TableModel(fileLocation);
		
		
		
		//new ManualControlFrame(tbl).setVisible(true);
		new ManualControlFrame().setVisible(true);
		
	}
}
