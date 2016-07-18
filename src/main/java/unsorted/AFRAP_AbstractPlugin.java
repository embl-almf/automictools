package unsorted;


import ij.IJ;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;

import java.lang.Exception;

import automic.table.TableProcessor_obsolete;
import automic.utils.Utils;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;

public abstract class AFRAP_AbstractPlugin implements PlugIn {
//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	public static String sumpth;
	public static String inSummNm;
	public static String outSummNm;
	
	protected TableProcessor_obsolete tbl=null;
	
	public String[] AdditImages={};
	public String[] AdditRois={};
	public String[] AdditTxts={};
	public String[] AdditNums={};
	public String[] AdditBools={};
	public String[] AdditFacts={};
	public String[] AdditFields={};

	protected abstract void InitialiseAnalysis();
	
	@Override
	public void run(String arg) {
		long startT=System.currentTimeMillis();
		//perform quantifications
		try{
			ProcessData();
		}catch (Exception ex){
			Utils.generateErrorMessage("AFRAP_GetCellData:Data Processing Raised an expression", ex);
		}
		IJ.log("Plugin finished");
		IJ.log("Processing time = "+(System.currentTimeMillis()-startT)/1000F+" s");
	}
	
	private void ProcessData() throws Exception{//expects that all initialisations are done
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		rm.setVisible(false);
		
		InitialiseAnalysis();
		
		tbl= new TableProcessor_obsolete(new File(sumpth,inSummNm),AdditImages,AdditRois,AdditTxts,AdditNums,AdditBools,AdditFacts,AdditFields);
		
		int ndat=tbl.getRowCount();
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			DoWithDataset(i);

		}
		
		if(outSummNm!=null)
			tbl.writeNewFile(outSummNm,true);
		rm.setVisible(true);
	}
	
	protected abstract void DoWithDataset(int _dind)throws Exception;
}
