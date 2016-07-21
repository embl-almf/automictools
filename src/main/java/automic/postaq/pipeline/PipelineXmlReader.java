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

import automic.postaq.step.AbstractStep;

class StepFactory {
	private final Class<? extends AbstractStep> type;

	public StepFactory(Class<? extends AbstractStep> type) {
		if (!AbstractStep.class.isAssignableFrom(type)) {
			throw new ClassCastException(
				String.format(
					"Step type %s must be derived from %s",
					type.getName(),
					AbstractStep.class.getSimpleName()
				)
			);
		}
		
		this.type = type;
	}
	
	public AbstractStep create() throws InstantiationException, IllegalAccessException {
		return (AbstractStep) type.newInstance();
	}
}

public class PipelineXmlReader{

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
		Set<Class<? extends AbstractStep>> stepClasses = 
				reflections.getSubTypesOf(AbstractStep.class);
		
		for (Class<? extends AbstractStep> type : stepClasses) {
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
	
	
	public PipelineXmlReader(String _xmlFileAbsolutePath) {
		try {
			this.document = documentBuilder.parse(_xmlFileAbsolutePath);			
		} catch (Exception ex) {
			throw new RuntimeException(ex.getMessage());
		}
	}
	
	public PipelineXmlReader(InputStream _xmlStream) {
		try {
			this.document = documentBuilder.parse(_xmlStream);			
		} catch (Exception ex) {
			throw new RuntimeException(ex.getMessage());
		}
	}
	
	public PipelineInterface getPipeline() throws Exception {
		List<AbstractStep> steps = new ArrayList<AbstractStep>();
		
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
			AbstractStep step = createStepByName(stepName);//stepFactoriesByName.get(stepName).create();
			
			NodeList settingsNodes = stepNode.getChildNodes();
			
			for (int j = 0; j < settingsNodes.getLength(); j++) {
				Node settingNode = settingsNodes.item(j);
				if (!settingNode.getNodeName().equals(StepSettingTagName)) {
					continue;
				}
				
				NamedNodeMap settingAttributes = settingNode.getAttributes();
				
				String settingKey = settingAttributes.getNamedItem(StepSettingKeyAttributeName).getNodeName();
				String settingValue = settingAttributes.getNamedItem(StepSettingValueAttributeName).getNodeName();
				
				step.setInputSettingValue(settingKey, settingValue);
			}
			
			steps.add(step);
		}
		
		return new PipelineFactory(steps.toArray(new AbstractStep[steps.size()])).getPipeline();
	}
	
	private AbstractStep createStepByName(String _name) {
		try {
			return stepFactoriesByName.get(_name).create();
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		}
	}

}
