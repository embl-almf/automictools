package automic.online.microscope;

import java.net.MalformedURLException;
import java.net.URL;

import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;

public class FV3000Commander implements MicroscopeCommanderInterface {

	XmlRpcClient proxy;
	
	public FV3000Commander(String _url) {
		try {
			//connect
			proxy = new XmlRpcClient();
			XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
			URL url = new URL("http://10.121.118.129:8080/xmlrpc");
			config.setServerURL(url);
			proxy.setConfig(config);
		} catch (MalformedURLException e) {
			e.printStackTrace();
			// react on exception properly using logger
		}
		
	}
	
	@Override
	public void skipJobsInCurrentPosition() {
		//throw new RuntimeException("Method is not yet implamented");
		//TODO: do we need to do something here?
	}
	
	@Override
	public void stopCommander() {
		//TODO: do we need to do something here?
	}

}
