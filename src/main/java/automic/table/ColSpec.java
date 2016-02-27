package automic.table;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 *Class for specifying column properties for AutomicTableModel
 *Contains List of column names, Tags for different column types and methods for manipulation with column names 
 */
@SuppressWarnings("serial")
public class ColSpec{
	public static final List<String> fileTypes=Arrays.asList("IMG","ROI","TXT");			//identifiable types of files
	public static final List<String> valTypes=Arrays.asList("NUM","BOOL","FACT");// = {};	//identifiable types of values
	public static final int nFileTypes=fileTypes.size();
	public static final int nValTypes= valTypes.size();
	
	private List<String> columnNames;// = {};
	private Map<String,List<String>> fileTags;
	private Map<String,List<String>> valTags;
	
	private static final String tagPattern="([a-zA-Z0-9+-.]+)";

	private static final Map<String,Pattern> PatternsFPth=new HashMap<String,Pattern>(){
		{
			for (String tp:fileTypes)
				this.put(tp,Pattern.compile("PathName_"+tagPattern+"_"+tp));
		}
	};
	
	private static final Map<String,Pattern> PatternsFnm=new HashMap<String,Pattern>(){
		{
			for (String tp:fileTypes)
				this.put(tp,Pattern.compile("FileName_"+tagPattern+"_"+tp));
		}
	};

	private static final Map<String,Pattern> PatternsVal=new HashMap<String,Pattern>(){
		{
			for (String tp:valTypes)
				this.put(tp,Pattern.compile(tagPattern+"_"+tp));
		}
	};

	
//	private Pattern[] PatternsFPth=new Pattern[nFileTypes];		//pattern for path headers
//	private Pattern[] PatternsFnm= new Pattern[nFileTypes];		//pattern for file name headers
//	private Pattern[] PatternsVals=new Pattern[nValTypes];		//pattern for value headers
	//these patterns have to be non-modifiable. can we make them we fix them and initialise in the beginning? Method genStaticFields has to be called only once and not each time when instance is created
	
	public ColSpec(){
		initialiseMaps();
		columnNames=new ArrayList<String>();
	}

	public ColSpec(List<String> _colNames){
		initialiseMaps();
		columnNames=_colNames;
		identifyTags(columnNames);
	}
	
	public ColSpec(String[] _colNames){
		this(new ArrayList<String>(Arrays.asList(_colNames)));
	}
	
	public ColSpec(String [] _imgTags, String[] _roiTags,String[] _txtTags,
			   String[] _numTags, String[] _boolTags, String[] _factTags, String[] _otherNames){
		
		initialiseMaps();

		List<String> targList;
		//specify tags lists
		if (_imgTags!=null){
			targList=fileTags.get("IMG");
			for (String tg:_imgTags)
				targList.add(tg);
		}
		
		if (_roiTags!=null){
			targList=fileTags.get("ROI");
			for (String tg:_roiTags)
				targList.add(tg);
		}
			
		if (_txtTags!=null){
			targList=fileTags.get("TXT");
			for (String tg:_txtTags)
				targList.add(tg);
		}
		
		if (_numTags!=null){
			targList=valTags.get("NUM");
			for (String tg:_numTags)
				targList.add(tg);
		}

		if (_boolTags!=null){
			targList=valTags.get("BOOL");
			for (String tg:_boolTags)
				targList.add(tg);
		}
		
		if (_factTags!=null){
			targList=valTags.get("FACT");
			for (String tg:_factTags)
				targList.add(tg);
		}
		
		
		//make and fill columns list
		columnNames= new ArrayList<String>();
		for (String tp:fileTypes)
			for (String tg:fileTags.get(tp)){
				columnNames.add("PathName_"+tg+"_"+tp);
				columnNames.add("FileName_"+tg+"_"+tp);
			}
		
		for (String tp:valTypes)
			for (String tg:valTags.get(tp))
				columnNames.add(tg+"_"+tp);

		if (_otherNames!=null)
			for (String s:_otherNames)
				columnNames.add(s);
	}
	
	private void initialiseMaps(){
		fileTags=new HashMap<String,List<String>>(fileTypes.size()+1,1);
		for (String tp:fileTypes)
			fileTags.put(tp, new ArrayList<String>());//  .add(new ArrayList<String>());
		valTags=new HashMap<String,List<String>>(valTypes.size()+1,1);
		for (String tp:valTypes)
			valTags.put(tp, new ArrayList<String>());//.add(new ArrayList<String>());
		
	}
	
	/**
	 * identify tags belonging to the different categories
	 */
	private void identifyTags(List<String> _cNames){
		for (String cn:_cNames){
			identifyTag(cn);
		}//for (String cn:columnNames)
	}
	
	private void identifyTag(String _cName){
		Matcher mt=null;
		String testTag; 
		
		for(String tp:fileTypes){
			mt=PatternsFPth.get(tp).matcher(_cName);
			if(mt.matches()){
				testTag=mt.group(1);
//				if(!columnNames.contains(PatternsFnm.get(tp).pattern().replace(tagPattern,testTag)))
//					continue;
				fileTags.get(tp).add(testTag);
				return;
			}
		}
		for(String tp:valTypes){
			mt=PatternsVal.get(tp).matcher(_cName);
			if(mt.matches()){
				valTags.get(tp).add(mt.group(1));
				return;
			}
		}
	}
	
	public void AddCols(String[] _colNms){
		if (_colNms==null) return;
		for (String s:_colNms)
			columnNames.add(s);
		this.identifyTags(Arrays.asList(_colNms));
	}
	
	public void addCol(String _colNm){
		if (_colNm==null) return;
		columnNames.add(_colNm);
		this.identifyTag(_colNm);
	}
	
	public void addFileCol(String _tag, String _type){
		fileTags.get(_type).add(_tag);
		columnNames.add(PatternsFPth.get(_type).pattern().replace(tagPattern,_tag));
		columnNames.add(PatternsFnm.get(_type).pattern().replace(tagPattern,_tag));
	}
	
	public void addValCol(String _tag, String _type){
		valTags.get(_type).add(_tag);
		columnNames.add(PatternsVal.get(_type).pattern().replace(tagPattern,_tag));
	}
	
	public int getNCol(){
		return columnNames.size();
	}
	public boolean hasFileTag(String _tag, String _type){
//		int typeInd=fileTypes.indexOf(_type);
//		if (typeInd<0) return false;
		return fileTags.get(_type).contains(_tag);
		
	}

	public boolean hasValTag(String _tag, String _type){
//		int typeInd=valTypes.indexOf(_type);
//		if (typeInd<0) return false;
		return valTags.get(_type).contains(_tag);
	}
	
	public Class<?> getColumnClass(int _colInd){
		String colNm=columnNames.get(_colInd);
		if (PatternsVal.get("BOOL").matcher(colNm).matches())
			return boolean.class;
		if (PatternsVal.get("NUM").matcher(colNm).matches())
			return double.class;
		
		return String.class;
	}
	
	public boolean isColumnBoolean(int _colInd){
		return PatternsVal.get("BOOL").matcher(columnNames.get(_colInd)).matches();
	}
	
	public boolean isColumnNumeric(int _colInd){
		return PatternsVal.get("NUM").matcher(columnNames.get(_colInd)).matches();
	}
	
	public int getColInd(String _columnName){
		return columnNames.indexOf(_columnName);
	}
	
	public int getPathColInd(String _tag, String _type){
		String expectNm=PatternsFPth.get(_type).pattern().replace(tagPattern,_tag);
		return columnNames.indexOf(expectNm);
	}

	public int getFileColInd(String _tag, String _type){
		String expectNm=PatternsFnm.get(_type).pattern().replace(tagPattern,_tag);
		return columnNames.indexOf(expectNm);
	}
	
	public int getValColInd(String _tag, String _type){
		String expectNm=PatternsVal.get(_type).pattern().replace(tagPattern,_tag);
		return columnNames.indexOf(expectNm);
	}
	
	public String[] getFileTags(String _type){
		List <String> trgList=fileTags.get(_type);
		return trgList.toArray(new String[trgList.size()]);
	}

	public String[] getValTags(String _type){
		List <String> trgList=valTags.get(_type);
		return trgList.toArray(new String[trgList.size()]);
	}

	
	public String[] getColumnNames(){
		return columnNames.toArray(new String[columnNames.size()]);
	}
	
	public String getColName(int _ind){
		return columnNames.get(_ind);
	}
}






