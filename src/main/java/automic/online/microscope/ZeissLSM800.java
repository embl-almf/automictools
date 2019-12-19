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
	public static final String XBLEACH_KEY="X_BLEACH";
	public static final String YBLEACH_KEY="Y_BLEACH";
	public static final String RADIUS_KEY="RADIUS";
	
	public static final String NO_JOB_NAME="None";
	
	
	public static void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, double[] _xPositions, double[] _yPositions, double[] _zPositions,double[] _xBleachPositions,double[] _yBleachPositions)throws Exception {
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
		JsonArray xBleachValueArray=new JsonArray();
		if (_xBleachPositions!=null) {
			for (double v:_xBleachPositions)
				xBleachValueArray.add(v);
		}

		JsonArray yBleachValueArray=new JsonArray();
		if (_yBleachPositions!=null) {
			for (double v:_yBleachPositions)
				yBleachValueArray.add(v);
		}
		
		
		
		jObject.add(JOB_KEY, _jobNameToPerform);
		jObject.add(X_KEY, xValueArray);
		jObject.add(Y_KEY, yValueArray);
		jObject.add(Z_KEY, zValueArray);
		jObject.add(XBLEACH_KEY, xBleachValueArray);
		jObject.add(YBLEACH_KEY, yBleachValueArray);
		
		writeJsonToFile(jObject, decisionFile);
	}

	public static void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, double[] _xPositions, double[] _yPositions, double[] _zPositions,
									double[] _xBleachPositions,double[] _yBleachPositions,double[] _radiusValues)throws Exception {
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
		JsonArray xBleachValueArray=new JsonArray();
		if (_xBleachPositions!=null) {
			for (double v:_xBleachPositions)
				xBleachValueArray.add(v);
		}

		JsonArray yBleachValueArray=new JsonArray();
		if (_yBleachPositions!=null) {
			for (double v:_yBleachPositions)
				yBleachValueArray.add(v);
		}
		
		JsonArray radiusValueArray=new JsonArray();
		if (_radiusValues!=null) {
			for (double v:_radiusValues)
				radiusValueArray.add(v);
		}
		
		
		jObject.add(JOB_KEY, _jobNameToPerform);
		jObject.add(X_KEY, xValueArray);
		jObject.add(Y_KEY, yValueArray);
		jObject.add(Z_KEY, zValueArray);
		jObject.add(XBLEACH_KEY, xBleachValueArray);
		jObject.add(YBLEACH_KEY, yBleachValueArray);
		jObject.add(RADIUS_KEY, radiusValueArray);

		
		writeJsonToFile(jObject, decisionFile);
	}

	
	public static void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, double[] _xPositions, double[] _yPositions, double[] _zPositions)throws Exception {
		submitJobPixels(_sourceImageFile, _jobNameToPerform, _xPositions, _yPositions, _zPositions,null,null);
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
