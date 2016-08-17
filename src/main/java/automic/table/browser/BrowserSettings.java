package automic.table.browser;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BrowserSettings{
    boolean fitImages=false;
    boolean repaintImages=false;
    boolean showOverlays=true;

    public static final List<String> BoolSettingNames=Collections.unmodifiableList(Arrays.asList("Fit images to the frame",
    																							 "Repaint image windows each time",
    																							 "Show Overlays"));
    
    public void setBooleanSettingValue(String _settingName, Object _settingValue){
    	if(!BoolSettingNames.contains(_settingName))
    		throw new IllegalArgumentException("BrowserSettings: wrong setting name");
    	switch (_settingName){
    		case "Fit images to the frame": 		fitImages	 =(boolean)_settingValue;break;
    		case "Repaint image windows each time": repaintImages=(boolean)_settingValue;break;
    		case "Show Overlays": 					showOverlays =(boolean)_settingValue;break;
    		default: throw new IllegalArgumentException(String.format("BrowserSettings: behavior for the settingName %s is not specified",_settingName));
    	}
    }

    public Object getBooleanSettingValue(String _settingName){
    	if(!Arrays.asList(BoolSettingNames).contains(_settingName))
    		throw new IllegalArgumentException("BrowserSettings: wrong setting name");
    	switch (_settingName){
    		case "Fit images to the frame": 		return fitImages;
    		case "Repaint image windows each time": return repaintImages;
    		case "Show Overlays": 					return showOverlays;
    		default: throw new IllegalArgumentException(String.format("BrowserSettings: behavior for the settingName %s is not specified",_settingName));
    	}
    }
    
 

}
