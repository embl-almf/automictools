package automic.postaq.pipeline;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.reflections.Reflections;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import automic.postaq.step.PostAcquisitionAbstractStep;

class StepFactory {
	private final Class<? extends PostAcquisitionAbstractStep> type;

	public StepFactory(Class<? extends PostAcquisitionAbstractStep> type) {
		if (!PostAcquisitionAbstractStep.class.isAssignableFrom(type)) {
			throw new ClassCastException(
				String.format(
					"Step type %s must be derived from PostAcquisitionAbstractStep",
					type.getName()
				)
			);
		}
		
		this.type = type;
	}
	
	public PostAcquisitionAbstractStep create() throws InstantiationException, IllegalAccessException {
		return (PostAcquisitionAbstractStep) type.newInstance();
	}
}

public class PipelineXmlProcess implements PipelineInterface {

	private static final String StepPrefix = "Step_";
	
	private static final String RootTagName = "pipeline";
	private static final String HeaderTagName = "header";
	private static final String StepsTagName = "steps";
	private static final String StepTagName = "step";
	private static final String StepTypeAttributeName = "type";
	private static final String StepSettingTagName = "setting";
	private static final String StepSettingKeyAttributeName = "key";
	private static final String StepSettingValueAttributeName = "value";
	
	private static DocumentBuilder documentBuilder;
	private static Map<String, StepFactory> stepFactoriesByName = new HashMap<String, StepFactory>();
	
	static {
		try {
			documentBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
		} catch (ParserConfigurationException e) {
			e.printStackTrace();
		}	
		
		Reflections reflections = new Reflections("automic.postaq.step");
		Set<Class<? extends PostAcquisitionAbstractStep>> stepClasses = 
				reflections.getSubTypesOf(PostAcquisitionAbstractStep.class);
		
		for (Class<? extends PostAcquisitionAbstractStep> type : stepClasses) {
			String typeName = type.getSimpleName();
			if (!typeName.startsWith(StepPrefix)) {
				throw new RuntimeException(String.format(
						"%s step definition must start with %s", type.getName(), StepPrefix));
			}
			
			String stepNameKey = typeName.replaceFirst(StepPrefix, "");
			stepFactoriesByName.put(stepNameKey, new StepFactory(type));			
		}
	}
	
	private Document document;
	
	
	public PipelineXmlProcess(InputStream xmlStream) {
		try {
			this.document = documentBuilder.parse(xmlStream);			
		} catch (Exception ex) {
			throw new RuntimeException(ex.getMessage());
		}
	}
	
	@Override
	public PostAcquisitionAbstractStep[] getStepsArray() throws Exception {
		List<PostAcquisitionAbstractStep> steps = new ArrayList<PostAcquisitionAbstractStep>();
		
		Element root = this.document.getDocumentElement();
		
		// NodeList headers = root.getElementsByTagName(HeaderTagName);
		
		Node pipeline = root.getElementsByTagName(StepsTagName).item(0);
		NodeList stepNodes = pipeline.getChildNodes();
		
		for (int i = 0; i < stepNodes.getLength(); i++) {
			Node stepNode = stepNodes.item(i);
			if (!stepNode.getNodeName().equals(StepTagName)) {
				continue;
			}
			
			String stepName = stepNode.getAttributes().getNamedItem(StepTypeAttributeName).getNodeValue();
			PostAcquisitionAbstractStep step = stepFactoriesByName.get(stepName).create();
			
			NodeList settingsNodes = stepNode.getChildNodes();
			
			for (int j = 0; j < settingsNodes.getLength(); j++) {
				Node settingNode = settingsNodes.item(j);
				if (!settingNode.getNodeName().equals(StepSettingTagName)) {
					continue;
				}
				
				NamedNodeMap settingAttributes = settingNode.getAttributes();
				
				String settingKey = settingAttributes.getNamedItem(StepSettingKeyAttributeName).getNodeName();
				String settingValue = settingAttributes.getNamedItem(StepSettingValueAttributeName).getNodeName();
				
				step.parseInputSettingValue(settingKey, settingValue);
			}
			
			steps.add(step);
		}
		
		
		return steps.toArray(new PostAcquisitionAbstractStep[steps.size()]);
	}
	
	private PostAcquisitionAbstractStep createStepByName(String name) {
		try {
			return stepFactoriesByName.get(name).create();
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		}
	}

}
