package automic.online.jobs;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import ah.utils.DebugVisualiser;
import ah.utils.ROIManipulator;
import ah.utils.Utils;
import ah.utils.imagefiles.LSMprocessor;
import automic.table.TableModel;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Roi;


/**
 * Describes default behaviour of online image analysis Job
 * All Other Jobs must be extensions of this class redefining methods if required
 * @author Aliaksandr Halavatyi
 *
 */
public class Job_Default {
	
	protected File newImgFile;
	
//	public static boolean saveOvl;
	DebugVisualiser DebugVis=null;
	
	protected boolean Debug;
	protected TableModel curTbl;
	
	protected String imgColumnNm;	//tag of the file columns in the output table where triggering image is stored
	protected String fileTag;		//unique name of the triggering tag
	protected boolean visOnline;	//flag telling whether visualisation should run online

	
	/**
	 * sets protocol, specific settings for this job
	 * @param _fTag			file tag of new file identified
	 * @param _colNm		column Tag of new File identified
	 * @param _visOnline	whether visualisation procedure to be called online
	 */
	public void initialise(String _fTag,String _colNm, boolean _visOnline){
		this.fileTag=_fTag;
		this.imgColumnNm=_colNm;
		this.visOnline=_visOnline;
	}
	
	public String getFileTag(){
		return fileTag;
	}
	
	public String getColTag(){
		return imgColumnNm;
	}
	
	public boolean getVisFlag(){
		return visOnline;
	}
	
	public boolean goodForFnm(String _fnm){
		return _fnm.indexOf(fileTag)>0;
	}
	
	/**
	 * runs image processing
	 */
	public void doJob(int _dind, TableModel _tbl, File _newImgFile, Map<String,Object> _shapedDt, boolean _svOutput)throws Exception{
		curTbl=_tbl;
		//newImgTag=_newImgTag;
		if(_newImgFile==null)//get file from table
			newImgFile=_tbl.getFile(_dind, imgColumnNm, "IMG");
		else
			newImgFile=_newImgFile;
		
		if(!Debug)
			cleanTbl(_dind, curTbl);
		this.getTableInput(_dind);
		this.runProcessing();
		if(_svOutput&&(!Debug))
			this.writeOutput(_dind);
	}
	
//	public void doJob(int _dind, TableModel _tbl, Map<String,Object> _shapedDt, File _newImgFile)throws Exception{
//		this.doJob(_dind,_tbl,_newImgFile, _shapedDt,true);
//	}

	/**
	 * get input from the table required to perform this job
	 * @param _dind row index of the data table
	 */
	protected void getTableInput(int _dind)throws Exception{
		
	}
	
	//nothing to be done on the images by default
	protected void runProcessing()throws Exception{}
	
	/**
	 * default write to table functionality. Saves info about current path
	 * @param _dind dataset index
	 * @throws Exception
	 */
	protected void writeOutput(int _dind)throws Exception{
		curTbl.setFileApth(newImgFile, 0, imgColumnNm, "IMG");
	}
	
	
	/**
	 * visualises results of image analysis. Default behaviour - open and show newly arrived file.
	 */
	public void visualise(int _xvis, int _yvis){
		ImageWindow.setNextLocation(_xvis, _yvis);
		if (newImgFile!=null){
			try{
				ImagePlus img=LSMprocessor.OpenLSM(newImgFile);
				img.show();
			}catch (Exception ex){
				Utils.generErrMsg("Can not run visualisation", ex);
			}
		}
	}
	

	/**
	 * submits command to the microscope. Default behaviour - no feedback communication
	 */
	public void submitCommands(){}
	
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
		
		this.doJob(_dind, _tbl, null,new HashMap<String, Object>(), false);
		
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
		this.visualise(0,0);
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

	protected static Roi[] getRoisForImg(File _imgFl)throws Exception{
		File roiFl=new File(_imgFl.getParent(),ROIManipulator.changeExt(_imgFl.getName()));
		return (roiFl.exists())?ROIManipulator.flsToRois(roiFl):null;
	}
}


