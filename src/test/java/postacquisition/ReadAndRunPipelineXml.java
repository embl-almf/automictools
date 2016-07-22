package postacquisition;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import unsorted.PostAcq_SummFile_Generator;
import unsorted.Process_Pixels;

public class ConstructAndRunPipelineXml {
	String pipelinePath="C:/Halavatyi_Work/Fiji_prog/AutoFRAP_JavaTools/pipelines/";
	String pipelineFileName="YFP_stacks.xml";
	String dataPath="C:/tempDat/Cell_stacks_drug_Fatima_Summer2016/24062016--Sec23 stacks--fixed";
	String inputSummaryFileName="summary_global_manual.txt";
	
	public void runTest(){
		//pipelinePath
	}
	
	
	/**
	 * Main method for debugging.
	 *
	 * For debugging, it is convenient to have a method that starts ImageJ, loads an
	 * image and calls the plugin, e.g. after setting breakpoints.
	 *
	 * @param args unused
	 */
	public static void main(String[] args) {

		// start ImageJ
		new ImageJ();
		
		//this.ProcessData();
	}
}
