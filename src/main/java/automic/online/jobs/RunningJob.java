package automic.online.jobs;

import java.util.Map;

import automic.parameters.ParameterCollection;
import ij.gui.Overlay;

public class RunningJob {

	JobFunctions functions;
	ParameterCollection jobParameters;
	
	private Overlay overlay;
	
	private String imageColumnTag;		//tag of the file columns in the output table where triggering image is stored
	private String imageFileTag;				//unique name of the triggering tag
	private boolean visualiseOnline;		//flag telling whether visualisation should run online
	
	private Map<String,Object> sharedData;
	
	/**
	 * sets protocol, specific settings for this job
	 * @param _imageFileTag		file tag of new file identified
	 * @param _columnTag		column Tag of new File identified
	 * @param _visualiseOnline	whether visualisation procedure to be called online
	 */
	public void initialise(String _imageFileTag,String _columnTag, boolean _visualiseOnline){
		this.imageFileTag=_imageFileTag;
		this.imageColumnTag=_columnTag;
		this.visualiseOnline=_visualiseOnline;
	}
	
	public String getFileTag(){
		return imageFileTag;
	}
	
	public String getColumnTag(){
		return imageColumnTag;
	}
	
	public boolean getVisualisationFlag(){
		return visualiseOnline;
	}


}
