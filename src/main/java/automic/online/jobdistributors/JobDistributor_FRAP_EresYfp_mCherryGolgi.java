package automic.online.jobdistributors;

import java.util.List;

import ij.IJ;
import ij.ImageJ;
import ij.gui.GenericDialog;
import ij.plugin.PlugIn;
import automic.online.jobs.Job_Default;
import automic.online.jobs.common.Job_AutofocusInit;
import automic.online.jobs.common.Job_GetFRAPFinish;
import automic.online.jobs.eres.Job_GetCell_EresYfp_mCherryGolgi;
import automic.online.jobs.eres.Job_SegERES_HZ_3D;
import automic.table.TableModel;

public class JobDistributor_FRAP_EresYfp_mCherryGolgi extends JobDistributor_Abstract implements PlugIn {
	//protocol specific settings
	private static int zoomPointNumber;
	private static boolean inOut;
	
	
	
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
	
	@Override
	protected TableModel constructTabModel(String _rpth){
		TableModel outTbl=new TableModel(_rpth);

		outTbl.addColumn("Date.Time");
		
		List<Job_Default> JobList=this.getJobList();
		for (Job_Default job:JobList)
			outTbl.addFileColumns(job.getColTag(), "IMG");
		
		outTbl.addFileColumns("Sel.Cell", "ROI");
		
		outTbl.addValueColumn("Zoom.X", "NUM");
		outTbl.addValueColumn("Zoom.Y", "NUM");
		
		outTbl.addValueColumn("Success", "BOOL");
		
		outTbl.addRow(new Object[outTbl.getColumnCount()]);
		return outTbl;
	}
	
	@Override
	protected void putProtocolPreferencesToDialog(GenericDialog _dialog){
		_dialog.addNumericField("Number of zoom positions", zoomPointNumber, 0);
		_dialog.addCheckbox("Getzoom positions in and out of Golgi", inOut);
	}
	
	@Override
	protected void getProtocolPreferencesFromDialog(GenericDialog _dialog){
		zoomPointNumber=(int)_dialog.getNextNumber();
		inOut=_dialog.getNextBoolean();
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
		inOut=true;
	}
	
	/**
	 * main method for debugging.
	 * Sets debug configuration via the method defined for each JobDistributor implementation
	 * Then executes JobDistributor
	 * 
	 */
	public static void main(String[] args) {
		Class<?> clazz = JobDistributor_FRAP_EresYfp_mCherryGolgi.class;

		// start ImageJ
		new ImageJ();

		IJ.runPlugIn(clazz.getName(),"Debug run");
		//IJ.runPlugIn(clazz.getName(),"");

	}
}
