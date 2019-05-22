package automic.online.microscope;

import automic.parameters.ParameterCollection;

public interface MicroscopeCommanderInterface {
	public void parseSettings(ParameterCollection _microscopeSettings);
	
	public void connect();
	
	
	public void skipJobsInCurrentPosition();
	
	public void stopCommander();
}
