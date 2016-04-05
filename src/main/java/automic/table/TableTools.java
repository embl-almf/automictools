package automic.table;

import java.io.File;
import java.util.Vector;

/**
 * class summarises static methods to move, merge and reorganise tables
 * @author Aliaksandr Halavatyi
 *
 */

public class TableTools{

	/**
	 * moves the table text file and changes all PathName-s in this file accordingly.
	 * @param _oldLocation
	 * @param _oldFileName
	 * @param _newLocation
	 * @param _newFileName
	 * @throws Exception
	 */
	public static void moveTable(String _oldLocation,String _oldFileName,String _newLocation,String _newFileName)throws Exception{
		TableModel tbModel=new TableModel(new File(_oldLocation,_oldFileName));
		tbModel.setRootPathDeep(_newLocation);
		tbModel.writeNewFile(_newFileName, true);
	}
	
	/**
	 * merges several tables. All input files are assumed to be in the same place. If input and output locations are not the same, changes all pathName-s in the resulting table.
	 * @param _inputLocation
	 * @param _inputFileNames
	 * @param _newLocation
	 * @param _mergedFileName
	 * @throws Exception if headers of some tables (number of columns or column names) are not the same 
	 */
	public static void mergeTables(String _inputLocation, String[] _inputFileNames, String _newLocation, String _mergedFileName)throws Exception{
		final String summColumnName="InputTableName";
		final int nInputFiles=_inputFileNames.length;
		TableModel mergeTable=new TableModel(new File(_inputLocation,_inputFileNames[0]));
		addColumn(mergeTable, summColumnName, _inputFileNames[0]);

		TableModel addTable;
		for (int iFile=1;iFile<nInputFiles;iFile++){
			addTable=new TableModel(new File(_inputLocation,_inputFileNames[iFile]));
			addColumn(addTable, summColumnName, _inputFileNames[iFile]);
			copyAllRows(mergeTable, addTable);
		}
		
		if (!_inputLocation.equals(_newLocation))
			mergeTable.setRootPathDeep(_newLocation);
		
		mergeTable.writeNewFile(_mergedFileName, true);
	}
	
	/**
	 * 
	 * @param _conditionTableFile
	 * @param _tableFileTag
	 * @param _newLocation
	 * @param _mergedFileName
	 * @throws Exception
	 */
	public static void mergeTables(File _conditionTableFile, String _tableFileTag, String _newLocation, String _mergedFileName)throws Exception{
		
		TableModel _conditionTable=new TableModel(_conditionTableFile);
		if(!_conditionTable.isRootPath(_newLocation))
			_conditionTable.setRootPathDeep(_newLocation);
		final int nInputFiles=_conditionTable.getRowCount();
		
		TableModel mergeTable=new TableModel(_conditionTable.getFile(0, _tableFileTag, "TXT"));
		if(!mergeTable.isRootPath(_newLocation))
			mergeTable.setRootPathDeep(_newLocation);
		addColumnsFromTable(mergeTable,_conditionTable,0);
		
		TableModel addTable;
		for (int iFile=1;iFile<nInputFiles;iFile++){
			addTable=new TableModel(_conditionTable.getFile(iFile, _tableFileTag, "TXT"));
			if(!addTable.isRootPath(_newLocation))
				addTable.setRootPathDeep(_newLocation);
			addColumnsFromTable(addTable,_conditionTable,iFile);
			copyAllRows(mergeTable, addTable);
			
		}
		
		mergeTable.writeNewFile(_mergedFileName, true);
	}
	
	/**
	 * 
	 * @param _conditionTableFile
	 * @param _rawTablesLocation
	 * @param _tagColumnName
	 * @param _tableNameTemplate
	 * @param _newLocation
	 * @param _mergedFileName
	 * @throws Exception
	 */
	public static void mergeTables(File _conditionTableFile,String _rawTablesLocation, String _tagColumnName,String _tableNameTemplate, String _newLocation, String _mergedFileName)throws Exception{
		
		TableModel _conditionTable=new TableModel(_conditionTableFile);
		if(!_conditionTable.isRootPath(_newLocation))
			_conditionTable.setRootPathDeep(_newLocation);
		final int nInputFiles=_conditionTable.getRowCount();
		
		TableModel mergeTable=new TableModel(new File(_rawTablesLocation,String.format(_tableNameTemplate, _conditionTable.getStringValue(0, _tagColumnName))));
		if(!mergeTable.isRootPath(_newLocation))
			mergeTable.setRootPathDeep(_newLocation);
		addColumnsFromTable(mergeTable,_conditionTable,0);
		
		TableModel addTable;
		for (int iFile=1;iFile<nInputFiles;iFile++){
			addTable=new TableModel(new File(_rawTablesLocation,String.format(_tableNameTemplate, _conditionTable.getStringValue(iFile, _tagColumnName))));
			if(!addTable.isRootPath(_newLocation))
				addTable.setRootPathDeep(_newLocation);
			addColumnsFromTable(addTable,_conditionTable,iFile);
			copyAllRows(mergeTable, addTable);
			
		}
		
		mergeTable.writeNewFile(_mergedFileName, true);
	}
	
	public static void copyRow(TableModel _toTable, TableModel _fromTable, int _rowIndex)throws Exception{
		if (!tableHeadersMatch(_toTable, _fromTable))
			throw new Exception ("Header of tables do not match");
		@SuppressWarnings({"unchecked"})
		Vector<Vector<Object>> dataVector= _fromTable.getDataVector();
		_toTable.addRow(dataVector.get(_rowIndex));
	}

	public static void copyAllRows(TableModel _toTable, TableModel _fromTable)throws Exception{
		if (!tableHeadersMatch(_toTable, _fromTable))
			throw new Exception ("Header of tables do not match");
		@SuppressWarnings({"unchecked"})
		Vector<Vector<Object>> dataVector= _fromTable.getDataVector();
		final int nRows=_fromTable.getRowCount();
		for (int rowIndex=0;rowIndex<nRows;rowIndex++)
			_toTable.addRow(dataVector.get(rowIndex));
		
	}

	
	public static void addColumn(TableModel _table, String _columnName, Object _defaultValue)throws Exception{
		_table.addColumn(_columnName);
		int columnIndex=_table.getColumnIndex(_columnName);
		final int nDatasets=_table.getRowCount();
		for(int i=0;i<nDatasets;i++){
			_table.setValueAt(_defaultValue, i, columnIndex);
		}
	}
	
	public static void addColumnsFromTable(TableModel _modifiedTable, TableModel _referenceTable, int _referenceRowIndex) throws Exception{
		String[] _columnsToAdd=_referenceTable.getColumnNames();
		for (String columnName:_columnsToAdd)
			addColumn(_modifiedTable, columnName, _referenceTable.getValueAt(_referenceRowIndex, columnName));
	}
	
	
	
	public static boolean tableHeadersMatch(TableModel _table1, TableModel _table2){
		final int nColumns=_table1.getColumnCount();
		if (_table2.getColumnCount()!=nColumns)
			return false;
		for (int i=0;i<nColumns;i++)
			if(!_table1.getColumnName(i).equals(_table2.getColumnName(i)))
				return false;
		
		return true;
	}
	
	/**
	 * simple test/debug code
	 */
	public static void main(String[] args)throws Exception{
		String rawTablePath="C:/tempDat/VSVG experiments/01042016-AutoFRAP-cargo/living";
		String[] rawTableNames={"summary_gr1_.txt","summary_gr2_.txt","summary_gr3_.txt","summary_gr3_2_.txt"};
		String mergeTablePath="C:/tempDat/VSVG experiments/01042016-AutoFRAP-cargo/living/Process1";
		String mergeTableName="summary_merge.txt";
		
		TableTools.mergeTables(rawTablePath, rawTableNames, mergeTablePath, mergeTableName);
		
		String globalExperimentTableName="summary_global_manual.txt";
		String mergeTableName2="summary_merge2.txt";
		TableTools.mergeTables(new File(rawTablePath,globalExperimentTableName), "ExpTable", mergeTablePath, mergeTableName2);
	}
	
}
