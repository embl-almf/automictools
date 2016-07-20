package automic.online.jobdistributors;

import java.util.List;

import ij.IJ;
import ij.ImageJ;
import ij.gui.GenericDialog;
import ij.plugin.PlugIn;
import automic.online.jobs.Job_Default;
import automic.online.jobs.Job_AutofocusInit;
import automic.online.jobs.Job_GetZoomPoints_EresYfp_VsvgCfp_manual;
//import automic.online.jobs.Job_SegERES_HZ_3D_Cargo;
import automic.online.jobs.Job_SegERES_HZ_3D_Cargo_ForTimelapse;
import automic.online.jobs.Job_GetFRAPFinish;
import automic.table.TableModel;

public class JobDistributor_FRAP_EresYfp_VsvgCfp_timepalse_manual extends JobDistributor_Abstract implements PlugIn {
	//protocol specific settings
	private static int zoomPointNumber;
	
	
	@Override
	protected void fillJobList(){
		super.addImageJob(Job_AutofocusInit.class,		"DE_1_","AFocus",	true);
	
		Job_GetZoomPoints_EresYfp_VsvgCfp_manual jobCellYfpCfp=new Job_GetZoomPoints_EresYfp_VsvgCfp_manual();
		jobCellYfpCfp.setNumberOfFocusPoints(zoomPointNumber);
		super.addImageJob(jobCellYfpCfp,		"DE_2_", "Z1.CFPYFP",	true);
		
		super.addImageJob(Job_SegERES_HZ_3D_Cargo_ForTimelapse.class,	"TR1_1_", "HZ.CFPYFP",	true);
		super.addImageJob(Job_GetFRAPFinish.class,					"TR2_1_", "Time.CFPYFP",false);
	}
	
	@Override
	protected TableModel constructTabModel(String _rpth){
		TableModel outTbl=new TableModel(_rpth);

		outTbl.addColumn("Date.Time");
		
		List<Job_Default> JobList=this.getJobList();
		for (Job_Default job:JobList)
			outTbl.addFileColumns(job.getColTag(), "IMG");
		
		outTbl.addValueColumn("Zoom.X", "NUM");
		outTbl.addValueColumn("Zoom.Y", "NUM");
		
		outTbl.addValueColumn("Success", "BOOL");
		
		outTbl.addRow(new Object[outTbl.getColumnCount()]);
		return outTbl;
	}
	
	@Override
	protected void putProtocolPreferencesToDialog(GenericDialog _dialog){
		_dialog.addNumericField("Number of zoom positions", zoomPointNumber, 0);
	}

	@Override
	protected void getProtocolPreferencesFromDialog(GenericDialog _dialog){
		zoomPointNumber=(int)_dialog.getNextNumber();
	}
	
	@Override
	protected boolean showDialogInDebugRun(){
		return false;
	}
	
	@Override
	protected void setDebugConfiguration(){
		final String searchPath="C:/tempDat/AutoFRAP_test";
		this.setGeneralOptions(searchPath, true, false);
		
		zoomPointNumber=6;
	}


	/**
	 * main method for debugging.
	 * Sets debug configuration via the method defined for each JobDistributor implementation
	 * Then executes JobDistributor
	 * 
	 */
	public static void main(String[] args) {
		Class<?> clazz = JobDistributor_FRAP_EresYfp_VsvgCfp_timepalse_manual.class;

		// start ImageJ
		new ImageJ();

		IJ.runPlugIn(clazz.getName(),"Debug run");
		//IJ.runPlugIn(clazz.getName(),"");}
	}
}
