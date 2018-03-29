package feedback;



import ij.ImagePlus;
import ij.plugin.Concatenator;
import loci.plugins.BF;
import loci.plugins.in.ImporterOptions;
import automic.online.jobs.Job_Default;
import automic.online.jobs.cells.Job_GetCell_EresYfp_NoRed;
import ij.ImageJ;

public abstract class ReadWriteXMLJobDistributor {
	
	
	public static void main(String[] args)throws Exception{
		
		Job_Default job=new Job_GetCell_EresYfp_NoRed();
		
		//new ImageJ();
		
		System.out.println(job.getJobName());
		
	}
}
