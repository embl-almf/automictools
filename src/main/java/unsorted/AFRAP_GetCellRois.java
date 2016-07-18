package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.plugin.PlugIn;
import ij.gui.Roi;

import java.awt.Color;
import java.lang.Exception;

import automic.table.TableModel;
import automic.utils.FileUtils;
import automic.utils.Utils;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;


public class AFRAP_GetCellRois implements PlugIn {

//	private static boolean DEBUG=false;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	
	private static String sumpth;
	private static String roipth;
	private static String inSummNm;
	private static String outSummNm;
	
	TableModel tbl=null;

	
//	private File inFl;
//	private File outFl;
	

//	private String[] AdditCols={
//		//"Dataset",
//		"PathName_Cell_ROI",
//		"FileName_Cell_ROI",
//	};
	private static final String AdditRoiTag="Cell";
	
	
	
	@Override
	public void run(String arg) {
		//perform quantifications
		try{
			ProcessData();
		}catch (Exception ex){
			Utils.generateErrorMessage("AFRAP_GetCellRois:Data Processing Raised an expression", ex);
		}
		IJ.log("Plugin finished");
	}
	
	private void ProcessData() throws Exception{//expects that all initialisations are done
		tbl= new TableModel(new File(sumpth,inSummNm));
		tbl.addFileColumns(AdditRoiTag, "ROI");//tbl.AddCols(AdditCols);
		int ndat=tbl.getRowCount();
		
		for (int i=0;i<ndat;i++){
			IJ.log("i="+i);
			getCellRoi(i);
		}
		tbl.writeNewFile(outSummNm,true);
	}
	
	private void getCellRoi(int _ind)throws Exception{
		Roi[] expRois;
		Roi[] cellRoiSv=new Roi[1];
		cellRoiSv[0]=null;
		final String cellNm="Cell"+(_ind+1);
		
		//check if AL image exists
		File imgFl=tbl.getFile(_ind, "AL", "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;
		
		//load corresponding Rois
		expRois=ROIManipulator2D.flsToRois(imgFl.getParent(),FileUtils.cutExtension(tbl.getFileName(_ind, "AL", "IMG")));
		if (expRois==null) return;
		
		//identify cell Roi. Should be not a point roi with a yellow stroke
		for (Roi r:expRois){
			Color cl=r.getStrokeColor();
			if (cl==null)continue;
			if(cl.equals(Color.YELLOW)){
				cellRoiSv[0]=r;
				break;
			}
		}
		
		//save identified ROI(if any)
		if (cellRoiSv[0]==null) return;
		ROIManipulator2D.removeSliceInfo(cellRoiSv);
		ROIManipulator2D.saveRoisToFile(roipth, cellNm, cellRoiSv);
		
		//Add record to the table
		tbl.setFileAbsolutePath(new File(roipth,cellNm+".zip"), _ind, "Cell", "ROI");
	}
	

	
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = AFRAP_GetCellRois.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		
		// run the plugin
		sumpth="C:\\tempDat\\2colExp\\Latest WT\\23012015__AutoFRAP__Sec23 Golgi A1 low\\Analysis_October_2015";
		roipth="C:\\tempDat\\2colExp\\Latest WT\\23012015__AutoFRAP__Sec23 Golgi A1 low\\Analysis_October_2015\\CellRois_2FRAPs";
		inSummNm="summary_tst8_cells_2fraps_form.txt";
		outSummNm="summary_tst8_cells_2fraps_form_cells.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
