package automic.parameters;

public class SelectionParameter extends Parameter{
	
	Object[] options;
	int selectedIndex;
	
	public SelectionParameter(Object _value, Object _defaultValue, String _type, Object[] _options){
		super(_value,_defaultValue,_type);
		options=_options;
		selectedIndex=-1;
	}
	
	public Object getSelectedElement(){
		return options[selectedIndex];
	}
	
	public void setSelectedElementIndex(int _newIndex){
		if ((_newIndex>=options.length)||(_newIndex<0))
			throw new IndexOutOfBoundsException("New selection index has wrong value");
		selectedIndex=_newIndex;
	}
	
	public void setSelectedElement(Object _selectedElement){
		for (int i=0;i<options.length;i++)
			if (_selectedElement.equals(options[i])){
				setSelectedElementIndex(i);
				return;
			}
		throw new IllegalArgumentException("Specified option is not in the permitted list");
		
	}
}
