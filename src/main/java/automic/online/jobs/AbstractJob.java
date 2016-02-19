package automic.online.jobs;

import java.io.File;
import java.util.HashMap;

import ah.utils.DebugVisualiser;
import automic.table.AutoMicTableModel;
import ij.ImagePlus;

public abstract class AbstractJob {
	
	//public static abstract String[] cols;
	
	public static boolean saveOvl;
	DebugVisualiser DebugVis=null;
	
	protected boolean Debug;
	protected AutoMicTableModel curTbl;
	/**
	 * runs image processing
	 */
	public void doJob(int _dind, AutoMicTableModel _tbl)throws Exception{
		curTbl=_tbl;
		this.InputFromTbl(_dind);
		this.runProcessing();
		this.OutputToTbl(_dind);
	}
	
	public void doJob(AutoMicTableModel _tbl)throws Exception{
		this.doJob(0,_tbl);
	}
	
	protected abstract void InputFromTbl(int _dind)throws Exception;
	
	protected abstract void runProcessing()throws Exception;
	
	protected abstract void OutputToTbl(int _dind)throws Exception;
	
	public HashMap<String,String> getOutputFlTags(){return null;}//to Override when necessary
	
	public HashMap<String,String> getOutputValTags(){return null;}
	
	/**
	 * visualises results of image analysis
	 */
	public abstract void visualise(int _xvis, int _yvis)throws Exception;
	
	public void visualise()throws Exception{
		this.visualise(0,0);
	}
	
	/**
	 * submits command to the microscope
	 */
	public abstract void submitCommands();
	
	/**
	 * test job on the given DataSet in the table
	 * @param _dind
	 * @param _tbl
	 */
	public void testJobMicTable(int _dind, AutoMicTableModel _tbl)throws Exception{
		boolean tempDebug=Debug;
		Debug=true;
		saveOvl=false;
		doJob(_dind,_tbl);
		Debug=tempDebug;
	}
	
	public void testJobMicTable(int _dind, String _tblPth, String _tblFnm)throws Exception{
		AutoMicTableModel tbl=new AutoMicTableModel(new File(_tblPth,_tblFnm));
		this.testJobMicTable(_dind, tbl);
	}

	public void testJobMicTable(String _imgNm, String _imgTag, AutoMicTableModel _tbl)throws Exception{
		final int dind=_tbl.getDIndByFnm(_imgNm, _imgTag, "IMG");
		this.testJobMicTable(dind, _tbl);
	}
	
	public void testJobMicTable(String _imgNm, String _imgTag, File _tblFl)throws Exception{
		AutoMicTableModel tbl=new AutoMicTableModel(_tblFl);
		final int dind=tbl.getDIndByFnm(_imgNm, _imgTag, "IMG");
		this.testJobMicTable(dind, tbl);
		
	}
	
	protected void ShowDebug(ImagePlus _img, String _title)throws Exception{
		if (!Debug) return;
		this.visualise();
		if (DebugVis==null) DebugVis=new DebugVisualiser(3,10,10,2);
		DebugVis.addImage(_img, _title);
	}
		

	
}


