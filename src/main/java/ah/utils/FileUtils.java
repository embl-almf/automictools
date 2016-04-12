package ah.utils;

import java.io.File;

public abstract class FileUtils {

	public static void createCleanFolders(String _rootPath,String[] _folderNames)throws Exception{
		for(String folderName:_folderNames)
			createCleanFolder(_rootPath, folderName);
	}
	
	public static void createCleanFolder(String _rootPath,String _folderName) throws Exception{
		File directoryFile=new File(_rootPath,_folderName);
		if(directoryFile.isDirectory()){
			System.out.println("[WARNING] Cleaning folder: "+directoryFile.toString());
			cleanFolder(directoryFile);
		}else
			if(!directoryFile.mkdir())
				throw new Exception("Unable to create directory");
	}

	
	public static void cleanFolder (File _folder){
		if (!_folder.isDirectory()) return;
		File[] fls=_folder.listFiles();
		for(File fl:fls){
			if(fl.isDirectory())
				cleanFolder(fl);
			else
				fl.delete();
			
		}
	}

}
