package automic.table.browser;

//import java.awt.AWTEvent;
//import java.awt.Event;
import java.util.EventObject;

public class AutomicBrowserEvent extends EventObject{
	public static final int ROW_SELECTED=0x00000001;
	public static final int SHOW_IMAGE	=0x00000010;
	public static final int SHOW_ROI	=0x00000010;
	
	int type;
	
	
	AutomicBrowserEvent(Object _source,int _type){
		super(_source);
		type=_type;
	}
}
