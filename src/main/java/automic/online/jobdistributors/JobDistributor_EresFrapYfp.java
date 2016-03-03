package automic.online.jobdistributors;

import java.util.List;

import ij.IJ;
import ij.ImageJ;
import ij.plugin.PlugIn;
import automic.online.jobs.AbstractJob;
import automic.online.jobs.Job_AutofocusInit;
import automic.online.jobs.Job_GetCellYfp;
import automic.online.jobs.Job_GetERESFRAP;
import automic.online.jobs.Job_GetFRAPFinish;
import automic.online.jobs.Job_NothingToDo;
import automic.table.TableModel;

public class JobDistributor_EresFrapYfp extends JobDistributor_Abstract implements PlugIn {

	@Override
	protected void fillJobList(){
		super.addImgJob("DE_1_","AFocus", Job_AutofocusInit.class);
		super.addImgJob("DE_2_", "Z1.A647", Job_NothingToDo.class);
		super.addImgJob("DE_3_", "Z1.YFP",Job_GetCellYfp.class);
		
		super.addImgJob("TR1_1_", "HZ.YFP",Job_GetERESFRAP.class);
		super.addImgJob("TR2_1_", "HZ.YFP",Job_GetFRAPFinish.class);
		
	}
	
	
	protected TableModel constructTabModel(String _rpth){
		TableModel outTbl=new TableModel(_rpth);

		outTbl.addColumn("Date.Time");
		
		List<AbstractJob> JobList=this.getJobList();
		for (AbstractJob job:JobList)
			outTbl.addFileColumns(job.getColTag(), "IMG");
		
//		for (HashJobImg hjob:JobList){
//			job=hjob.getJob();
//			for (tagDef tDef)
//		}
		
		
		outTbl.addValColumn("Success", "BOOL");
		
		outTbl.addRow(new Object[outTbl.getColumnCount()]);
		return outTbl;
	}



	/**
	 * main method for debugging
	 */
	public static void main(String[] args) {
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = JobDistributor_EresFrapYfp.class;
		//String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		//String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		//System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// run the plugin
		IJ.runPlugIn(clazz.getName(),"no dialog");
		//IJ.runPlugIn(clazz.getName(),"");

	}
}
