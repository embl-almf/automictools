package knime;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;



public abstract class TestKnimeWorkflow {
	
	
	public static void main(String[] args)throws Exception{
		System.out.println("Test started");
		

		try {
			String myCommand="knime -consoleLog -reset -nosplash -application org.knime.product.KNIME_BATCH_APPLICATION -workflowDir=C:\\Halavatyi_Work\\Development\\KNIME_workspace\\cmd -nosave";

			String myCommands="knime -consoleLog -application org.knime.product.KNIME_BATCH_APPLICATION -consoleLog -nosplash -workflowDir=D:/Development/KNIME2018/cmd -preferences=D:/Development/KNIME2018/preferences.epf";//java.lang.NoClassDefFoundError: org/apache/aries/blueprint/NamespaceHandler
			String myCommandf="\"C:\\Halavatyi_Work\\running_soft\\FRAPAnalyser(July2014_2).exe\"";
	        //Process p = Runtime.getRuntime().exec(new String[] { "bash", "-c", myCommand } );
			Process p = Runtime.getRuntime().exec(myCommands);
			//int v=p.waitFor();
	        BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
	        String line=reader.readLine();
	
	        while (line != null) {    
	            System.out.println(line);
	            line = reader.readLine();
	        }
	        
	        //System.out.println("v "+v);
	        //System.out.println("Exit code "+p.exitValue());
	
	        //ProcessBuilder builder=new ProcessBuilder(myCommands);
			//ProcessBuilder builder=new ProcessBuilder("knime","-application","org.knime.product.KNIME_BATCH_APPLICATION","-workflowDir=C:\\Halavatyi_Work\\Development\\KNIME_workspace\\cmd");
			//ProcessBuilder builder=new ProcessBuilder("knime","-nosplash", "-reset", "-consoleLog","-application","org.knime.product.KNIME_BATCH_APPLICATION","--launcher.suppressErrors","-workflowDir=C:\\Halavatyi_Work\\Development\\KNIME_workspace\\cmd");//
			//builder.redirectError(new File("C:/tempDat/AutoMic_test/runtimeerror.txt"));
			//builder.start();

			
	    }
		catch(Exception e) {
			System.out.println(e.getMessage());
		}
	    //catch(IOException e1) {
	    //	System.out.println(e1.getMessage());
	    //}
	    
		
	    System.out.println("finished.");

		
		System.out.println("Test finished");
		
	}
}
