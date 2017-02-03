package eres_frap;

import java.io.File;

import automic.table.TableModel;
import automic.table.TableTools;
import ij.ImageJ;
import ij.gui.WaitForUserDialog;

public abstract class RunCombineTables {
	
	static final String path="D:/tempDat/AFRAP CHX/2repl-analysis_26012016and29012016";
	static final String conditionTableName="mergeConditions.txt";
	static final String tableTag="Input.Table";
	static final String outputTableName="Two-experiments_20170131.txt";
	
	public static void main(String[] args) {

		// start ImageJ
		new ImageJ();

		try{
			TableModel outputTable=TableTools.mergeTables(new TableModel(new File(path,conditionTableName)), tableTag, path);
			outputTable.writeNewFile(outputTableName, true);
		}catch (Exception ex){
			new WaitForUserDialog("UUps").show();
		}
		new WaitForUserDialog("Done!").show();
		
		
	}
}
