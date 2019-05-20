package automic.online.microscope;


import automic.parameters.ParameterCollection;

public abstract class MicroscopeCommanderFactory {

	public static final String ZEISS_ZEN_BLACK="Zeiss_Zen_Black";
	public static final String OLYMPUS_FV3000="Olympus_FV3000";

	
	public static MicroscopeCommanderInterface createMicroscopeCommander(String _microscopeTypeTag, ParameterCollection _commanderParameters){
		switch (_microscopeTypeTag) {
			case ZEISS_ZEN_BLACK: return new ZenBlackCommander();
			case OLYMPUS_FV3000: return new FV3000Commander(_commanderParameters.getParameterStringValue("URL"));
			default: throw new RuntimeException(String.format("Microscope tag %s not defined", _microscopeTypeTag));
		}
	}
}
