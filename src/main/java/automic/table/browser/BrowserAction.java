package automic.table.browser;

import javax.swing.AbstractAction;

@SuppressWarnings("serial")
public abstract class BrowserAction extends AbstractAction{
	
	public static final String SHOW_HIDE_IMAGE="Show/hide image";
	public static final String SHOW_HIDE_ROI="Show/hide ROI";
	public static final String SELECT_DATASET="Select Dataset";

	public static final String SET_IMAGE_BOOLEAN_VISUALISATION_SETTINGS="Set boolean setting";
	
	//public static final String SET_IMAGE_BOOLEAN_VISUALISATION_SETTINGS="Set boolean setting";
	public static final String SET_IMAGE_CHOISE_VISUALISATION_SETTINGS="Set choise setting";
	
	
	public static final String DATA_MANIPULATION="Data manipulation";
	//public static final String CHANGE_ROOT_PATH_DEEP="Change root path";
	
	
	public static final String START_EXTENSION="Start extention";
	
	private String actionType; 
	
	public BrowserAction(String _title, String _description, String _type){
		super(_title);
		super.putValue(AbstractAction.SHORT_DESCRIPTION, _description);
		actionType=_type;
	}
	
	public String getActionType(){
		return actionType;
	}
}
