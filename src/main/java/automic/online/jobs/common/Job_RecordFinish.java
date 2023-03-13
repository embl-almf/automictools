package automic.online.jobs.common;

import automic.online.jobs.Job_Default;

public class Job_RecordFinish  extends Job_Default{
	
	protected void addTableColumns() {
		currentTable.addValueColumn("Success", "BOOL");
		currentTable.addColumn("Date.Time");
	}

	
	
	@Override
	public void postProcessSuccess()throws Exception{
		this.recordSummaryDataset(true);
	}
}
