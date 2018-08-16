package ah.tests;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.gui.GUI;
import ij.gui.ImageWindow;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.plugin.frame.RoiManager;
import ij.process.ByteProcessor;
import ij.process.ImageProcessor;
import ij.text.TextWindow;
import loci.common.services.ServiceFactory;
import loci.formats.IFormatReader;
//import loci.formats.ImageReader;
//import loci.formats.MetadataTools;
import loci.formats.in.ZeissCZIReader;
import loci.formats.meta.IMetadata;
import loci.formats.services.OMEXMLService;
import loci.plugins.BF;
import loci.plugins.in.ImporterOptions;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
//import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import automic.postaq.step.StepFunctions;
import automic.postaq.step.cargo.Step_GetStackFilterColor;
import automic.utils.Utils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.roi.ROIManipulator;
import automic.utils.roi.ROIManipulator2D;
import mcib3d.utils.ThreadUtil;

import org.rosuda.REngine.Rserve.RConnection;


public class NaiveTests {
	private static final DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
	
	
	
	public static void nullArraysandLists(){
    	String[] ss={"a","b",null};	//{};		//null;		//{"a","b"};
    	String ts=null;
    	
    	List<String> ls=Arrays.asList(ss);
    	System.out.println("Number of elements in the list "+ls.size());
    	for (String s:ls){
    		System.out.println(s);
    	}
    	
    	if (ls.contains(ts))
    		System.out.println("List contains test string");
    	else
    		System.out.println("List does not contain test string");
    	
    	System.out.println("Index of test string in the list is "+ ls.indexOf(ts));
    	
	}
	
	public static void underScorePattern(){
		String rgx="[a-zA-Z0-9]+";//"(\\w[^_])+";
		String testStr="afff";
		Pattern pt=Pattern.compile(rgx);
		Matcher mt=pt.matcher(testStr);
		System.out.println(mt.matches());
	}
	
	public static void imagesAndWindows(){
		String pth1="C:\\Halavatyi_Work\\temp_data\\14042015_Sec23_repFRAPtest_newMacro\\exp10_DE_W0001_P0001\\exp10_DE_3_W0001_P0001_T0001.lsm";
		String pth2="C:\\Halavatyi_Work\\temp_data\\14042015_Sec23_repFRAPtest_newMacro\\exp15_DE_W0001_P0001\\exp15_DE_3_W0001_P0001_T0001.lsm";
		
		ImagePlus img1=null;
		ImagePlus img2=null;
		
		try{
			img1=ImageOpenerWithBioformats.openImage(pth1);
			img2=ImageOpenerWithBioformats.openImage(pth2);
		}catch(Exception ex){
			System.out.println("unable to open test images");
			return;
		}

		ImageWindow wnd=img1.getWindow();
		
		ImageWindow.setNextLocation(2,2);
		img1.show();
		//ImageWindow.setNextLocation(602,2);
		//img2.show();
		wnd=img1.getWindow();
		
		wnd.setImage(img2);
		//ImageWindow oldWnd=img1.getWindow();
		System.out.println(img1.isVisible());
		img1.close();
		img2.close();
		
		img1.show();
		img2.show();
	}
	
	public static void listManipulation(){
		String[] arr={"s1","s2"};
		List<String> ls=new ArrayList<String>(Arrays.asList(arr));
		ls.add("s3");
	}
	
	public static void nullIterator(String [] _ss){
		
		for (String s:_ss){
			System.out.println(s);
		}
	}
	
	
	public static void EDMtest()throws Exception{
		int width=10;
		int height=10;
	
//		ImageProcessor epr=AH_ROIManipulator.makeEDMProcessor(width, height, 2,2);
		ImageProcessor epr=ROIManipulator2D.makeEDMProcessor(width, height, new Roi(1,1,2,2));

//		Roi [] rs=new Roi[2];
//		rs[0]=new Roi(1,1,2,2);
//		rs[1]=new Roi(8,9,2,1);
//		ImageProcessor epr=AH_ROIManipulator.makeEDMProcessor(width, height, rs);

		ImagePlus img=new ImagePlus("EDM test image",epr);
		IJ.run(img, "Enhance Contrast", "saturated=0.01");
		img.show();
	}
	
	public static void NanTest()throws Exception{
		double dd=5;//Double.NaN;
		System.out.println(dd);
		System.out.println(Double.isNaN(dd));
		
	}
	
//	public static void TrackTest()throws Exception{
//		ParticleTracker Pt=new ParticleTracker("C:\\tempDat\\track test out",10,true);
//		ImagePlus simg=TIFprocessor.OpenTIF("C:\\tempDat\\track test.tif");
//		simg.show();
//		Pt.matchstack(simg, "");
//		simg.updateAndRepaintWindow();
//		
//		ImagePlus simg_link=simg.duplicate();
//		Pt.LinkTracks(simg_link,3,10);
//		simg_link.show();
//		
//		
//	}
//	
//	public static void AutoSegTest()throws Exception{
//		int well_min=2, well_max=8, pos_min=20, pos_max=49;
//		int tdelay=15000;
//		String tag1,tag2,in_pth,in_fnm;
//		ImagePlus img;
//		
//		String root_pth="C:\\tempDat\\2colExp\\01122015-AutoFRAP-2col-control";
//		String exp_name="gr1";
//		
//		for (int w=well_min;w<=well_max;w++){
//			for (int p=pos_min;p<=pos_max;p++){
//				ROIManipulator.getEmptyRm();
//				
//				tag1="_W"+String.format("%04d", w);
//				tag2=tag1+"_P"+String.format("%04d", p);
//				in_pth=root_pth+"\\"+exp_name+"_DE"+tag1+"\\"+exp_name+"_DE"+tag2;
//				in_fnm=exp_name+"_DE_2"+tag2+"_T0001.lsm";
//				img=LSMprocessor.OpenLSM(new File(in_pth,in_fnm));
//				img.show();
//				img.setOverlay(ROIManipulator.roisToOverlay(Job_FRAPCellSegm.SegmCellsRed_Stack(img, 1)));
//				
//				TimeUnit.MILLISECONDS.sleep(tdelay);
//				
//				img.changes=false;img.close();
//				
//			}
//		}
//	}
	
	public static void SaveOpenRoi(){
		//String filePth="C:\\Halavatyi_Work\\temp_data\\tst-delete";
		//String fnmNoExt="roi_fl";
		
		ImagePlus img = IJ.createImage("HyperStack", "8-bit grayscale-mode", 400, 400, 2, 3, 1);
		img.show();
		//img.setRoi(new Roi(100,100,100,200));
		Roi testr=new Roi(100,100,100,200);
		
		
		testr.setPosition(0);
		testr.setPosition(1,2,3);
		
		System.out.println(testr.getPosition());
		System.out.println(testr.getCPosition());
		System.out.println(testr.getZPosition());
		System.out.println(testr.getTPosition());
		System.out.println("");
		//Overlay o=new Overlay(testr);
		//img.setOverlay(o);
		//AH_ROIManipulator.svOvlToFl(filePth, fnmNoExt, o);
		RoiManager rm=ROIManipulator2D.getEmptyRm();
		rm.addRoi(testr);
		Roi testr2=rm.getRoisAsArray()[0];
		System.out.println(testr2.getPosition());
		System.out.println(testr2.getCPosition());
		System.out.println(testr2.getZPosition());
		System.out.println(testr2.getTPosition());
		System.out.println("");
		System.out.println(testr2.getPosition());
		System.out.println(testr2.getCPosition());
		System.out.println(testr2.getZPosition());
		System.out.println(testr2.getTPosition());
		System.out.println("");
		
		rm.runCommand("Remove Channel Info");
		rm.runCommand("Remove Slice Info");
		rm.runCommand("Remove Frame Info");
		Roi testr3=rm.getRoisAsArray()[0];
		System.out.println(testr3.getPosition());
		System.out.println(testr3.getCPosition());
		System.out.println(testr3.getZPosition());
		System.out.println(testr3.getTPosition());
		
		//testr.setPosition(0);
		//testr.setPosition(1,2,0);
		//Roi [] rs=new Roi[1];
		//rs[0]=testr;
		//AH_ROIManipulator.svRoisToFl(filePth, fnmNoExt, rs);
 
	}
	
	public static void MCIB_Test(){
		System.out.println(ThreadUtil.getNbCpus());
	}
	
	public static void IntDevTest(){
		int k=8;
		int m=3;
		System.out.println(k/m);
		System.out.println(k%m);
	}
	
	public static void WindowTest(){
		System.out.println(GUI.getMaxWindowBounds());
	}
	
	public static void EmptyOvlTest(){
		ImagePlus img=new ImagePlus("test",new ByteProcessor(400,400));
		img.show();
		Overlay o=new Overlay();
		img.setOverlay(o);
		
	}
	
	public static void DateTest(){
		DateFormat ExpFormat=new SimpleDateFormat("EEE MMM dd HH:mm:ss Z yyyy", new Locale("us"));//DateFormat.getDateInstance();
		String input="Wed Dec 23 09:38:39 CET 2015";
		try{
			Date dt=ExpFormat.parse(input);
			long millis=dt.getTime();
			System.out.println(millis);
			System.out.println(new Date(millis).toString());
		}catch (Exception ex){
			System.out.println("Unable to convert date");
	
		}
		
		System.out.println(new Date().toString());
	}
	
	public static void JavaVerTest(){
		String s=System.getProperty("java.specification.version");
		System.out.println(s);
		Double version = Double.parseDouble(s);
		System.out.println(version);
	}
	
	public static void zipTest()throws Exception{
		File fl=new File("C:/tempDat/3DRoiTests","testROIs3Dcomment.zip");
		//System.out.println("ZIP comment is: "+ROIManipulator.getZippedComment(fl));
		System.out.println("ZIP comment is: "+ROIManipulator.getZippedExt(fl));
	}
	
	public static void patternTest()throws Exception{
		Pattern objectNamePattern=Pattern.compile("([a-zA-Z]+)_+[0-9]+");
		String testName="aa_09";
		Matcher matcher=objectNamePattern.matcher(testName);
		int groupCount=matcher.groupCount();
		System.out.println("Matcher group count: "+groupCount);
		boolean matchFound=matcher.matches();
		System.out.println(matchFound);
		if(!matchFound) return;
		System.out.println("Matched groups:");
		for (int i=0;i<=groupCount;i++)
			System.out.println(matcher.group(i));
	}
	
	public static void padWithZerosTest()throws Exception{
		for (int i = 0; i < 5; i++) {
		    // Pad with zeros and a width of 5 chars.
		    String result = String.format("%1$05d %2$05d", i, i + 10);
		    System.out.println(result);
		    
		    
		}
	}
	
	public static void roiStatisticsTest(){
		Roi testRoi=new Roi(2,2,4,6);
		System.out.println(testRoi);
		//double size=testRoi.gets
	}
	
	public static void makeDirectoryTest(){
		String exsistingPath="C:/tempDat";
		String subPath="a/b";
		//File newDirectoryFile=Paths.get(exsistingPath, subPath).toFile();
		File newDirectoryFile=new File(exsistingPath, subPath);
		boolean  result1= newDirectoryFile.mkdir();
		boolean result2= newDirectoryFile.mkdirs();
		System.out.println(result1);
		System.out.println(result2);
		System.out.println(newDirectoryFile.toString());
	}
	
	public static void updateOutputStringTest(){
		 IJ.log("\\Update: String 1 ");
		 IJ.log("\\Update: String 2 ");
		 IJ.log("\\Update: String 3 ");
		 
		 System.out.println("\\Update: String 1 ");
		 System.out.println("\\Update: String 2 ");
		 System.out.println("\\Update: String 3 ");

		 System.out.print(" Update: String 1 \r");
		 System.out.print(" Update: String 2 \r");
		 System.out.print(" Update: String 3 \r");
		 
		 System.out.println();
		 
		 System.out.println("Counting down ...");
         System.out.print("5");
         //Thread.currentThread().sleep(500);
         System.out.print("\r 4");
         //Thread.currentThread().sleep(500);
         System.out.print("\r  3");
         //Thread.currentThread().sleep(500);
         System.out.print("\r   2");
         //Thread.currentThread().sleep(500);
         System.out.print("\r    1");
         //Thread.currentThread().sleep(500);
         System.out.println("\rDone!");
         
         
         TextWindow window=new TextWindow("Test window","Start test",600,500);
         window.append("\\Update: String 1 ");
		 window.append("\\Update: String 2 ");
		 window.append("\\Update: String 3 ");
	}
	
	public static void rScriptRunTest()throws Exception{
		String scriptPath="C:/Halavatyi_Work/EMBL current work/prog/R/AutoFRAP/functions";
		String scriptName="hello.r";
		RConnection c = new RConnection();
		c.assign("scriptPath", scriptPath);
		c.assign("scriptName", scriptName);
		c.eval("setwd(scriptPath)");
		c.eval("source(scriptName,echo=FALSE)");
		c.eval("print('aa')");
		//double d[] = c.eval("rnorm(10)").asDoubles();
		//System.out.println(d);
	}
	
	public static void matchFileNameTest()throws Exception{
		String fileName="d5-gr1_DE_1_W0001_P0039_T0001.lsm";
		String regex="[a-zA-Z0-9-_]+_W(?<Well>\\d+)_P(?<Position>\\d+)_T(?<TimePoint>\\d+).lsm";
		Pattern pattern=Pattern.compile(regex);
		Matcher matcher=pattern.matcher(fileName);
		System.out.println("Match found:" + matcher.matches());
		System.out.println("Well number:" + Integer.parseInt(matcher.group("Well")));
		System.out.println("Position number:" + Integer.parseInt(matcher.group("Position")));
	}
	
	public static void mapKeyRepeat()throws Exception{
		Map<String,Integer> testMap=new HashMap<String,Integer>();
		testMap.put("k1", 1);
		testMap.put("k2", 2);
		testMap.put("k1", 3);
		
		
		System.out.println(testMap);
		System.out.println(testMap.get("k1"));
		Integer i3=testMap.get("k3");
		System.out.println(testMap.get("k3"));
		System.out.println(i3);
		
	}
	
	public static void pathEqualityTest()throws Exception{
		String path1="C:/aa/bb";
		String path2="C:/aa/cc";
		
		Path p1=Paths.get(path1);
		Path p2=Paths.get(path2);
		
		System.out.println(p1.equals(p2));
		System.out.println(Files.isSameFile(p1, p2));
	}

	
	
	public static void instanceOfTest()throws Exception{
		int i=1;
		Integer I=1;
		Object io=i;
		//Integer I2=null;
		
		
		
		Object[] testArray=new Object[]{i,I,io,1,1.0,null};
		
		int counter=0;
		for (Object o:testArray){
			counter++;
			System.out.println(String.format("%d. value: %s; class: %s; instanceof Integer: %s;  instanceof Long: %s", counter,o,o.getClass(),o instanceof Integer,o instanceof Long));
		}
		//System.out.println(i instanceof int);
		//System.out.println(I instanceof Integer);
		//System.out.println(I2 instanceof Integer);
		
		//System.out.println(I instanceof Long);
		//System.out.println(I2 instanceof Long);

	}
	
	public static void classNameTest()throws Exception{
		Class<? extends StepFunctions> stepClass=Step_GetStackFilterColor.class;
		
		System.out.println(stepClass.getName());
		System.out.println(stepClass.getSimpleName());
	}

	public static void openWithBioformatsTest()throws Exception{
		String inputImageAbsolutePath="C:/tempDat/Muzamil/Stitch test/Day1Cntrl_FBSHG_AF_Draq5_01.czi";
		ImagePlus[] imageTiles=ImageOpenerWithBioformats.openAllSeries(inputImageAbsolutePath);
		System.out.println(imageTiles);
		System.out.println(imageTiles.length);
	}

	public static void charTest()throws Exception{
		
		String testString="B1";
		char c0=testString.charAt(0);
		char c1=testString.charAt(1);
		System.out.println(c0);
		System.out.println((int)c1);
		System.out.println(Character.getNumericValue(c1));
		System.out.println((int)c0-(int)'A');
		System.out.println(((int)c0-(int)'A')*12+Character.getNumericValue(c1));
		
	}

	public static void openImageSeriesTest()throws Exception{
		System.out.println(String.format("Memory before: %d", IJ.currentMemory()));
		
		String path="C:/tempDat/STC1_project_(FV)/STC1_overexpression--live_imaging--drug/20170509--Live-cell imaging/deconvolved_data/time2_Out.czi";
		
		ImagePlus[] imgs=null;
		
		ImporterOptions options = new ImporterOptions();
		System.out.println(String.format("Memory before: %d", IJ.currentMemory()));
		
		options.setId(path);
		options.setOpenAllSeries(false);
		options.setSeriesOn(1, true);
		System.out.println(String.format("Is open all series: %s",options.openAllSeries()));
		System.out.println(String.format("Is 0: %s", options.isSeriesOn(0)));
		System.out.println(String.format("Is 1: %s", options.isSeriesOn(1)));
		System.out.println(String.format("Is 2: %s", options.isSeriesOn(2)));
		System.out.println(String.format("Is Virtual 1: %s", options.isVirtual()));
		options.setVirtual(true);
		System.out.println(String.format("Is Virtual 2: %s", options.isVirtual()));

		
		imgs=BF.openImagePlus(options);
		
		System.out.println(imgs.length);
		System.out.println(imgs);
		System.out.println(imgs[0]);
		//System.out.println(imgs[1]);
		//System.out.println(imgs[2]);
		System.out.println(String.format("Memory after: %d", IJ.currentMemory()));
		imgs[0].show();
		
	}
	
	public static void readTimeTagsBioFormats()throws Exception{
		String imageFullPath="C:/tempDat/STC1_project_(FV)/Sec23-YFP--live imaging--drug/20170307--Sec23-YFP--live imaging--drug/A5-time_Out.czi";
		
		//if (_ttags==null) throw new Exception();
		
		//ImageReader reader = new ImageReader();
		IFormatReader reader=new ZeissCZIReader();
		//IMetadata omeMeta = MetadataTools.createOMEXMLMetadata();
		ServiceFactory factory = new ServiceFactory();
		OMEXMLService service = factory.getInstance(OMEXMLService.class);
	    IMetadata omeMeta = service.createOMEXMLMetadata();
		
	    reader.setMetadataStore(omeMeta);
		try{
			reader.setId(imageFullPath);
		}catch (Exception e){
			reader.close();
			throw new Exception();
		}
		
		int n_tpoints=omeMeta.getPixelsSizeT(0).getValue();
		int n_planes=omeMeta.getPixelsSizeZ(0).getValue();
		System.out.println(String.format("Number of time points: %d", n_tpoints));
		System.out.println(String.format("Number of channels: %d", omeMeta.getPixelsSizeC(0).getValue()));
		System.out.println(String.format("Number of slices: %d", n_planes));
		//Object acquisitionDate= omeMeta.getImageAcquisitionDate(0);
		//System.out.println(String.format("Image acquisition date: %s", omeMeta.getImageAcquisitionDate(0).getValue()));
		
		double[] deltaTValues=new double[n_tpoints*n_planes];
		int[] tValues=new int[n_tpoints*n_planes];
		//String[] tStartValues=new String[n_tpoints*n_planes];
		
		for (int m=0; m<n_tpoints*n_planes; m++){
			deltaTValues[m]=omeMeta.getPlaneDeltaT(0,m).value().doubleValue();//-omeMeta.getPlaneDeltaT(0,0).value().doubleValue();//reader.getIndex(0,0,m)
			tValues[m]=omeMeta.getPlaneTheT(0,m ).getValue().intValue();//reader.getIndex(0,0,m)
			//tStartValues[m]=omeMeta.getPlateAcquisitionStartTime(0, m).toString();
			System.out.println(String.format("%d \t %f \t %d", m,deltaTValues[m],tValues[m]));///*,tStartValues[m]*/
		}
		reader.close();
		return;

	}

	private static long mySum(long a, long b){
		return a+b;
	}
	
	public static void intLongTest()throws Exception{
		int a=1;
		int b=2;
		
		System.out.println(mySum(a, b));
		
	}
	
	public static void main (String[] args)throws Exception{//function for the test
		
		System.out.println("Test start "+dateFormat.format(new Date()));
		new ImageJ();
		try{		
			//underScorePattern();
			//imagesAndWindows();
			//listManipulation();
			//nullIterator(null);
			//EDMtest();
			//NanTest();
			//TrackTest();
			//AutoSegTest();
			//SaveOpenRoi();
			//MCIB_Test();
			//IntDevTest();
			//WindowTest();
			//EmptyOvlTest();
			//DateTest();
			//JavaVerTest();
			//zipTest();
			//patternTest();
			//padWithZerosTest();
			//roiStatisticsTest();
			//makeDirectoryTest();
			//updateOutputStringTest();
			//rScriptRunTest();
			//matchFileNameTest();
			//mapKeyRepeat();
			//pathEqualityTest();
			//instanceOfTest();
			//classNameTest();
			//openWithBioformatsTest();
			//charTest();
			//openImageSeriesTest();
			readTimeTagsBioFormats();
			//intLongTest();
			
		}catch(Exception ex){
			Utils.generateErrorMessage("Exception generated by the test", ex);
		}
		
    	System.out.println("Test end "+dateFormat.format(new Date()));

	}
	
}
