package unsorted;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.table.AbstractTableModel;

public class AutoFRAPTableModel extends AbstractTableModel {
	public static final String delim="\t";
	public static final String NullString=""; 
	public static final String rootw="root";

	public static final String[] ECols={"Date_and_time",
										"PathName_AQ",
										"FileName_AQ",
										"PathName_AL",
										"FileName_AL",
										"PathName_TR1",
										"FileName_TR1",
										"PathName_TR2",
										"FileName_TR2",
										"Nucleus_X",
										"Nucleus_Y",
										"Golgi_X",
										"Golgi_Y",
										"Zoom_X",
										"Zoom_Y",
										"Success"};
	private static final int n_exp_col=ECols.length;
	private Map<String, Integer> cMap;// = new HashMap<String, int>();

	private String rootpath;
	private int ncol;
	private String[] columnNames;// = {};
    private Object[][] data;// = {};
    private String[][] sdata;
	
	/**
	 * creates a new table for the record of experimental data 
	 */
	public AutoFRAPTableModel(int _dnum, String _rpth){
		ncol=n_exp_col;
		columnNames=ECols;
		cMap=new HashMap<String, Integer>(ECols.length);
		sdata=new String[_dnum][];
		for (int i=0;i<ncol;i++){
			cMap.put(ECols[i], i);
		}
		for (int j=0;j<_dnum;j++){
			sdata[j]=new String[ncol];		
		}
		data=(Object[][])sdata;
		rootpath=new File(_rpth).getAbsolutePath();
	}

	public AutoFRAPTableModel(int _dnum, String _rpth, String [] _cnames){
		ncol=_cnames.length;
		columnNames=_cnames;
		cMap=new HashMap<String, Integer>(ncol);
		sdata=new String[_dnum][];
		for (int i=0;i<ncol;i++){
			cMap.put(_cnames[i], i);
		}
		for (int j=0;j<_dnum;j++){
			sdata[j]=new String[ncol];		
		}
		data=(Object[][])sdata;
		rootpath=new File(_rpth).getAbsolutePath();
	}
	
	
	public AutoFRAPTableModel(File _fl)throws Exception{
		if(!_fl.isFile()) throw new Exception("AutoFRAPTableModel: File does not exist");
		BufferedReader buff_read=null;
		try{
			buff_read = new BufferedReader(new FileReader(_fl));
		}catch (Exception e){
			throw new Exception("AutoFRAPTableModel: Unable to open input file.");
		}
		String fline;
		fline=buff_read.readLine();// read title line
		columnNames=fline.split(delim);
		ncol=columnNames.length;
		
		String[] splLine;
		List<String[]> lst=new ArrayList<String[]>();
		fline=buff_read.readLine();// read first data line
		while((fline!=null)&&(!fline.equals(""))){
			splLine=fline.split(delim,-1);
//			for (String s:splLine){
//				if(s==null)
//					s=NullString;
//			}
			lst.add(splLine);
			fline=buff_read.readLine();// read next data line
		}
		buff_read.close();
		data=lst.toArray(new String[lst.size()][]);
		sdata=(String[][])data;

		//find indexes for the columnNames
//		for (int i=0;i<ncol;i++){
//			switch(columnNames[i]){
//			
//			}
//		}
		//initialise hashmap
		cMap=new HashMap<String, Integer>(ncol);
		for (int i=0;i<ncol;i++){
			cMap.put(columnNames[i],i);
			//cMap.put(ECols[i], null);
		}
//		//put real indexes
//		for (int i=0;i<ncol;i++){
//			if (cMap.containsKey(columnNames[i])){
//				cMap.put(columnNames[i],i);
//			}
//		}
		rootpath=_fl.getParent();
	}
	

	public void WriteNew(File _fl, boolean _writeData) throws Exception{
  		_fl.createNewFile();
		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl));
		for (int i=0;i<ncol;i++){
			if (i>0)
				bufsumfl.write(delim);
			bufsumfl.write(columnNames[i]);
		}
		
		if (_writeData){
			for (int i=0;i<data.length;i++){
				bufsumfl.newLine();
				for (int j=0;j<ncol;j++){
					if (j>0)
						bufsumfl.write(delim);
					if (data[i][j]==null)
						bufsumfl.write(NullString);
					else
						bufsumfl.write((String)data[i][j]);
				}
			}
		}
		bufsumfl.close();
	}
	
	public void AddRecToFl(File _fl, int _dataInd)throws Exception{
		_fl.setReadable(true);
		_fl.setWritable(true);

		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl,true));
		bufsumfl.newLine();
		for (int j=0;j<ncol;j++){
			if (j>0)
				bufsumfl.write(delim);
			if (sdata[_dataInd][j]==null)
				bufsumfl.write(NullString);
			else
				bufsumfl.write(sdata[_dataInd][j]);
		}
		bufsumfl.close();
	}
	
	public void WriteRecordOnline(String _pth, String _fnm, int _dataInd)throws Exception{
		this.setStringValue(new Date().toString(), "Date_and_time", _dataInd);
		File fl=new File(_pth,_fnm);
		if (!fl.exists())
			this.WriteNew(fl,false);
		this.AddRecToFl(fl, _dataInd);
	}
	
	public void cleanRec(int _dataInd)throws Exception{
		for (int j=0;j<ncol;j++){
			sdata[_dataInd][j]=NullString;
		}
	}
	
	public void CleanHighZoomRec(int _dataInd)throws Exception{
		this.setStringValue(NullString, "PathName_TR1", _dataInd);
		this.setStringValue(NullString, "FileName_TR1", _dataInd);
		this.setStringValue(NullString, "PathName_TR2", _dataInd);
		this.setStringValue(NullString, "FileName_TR2", _dataInd);
		this.setStringValue(NullString, "Zoom_X", _dataInd);
		this.setStringValue(NullString, "Zoom_Y", _dataInd);
		this.setStringValue(NullString, "Success", _dataInd);
	}
	
	public String getStringValue(String _colNm, int _idat)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getStringValue: dataset index is out of bounds");
		int colInd=-1;
		if (cMap.get(_colNm)==null)
			throw new Exception("AutoFRAPTableModel.getStringValue: column is not found");
		else
			colInd=cMap.get(_colNm);
		return sdata[_idat][colInd];
	}
	
	public void setStringValue(String _val, String _colNm, int _idat)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getStringValue: dataset index is out of bounds");
		int colInd=-1;
		if (cMap.get(_colNm)==null)
			throw new Exception("AutoFRAPTableModel.getStringValue: column is not found");
		else
			colInd=cMap.get(_colNm);
		sdata[_idat][colInd]=_val;
		
	}
	
	
	public String getFileName(int _num, String _tag){
		if ((_num<0)||(_num>(getRowCount()-1)))
			return null;
		
		int icol=-1;
		
		if(_tag.equals("AQ")){
			icol=cMap.get("FileName_AQ");
		}else if (_tag=="AL"){
			icol=cMap.get("FileName_AL");
		}else if (_tag=="TR1"){
			icol=cMap.get("FileName_TR1");
		}else if (_tag=="TR2"){
			icol=cMap.get("FileName_TR2");
		}

		if (icol<0)
			return null;
		return sdata[_num][icol];
	}

	public String getPathName(int _num, String _tag){
		if ((_num<0)||(_num>(getRowCount()-1)))
			return null;
		
		int icol=-1;
		
		if(_tag.equals("AQ")){
			icol=cMap.get("PathName_AQ");
		}else if (_tag=="AL"){
			icol=cMap.get("PathName_AL");
		}else if (_tag=="TR1"){
			icol=cMap.get("PathName_TR1");
		}else if (_tag=="TR2"){
			icol=cMap.get("PathName_TR2");
		}

		if (icol<0)
			return null;
		return sdata[_num][icol];
	}

	
	
	public int getSuccess (int _ind){
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			return -1000;
		int icol=cMap.get("Success");
		if (icol<0)
			return -1001;
		if (data[_ind][icol]==null)
			return -1002;
		if (sdata[_ind][icol].equals(""))
			return -1003;
		
		return Integer.parseInt(sdata[_ind][icol]);
	}
	
	public void setSuccess(int _ind, boolean _succ){
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			return;
		int icol=cMap.get("Success");
		if (icol<0)
			return;
		if (_succ)
			sdata[_ind][icol]="1";
		else
			sdata[_ind][icol]="0";
	}
	
	public void setSuccess(int _ind, int _succ){
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			return;
		int icol=cMap.get("Success");
		if (icol<0)
			return;
		sdata[_ind][icol]=Integer.toString(_succ);
	}
	
	public File getFile(int _ind, String _tag){
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			return null;

		File fl=new File(getPathName(_ind,_tag).replace(rootw,rootpath),getFileName(_ind,_tag));
		if (fl.exists())
			return fl;
		
		return null;
	}
	
	public String getFileAPth(int _ind, String _tag){
		return getFile(_ind,_tag).getAbsolutePath();
	}
	
	double getZoomX(int _ind){
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			return -5;
		int icol;
		if(cMap.get("Zoom_X")==null)
			return -6;
		else
			icol=cMap.get("Zoom_X");
		
		String s=sdata[_ind][icol];
		if (s==null)return -7;
		if (s.equals(NullString))return -8;
		return Double.parseDouble(s);
	}
	double getZoomY(int _ind){
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			return -5;
		int icol;
		if(cMap.get("Zoom_Y")==null)
			return -6;
		else
			icol=cMap.get("Zoom_Y");
		
		String s=sdata[_ind][icol];
		if (s==null)return -7;
		if (s.equals(NullString))return -8;
		return Double.parseDouble(s);
	}
	
	public void setFileApth(int _ind,String _apth,String _tag)throws Exception{
		this.setFileApth(_ind, new File(_apth),_tag);
	}
	
	public void setFileApth(int _ind,File _fl,String _tag)throws Exception{
		if ((_ind<0)||(_ind>=this.getRowCount()))
			throw new Exception("AutoFRAPTableModel.setFileApth: index out of order");

		if ((!cMap.containsKey("PathName_"+_tag))||(!cMap.containsKey("FileName_"+_tag)))
			throw new Exception("AutoFRAPTableModel.setFileApth: unknown tag");

		int ipth=cMap.get("PathName_"+_tag);
		int ifnm=cMap.get("FileName_"+_tag);
		
		String  rpth,fnm;
		if(_fl==null){
			rpth=NullString;
			fnm=NullString;
		}
		else{
			rpth=_fl.getParent();
			if(rpth!=null)
				rpth=rpth.replace(rootpath, rootw);
			else
				rpth=NullString;
			fnm=_fl.getName();
		}
		
		data[_ind][ipth]=rpth;
		data[_ind][ifnm]=fnm;
	}
	
	public void refresh(Object[][] objects){
	    //make the changes to the table, then call fireTableChanged
	    fireTableChanged(null);
	}
	
	public double[] getDoubColumn(int _cnum)throws Exception{
		int ndat=this.getRowCount();
		double[] res=new double[ndat];
		
		for (int i=0;i<ndat;i++){
			res[i]=Double.parseDouble(sdata[i][_cnum]);
		}
		return res;
	}
	
	
    public int getColumnCount() {
        return ncol;//columnNames.length;
    }

    public int getRowCount() {
        return data.length;
    }

    public String getColumnName(int col) {
        return columnNames[col];
    }
    public String [] getColumnNames() {
        return columnNames;
    }

    
    public Object getValueAt(int row, int col) {
        return data[row][col];
    }


}
