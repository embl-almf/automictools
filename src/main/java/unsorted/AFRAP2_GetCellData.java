package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.Duplicator;
import ij.plugin.HyperStackConverter;
import ij.plugin.PlugIn;
import ij.plugin.ZProjector;
import ij.process.ImageProcessor;
import process.cellseg.GolgiSegm;
import ij.gui.Roi;

import java.awt.Color;
import java.lang.Exception;

import automic.table.TableModel;
import automic.utils.FileUtils;
import automic.utils.imagefiles.ImageOpenerWithBioformats;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;

import java.io.File;



public class AFRAP2_GetCellData extends AFRAP_AbstractPlugin implements PlugIn {

//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static final String rawImgTag="AL";
	private static final String SubTblTag="SubTables";
	private static final String oldPosTag="EPosRoi";
	
	private static Duplicator Dupl=new Duplicator();
	private static ZProjector MaxProj=new ZProjector();

	private static final String[] AdImages={
		"YFPMProj",
		"mCherryMProj",
		"MergeMProj"
	};
	
	private static final String[] AdRois={
		"CellRois",
		"FRAPLZmPos",
		"GolgiRois"
	};
	
	private static final String[] AdNums={
		"NGfragm",
		"BiggestSz",
		"BiggestGIndex"
	};
	

	@Override
	protected void InitialiseAnalysis(){
		MaxProj.setMethod(ZProjector.MAX_METHOD);
		
		this.AdditImages=AdImages;
		this.AdditRois=AdRois;
		this.AdditNums=AdNums;
	}
	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		getCellRoi(_dind);
		getMaxProjs(_dind);
		getFRAPLZmPos(_dind);
		getGldData(_dind);
	}
	
	private void getCellRoi(int _ind)throws Exception{
		Roi[] expRois;
		Roi cellRoiSv=null;
		final String cellNm="Cell"+(_ind+1);
		
		//check if raw image exists
		File imgFl=tbl.getFile(_ind, rawImgTag, "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;
		
		//load corresponding Rois
		expRois=ROIManipulator2D.flsToRois(imgFl.getParent(),FileUtils.cutExtension(tbl.getFileName(_ind, rawImgTag, "IMG")));
		if (expRois==null) return;
		
		//identify cell Roi. Should be not a point roi with a yellow stroke
		for (Roi r:expRois){
			Color cl=r.getStrokeColor();
			if (cl==null)continue;
			if(cl.equals(Color.YELLOW)){
				cellRoiSv=r;
				break;
			}
		}
		
		//save identified ROI(if any)
		if (cellRoiSv==null) return;
		cellRoiSv.setPosition(0, 0, 0);
		tbl.svRoiTbl(_ind, cellRoiSv, "CellRois", cellNm);
	}
	
	private void getMaxProjs(int _ind)throws Exception{
		final String cellNm="Cell"+(_ind+1);
		ImagePlus rawImg,yfpImg,mCherryImg,mergeImg;
		ImageStack mergeStack;
		int nSlices;
		//check if raw image exists
		File imgFl=tbl.getFile(_ind, rawImgTag, "IMG");
		if(imgFl==null) return;
		if(!imgFl.isFile()) return;

		rawImg=ImageOpenerWithBioformats.openImage(imgFl);
		mergeStack=new ImageStack(rawImg.getWidth(),rawImg.getHeight());
		nSlices=rawImg.getNSlices();
//		if (DEBUG)
//			rawImg.show();
		
		//Get YFP Max projection
		MaxProj.setImage(Dupl.run(rawImg, 1, 1, 1, nSlices, 1, 1));
		MaxProj.doProjection();
		yfpImg=MaxProj.getProjection();
		tbl.svImgTbl(_ind, yfpImg, "YFPMProj", cellNm);
		
		//Get mCherry Max projection
		MaxProj.setImage(Dupl.run(rawImg, 2, 2, 1, nSlices, 1, 1));
		MaxProj.doProjection();
		mCherryImg=MaxProj.getProjection();
		tbl.svImgTbl(_ind, mCherryImg, "mCherryMProj", cellNm);
		
		//getMergedImage
		mergeStack.addSlice("YFP",yfpImg.getProcessor());
		mergeStack.addSlice("mCherry",mCherryImg.getProcessor());
		mergeImg=new ImagePlus("MaxProjStack",mergeStack);
		ImagePlus mergeImg2=HyperStackConverter.toHyperStack(mergeImg, 2, 1, 1, "default", "Composite");
		mergeImg2.setC(1);
		IJ.run(mergeImg2, "Green", "");
		mergeImg2.setC(2);
		IJ.run(mergeImg2, "Red", "");
		tbl.svImgTbl(_ind, mergeImg2, "MergeMProj", cellNm);
		
//		if (DEBUG)
//			rawImg.close();
			
	}
	private void getFRAPLZmPos(int _ind)throws Exception{
		TableModel subTbl=new TableModel(tbl.getFile(_ind, SubTblTag, "TXT"));
		//if (subTbl==null)return;
		int nRoi=subTbl.getRowCount();
		Roi[] svRois=new Roi[nRoi];
		for (int i=0;i<nRoi;i++){
			svRois[i]=ROIManipulator2D.flsToRois(subTbl.getFile(i, oldPosTag, "ROI"))[0];
		}
		tbl.svRoisTbl(_ind, svRois, "FRAPLZmPos", FileUtils.cutExtension(tbl.getFileName(_ind, rawImgTag, "IMG")));
	}
	
	private void getGldData(int _dind)throws Exception{
		ImagePlus gldImg;
		Roi [] gRois;
		Roi biggestRoi=null;
		int biggestIndex=-1;
		double biggestArea=0;
		Roi cellRoi;
		int nFragm;
		
		if (!tbl.getBooleanValue(_dind, "Success"))return;//do not process unselected datasets
		gldImg=TIFProcessorImageJ.openTIFImage(tbl.getFile(_dind, "mCherryMProj", "IMG"));
		if (gldImg==null)
			throw new Exception ("AFRAP3_GetGolgiData.DoWithDataset: Golgi image is not opened");
		IJ.run(gldImg, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel");
		
		cellRoi=ROIManipulator2D.flsToRois(tbl.getFile(_dind, "CellRois", "ROI"))[0];
		if (cellRoi==null)
			throw new Exception ("AFRAP3_GetGolgiData.DoWithDataset: cell ROI is not opened");
		
		gRois=GolgiSegm.SegGolgi(gldImg, cellRoi, 1, 1);//this.segmGolgi(gldImg);
		nFragm=gRois.length;
		tbl.setNumericValue(nFragm, _dind, "NGfragm");
		if (nFragm==0) return;//stop processing here if no fragments were segmented
		
		ImageProcessor gldProc=gldImg.getProcessor();
		double testArea;
		for (int i=0;i<nFragm; i++){
			gRois[i].setStrokeColor(Color.RED);
			gldProc.setRoi(gRois[i]);
			testArea=gldProc.getStatistics().area;
			if(testArea>biggestArea){
				biggestArea=testArea;
				biggestIndex=i;
			}
		}
		biggestRoi=gRois[biggestIndex];
		biggestRoi.setStrokeWidth(2);
			
		tbl.svRoisTbl(_dind, gRois, "GolgiRois", String.format("Golgi_%04d", (_dind+1)));
		tbl.setNumericValue(biggestArea, _dind, "BiggestSz");
		tbl.setNumericValue(biggestIndex, _dind, "BiggestGIndex");
		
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
		// set the plugins.dir property to make the plugin appear in the Plugins menu
		Class<?> clazz = AFRAP2_GetCellData.class;
		String url = clazz.getResource("/" + clazz.getName().replace('.', '/') + ".class").toString();
		String pluginsDir = url.substring(5, url.length() - clazz.getName().length() - 6);
		System.setProperty("plugins.dir", pluginsDir);

		// start ImageJ
		new ImageJ();
		//DEBUG=true;
		//Debug.run(plugin, parameters);
		//new WaitForUserDialog("test Maven project").show();
		
		// open the Clown sample
		//ImagePlus image = IJ.openImage("http://imagej.net/images/clown.jpg");
		//image.show();
		
		// run the plugin
		sumpth="C:\\tempDat\\2colExp\\siRNA\\Analysis_all_November2015";
		inSummNm="summary_all_form_PostZmRois_cells.txt";
		outSummNm="summary_all_form_PostZmRois_CellSumm.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
