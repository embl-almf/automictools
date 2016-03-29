package automic.online.jobdistributors;

import java.util.List;

import ij.IJ;
import ij.ImageJ;
import ij.gui.GenericDialog;
import ij.plugin.PlugIn;
import automic.online.jobs.Job_Default;
import automic.online.jobs.Job_AutofocusInit;
//import automic.online.jobs.Job_GetCell_EresYfp;
import automic.online.jobs.Job_GetCell_EresYfp_mCherryGolgi;
import automic.online.jobs.Job_SegERES_HZ_3D;
import automic.online.jobs.Job_GetFRAPFinish;
import automic.table.TableModel;

public class JobDistributor_FRAP_EresYfp_mCherryGolgi extends JobDistributor_Abstract implements PlugIn {
	private static int zoomPointNumber=4;
	private static boolean inOut=true;
	
	
	@Override
	protected void fillJobList(){
		super.addImageJob(Job_AutofocusInit.class,	"DE_1_","AFocus",	true);
		super.addImageJob(Job_Default.class,		"DE_2_", "Z1.A647",	false);
		super.addImageJob(Job_Default.class,		"DE_3_", "Z1.mCherry",	false);
		
		Job_GetCell_EresYfp_mCherryGolgi jobCellYfpGld=new Job_GetCell_EresYfp_mCherryGolgi();
		jobCellYfpGld.setNumberOfFocusPoints(zoomPointNumber);
		jobCellYfpGld.setInOut(inOut);
		super.addImageJob(jobCellYfpGld,				"DE_4_", "Z1.YFP",	true);
		
		super.addImageJob(Job_SegERES_HZ_3D.class,	"TR1_1_", "HZ.YFP",	true);
		super.addImageJob(Job_GetFRAPFinish.class,	"TR2_1_", "FRAP.YFP",false);
				
	}
	
	
	protected TableModel constructTabModel(String _rpth){
		TableModel outTbl=new TableModel(_rpth);

		outTbl.addColumn("Date.Time");
		
		List<Job_Default> JobList=this.getJobList();
		for (Job_Default job:JobList)
			outTbl.addFileColumns(job.getColTag(), "IMG");
		
//		for (HashJobImg hjob:JobList){
//			job=hjob.getJob();
//			for (tagDef tDef)
//		}
		
		outTbl.addFileColumns("Sel.Cell", "ROI");
		
		outTbl.addValueColumn("Zoom.X", "NUM");
		outTbl.addValueColumn("Zoom.Y", "NUM");
		
		outTbl.addValueColumn("Success", "BOOL");
		
		outTbl.addRow(new Object[outTbl.getColumnCount()]);
		return outTbl;
	}
	
	protected void putProtocolPreferencesToDialog(GenericDialog _dialog){
		_dialog.addNumericField("Number of zoom positions", zoomPointNumber, 0);
		_dialog.addCheckbox("Getzoom positions in and out of Golgi", inOut);
	}
	
	protected void getProtocolPreferencesFromDialog(GenericDialog _dialog){
		zoomPointNumber=(int)_dialog.getNextNumber();
		inOut=_dialog.getNextBoolean();
	}


	/**
	 * main method for debugging
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = JobDistributor_FRAP_EresYfp_mCherryGolgi.class;
		//String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		//String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		//System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// run the plugin
		
		pth="C:/tempDat/AutoFRAP_test";
		showDemo=true;
		zoomPointNumber=6;
		inOut=true;

		IJ.runPlugIn(clazz.getName(),""/*"no dialog"*/);
		//IJ.runPlugIn(clazz.getName(),"");

	}
	
	
//	super.addImageJob(Job_AutofocusInit.class,"DE_1_","AFocus",	true);
//	super.addImageJob(Job_Default.class,		"DE_2_", "Z1.A647",	false);
//	super.addImageJob(Job_GetCellYfpCfp.class,"DE_3_", "Z1.YFP",	true);
//	
//	super.addImageJob(Job_SegERES_HZ_3D_Cargo.class,"TR1_1_", "HZ.YFP",	true);
//	super.addImageJob(Job_GetFRAPFinish.class,"TR2_1_", "FRAP.YFP",false);
}
