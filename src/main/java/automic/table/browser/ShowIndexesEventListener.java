package automic.table.browser;

import java.util.EventListener;

public interface ShowIndexesEventListener extends EventListener{
	public void showImageEventTriggered(ShowImageEvent _e);
	
	public void showRoiEventTriggered(ShowRoiEvent _e);
}
