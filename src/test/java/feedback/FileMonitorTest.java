package feedback;

import java.io.File;
import java.util.concurrent.TimeUnit;

import automic.online.jobdistributors.FileMonitor;


class DummyFileMonitor extends FileMonitor{
	@Override
	public void runOnNewFile(File file) {
		System.out.println("New File: "+ file.getAbsolutePath());
	}
	
	@Override
	public void runOnChangedFile(File file) {
		System.out.println("Changed File: "+ file.getAbsolutePath());
	}
	
	@Override
	public void runOnFileRemove(File file) {
		System.out.println("Deleted File: "+ file.getAbsolutePath());
	}
}

public abstract class FileMonitorTest {
	

	public static void main(String[] args)throws Exception{
		System.out.println("Test started");
		
		String sourceFilePath="C:\\Halavatyi-Work\\tempDat\\AutoMic_test";
		FileMonitor myMonitor=new DummyFileMonitor();
		myMonitor.setWatchPath(sourceFilePath);
		//myMonitor.startMonitoring();
		
		Thread monitorThread = new Thread(() -> {
	        try {
	            myMonitor.startMonitoring();
	        } catch (Exception e) {
	            e.printStackTrace();
	        }
	    });
		
		monitorThread.start();
		
		TimeUnit.MILLISECONDS.sleep(10000);
		myMonitor.stopMonitoring();
	
		System.out.println("Test finished");
		
	}
}
