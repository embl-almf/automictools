package automic.online.jobs;

import java.io.File;
import java.util.HashMap;

import ah.utils.DebugVisualiser;
import ah.utils.ROIManipulator;
import automic.table.TableModel;
import ij.ImagePlus;
import ij.gui.Roi;

public abstract class AbstractJob {
	public class tagDef{
		public String tag;
		public String type;
	};
	
	protected tagDef[] outFileTags={};
	protected tagDef[] outValTags={};
	//public static abstract String[] cols;
	
	protected File newImgFile;
	
//	public static boolean saveOvl;
	DebugVisualiser DebugVis=null;
	
	protected boolean Debug;
	protected TableModel curTbl;
	
	protected String imgColumnNm;
	protected String fileTag;

	
	/**
	 * sets file tag and column name tag for the table
	 * @param _fTag 	file tag of new file identified
	 * @param _colNm	column Tag of new File identified
	 */
	public void setTags(String _fTag,String _colNm){
		this.fileTag=_fTag;
		this.imgColumnNm=_colNm;
	}
	
	public String getFileTag(){
		return fileTag;
	}
	
	public String getColTag(){
		return imgColumnNm;
	}
	
	public boolean goodForFnm(String _fnm){
		return _fnm.indexOf(fileTag)>0;
	}
	
	
	/**
	 * runs image processing
	 */
	public void doJob(int _dind, TableModel _tbl, File _newImgFile, boolean _svOutput)throws Exception{
		curTbl=_tbl;
		//newImgTag=_newImgTag;
		if(_newImgFile==null)//get file from table
			newImgFile=_tbl.getFile(_dind, imgColumnNm, "IMG");
		else
			newImgFile=_newImgFile;
		
		cleanTbl(_dind, curTbl);
		this.getInput(_dind);
		this.runProcessing();
		if(_svOutput)
			this.writeOutput(_dind);
	}
	
	public void doJob(int _dind, TableModel _tbl, File _newImgFile)throws Exception{
		this.doJob(_dind,_tbl,_newImgFile,true);
	}

	protected abstract void getInput(int _dind)throws Exception;
	
	protected abstract void runProcessing()throws Exception;
	
	/**
	 * default write to table functionality. Saves info about current path
	 * @param _dind dataset index
	 * @throws Exception
	 */
	protected void writeOutput(int _dind)throws Exception{
		curTbl.setFileApth(newImgFile, 0, imgColumnNm, "IMG");
	}
	
//	public HashMap<String,String> getOutputFlTags(){return null;}//to Override when necessary
	
//	public HashMap<String,String> getOutputValTags(){return null;}
	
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
	public void testJobMicTable(int _dind, TableModel _tbl)throws Exception{
		boolean tempDebug=Debug;
		Debug=true;
//		saveOvl=false;

		//in test case do not clean table and do not write output
		
		this.doJob(_dind, _tbl, null, false);
		
		Debug=tempDebug;
	}
	
	/**
	 * this function cleans outdated information in the record.
	 * JobDistributor runs it before adding current file path
	 * By default does nothing. Override only when required
	 */
	public void cleanTbl(int _dind, TableModel _tbl){
		
	}
	
	public void testJobMicTable(int _dind, String _tblPth, String _tblFnm)throws Exception{
		TableModel tbl=new TableModel(new File(_tblPth,_tblFnm));
		this.testJobMicTable(_dind, tbl);
	}

	public void testJobMicTable(String _imgNm, String _imgTag, TableModel _tbl)throws Exception{
		final int dind=_tbl.getDIndByFnm(_imgNm, _imgTag, "IMG");
		this.testJobMicTable(dind, _tbl);
	}
	
	public void testJobMicTable(String _imgNm, String _imgTag, File _tblFl)throws Exception{
		TableModel tbl=new TableModel(_tblFl);
		final int dind=tbl.getDIndByFnm(_imgNm, _imgTag, "IMG");
		this.testJobMicTable(dind, tbl);
		
	}
	
	protected void ShowDebug(ImagePlus _img, String _title)throws Exception{
		if (!Debug) return;
		this.visualise();
		if (DebugVis==null) DebugVis=new DebugVisualiser(3,10,10,2);
		DebugVis.addImage(_img, _title);
	}
		
	protected static void svRoisForImg(File _imgFl,Roi[] _rs)throws Exception{
		ROIManipulator.svRoisToFl(_imgFl.getParent(), ROIManipulator.changeExt(_imgFl.getName()), _rs);
	}

	protected static void svRoiForImg(File _imgFl,Roi _r)throws Exception{
		Roi[] rs=new Roi[1];
		rs[0]=_r;
		ROIManipulator.svRoisToFl(_imgFl.getParent(), ROIManipulator.changeExt(_imgFl.getName()), rs);
	}

	
	protected static Roi[] getOvlForImg(File _imgFl)throws Exception{
		File roiFl=new File(_imgFl.getParent(),ROIManipulator.changeExt(_imgFl.getName()));
		return (roiFl.exists())?ROIManipulator.flsToRois(roiFl):null;
	}
	
	public tagDef[] getFileTags(){
		return outFileTags;
	}
	
	public tagDef[] getValTags(){
		return outValTags;
	}
}


