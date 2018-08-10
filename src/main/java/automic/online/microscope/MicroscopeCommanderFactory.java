package automic.online.microscope;

import java.util.Map;

import automic.parameters.ParameterCollection;

public abstract class MicroscopeCommanderFactory {

	public static final String ZEISS_ZEN_BLACK="Zeiss_Zen_Black";

	
	public static MicroscopeCommanderInterface createMicroscopeCommander(String _microscopeTypeTag, ParameterCollection _commanderParameters){
		switch (_microscopeTypeTag) {
			case ZEISS_ZEN_BLACK: return new ZenBlackCommander();
			default: throw new RuntimeException(String.format("Microscope tag %s not defined", _microscopeTypeTag));
		}
	}
}
