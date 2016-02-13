
import ij.IJ;
import ij.plugin.PlugIn;
import ij.plugin.frame.RoiManager;

import java.lang.Exception;

import ah.utils.ROIManipulator;
import ah.utils.Utils;
import automic.table.AutoMicTableProcessor;

import java.io.File;

public abstract class AFRAP_AbstractPlugin implements PlugIn {
//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	protected static String sumpth;
	protected static String inSummNm;
	protected static String outSummNm;
	
	AutoMicTableProcessor tbl=null;
	
	protected String[] AdditImages={};
	protected String[] AdditRois={};
	protected String[] AdditTxts={};
	protected String[] AdditNums={};
	protected String[] AdditBools={};
	protected String[] AdditFacts={};
	protected String[] AdditFields={};

	protected abstract void InitialiseAnalysis();
	
	@Override
	public void run(String arg) {
		long startT=System.currentTimeMillis();
		//perform quantifications
		try{
			ProcessData();
		}catch (Exception ex){
			Utils.generErrMsg("AFRAP_GetCellData:Data Processing Raised an expression", ex);
		}
		IJ.log("Plugin finished");
		IJ.log("Processing time = "+(System.currentTimeMillis()-startT)/1000F+" s");
	}
	
	private void ProcessData() throws Exception{//expects that all initialisations are done
		RoiManager rm=ROIManipulator.getEmptyRm();
		rm.setVisible(false);
		
		InitialiseAnalysis();
		
		tbl= new AutoMicTableProcessor(new File(sumpth,inSummNm),AdditImages,AdditRois,AdditTxts,AdditNums,AdditBools,AdditFacts,AdditFields);
		
		int ndat=tbl.getRowCount();
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			DoWithDataset(i);

		}
		
		if(outSummNm!=null)
			tbl.WriteNew(new File(sumpth,outSummNm),true);
		rm.setVisible(true);
	}
	
	protected abstract void DoWithDataset(int _dind)throws Exception;
}
