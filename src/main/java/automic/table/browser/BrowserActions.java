package automic.table.browser;

import java.util.HashMap;
import java.util.Map;

import javax.swing.AbstractAction;

public class BrowserActions {
	Map<String, AbstractAction> actionMap;
	
	public static final String SHOW_HIDE_IMAGE="Show/hide image";
	public static final String SHOW_HIDE_ROI="Show/hide ROI";
	public static final String SELECT_DATASET="Show/hide image";
	public static final String SET_IMAGE_VISUALISATION_SETTINGS="Show/hide image";
	
	public static final String SAVE_DATA_TABLE="Save data table";
	public static final String CHANGE_ROOT_PATH_DEEP="Change root path";
	
	public BrowserActions(){
		actionMap=new HashMap<String,AbstractAction>();
	}
	
	public void addAction(String _actionKey, AbstractAction _action){
		actionMap.put(_actionKey, _action);
	}
	
	public AbstractAction getAction(String _actionKey){
		return actionMap.get(_actionKey); 
	}
	
}
