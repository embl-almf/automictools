package automic.online.jobdistributors;

import java.util.List;

import ij.IJ;
import ij.ImageJ;
import ij.plugin.PlugIn;
import automic.online.jobs.Job_Default;
import automic.online.jobs.Job_AutofocusInit;
import automic.online.jobs.Job_GetCellYfp;
import automic.online.jobs.Job_SegERES_HZ_3D;
import automic.online.jobs.Job_GetFRAPFinish;
import automic.table.TableModel;

public class JobDistributor_EresFrapYfp extends JobDistributor_Abstract implements PlugIn {
	//private static int pnum=6;
	
	
	@Override
	protected void fillJobList(){
		super.addImgJob(Job_AutofocusInit.class,"DE_1_","AFocus",	true);
		super.addImgJob(Job_Default.class,		"DE_2_", "Z1.A647",	false);
		super.addImgJob(Job_GetCellYfp.class,	"DE_3_", "Z1.YFP",	true);
		
		super.addImgJob(Job_SegERES_HZ_3D.class,"TR1_1_", "HZ.YFP",	true);
		super.addImgJob(Job_GetFRAPFinish.class,"TR2_1_", "FRAP.YFP",false);
		
		//SharedData.put("Number of zoom points", pnum);
		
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
		
		pth="C:\\Halavatyi_Work\\temp_data\\Afrap";
		showDemo=true;
		//pnum=1;

		IJ.runPlugIn(clazz.getName(),"no dialog");
		//IJ.runPlugIn(clazz.getName(),"");

	}
}
