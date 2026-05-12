package automic.online.jobdistributors;

import java.io.File;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.WatchKey;
import java.nio.file.WatchEvent;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import ij.IJ;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardWatchEventKinds.*;
/**
 * Based on java tutorial
 * https://docs.oracle.com/javase/tutorial/displayCode.html?code=https://docs.oracle.com/javase/tutorial/essential/io/examples/WatchDir.java
 * @author Aliaksandr Halavatyi
 *
 */

@SuppressWarnings("unchecked")
public abstract class FileMonitor {
	private Path watchPath;
	private Map<WatchKey,Path> keys;
	private volatile boolean monitoringActive=false;
	private volatile Thread monitorThread;
	
	private WatchService watcher;
	
	public abstract void runOnNewFile(File file);
	
	public abstract void runOnChangedFile(File file);
	
	public abstract void runOnFileRemove(File file);
	
	//static final String ENTRY_CREATE_NAME=ENTRY_CREATE.name();
	//static final String ENTRY_MODIFY_NAME=ENTRY_MODIFY.name();
	//static final String ENTRY_DELETE_NAME=ENTRY_DELETE.name();

	static final long IGNORE_CHANGE_TIME_MS=1000;
	Path last_created_or_modified_path=null;
	long last_created_or_modified_time=0;
	
	/**
     * Register the given directory with the WatchService
     */
    private void register(Path dir) throws IOException {
        WatchKey key = dir.register(watcher, ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY);
        keys.put(key, dir);
    }
 
    /**
     * Register the given directory, and all its sub-directories, with the
     * WatchService.
     */
    private void registerAll(final Path start) throws IOException {
        // register directory and sub-directories
        Files.walkFileTree(start, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                throws IOException
            {
                register(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
	
	
	public void startMonitoring() throws IOException,InterruptedException{
		monitorThread=Thread.currentThread();
		monitoringActive=true;
		watcher=FileSystems.getDefault().newWatchService();
		this.keys = new HashMap<WatchKey,Path>();
		//register root directory with already existing subdirectories
		this.registerAll(watchPath);
		
		while (monitoringActive) {
			// wait for key to be signalled
            WatchKey key;
            try {
            	key = watcher.poll(1, TimeUnit.SECONDS);
            }catch (ClosedWatchServiceException e) {
                break; // expected on shutdown
            }catch(InterruptedException x) {
            	IJ.log("Interrupted exception from file monitor");
            	continue;
            }

            if (!monitoringActive) {
                break;
            }
            
            Path dir = keys.get(key);
            if (dir == null) {
            	IJ.log("Watschkey is not recognised");
            	//TODO: log properly the issue in experiment logger
                continue;
            }
            
            for (WatchEvent<?> event: key.pollEvents()) {
                WatchEvent.Kind<?> kind = event.kind();
                if (kind == OVERFLOW) {
                	IJ.log("[WARINNG]: Overlow event registed by FileMonitor");
                	//TODO: log properly the issue in experiment logger
                	continue;
                }
                
                WatchEvent<Path> ev= (WatchEvent<Path>)event;
                Path name = ev.context();
                Path child = dir.resolve(name);
                
                try {
                    if (Files.isDirectory(child, NOFOLLOW_LINKS)) {
                        registerAll(child);
                    }else {
                    	if (kind == ENTRY_CREATE) {
                    		last_created_or_modified_time=System.currentTimeMillis();
                    		last_created_or_modified_path=child;
                    	    runOnNewFile(child.toFile());
                    	} else if (kind == ENTRY_MODIFY) {
                    		if (checkIfTriggerModificationEvent(child)) {
                    			runOnChangedFile(child.toFile());
                    		}
                       		last_created_or_modified_time=System.currentTimeMillis();
                    		last_created_or_modified_path=child;


                    	} else if (kind == ENTRY_DELETE) {
                    	    runOnFileRemove(child.toFile());
                    	}else {
                    		//	//TODO: log properly the issue in experiment logger
                    		continue;
                    		}
                    	}
                    	
                    
                }catch (IOException x) {
                	IJ.log("[WARINNG]: IOException in the Filemonitor");
                }
            }
            key.reset();
            
		}
		
	}
	
	public boolean checkIfTriggerModificationEvent(Path currentPath) {
		if (currentPath==null)
			return false;
		if (last_created_or_modified_path==null)
			return true;
		if (currentPath.compareTo(last_created_or_modified_path)!=0)
			return true;
		
		if((System.currentTimeMillis()-last_created_or_modified_time)>IGNORE_CHANGE_TIME_MS){
			return true;
		}
		return false;
		
	}
	
	public void setWatchPath(String _watchPath) {
		watchPath=Paths.get(_watchPath);
	}
	
	public String getWatchPath(){
		return watchPath.toString(); 
	}
	
	public void stopMonitoring()throws IOException{

		monitoringActive = false;

	    try {
	        if (watcher != null) {
	            watcher.close();
	        }
	    } catch (IOException ignored) {
	    }

	    Thread t = monitorThread;
	    if (t != null) {
	        t.interrupt();
	    }
	}
}
