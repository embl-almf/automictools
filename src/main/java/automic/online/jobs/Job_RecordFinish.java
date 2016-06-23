package automic.online.jobs;

public class Job_RecordFinish  extends Job_Default{
	
	@Override
	public void postProcessSuccess()throws Exception{
		this.recordSummaryDataset(true);
	}
}
