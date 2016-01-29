import ij.IJ;

import java.util.ArrayList;
import java.util.List;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.lang.Exception;


public class RecordFileHandler{
	public static String sumfl_base="summary_";		//summary file basename
	
	public static AutoFRAP_record_CellProfiler_Annotation[] ReadFile(File _fl) throws Exception{
		if (!_fl.exists())
			return null;
		
		String dir=_fl.getParent();
		List<AutoFRAP_record_CellProfiler_Annotation> lst=new ArrayList<AutoFRAP_record_CellProfiler_Annotation>();

		BufferedReader buff_read=null;
		try{
			buff_read = new BufferedReader(new FileReader(_fl));
		}catch (Exception e){
			IJ.error("Unable to open input file.");
			return null;
		}
		String fline;
		fline=buff_read.readLine();// read title line
		fline=buff_read.readLine();// read first data line
		
		//IJ.redirectErrorMessages(true);
		AutoFRAP_record_CellProfiler_Annotation s;
		while((fline!=null)&&(!fline.equals(""))){
			s=new AutoFRAP_record_CellProfiler_Annotation(dir,fline);
			if (s!=null)
				lst.add(s);
//			else{
//				IJ.error("Error in summary file");
//				throw new Exception();
//			}
			fline=buff_read.readLine();// read next data line

		}
		buff_read.close();
		
		
		return lst.toArray(new AutoFRAP_record_CellProfiler_Annotation[lst.size()]);
		
	}
	
	public static void WriteFile(File _fl,AutoFRAP_record_CellProfiler_Annotation[] _darr)throws Exception{
		if (_fl.exists()) _fl.delete();
		int n=_darr.length;
		for(int i=0;i<n;i++)
			_darr[i].addRecordToFl(_fl);
	}

}
