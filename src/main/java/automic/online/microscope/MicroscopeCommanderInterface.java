package automic.online.microscope;

import java.awt.Polygon;
import java.awt.Rectangle;
import java.io.File;

import com.eclipsesource.json.JsonObject;

import automic.geom.Point3D;
import automic.parameters.ParameterCollection;
import ij.gui.Roi;

public interface MicroscopeCommanderInterface {
	public void parseSettings(ParameterCollection _microscopeSettings);
	
	public void connect();
	
	
	public void skipJobsInCurrentPosition();
	
	public void stopCommander();
	
	
	public void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, Point3D[] _positions,Roi[] _bleachRois)throws Exception;

	public void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, Point3D _position) throws Exception;

	public void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, Point3D[] _positions) throws Exception;
}
