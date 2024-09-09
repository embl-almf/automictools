package automic.online.microscope;

import java.io.File;
import java.util.ArrayList;

import automic.geom.Point3D;
import automic.parameters.ParameterCollection;
import ij.gui.Roi;

public class ZenBlackCommander implements MicroscopeCommanderInterface {
	@Override
	public void parseSettings(ParameterCollection _microscopeSettings) {
		
	}
	
	@Override
	public void connect() {
		
	}
	
	@Override
	public void skipJobsInCurrentPosition() {
		ZeissKeys.submitCommandsToMicroscope("nothing", "Exception raised in online image analysis",null,null,null,null,null,null,null);
	}
	
	@Override
	public void stopCommander() {}

	@SuppressWarnings("deprecation")
	@Override
	public void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, Point3D[] _positions,Roi[] _bleachRois)throws Exception{
		String[] positions = generatePositionStringForRegistry(_positions);
		ZeissKeys.submitCommandsToMicroscope(_jobNameToPerform, positions[0], positions[1], positions[2],"","","","","");
		
	}

	@Override
	public void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, Point3D _position) 
	throws Exception{
		submitJobPixels(_sourceImageFile, _jobNameToPerform, new Point3D[] {_position},null);
	}

	@Override
	public void submitJobPixels(File _sourceImageFile, String _jobNameToPerform, Point3D[] _positions) 
	throws Exception{
		submitJobPixels(_sourceImageFile, _jobNameToPerform, _positions, null);
	}

	@Override
	public void submitPositionsFromTable(String _tablePath, int _startIndex, int _endIndex) {
		// TODO Auto-generated method stub
		
	}
	
	private String[] generatePositionStringForRegistry(Point3D[] _points) {
		String posStringX ="";
		String posStringY ="";
		String posStringZ ="";
		
		String posStringX_tmp ="";
		String posStringY_tmp ="";
		String posStringZ_tmp ="";
		for (int i = 0; i < _points.length; i++) {
			
			if (i==0) {
				posStringX = _points[i].getX()==null?"0":String.valueOf(_points[i].getX());
				posStringY = _points[i].getY()==null?"0":String.valueOf(_points[i].getY());
				posStringZ = _points[i].getZ()==null?"0":String.valueOf(_points[i].getZ());
			}
			else {
				
				posStringX_tmp = _points[i].getX()==null?"0":String.valueOf(_points[i].getX());
				posStringY_tmp = _points[i].getY()==null?"0":String.valueOf(_points[i].getY());
				posStringZ_tmp = _points[i].getZ()==null?"0":String.valueOf(_points[i].getZ());
				
				posStringX = posStringX + ";" + posStringX_tmp;
				posStringY = posStringY + ";" + posStringY_tmp;
				posStringZ = posStringZ + ";" + posStringZ_tmp;
			}
		}
		String[] posString = new String[] {posStringX, posStringY, posStringZ};
		return posString;
	}
	

}
