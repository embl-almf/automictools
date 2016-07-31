package automic.online.jobs.common;

import automic.online.jobs.Job_Default;

public class Job_RecordFinish  extends Job_Default{
	
	@Override
	public void postProcessSuccess()throws Exception{
		this.recordSummaryDataset(true);
	}
}
