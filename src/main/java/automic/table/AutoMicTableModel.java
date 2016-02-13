package automic.table;

import ij.IJ;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.table.AbstractTableModel;

import org.apache.commons.lang3.ArrayUtils;

import ah.utils.Utils;

/**
 * A class to store and manipulate summary tables from the datasets for Automated Microscopy experiments.
 * Based on AutoFRAPTableModel class
 * Last Update: 04/10/2015
 * @author Aliasandr Halavatyi
 * 
 *
 */

@SuppressWarnings("serial")
public class AutoMicTableModel extends AbstractTableModel {
	public static final String delim="\t";
	public static final String NullString=""; 
	public static final String rootw="root";
	
	public static final List<String> fileTypes=Arrays.asList("IMG","ROI","TXT");			//identifiable types of files
	public static final List<String> valTypes=Arrays.asList("NUM","BOOL","FACT");// = {};	//identifiable types of values
	public static final int nFileTypes=fileTypes.size();
	public static final int nValTypes= valTypes.size();

	/**
	 *Inner class for specifying column properties
	 *Contains List of column names, Tags for different column types and methods for manipulation with column names 
	 */
	class ColSpec{
		private List<String> columnNames;// = {};
		private List<List<String>> fileTags=new ArrayList<List<String>>(nFileTypes);
		private List<List<String>> valTags=new ArrayList<List<String>>(nValTypes);
		
		private static final String tagPattern="([a-zA-Z0-9+-.]+)";
		private Pattern[] PatternsFPth=new Pattern[nFileTypes];		//pattern for path headers
		private Pattern[] PatternsFnm= new Pattern[nFileTypes];		//pattern for file name headers
		private Pattern[] PatternsVals=new Pattern[nValTypes];		//pattern for value headers
		//these patterns have to be nonmodifiable. can we make them we fix them and initialise in the beginning? Method genStaticFields has to be called only once and not each time when instance is created
		
		public ColSpec(List<String> _colNames){
			genStaticFields();
			columnNames=_colNames;
			identifyTags(columnNames);
		}
		
		public ColSpec(String[] _colNames){
			this(new ArrayList<String>(Arrays.asList(_colNames)));
		}
		
		public ColSpec(String [] _imgTags, String[] _roiTags,String[] _txtTags,
				   String[] _numTags, String[] _boolTags, String[] _factTags, String[] _otherNames){
			
			genStaticFields();

			int i;
			List<String> targList;
			//specify tags lists
			if (_imgTags!=null){
				targList=fileTags.get(fileTypes.indexOf("IMG"));
				for (String tg:_imgTags)
					targList.add(tg);
			}
			
			if (_roiTags!=null){
				targList=fileTags.get(fileTypes.indexOf("ROI"));
				for (String tg:_roiTags)
					targList.add(tg);
			}
				
			if (_txtTags!=null){
				targList=fileTags.get(fileTypes.indexOf("TXT"));
				for (String tg:_txtTags)
					targList.add(tg);
			}
			
			if (_numTags!=null){
				targList=valTags.get(valTypes.indexOf("NUM"));
				for (String tg:_numTags)
					targList.add(tg);
			}

			if (_boolTags!=null){
				targList=valTags.get(valTypes.indexOf("BOOL"));
				for (String tg:_boolTags)
					targList.add(tg);
			}
			
			if (_factTags!=null){
				targList=valTags.get(valTypes.indexOf("FACT"));
				for (String tg:_factTags)
					targList.add(tg);
			}
			
			
			//make and fill columns list
			columnNames= new ArrayList<String>();
			for (i=0;i<nFileTypes;i++)
				for (String tg:fileTags.get(i)){
					columnNames.add("PathName_"+tg+"_"+fileTypes.get(i));
					columnNames.add("FileName_"+tg+"_"+fileTypes.get(i));
				}
			
			for (i=0;i<nValTypes;i++)
				for (String tg:valTags.get(i))
					columnNames.add(tg+"_"+valTypes.get(i));

			if (_otherNames!=null)
				for (String s:_otherNames)
					columnNames.add(s);
			
		}
		
		private void genStaticFields(){
			int i;
			//columnSpecificTags can contain only letters or digits
			for (i=0;i<nFileTypes;i++){
				PatternsFPth[i]=Pattern.compile("PathName_"+tagPattern+"_"+fileTypes.get(i));
				PatternsFnm[i]=Pattern.compile("FileName_"+tagPattern+"_"+fileTypes.get(i));
				fileTags.add(new ArrayList<String>());
			}
			for (i=0;i<nValTypes;i++){
				PatternsVals[i]=Pattern.compile(tagPattern+"_"+valTypes.get(i));
				valTags.add(new ArrayList<String>());
			}
		}
		
		/**
		 * identify tags belonging to the different categories
		 */
		private void identifyTags(List<String> _cNames){
			int i;
			Matcher mt;
			String tst;
			for (String cn:_cNames){
				for(i=0;i<nFileTypes;i++){
					mt=PatternsFPth[i].matcher(cn);
					if(mt.matches()){
						tst=cn.replaceFirst("Path", "File");
						if(columnNames.contains(tst)){
							fileTags.get(i).add(mt.group(1));
							break;
						}
					}
				}
				for(i=0;i<nValTypes;i++){
					mt=PatternsVals[i].matcher(cn);
					if(mt.matches()){
						valTags.get(i).add(mt.group(1));
						break;
					}
				}
			}//for (String cn:columnNames)
		}
		
		public void AddCols(String[] _adCols){
			if (_adCols==null) return;
			for (String s:_adCols)
				columnNames.add(s);
			this.identifyTags(Arrays.asList(_adCols));
		}
		
		public int getNCol(){
			return columnNames.size();
		}
		public boolean hasFileTag(String _tag, String _type){
			int typeInd=fileTypes.indexOf(_type);
			if (typeInd<0) return false;
			return fileTags.get(typeInd).contains(_tag);
			
		}

		public boolean hasValTag(String _tag, String _type){
			int typeInd=valTypes.indexOf(_type);
			if (typeInd<0) return false;
			return valTags.get(typeInd).contains(_tag);
		}
		
		public int getColInd(String _columnName){
			return columnNames.indexOf(_columnName);
		}
		
		public int getPathColInd(String _tag, String _type){
			int typeInd=fileTypes.indexOf(_type);
			if (typeInd<0) return -1;
			String expectNm=PatternsFPth[typeInd].pattern().replace(tagPattern,_tag);
			return columnNames.indexOf(expectNm);
		}

		public int getFileColInd(String _tag, String _type){
			int typeInd=fileTypes.indexOf(_type);
			if (typeInd<0) return -1;
			String expectNm=PatternsFnm[typeInd].pattern().replace(tagPattern,_tag);
			return columnNames.indexOf(expectNm);
		}
		
		public int getValColInd(String _tag, String _type){
			int typeInd=valTypes.indexOf(_type);
			if (typeInd<0) return -1;
			String expectNm=PatternsVals[typeInd].pattern().replace(tagPattern,_tag);
			return columnNames.indexOf(expectNm);
		}
		
		public String[] getFileTags(String _type){
			int typeInd=fileTypes.indexOf(_type);
			if (typeInd<0) return null;
			List <String> trgList=fileTags.get(typeInd);
			return trgList.toArray(new String[trgList.size()]);
		}

		public String[] getValTags(String _type){
			int typeInd=valTypes.indexOf(_type);
			if (typeInd<0) return null;
			List <String> trgList=valTags.get(typeInd);
			return trgList.toArray(new String[trgList.size()]);
		}

		
		public String[] getColumnNames(){
			return columnNames.toArray(new String[columnNames.size()]);
		}
		
		public String getColName(int _ind)throws Exception{
			return columnNames.get(_ind);
		}
	}
	
	ColSpec colSpec;
	
	
	

	private String rootpath;
	private int ncol;
    private Object[][] data;// = {};
    private String[][] sdata;
	
	/**
	 * creates a new table for the record of experimental data 
	 */

    public AutoMicTableModel(int _dnum, String _rpth, List<String> _lNames){
		colSpec=new ColSpec(_lNames);
		ncol=colSpec.getNCol();
		sdata=new String[_dnum][];

		for (int j=0;j<_dnum;j++){
			sdata[j]=new String[ncol];		
		}
		data=(Object[][])sdata;
		rootpath=new File(_rpth).getAbsolutePath();
    }
    
	
	public AutoMicTableModel(int _dnum, String _rpth, String [] _cNames){
		this (_dnum,_rpth,Arrays.asList(_cNames));
	}
	
	public AutoMicTableModel(int _dnum, String _rpth, String [] _imgNames, String[] _roiNames,
							String[] _txtNames, String[] _numNames, String[] _boolNames,String[] _factNames, String[] _otherNames){

		colSpec=new ColSpec(_imgNames,_roiNames,_txtNames,_numNames,_boolNames,_factNames,_otherNames);
		ncol=colSpec.getNCol();
		sdata=new String[_dnum][];

		for (int j=0;j<_dnum;j++){
			sdata[j]=new String[ncol];		
		}
		data=(Object[][])sdata;
		rootpath=new File(_rpth).getAbsolutePath();
	}
	
	
	public AutoMicTableModel(File _fl)throws Exception{
		if(!_fl.isFile()) throw new Exception("AutoFRAPTableModel: File does not exist");
		BufferedReader buff_read=null;
		try{
			buff_read = new BufferedReader(new FileReader(_fl));
		}catch (Exception e){
			throw new Exception("AutoFRAPTableModel: Unable to open input file.");
		}
		String fline;
		fline=buff_read.readLine();// read title line
		colSpec=new ColSpec(fline.split(delim));
		ncol=colSpec.getNCol();
		
		String[] splLine;
		List<String[]> lst=new ArrayList<String[]>();
		fline=buff_read.readLine();// read first data line
		while((fline!=null)&&(!fline.equals(""))){
			splLine=fline.split(delim,-1);
			lst.add(splLine);
			fline=buff_read.readLine();// read next data line
		}
		buff_read.close();
		data=lst.toArray(new String[lst.size()][]);
		sdata=(String[][])data;

		rootpath=_fl.getParent();
	}
	

	public void AddCol (String _tag, String _type)throws Exception{
		if(_tag==null) throw new Exception("AutoMicTableModel.AddCol:tag can not be null");
		String[] adCols;
		
		if (_type==null){
			adCols=new String[1];
			adCols[0]=_tag;
		}else if (fileTypes.contains(_type)){
			adCols=new String[2];
			adCols[0]="PathName_"+_tag+"_"+_type;
			adCols[1]="FileName_"+_tag+"_"+_type;
		}else if (valTypes.contains(_type)){
			adCols=new String[1];
			adCols[0]=_tag+"_"+_type;
		}else
			throw new Exception("AutoMicTableModel.AddCol:unidentified type");
		this.AddCols(adCols);
	}
	
	public void AddCols (String[] _adTitles){
		if (_adTitles==null)return;
		int nAd=_adTitles.length;
		if (nAd==0)return;
		colSpec.AddCols(_adTitles);
		ncol+=nAd;
		String [] AdData=new String[nAd];
		for (int i=0;i<nAd;i++)
			AdData[i]=NullString;
		
		int ndata=this.getRowCount();
		for (int j=0;j<ndata;j++)
			sdata[j]=ArrayUtils.addAll(sdata[j], AdData);
	}
	
	public void WriteNew(File _fl, boolean _writeData) throws Exception{
  		_fl.createNewFile();
		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(_fl));
		for (int i=0;i<ncol;i++){
			if (i>0)
				bufsumfl.write(delim);
			bufsumfl.write(colSpec.getColName(i));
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
		//this.setStringValue(new Date().toString(), "Date_and_time", _dataInd);
		File fl=new File(_pth,_fnm);
		if (!fl.exists())
			this.WriteNew(fl,false);
		this.AddRecToFl(fl, _dataInd);
	}
	
	public String getRootPath(){
		return rootpath;
	}
	
	public void cleanRec(int _dataInd)throws Exception{
		for (int j=0;j<ncol;j++)
			sdata[_dataInd][j]=NullString;
		this.fireTableRowsUpdated(_dataInd, _dataInd);//to update table in the viewer
	}

	public void cleanCol(String _colNm)throws Exception{
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("AutoFRAPTableModel.cleanCol: column is not found");
		this.cleanCol(colInd);
	}
	
	public void cleanCol(int _colInd)throws Exception{
		for (int i=0;i<ncol;i++){
			sdata[i][_colInd]=NullString;
		}
		this.fireTableDataChanged();//to update table in the viewer
	}
	
	public void cleanRecField(int _dataInd, int _colInd)throws Exception{
		sdata[_dataInd][_colInd]=NullString;
		this.fireTableCellUpdated(_dataInd, _colInd);//to update table in the viewer
	}
	
	public void cleanRecField(int _dataInd, String _colNm)throws Exception{
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("AutoFRAPTableModel.cleanCol: column is not found");
		this.cleanRecField(_dataInd, colInd);
	}
	
	public void cleanFileRec(int _dataInd, String _tag, String _type)throws Exception{
		int ipth=colSpec.getPathColInd(_tag, _type);
		int ifnm=colSpec.getFileColInd(_tag, _type);
		
		this.cleanRecField(_dataInd, ipth);
		this.cleanRecField(_dataInd, ifnm);
		
	}
	

	public String getStringValue(String _colNm, int _idat)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getStringValue: dataset index is out of bounds");
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("AutoFRAPTableModel.getStringValue: column is not found");
		return sdata[_idat][colInd];
	}
	
	public void setStringValue(String _val, String _colNm, int _idat)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getStringValue: dataset index is out of bounds");
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("AutoFRAPTableModel.getStringValue: column is not found");
		sdata[_idat][colInd]=_val;
		this.fireTableCellUpdated(_idat, colInd);//to update table in the viewer
	}
	
	public String getFileName(int _num, String _tag, String _type)throws Exception{
		if ((_num<0)||(_num>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getFileName: dataset index out of bounds");
		
		int icol=colSpec.getFileColInd(_tag, _type);

		if (icol<0)
			throw new Exception("AutoFRAPTableModel.getFileName: column not found");
		
		return sdata[_num][icol];
	}

	public String getPathName(int _num, String _tag, String _type)throws Exception{
		if ((_num<0)||(_num>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getPathName: dataset index out of bounds");
		
		int icol=colSpec.getPathColInd(_tag, _type);
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.getPathName: column not found");
		
		return sdata[_num][icol];
	}
	
	public double getNumVal(int _dind, String _tag)throws Exception{
		if ((_dind<0)||(_dind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getNumVal: dataset index out of bounds");
		
		int icol=colSpec.getValColInd(_tag, "NUM");
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.getNumVal: column not found");

		String ss=sdata[_dind][icol];
		
		if(ss.equals(NullString))
			return Double.NaN;
		
		return Double.parseDouble(ss);
	}
	
	public void setNumVal(double _val,int _dind, String _tag)throws Exception{
		if ((_dind<0)||(_dind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.setNumVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "NUM");
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.setNumVal: column not found");
		if(Double.isNaN(_val))
			sdata[_dind][icol]=NullString;
		else
			sdata[_dind][icol]=Double.toString(_val);
		
		this.fireTableCellUpdated(_dind, icol);//to update table in the viewer
	}
	
	

	public boolean getBoolVal(int _dind, String _tag)throws Exception{
		if ((_dind<0)||(_dind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getBoolVal: dataset index out of bounds");

		
		int icol=colSpec.getValColInd(_tag, "BOOL");
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.getBoolVal: column not found");
		
		return (sdata[_dind][icol].equals("1"))?true:false;
	}
	
	public void setBoolVal(boolean _val,int _dind, String _tag)throws Exception{
		if ((_dind<0)||(_dind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.setBoolVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "BOOL");
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.setBoolVal: column not found");
		
		sdata[_dind][icol]=(_val)? "1":"0";
		this.fireTableCellUpdated(_dind, icol);//to update table in the viewer
	}

	public String getFactVal(int _dind, String _tag)throws Exception{
		if ((_dind<0)||(_dind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getBoolVal: dataset index out of bounds");

		
		int icol=colSpec.getValColInd(_tag, "FACT");
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.getFACTVal: column not found");
		
		return sdata[_dind][icol];
	}
	
	public void setFactVal(String _val,int _dind, String _tag)throws Exception{
		if ((_dind<0)||(_dind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.setFactVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "FACT");
		
		if (icol<0)
			throw new Exception("AutoFRAPTableModel.setFactVal: column not found");
		
		sdata[_dind][icol]=_val;
		this.fireTableCellUpdated(_dind, icol);//to update table in the viewer
	}

	
	public File getFile(int _ind, String _tag, String _type)throws Exception{
		if ((_ind<0)||(_ind>(getRowCount()-1)))
			throw new Exception("AutoFRAPTableModel.getFile: dataset index out of bounds");
		String pth=getPathName(_ind,_tag, _type).replace(rootw,rootpath);
		String fnm=getFileName(_ind,_tag,_type);
		if (pth.equals(NullString)&&fnm.equals(NullString))
			return null;
		File fl=new File(pth,fnm);
		if (!fl.exists())
			throw new Exception ("AutoMicTableModel.getFile: Specified path does not exist");
		return fl;
//		return null;
	}
	
	public String getFileAPth(int _ind, String _tag, String _type)throws Exception{
		return getFile(_ind,_tag,_type).getAbsolutePath();
	}
	

	public void setFileApth(int _ind,String _apth,String _tag, String _type)throws Exception{
		this.setFileApth(_ind, new File(_apth),_tag, _type);
	}
	
	public void setFileApth(int _ind,File _fl,String _tag, String _type)throws Exception{
		if ((_ind<0)||(_ind>=this.getRowCount()))
			throw new Exception("AutoFRAPTableModel.setFileApth: index out of order");

		int ipth=colSpec.getPathColInd(_tag, _type);
		int ifnm=colSpec.getFileColInd(_tag, _type);

		if ((ipth<0)||(ifnm<0))
			throw new Exception("AutoFRAPTableModel.setFileApth: unknown tag or file type");
		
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
		this.fireTableCellUpdated(_ind, ipth);//to update table in the viewer
		this.fireTableCellUpdated(_ind, ifnm);//to update table in the viewer
	}
	
	public void refresh(Object[][] objects){
	    //make the changes to the table, then call fireTableChanged
	    fireTableChanged(null);
	}
	
	public double[] getDoubColumn(String _tag)throws Exception{
		int icol=colSpec.getValColInd(_tag, "NUM");
		if (icol<0)
			throw new Exception("AutoMicTableModel.getDoubColumn: could not find numeric column with such tag");
		
		int ndat=this.getRowCount();
		double[] res=new double[ndat];
		
		for (int i=0;i<ndat;i++){
			res[i]=Double.parseDouble(sdata[i][icol]);
		}
		return res;
	}
	
	/**
	 * identifies dataset in the table by the value in the specified column
	 * @param _colNm full colunm name
	 * @param _val	value of the cell as a string
	 * @return index of specified dataset, e.g. row index in the table (0 based)
	 */
	public int getDIndByVal(String _val,String _colNm)throws Exception{
		int icol=colSpec.getColInd(_colNm);
		if (icol<0)
			throw new Exception("AutoMicTableModel.getDIndByVal: could not find numeric column with such name");
		final int dnum=getRowCount();
		for (int i=0;i<dnum;i++){
			if (sdata[i][icol].equals(_val))
				return i;
		}
		return -1;
	}

	public int getDIndByFnm(String _val,String _tag,String _type)throws Exception{
		int icol=colSpec.getFileColInd(_tag, _type);
		if (icol<0)
			throw new Exception("AutoMicTableModel.getDIndByFnm: could not find numeric column with such tag");
		final int dnum=getRowCount();
		for (int i=0;i<dnum;i++){
			if (sdata[i][icol].equals(_val))
				return i;
		}
		return -1;
	}
	
	
	
    public int getColumnCount() {
        return ncol;//columnNames.length;
    }

    public int getRowCount() {
        return data.length;
    }

    public String getColumnName(int _col){
        try{
        	return colSpec.getColName(_col);
        }catch(Exception ex){
        	IJ.error("Error in AutoFRAPTableModel.getColumnName", "Could not find column with the specified index");;
        	return null;
        }
    }

    public String [] getColumnNames() {
        return colSpec.getColumnNames();
    }
    
    public String [] getFileTags(String _type){
    	return colSpec.getFileTags(_type);
    }
    
    public String [] getValTags(String _type){
    	return colSpec.getValTags(_type);
    }
    
    public boolean hasFileTag(String _tag, String _type){
    	return colSpec.hasFileTag(_tag, _type);
    }
    
    public boolean hasValTag(String _tag, String _type){
    	return colSpec.hasValTag(_tag, _type);
    }
    
    public Object getValueAt(int row, int col) {
        return data[row][col];
    }
    
    public static void main (String[] args){//function for the test
    	System.out.println("Test start");
    	String pth="C:\\tempDat\\2colExp\\Latest WT\\23012015__AutoFRAP__Sec23 Golgi A1 low\\Analysis_October_2015\\summary_tst8_cells_form.txt";
    	AutoMicTableModel tb=null;
    	
    	
    	try{
    		tb=new AutoMicTableModel(new File(pth));
    	}catch (Exception ex){
    		Utils.generErrMsg("AutoMicTableModel: exception in the test", ex);
    		return;
    	}
    	String [] itags=tb.getFileTags("IMG");
    	String [] rtags=tb.getFileTags("ROI");
    	System.out.println(itags==null);
    	System.out.println(rtags==null);
    	
    	System.out.println("Image Tags");
    	for (String s:itags)
    		System.out.println(s);

    	System.out.println("Roi Tags");
    	for (String s:rtags)
    		System.out.println(s);
    	
    	System.out.println(tb.hasFileTag("AQ", "IMG"));
    	System.out.println(tb.hasFileTag("TR1", "IMG"));
    	System.out.println(tb.hasFileTag("AQ", "ROI"));
    	
    	System.out.println("test end");
    	
//    	final String[] testImgTags={"Img1","Img2","Img3"};
//    	final String[] testRoiTags=null;
//    	final String[] testTxtTags={"Txt1","Txt2"};
//    	final String[] testNumTags={"N1","N2"};
//    	final String[] testBoolTags=null;
//    	final String[] testFactTags={"F1","F2","F3"};
    	
//    	String TEST_COL_NAME = "FileName_AF1_IMG";
//    	System.out.println(TEST_COL_NAME);
//    	System.out.println(TEST_COL_NAME.matches(PatternFileImg));
    	
//    	String[] ss=TEST_COL_NAME.split(PatternFileImg);
//    	for (String s:ss)
//    		System.out.println(s);
//    	System.out.println(PatternFileImg.replace("\\w+", "NewTag"));
    	
//    	Pattern pt=Pattern.compile(PatternFileImg);
//   	Matcher mt=pt.matcher(TEST_COL_NAME);
//    	System.out.println(mt.matches());
//    	System.out.println(mt.groupCount());
    	
//    	for (int i=0;i<=mt.groupCount();i++)
//    		System.out.println(mt.group(i));
      }
}
