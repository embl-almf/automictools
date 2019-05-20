package automic.online.microscope;

public class ZenBlackCommander implements MicroscopeCommanderInterface {

	@Override
	public void skipJobsInCurrentPosition() {
		ZeissKeys.submitCommandsToMicroscope("nothing", "Exception raised in online image analysis",null,null,null,null,null,null,null);
	}
	
	@Override
	public void stopCommander() {}
}
