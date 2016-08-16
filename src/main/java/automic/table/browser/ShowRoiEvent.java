package automic.table.browser;

//import java.awt.AWTEvent;
//import java.awt.Event;
import java.util.EventObject;

@SuppressWarnings("serial")
public class ShowRoiEvent extends EventObject{
	
	int imageIndex;
	int roiIndex;
	boolean roiVisible;
	
	ShowRoiEvent(Object _source,int _imageIndex, int _roiIndex,boolean _setRoiVisible){
		super(_source);
		imageIndex=_imageIndex;
		roiIndex=_roiIndex;
		roiVisible=_setRoiVisible;
	}
	
	int getImageIndex(){
		return imageIndex;
	}
	
	int getRoiIndex(){
		return roiIndex;
	}
	
	boolean getRoiVisible(){
		return roiVisible;
	}
}
