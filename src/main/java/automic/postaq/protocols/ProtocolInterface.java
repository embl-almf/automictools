package automic.postaq.protocols;

import automic.postaq.steps.frap.PostAcquisitionAbstractStep;

public interface ProtocolInterface {
	/**
	 * setup protocol
	 * @throws Exception
	 */
	public abstract PostAcquisitionAbstractStep[] getStepsArray()throws Exception;
	
	/**
	 * run processing protocol
	 */
	//public abstract void runProtocol(String _options)throws Exception;

	/**
	 * parses array of strings to the class input. Will be run when arguments are set via console
	 * @param _args is array of strings to parse
	 */
	//public abstract void parseConsoleInput(String[] _args);
	
	
	/**
	 * set default input arguments (for the test runs with IDE)
	 */
	//public abstract void parseDefaultInput();
	
	//public abstract File getLastOutputTableFile();
}
