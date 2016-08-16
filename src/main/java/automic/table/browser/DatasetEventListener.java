package automic.table.browser;

import java.util.EventListener;

public interface DatasetEventListener extends EventListener{
	public void selectDatasetEventTriggered(DatasetEvent _e);
}
