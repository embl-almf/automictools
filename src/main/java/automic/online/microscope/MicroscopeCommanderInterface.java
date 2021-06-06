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
	
	/**
	 * method for creating class controlling default positions and imaging jobs at the microscope side.
	 * Should return null when these functions are taken over by another software (e.g. in case of ZenBlack)
	 * @return either null or object matching MicroscopeController interface. In case the output is not null, JobDistributor will start a special thread running this microscope controller.  
	 */
	public MicroscopeControllerInterface createMicroscopeController();
}
