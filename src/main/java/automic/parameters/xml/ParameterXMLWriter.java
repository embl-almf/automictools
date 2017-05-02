package automic.parameters.xml;

import java.io.File;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import automic.parameters.ParameterCollection;
import automic.parameters.xml.Converter;
import automic.utils.FileUtils;

public class ParameterXMLWriter {
	public ParameterCollection parameterCollection;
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
	
	public ParameterXMLWriter(){}
	
	private void setParameterCollection(ParameterCollection _collection){
		parameterCollection=_collection;
	}
	
	private void setFileToStore(File _file){
		if (!FileUtils.getExtension(_file).equals("xml"))
			throw new IllegalArgumentException("Wrong file exception");
		targetFile=_file;
	}
	
	private Document createDocument()throws Exception{
		Document document=documentBuilder.newDocument();
		
		//create root element
		Element rootElement=document.createElement("Parameter_Collection");
		document.appendChild(rootElement);
		
		Converter.fillXmlElementFromParameterCollection(parameterCollection,document,rootElement);
		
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
	
	public void writeParametersToFile(ParameterCollection _parameterCollection, File _file)throws Exception{
		this.setParameterCollection(_parameterCollection);
		this.setFileToStore(_file);
		
		Document domDocument=createDocument();
		writeDocumentToFile(domDocument);
	}
}
