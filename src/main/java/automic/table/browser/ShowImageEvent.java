package automic.table.browser;

//import java.awt.AWTEvent;
//import java.awt.Event;
import java.util.EventObject;

@SuppressWarnings("serial")
public class ShowImageEvent extends EventObject{
	
	int imageIndex;
	boolean imageVisible;
	
	ShowImageEvent(Object _source,int _imageIndex,boolean _setVisible){
		super(_source);
		imageIndex=_imageIndex;
		imageVisible=_setVisible;
	}
	
	int getImageIndex(){
		return imageIndex;
	}
	
	boolean getImageVisible(){
		return imageVisible;
	}
}
