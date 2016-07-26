package automic.postaq.pipeline.xml;

import java.io.File;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import automic.parameters.ParameterCollection;
import automic.postaq.pipeline.PipelineInterface;
import automic.postaq.step.AbstractStep;
import automic.utils.FileUtils;

public class PipelineXMLWriter {
	public PipelineInterface pipeline;
	public File targetFile;
	
	private static DocumentBuilder documentBuilder;
	
	static {
		try {
			documentBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
		} catch (ParserConfigurationException e) {
			e.printStackTrace();
			throw new RuntimeException(e.getMessage());
		}	
	}
	
	public PipelineXMLWriter(){}
	
	private void setPipeline(PipelineInterface _pipeline){
		pipeline=_pipeline;
	}
	
	private void setFileToStore(File _file){
		if (!FileUtils.getExtension(_file).equals("xml"))
			throw new IllegalArgumentException("Wrong file exception");
		targetFile=_file;
	}
	
	private Document createDocument()throws Exception{
		Document document=documentBuilder.newDocument();
		
		//create root element
		Element rootElement=document.createElement(PipelineXMLTags.RootTagName);
		document.appendChild(rootElement);
		
		//create header
		Element headerElement=document.createElement(PipelineXMLTags.HeaderTagName);
		rootElement.appendChild(headerElement);
		//TODO: Fill header with pipeline input settings
		
		//add element for steps
		Element stepsElement=document.createElement(PipelineXMLTags.StepsTagName);
		
		//get pipeline steps
		AbstractStep[] steps=pipeline.getStepsArray();
		
		Element stepElement;
		Element settingElement;
		Attr stepTypeAttribute;
		Attr settingKeyAttribute;
		Attr settingValueAttribute;
		String stepClassName, stepName;
		ParameterCollection stepParameterCollection;
		Set<String> stepKeys;
		for (AbstractStep step:steps){
			stepClassName=step.getClass().getSimpleName();
			if (!stepClassName.startsWith(PipelineXMLTags.StepPrefix))
				throw new Exception("Step class is not named correctly");
			stepName=stepClassName.replaceFirst(PipelineXMLTags.StepPrefix, "");
			
			stepElement=document.createElement(PipelineXMLTags.StepTagName);
			
			stepTypeAttribute=document.createAttribute(PipelineXMLTags.StepTypeAttributeName);
			stepTypeAttribute.setValue(stepName);
			stepElement.setAttributeNode(stepTypeAttribute);
			
			stepParameterCollection=step.getParameterCollection();
			stepKeys=stepParameterCollection.getParametersIndetifiers();
			for (String stepKey:stepKeys){
				settingElement=document.createElement(PipelineXMLTags.StepSettingTagName);
				
				settingKeyAttribute=document.createAttribute(PipelineXMLTags.StepSettingKeyAttributeName);
				settingKeyAttribute.setValue(stepKey);
				settingElement.setAttributeNode(settingKeyAttribute);
				
				settingValueAttribute=document.createAttribute(PipelineXMLTags.StepSettingValueAttributeName);
				settingValueAttribute.setValue(stepParameterCollection.getParameterStringValue(stepKey));
				settingElement.setAttributeNode(settingValueAttribute);
				
				stepElement.appendChild(settingElement);
			}
			
			stepsElement.appendChild(stepElement);
		}
		rootElement.appendChild(stepsElement);
		
		return document;
	}
	
	private void writeDocumentToFile(Document _document)throws Exception{
		TransformerFactory transformerFactory = TransformerFactory.newInstance();
		Transformer transformer = transformerFactory.newTransformer();

		transformer.setOutputProperty(OutputKeys.INDENT, "yes");
		transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
		
		DOMSource source = new DOMSource(_document);
        
		StreamResult result = new StreamResult(targetFile);
		transformer.transform(source, result);
		// Output to console for testing
        StreamResult consoleResult =	new StreamResult(System.out);
        transformer.transform(source, consoleResult);
		
	}
	
	public void writePipelineToFile(PipelineInterface _pipeline, File _file)throws Exception{
		this.setPipeline(_pipeline);
		this.setFileToStore(_file);
		
		Document domDocument=createDocument();
		writeDocumentToFile(domDocument);
	}
}
