package unsorted;
import java.util.Date;
import java.io.File;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.lang.Exception;


public class AutoFRAP_record_CellProfiler_Annotation{
	private static final String delim="\t";
	private static final String rootw="root\\";
	public static String sumfl_base="summary_";		//summary file basename
	
	private String rootpath;
	private String ExpName="trash";			//records go to the "trash" file in case in case experiment name is not initialised  
	
	//fields of the table
	private String dt="";
	private String PathName_AQ="";
	private String FileName_AQ="";
	private String PathName_AL="";
	private String FileName_AL="";
	private String PathName_TR1="";
	private String FileName_TR1="";
	private String PathName_TR2="";
	private String FileName_TR2="";
	public double nucX=-1;
	public double nucY=-1;
	public double golgiX=-1;
	public double golgiY=-1;
	public double zoomX=-1;
	public double zoomY=-1;
	private int success=-1;
	
	public AutoFRAP_record_CellProfiler_Annotation(){
	}
	
	public AutoFRAP_record_CellProfiler_Annotation(String _root){
		this();
		this.rootpath=_root;
	}
	
	public AutoFRAP_record_CellProfiler_Annotation(String _root, String _line){
		this(_root);
		String [] flds=_line.split(delim);
		dt=flds[0];
		
		PathName_AQ=flds[1];
	    FileName_AQ=flds[2];

	    PathName_AL=flds[3];
	    FileName_AL=flds[4];

	    PathName_TR1=flds[5];
	    FileName_TR1=flds[6];

	    PathName_TR2=flds[7];
	    FileName_TR2=flds[8];
		
		nucX=Double.parseDouble(flds[9]);
		nucX=Double.parseDouble(flds[10]);

		golgiX=Double.parseDouble(flds[11]);
		golgiY=Double.parseDouble(flds[12]);

		zoomX=Double.parseDouble(flds[13]);
		zoomY=Double.parseDouble(flds[14]);

		success=Integer.parseInt(flds[15]);
	}
	
	public String getFileAPth(String _tag){
		File fl=null;
		if(_tag=="AQ"){
			fl=new File(PathName_AQ.replace(rootw,rootpath+"\\"),FileName_AQ);
		}else if (_tag=="AL"){
			fl=new File(PathName_AL.replace(rootw,rootpath+"\\"),FileName_AL);			
		}else if (_tag=="TR1"){
			fl=new File(PathName_TR1.replace(rootw,rootpath+"\\"),FileName_TR1);
		}else if (_tag=="TR2"){
			fl=new File(PathName_TR2.replace(rootw,rootpath+"\\"),FileName_TR2);
		}
		
		if (fl.exists())
			return fl.getAbsolutePath();
		
		return null;
	}
	
	public void CleanHighZoomRec(){
		PathName_TR1="";
		FileName_TR1="";
		PathName_TR2="";
		FileName_TR2="";
		zoomX=-1;
		zoomY=-1;
		success=-1;
	}
	
	public String getFileName(String _tag){
		if(_tag=="AQ"){
			return FileName_AQ;
		}else if (_tag=="AL"){
			return FileName_AL;
		}else if (_tag=="TR1"){
			return FileName_TR1;
		}else if (_tag=="TR2"){
			return FileName_TR2;
		}
		return null;
	}
	
	public int getSuccess(){
		return success;
	}
	
	public void setAQpath(String _AQpath) throws Exception{
		if (!_AQpath.startsWith(rootpath)) throw new Exception();
		File fl=new File(_AQpath.replace(rootpath, rootw));
		PathName_AQ=fl.getParent();
		FileName_AQ=fl.getName();
		ExpName=FileName_AQ.substring(0, FileName_AQ.indexOf("_AQ_"));
	}
	
	public void setALpath(String _ALpath)throws Exception{
		if (!_ALpath.startsWith(rootpath)) throw new Exception();
		File fl=new File(_ALpath.replace(rootpath, rootw));
		PathName_AL=fl.getParent();
		FileName_AL=fl.getName();
	}
	
	public void setTR1path(String _TR1path)throws Exception{
		if (!_TR1path.startsWith(rootpath)) throw new Exception();
		File fl=new File(_TR1path.replace(rootpath, rootw));
		PathName_TR1=fl.getParent();
		FileName_TR1=fl.getName();

	}
	public void setTR2path(String _TR2path)throws Exception{
		if (!_TR2path.startsWith(rootpath)) throw new Exception();
		File fl=new File(_TR2path.replace(rootpath, rootw));
		PathName_TR2=fl.getParent();
		FileName_TR2=fl.getName();
	}
	
	public void setNucPos(double _x,double _y){
		nucX=_x;
		nucY=_y;
	}

	public void setGolgiPos(double _x,double _y){
		golgiX=_x;
		golgiY=_y;
	}
	
	public void setZoomPos(double _x,double _y){
		zoomX=_x;
		zoomY=_y;
	}
	
	public void setSuccess(boolean _succ){
		if (_succ)
			success=1;
		else
			success=0;
		
	}
	
	public void createSummFl(File _sumfl) throws Exception{
  		_sumfl.createNewFile();
		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_sumfl));
		bufsumfl.write("Date and time");
		bufsumfl.write(delim);

		bufsumfl.write("PathName_AQ");
		bufsumfl.write(delim);
		bufsumfl.write("FileName_AQ");
		bufsumfl.write(delim);

		bufsumfl.write("PathName_AL");
		bufsumfl.write(delim);
		bufsumfl.write("FileName_AL");
		bufsumfl.write(delim);

		bufsumfl.write("PathName_TR1");
		bufsumfl.write(delim);
		bufsumfl.write("FileName_TR1");
		bufsumfl.write(delim);

		bufsumfl.write("PathName_TR2");
		bufsumfl.write(delim);
		bufsumfl.write("FileName_TR2");
		bufsumfl.write(delim);

		bufsumfl.write("Nucleus_X");
		bufsumfl.write(delim);
		bufsumfl.write("Nucleus_Y");
		bufsumfl.write(delim);
		
		bufsumfl.write("Golgi_X");
		bufsumfl.write(delim);
		bufsumfl.write("Golgi_Y");
		bufsumfl.write(delim);
		
		bufsumfl.write("Zoom_X");
		bufsumfl.write(delim);
		bufsumfl.write("Zoom_Y");
		bufsumfl.write(delim);
		bufsumfl.write("Success");
		bufsumfl.close();
		
	}
	
	public void addRecordToFl(File _fl)throws Exception{
		dt=new Date().toString();
	
		_fl.setReadable(true);
	    _fl.setWritable(true);
	    if(!_fl.exists())
	    	createSummFl(_fl);
	    BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl,true));
		bufsumfl.newLine();
	    bufsumfl.write(dt);
		bufsumfl.write(delim);

		bufsumfl.write(PathName_AQ);
		bufsumfl.write(delim);
	    bufsumfl.write(FileName_AQ);
		bufsumfl.write(delim);

	    bufsumfl.write(PathName_AL);
		bufsumfl.write(delim);
	    bufsumfl.write(FileName_AL);
		bufsumfl.write(delim);

	    bufsumfl.write(PathName_TR1);
		bufsumfl.write(delim);
	    bufsumfl.write(FileName_TR1);
		bufsumfl.write(delim);

	    bufsumfl.write(PathName_TR2);
		bufsumfl.write(delim);
	    bufsumfl.write(FileName_TR2);
		bufsumfl.write(delim);
		
		bufsumfl.write(Double.valueOf(nucX).toString());
		bufsumfl.write(delim);
		bufsumfl.write(Double.valueOf(nucY).toString());
		bufsumfl.write(delim);
		
		bufsumfl.write(Double.valueOf(golgiX).toString());
		bufsumfl.write(delim);
		bufsumfl.write(Double.valueOf(golgiY).toString());
		bufsumfl.write(delim);

		bufsumfl.write(Double.valueOf(zoomX).toString());
		bufsumfl.write(delim);
		bufsumfl.write(Double.valueOf(zoomY).toString());
		bufsumfl.write(delim);
		bufsumfl.write(Integer.valueOf(success).toString());
		
		bufsumfl.close();
		
	}

	public void addRecordToFl()throws Exception{

	    File sumfl=new File(rootpath,sumfl_base+ExpName+".txt");
	    this.addRecordToFl(sumfl);
	    return;
	}

	public void addRecordToFl(boolean _succ)throws Exception{
		this.setSuccess(_succ);
		this.addRecordToFl();
	}
	

}
