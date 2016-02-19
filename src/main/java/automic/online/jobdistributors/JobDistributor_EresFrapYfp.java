package automic.online.jobdistributors;

import ij.plugin.PlugIn;

import automic.online.jobs.Job_AutofocusInit;
import automic.online.jobs.Job_GetCellYfp;
import automic.online.jobs.Job_GetERESFRAP;
import automic.table.AutoMicTableModel;

public class JobDistributor_EresFrapYfp extends JobDistributor_Abstract implements PlugIn {

	protected void constructJobList(){
		super.addImgJob("DE_1_","AFocus", Job_AutofocusInit.class);
		super.addImgJob("DE_2_", "Z1.A647");
		super.addImgJob("DE_3_", "Z1.YFP",Job_GetCellYfp.class);
		super.addImgJob("TR1_1_", "HZ.YFP",Job_GetERESFRAP.class);
		super.addImgJob("TR2_1_", "HZ.YFP");
		
	}
	
	protected void constructTabModel(){
		outTbl=new AutoMicTableModel(1, pth, ColTags, eRois,null, zm, succ,null, dt);
		
	}



	//abstract method does not assume debugging "main" method
}
