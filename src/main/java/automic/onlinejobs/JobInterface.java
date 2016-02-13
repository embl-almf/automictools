package automic.onlinejobs;

public interface JobInterface {

	/**
	 * runs image processing
	 */
	public void runJob(); 			
	
	/**
	 * visualises results of image analysis
	 */
	public void visualise();		
	
	/**
	 * submits command to the microscope
	 */
	public void submitCommands();
	
}


