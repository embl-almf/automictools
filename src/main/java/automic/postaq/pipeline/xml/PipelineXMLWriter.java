package automic.postaq.pipeline.xml;

import automic.postaq.pipeline.PipelineInterface;
import automic.utils.FileUtils;

public class PipelineXMLWriter {
	public PipelineInterface pipeline;
	public String absolutePath;
	
	public PipelineXMLWriter(){}
	
	public void setPipeline(PipelineInterface _pipeline){
		pipeline=_pipeline;
	}
	
	public void setFileToStore(String _absolutePathToFile){
		if (!FileUtils.getExtension(_absolutePathToFile).equals("xml"))
			throw new IllegalArgumentException("Wrong file exception");
		absolutePath=_absolutePathToFile;
	}
	
	
	
}
