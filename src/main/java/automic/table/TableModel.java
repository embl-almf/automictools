package automic.table;

import ij.IJ;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Arrays;
import java.util.List;

//import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableModel;

import ah.utils.Utils;


/**
 * A class to store and manipulate summary tables from the datasets for Automated Microscopy experiments.
 * Modified from on AutoFRAPTableModel class
 * Last Update: 02/03/2016
 * <p>
 * WARNING: requires at least Java 1.7 for file path operations
 * 
 * @author Aliasandr Halavatyi
 */

@SuppressWarnings("serial")
public class TableModel extends DefaultTableModel {
	public static final String delim="\t";
	public static final String NullString=""; 
	public static final String rootw="root";
	public static final Path rootWordPath=Paths.get(rootw);
	
	ColSpec colSpec=null;

	private String rootpath;
	private File rootFl;
	private Path rootPth;

//	private int ncol;
//    private Object[][] data;// = {};
//    private String[][] sdata;

	/**
	 * Create table without any columns and rows
	 * @param _rpth place where summary files will be stored and relative to which PathName data are calculated
	 */
	public TableModel(String _rpth){
		super();
		Utils.checkJavaVersion(1.7);
		colSpec=new ColSpec();
		this.setRootPath(_rpth);
	}
	
//	/**
//	 * Create table with specified number of datasets 
//	 * @param _dnum
//	 * @param _rpth
//	 */
//	public TableModel(int _dnum, String _rpth){
//		super(_dnum,0);
//		colSpec=new ColSpec();
//		rootpath=new File(_rpth).getAbsolutePath();
//	}
	
	protected TableModel(int _dnum, ColSpec _colSpec, String _rpth){
    	super(_colSpec.getColumnNames(),_dnum);
    	Utils.checkJavaVersion(1.7);
    	colSpec=_colSpec;
    	this.setRootPath(_rpth);
    }

	/**
	 * creates table with specified number of datasets and given columnNames. Sets RootPath
	 * @param _dnum	number of datasets
	 * @param _cNames columnnames
	 * @param _rpth	rootpath
	 */
	public TableModel(int _dnum, List<String> _cNames, String _rpth){
    	this (_dnum,new ColSpec(_cNames),_rpth);
//		ncol=colSpec.getNCol();
//		sdata=new String[_dnum][];

//		for (int j=0;j<_dnum;j++){
//			sdata[j]=new String[ncol];		
//		}
//		data=(Object[][])sdata;
		
    }
    
	/**
	 * creates table with specified number of datasets and given columnNames. Sets RootPath
	 * @param _dnum	number of datasets
	 * @param _rpth	rootpath
	 * @param _cNames columnnames
	 */	
	public TableModel(int _dnum, String [] _cNames, String _rpth){
		this(_dnum,Arrays.asList(_cNames),_rpth);
	}

	/**
	 * creates table for which column tags for different datatypes are provided
	 * @param _dnum			number of datasets (rows)
	 * @param _imgNames		image tags
	 * @param _roiNames		ROI tags
	 * @param _txtNames		TXT tags
	 * @param _numNames		tags for numeric columns
	 * @param _boolNames	tags for boolean columns
	 * @param _factNames	tags for factor columns
	 * @param _otherNames	tags for general (non-classified columns)
	 * @param _rpth			rootpath
	 */
	@Deprecated
	public TableModel(int _dnum, String [] _imgNames, String[] _roiNames,
							String[] _txtNames, String[] _numNames, String[] _boolNames,String[] _factNames, String[] _otherNames, String _rpth){

		this(_dnum,new ColSpec(_imgNames,_roiNames,_txtNames,_numNames,_boolNames,_factNames,_otherNames),_rpth);
//		ncol=colSpec.getNCol();
//		sdata=new String[_dnum][];

//		for (int j=0;j<_dnum;j++){
//			sdata[j]=new String[ncol];		
//		}
//		data=(Object[][])sdata;
//		rootpath=new File(_rpth).getAbsolutePath();
	}
	
	
	/**
	 * constructor from the text file. sets rootpath to the location of this file
	 * @param _fl specifies file location
	 * @throws Exception if file does not exist or data could not be imported
	 */
	public TableModel(File _fl)throws Exception{
		super(0,0);
		Utils.checkJavaVersion(1.7);
		if(!_fl.isFile()) throw new Exception("TableModel: File does not exist");
		BufferedReader buff_read=null;
		try{
			buff_read = new BufferedReader(new FileReader(_fl));
		}catch (Exception e){
			throw new Exception("TableModel: Unable to open input file.");
		}
		String fline;
		fline=buff_read.readLine();// read title line
		String[] splLine;
		colSpec=new ColSpec(/*fline.split(delim)*/);
//		ncol=colSpec.getNCol();
		splLine=fline.split(delim,-1);
		for (String cn:splLine)
			this.addColumn(cn);
		
		//List<String[]> lst=new ArrayList<String[]>();
		fline=buff_read.readLine();// read first data line
		while((fline!=null)&&(!fline.equals(""))){
			splLine=fline.split(delim,-1);
			this.addRow(decodeStringArr(splLine));
			//lst.add(splLine);
			fline=buff_read.readLine();// read next data line
		}
		buff_read.close();
//		data=lst.toArray(new String[lst.size()][]);
//		sdata=(String[][])data;

		rootpath=_fl.getParent();
	}
	
	private Object[] decodeStringArr(String[] _sarr){
		int nCol=colSpec.getNCol();
		Object[] oarr=new Object[nCol];
		for (int i=0;i<nCol;i++){
			if (_sarr[i].equals(NullString)){
				oarr[i]=null;
				continue;
			}
			if (colSpec.isColumnBoolean(i)){
				oarr[i]=(_sarr[i].equals("1"))?true:false;
				continue;
			}
			if (colSpec.isColumnNumeric(i)){
				oarr[i]=Double.parseDouble(_sarr[i]);
				continue;
			}
			oarr[i]=_sarr[i];
			
		}
		
		return oarr;
	}
	
	private String codeObjectToString(Object obj){
		if (obj==null)
			return NullString;
		if (obj instanceof Double)
			return Double.toString((Double)obj);
		if (obj instanceof Boolean)
			return (Boolean)obj?"1":"0";
		
		return (String)obj;
	}
	
	@Override
	public Class<?> getColumnClass(int columnIndex){
		//return String.class;
		return colSpec.getColumnClass(columnIndex);

	}
	
//	@Override
	public void addColumn (String _colNm){
		colSpec.addCol((String)_colNm);
		super.addColumn(_colNm);
		//Should fill with default values?
	}

//	@Override
//	public void addColumn (Object _colNm, Object[] columnData){
//		colSpec.addCol((String)_colNm);
//		super.addColumn(_colNm,columnData);
//	}
//	
//	@Override
//	public void addColumn (Object _colNm, Vector columnData){
//		colSpec.addCol((String)_colNm);
//		super.addColumn(_colNm,columnData);
//	}
	
	/**
	 * adds new row to the bottom of the table
	 */
	public void addRow(){
		this.addRows(1);
	}
	
	/**
	 * adds several rows to the bottom of the table
	 * @param _nrows number of the rows to add
	 */
	public void addRows(int _nrows){
		Object [] rowData=new Object[this.getColumnCount()];
		for(int i=0;i<_nrows;i++)		
			this.addRow(rowData);
	}

	
	public void addColumns (String[] _adTitles){
		for (String title:_adTitles)
			this.addColumn(title);
		
//		if (_adTitles==null)return;
//		int nAd=_adTitles.length;
//		if (nAd==0)return;
//		colSpec.AddCols(_adTitles);
//		ncol+=nAd;
//		String [] AdData=new String[nAd];
//		for (int i=0;i<nAd;i++)
//			AdData[i]=NullString;
//		
//		int ndata=this.getRowCount();
//		for (int j=0;j<ndata;j++)
//			sdata[j]=ArrayUtils.addAll(sdata[j], AdData);
	}
	
	public void addFileColumns(String _tag, String _type){
		colSpec.addFileCol(_tag, _type);
		int ncol=this.getColumnCount();
		super.addColumn(colSpec.getColName(ncol));
		super.addColumn(colSpec.getColName(ncol+1));
	}
	
	public void addValColumn(String _tag, String _type){
		colSpec.addValCol(_tag, _type);
		super.addColumn(colSpec.getColName(this.getColumnCount()));
	}

	
	public void WriteNew(String _fileNm, boolean _writeData) throws Exception{
  		File fl=new File(rootFl,_fileNm);
		fl.createNewFile();
		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(fl));
		int ncol=this.getColumnCount();
		int ndat=this.getRowCount();
		for (int i=0;i<ncol;i++){
			if (i>0)
				bufsumfl.write(delim);
			bufsumfl.write(colSpec.getColName(i));
		}
		
		Object val;
		if (_writeData){
			for (int i=0;i<ndat;i++){
				bufsumfl.newLine();
				for (int j=0;j<ncol;j++){
					if (j>0)
						bufsumfl.write(delim);
					val=this.getValueAt(i, j);
					bufsumfl.write(this.codeObjectToString(val));
				}
			}
		}
		bufsumfl.close();
	}
	
	public void addRecToFl(String _fileNm, int _dataInd)throws Exception{
		File fl=new File(rootFl,_fileNm);
		fl.setReadable(true);
		fl.setWritable(true);

		BufferedWriter bufsumfl = new BufferedWriter(new FileWriter(fl,true));
		bufsumfl.newLine();
		int ncol=this.getColumnCount();
		Object val;
		for (int j=0;j<ncol;j++){
			if (j>0)
				bufsumfl.write(delim);
			val=this.getValueAt(_dataInd, j);
			bufsumfl.write(this.codeObjectToString(val));
		}
		bufsumfl.close();
	}
	
	public void WriteRecordOnline(String _fnm, int _dataInd)throws Exception{
		//this.setStringValue(new Date().toString(), "Date_and_time", _dataInd);
		//File fl=new File(_pth,_fnm);
		if (!new File(rootFl,_fnm).exists())
			this.WriteNew(_fnm,false);
		this.addRecToFl(_fnm, _dataInd);
	}
	
	/**
	 * 
	 * @return string representation of the current rootpath
	 */
	public String getRootPath(){
		return rootpath;
	}
	
	/**
	 * Sets the rootpath for this table. Does not update PathName records in the table,
	 * so care should be taken when using this method explicitly.
	 * @param _rpth path to set. Should correspond to the valid directory
	 */
	public void setRootPath(String _rpth){
		rootFl=new File(_rpth);
		
		
		if (!rootFl.isDirectory())
			IJ.error("TableModel: specified rootpath does not define existing directory. Unexpected plugin behaviour possible");
			
		rootPth=rootFl.toPath();
		rootpath=rootFl.getAbsolutePath();
	}
	
	/**
	 * removes data in the single table row
	 * @param _dataInd index of the dataset (row of the table)
	 */
	public void cleanRec(int _dataInd)/*throws Exception*/{
		
		int ncol=this.getColumnCount();
		for (int j=0;j<ncol;j++)
			this.setValueAt(null, _dataInd, j);
		this.fireTableRowsUpdated(_dataInd, _dataInd);//to update table in the viewer
	}

	public void cleanCol(String _colNm)throws Exception{
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("TableModel.cleanCol: column is not found");
		this.cleanCol(colInd);
	}
	
	public void cleanCol(int _colInd)throws Exception{
		int nrow=this.getRowCount();
		for (int i=0;i<nrow;i++){
			this.setValueAt(null, i, _colInd);
		}
		this.fireTableDataChanged();//to update table in the viewer
	}
	
	public void cleanRecField(int _dataInd, int _colInd)throws Exception{
		this.setValueAt(null, _dataInd, _colInd);
		this.fireTableCellUpdated(_dataInd, _colInd);//to update table in the viewer
	}
	
	public void cleanRecField(int _dataInd, String _colNm)throws Exception{
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("TableModel.cleanCol: column is not found");
		this.cleanRecField(_dataInd, colInd);
	}
	
	public void cleanFileRec(int _dataInd, String _tag, String _type)throws Exception{
		int ipth=colSpec.getPathColInd(_tag, _type);
		int ifnm=colSpec.getFileColInd(_tag, _type);
		
		this.cleanRecField(_dataInd, ipth);
		this.cleanRecField(_dataInd, ifnm);
		
	}
	
	public String getValueString(int _idat, int _icol)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getStringValue: dataset index is out of bounds");
		if (_icol<0)
			throw new Exception("TableModel.getStringValue: column is not found");
		return (String)this.getValueAt(_idat, _icol);
	}
	
	public String getValueString(int _idat, String _colNm)throws Exception{
		return this.getValueString(_idat, colSpec.getColInd(_colNm));
	}
	
	public void setValue(String _val, int _idat, String _colNm)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getStringValue: dataset index is out of bounds");
		int colInd=colSpec.getColInd(_colNm);
		if (colInd<0)
			throw new Exception("TableModel.getStringValue: column is not found");
		this.setValueAt(_val, _idat, colInd);
		this.fireTableCellUpdated(_idat, colInd);//to update table in the viewer
	}
	
	public String getFileName(int _idat, String _tag, String _type)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getFileName: dataset index out of bounds");
		
		int icol=colSpec.getFileColInd(_tag, _type);

		if (icol<0)
			throw new Exception("TableModel.getFileName: column not found");
		
		return this.getValueString(_idat, icol);
	}

	public String getFilePath(int _idat, String _tag, String _type)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getPathName: dataset index out of bounds");
		
		int icol=colSpec.getPathColInd(_tag, _type);
		
		if (icol<0)
			throw new Exception("TableModel.getPathName: column not found");
		
		return this.getValueString(_idat, icol);
	}
	
	public double getNumVal(int _idat, String _tag)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getNumVal: dataset index out of bounds");
		
		int icol=colSpec.getValColInd(_tag, "NUM");
		
		if (icol<0)
			throw new Exception("TableModel.getNumVal: column not found");

		Object val=this.getValueAt(_idat, icol);
		
		if(val==null)
			return Double.NaN;
		
		return (Double)val;
	}
	
	public void setNumVal(double _val,int _idat, String _tag)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.setNumVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "NUM");
		
		if (icol<0)
			throw new Exception("TableModel.setNumVal: column not found");
//		if(Double.isNaN(_val))
//			sdata[_idat][icol]=NullString;
//		else
//			sdata[_idat][icol]=Double.toString(_val);
		this.setValueAt(_val, _idat, icol);
		this.fireTableCellUpdated(_idat, icol);//to update table in the viewer
	}
	
	

	public boolean getBoolVal(int _idat, String _tag)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getBoolVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "BOOL");
		
		if (icol<0)
			throw new Exception("TableModel.getBoolVal: column not found");
		return (Boolean)this.getValueAt(_idat, icol);//(sdata[_idat][icol].equals("1"))?true:false;
	}
	
	public void setBoolVal(boolean _val,int _idat, String _tag)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.setBoolVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "BOOL");
		
		if (icol<0)
			throw new Exception("TableModel.setBoolVal: column not found");
		
		this.setValueAt(_val,_idat, icol);//sdata[_idat][icol]=(_val)? "1":"0";
		this.fireTableCellUpdated(_idat, icol);//to update table in the viewer
	}

	public String getFactVal(int _idat, String _tag)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getBoolVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "FACT");
		
		if (icol<0)
			throw new Exception("TableModel.getFACTVal: column not found");
		
		return (String)this.getValueAt(_idat, icol);//return sdata[_idat][icol];
	}
	
	public void setFactVal(String _val,int _idat, String _tag)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.setFactVal: dataset index out of bounds");

		int icol=colSpec.getValColInd(_tag, "FACT");
		
		if (icol<0)
			throw new Exception("TableModel.setFactVal: column not found");
		
		this.setValueAt(_val,_idat, icol);//sdata[_idat][icol]=_val;
		this.fireTableCellUpdated(_idat, icol);//to update table in the viewer
	}

	
	public File getFile(int _idat, String _tag, String _type)throws Exception{
		if ((_idat<0)||(_idat>(getRowCount()-1)))
			throw new Exception("TableModel.getFile: dataset index out of bounds");
		String pth=getFilePath(_idat,_tag, _type).replace(rootw,rootpath);
		String fnm=getFileName(_idat,_tag,_type);
		if((pth==null)||(fnm==null))
			return null;
		if (pth.equals(NullString)||fnm.equals(NullString))
			return null;
		File fl=new File(pth,fnm);
		if (!fl.exists())
			throw new Exception ("AutoMicTableModel.getFile: Specified path does not exist");
		return fl;
//		return null;
	}
	
	public String getFileAPth(int _idat, String _tag, String _type)throws Exception{
		return getFile(_idat,_tag,_type).getAbsolutePath();
	}
	
	public void setFileApth(String _afolder,String _fnm,int _idat,String _tag, String _type)throws Exception{
		this.setFileApth(Paths.get(_afolder,_fnm),_idat, _tag, _type);
		//this.setFileApth(new File(_apth),_idat, _tag, _type);
	}

	public void setFileApth(String _apth,int _idat,String _tag, String _type)throws Exception{
		this.setFileApth(Paths.get(_apth),_idat, _tag, _type);
		//this.setFileApth(new File(_apth),_idat, _tag, _type);
	}
	
	public void setFileApth(File _fl,int _idat,String _tag, String _type)throws Exception{
		this.setFileApth(_fl.toPath(), _idat, _tag, _type);
//		if ((_idat<0)||(_idat>=this.getRowCount()))
//			throw new Exception("TableModel.setFileApth: index out of order");
//
//		int ipth=colSpec.getPathColInd(_tag, _type);
//		int ifnm=colSpec.getFileColInd(_tag, _type);
//
//		if ((ipth<0)||(ifnm<0))
//			throw new Exception("TableModel.setFileApth: unknown tag or file type");
//		
//		String  rpth,fnm;
//		if(_fl==null){
//			rpth=NullString;
//			fnm=NullString;
//		}
//		else{
//			rpth=_fl.getParent();
//			if(rpth!=null)
//				rpth=rpth.replace(rootpath, rootw);
//			else
//				rpth=NullString;
//			fnm=_fl.getName();
//		}
//		
//		this.setValueAt(rpth, _idat, ipth);
//		this.setValueAt(fnm, _idat, ifnm);
////		data[_idat][ipth]=rpth;
////		data[_idat][ifnm]=fnm;
//		this.fireTableCellUpdated(_idat, ipth);//to update table in the viewer
//		this.fireTableCellUpdated(_idat, ifnm);//to update table in the viewer
	}
	
	public void setFileApth(Path _apth,int _idat,String _tag, String _type)throws Exception{
		if ((_idat<0)||(_idat>=this.getRowCount()))
			throw new Exception("TableModel.setFileApth: index out of order");

		int ipth=colSpec.getPathColInd(_tag, _type);
		int ifnm=colSpec.getFileColInd(_tag, _type);

		if ((ipth<0)||(ifnm<0))
			throw new Exception("TableModel.setFileApth: unknown tag or file type");

		String  rpth,fnm;
		Path rpath;
		if(_apth==null){
			rpth=NullString;
			fnm=NullString;
		}
		else{
			rpath=rootPth.relativize(_apth.getParent());
			rpth=rootWordPath.resolve(rpath).toString();
			fnm=_apth.getFileName().toString();
		}
		
		this.setValueAt(rpth, _idat, ipth);
		this.setValueAt(fnm, _idat, ifnm);
//		data[_idat][ipth]=rpth;
//		data[_idat][ifnm]=fnm;
		this.fireTableCellUpdated(_idat, ipth);//to update table in the viewer
		this.fireTableCellUpdated(_idat, ifnm);//to update table in the viewer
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
			res[i]=(Double)this.getValueAt(i, icol);//Double.parseDouble(sdata[i][icol]);
		}
		return res;
	}
	
	/**
	 * identifies dataset in the table by the value in the specified column
	 * @param _val		value of the cell as a string
	 * @param _colNm	full column name
	 * @return			index of specified dataset, e.g. row index in the table (0 based)
	 * @throws Exception	when specified column is not defined in this table
	 */
	public int getDIndByVal(Object _val,String _colNm)throws Exception{
		int icol=colSpec.getColInd(_colNm);
		if (icol<0)
			throw new Exception("AutoMicTableModel.getDIndByVal: could not find numeric column with such name");
		final int dnum=getRowCount();
		for (int i=0;i<dnum;i++){
			if (this.getValueAt(i, icol).equals(_val))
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
			if (this.getValueAt(i, icol).equals(_val))
				return i;
		}
		return -1;
	}
	
	
	
//    public int getColumnCount() {
//        return ncol;//columnNames.length;
//    }
//
//    public int getRowCount() {
//        return data.length;
//    }

    public String getColumnName(int _col){
        try{
        	return colSpec.getColName(_col);
        }catch(Exception ex){
        	IJ.error("Error in TableModel.getColumnName", "Could not find column with the specified index");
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
    
//    public Object getValueAt(int row, int col) {
//        return data[row][col];
//    }
    
    /**
     * Main method for debugging
     * @param args unused
     * @throws Exception if one is generated by the class instance during test
     */
    public static void main (String[] args)throws Exception{//function for the test

    	
    	
    	System.out.println("Test start");
//    	String pth="C:/tempDat/2colExp/Jan-Feb2016/22012016-AutoFRAP-2col-siRNA/summary_gr1_.txt";
//    	TableModel tb=null;
//    	
//    	
//    	try{
//    		tb=new TableModel(new File(pth));
//    	}catch (Exception ex){
//    		Utils.generErrMsg("AutoMicTableModel: exception in the test", ex);
//    		return;
//    	}
//    	String [] itags=tb.getFileTags("IMG");
//    	String [] rtags=tb.getFileTags("ROI");
//    	System.out.println(itags==null);
//    	System.out.println(rtags==null);
//    	
//    	System.out.println("Image Tags");
//    	for (String s:itags)
//    		System.out.println(s);
//
//    	System.out.println("Roi Tags");
//    	for (String s:rtags)
//    		System.out.println(s);
//    	
//    	System.out.println(tb.hasFileTag("AFocus", "IMG"));
//    	System.out.println(tb.hasFileTag("TR1", "IMG"));
//    	System.out.println(tb.hasFileTag("AQ", "ROI"));
//    	

		String svPath="C:/tempDat/";
//		String svNm="testTable.txt";
		TableModel tbModel=new TableModel(svPath);
		//tbModel.setRootPath(svPath);
		tbModel.addFileColumns("DAPI","IMG");
		tbModel.addFileColumns("CellMask","IMG");
		tbModel.addFileColumns("SegSpots","ROI");


		
		tbModel.addValColumn("Count", "NUM");
		tbModel.addValColumn("QualControl", "BOOL");

		
		tbModel.addRow();
		tbModel.addRow();
		
		tbModel.setFileApth("C:/tempDat/DAPI1.tif",0,"DAPI","IMG");
		
		tbModel.setNumVal(33, 0, "Count");
    	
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
