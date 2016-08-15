package automic.table.browser;

import java.util.EventListener;

public interface AutomicBrowserEventListener extends EventListener{
	public void showImageEventTriggered(ShowImageEvent _e);
	
	public void showRoiEventTriggered(ShowRoiEvent _e);
	
	public void selectDatasetEventTriggered(DatasetEvent _e);
}
