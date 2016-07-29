package automic.postaq.step;

public class StepFactory {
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
		AbstractStep step=type.newInstance();
		step.createParameterCollection();
		return  step;
	}
}
