package automic.online.jobs;

import automic.table.TableModel;

public class Job_NothingToDo  extends AbstractJob{
	
	@Override
	protected void getInput(int _dind)throws Exception{
	}
	
	@Override
	protected void runProcessing()throws Exception{
	}
	
//	@Override
//	protected void writeOutput(int _dind)throws Exception{
//		super.writeOutput(_dind);
//	}

	@Override
	public void visualise(int _xvis, int _yvis)throws Exception{
	}
	
	@Override
	public void submitCommands(){}
	
	@Override
	public void cleanTbl(int _dind, TableModel _tbl){}
}
