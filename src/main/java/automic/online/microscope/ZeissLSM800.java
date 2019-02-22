package automic.online.microscope;

import java.io.File;
import java.io.Writer;
import java.io.FileWriter;

import com.eclipsesource.json.JsonArray;
import com.eclipsesource.json.JsonObject;

import automic.utils.FileUtils;

public abstract class ZeissLSM800 {
	public static final String JOB_KEY="Job";
	public static final String X_KEY="X";
	public static final String Y_KEY="Y";
	public static final String Z_KEY="Z";
	
	public static final String NO_JOB_NAME="None";
	
	
	public static void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, double[] _xPositions, double[] _yPositions, double[] _zPositions)throws Exception {
		File decisionFile=getDecisionFile(_sourceImageFile);
		JsonObject jObject=new JsonObject();
		
		JsonArray xValueArray=new JsonArray();
		
		if (_xPositions!=null) {
			for (double v:_xPositions)
				xValueArray.add(v);
		}

		JsonArray yValueArray=new JsonArray();
		if (_yPositions!=null) {
			for (double v:_yPositions)
				yValueArray.add(v);
		}

		
		JsonArray zValueArray=new JsonArray();
		if (_zPositions!=null) {
			for (double v:_zPositions)
				zValueArray.add(v);
		}
		
		jObject.add(JOB_KEY, _jobNameToPerform);
		jObject.add(X_KEY, xValueArray);
		jObject.add(Y_KEY, yValueArray);
		jObject.add(Z_KEY, zValueArray);
		
		writeJsonToFile(jObject, decisionFile);
	}
	
	private static File getDecisionFile(File _sourceImageFile){
		String newFileName=FileUtils.cutExtension(_sourceImageFile.getName())+"_feedback.json";
		return new File(_sourceImageFile.getParentFile(),newFileName);
	}
	
	private static void writeJsonToFile(JsonObject _jObject,File _outputFile)throws Exception {
		Writer jSonWriter=new FileWriter(_outputFile);
		_jObject.writeTo(jSonWriter);
		jSonWriter.close();
	}
}
