package automic.online.microscope;

import automic.parameters.ParameterCollection;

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
	public void stopCommander() {
		//nothing to do in this case
	}
	
	@Override
	public void submitPositionsFromTable(String _tablePath, int _startIndex, int _endIndex){
		throw new RuntimeException("Command have not yet been implemented");
	}
}
