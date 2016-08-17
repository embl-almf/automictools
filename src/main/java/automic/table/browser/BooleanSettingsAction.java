package automic.table.browser;

import java.awt.event.ActionEvent;

import javax.swing.AbstractButton;

import ij.gui.GenericDialog;

@SuppressWarnings("serial")
public class BooleanSettingsAction extends BrowserAction{
	//public final String BooleanSettingsNamesKey="Boolean Settings Key";
	BrowserSettings browserSettings;
	
	
	public BooleanSettingsAction(BrowserSettings _browserSettings){
		super("Some setting Action",
			  "Set setting",
			  BrowserAction.SET_IMAGE_BOOLEAN_VISUALISATION_SETTINGS);
//		putValue(BooleanSettingsNamesKey,BrowserSettings.BoolSettingNames);
		browserSettings=_browserSettings;
	}
	
	@Override
	public void actionPerformed(ActionEvent _event){
		AbstractButton abstractButton=(AbstractButton)_event.getSource();
		browserSettings.setBooleanSettingValue(abstractButton.getActionCommand(), abstractButton.getModel().isSelected());
	}
}
