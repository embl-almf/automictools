package automic.online.microscope;

import automic.parameters.ParameterCollection;
import automic.table.TableModel;

public interface MicroscopeCommanderInterface {
	public void parseSettings(ParameterCollection _microscopeSettings);
	
	public void connect();
	
	
	public void skipJobsInCurrentPosition();
	
	public void stopCommander();
	
	public void submitPositionsFromTable(String _tablePath, int _startIndex, int _endIndex);
}
