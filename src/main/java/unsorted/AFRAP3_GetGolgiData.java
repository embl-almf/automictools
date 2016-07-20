package unsorted;

import ij.IJ;
import ij.ImageJ;
import ij.ImagePlus;
import ij.plugin.PlugIn;
import ij.process.ByteProcessor;
import ij.gui.Roi;

import java.awt.geom.Point2D;
import java.lang.Exception;
import java.lang.Math;

import automic.table.TableProcessor_obsolete;
import automic.utils.FileUtils;
import automic.utils.imagefiles.TIFProcessorImageJ;
import automic.utils.roi.ROIManipulator2D;



public class AFRAP3_GetGolgiData extends AFRAP_AbstractPlugin implements PlugIn{

//	private static boolean DEBUG=true;
	//Parameters of the analysis. To be returned afterwards from menu.
	
	private static final String GldImgTag="mCherryMProj";
//	private static final String CellRoiTag="CellRois";
	private static final String NucRoiTag="Nucl";
	private static final String GldRoiTag="GolgiRois";
	private static final String GldIndTag="BiggestGIndex";
	private static final String SubTblTxtTag="SubTables";
	
	private static final String ERES_X_tag="ELzoom_X";
	private static final String ERES_Y_tag="ELzoom_Y";
	
	private static final String[] AdTxts={
		"SubTablesDist",
	};
	
	private static final String[] SubAdNums={
		"BiggestDist",
		"ClosestDist"
	};
	
	private static final String[] SubAdFact={
		"ECateg"
	};
	
	@Override
	protected void InitialiseAnalysis(){
		this.AdditTxts=AdTxts;
	}
	
	@Override
	protected void DoWithDataset(int _dind)throws Exception{
		if (!tbl.getBooleanValue(_dind, "Success"))return;
		
		ImagePlus img=TIFProcessorImageJ.openTIFImage(tbl.getFile(_dind,GldImgTag, "IMG"));
		
		TableProcessor_obsolete subTbl=new TableProcessor_obsolete(tbl.getFile(_dind, SubTblTxtTag, "TXT"),null,null,null,SubAdNums,null,SubAdFact,null);
		Roi nucRoi/*,cellRoi*/,gldBRoi,allGld;
		Roi[] gldRois;
		int imW=img.getWidth();
		int imH=img.getHeight();
		ByteProcessor eresEDM;
		
		nucRoi=ROIManipulator2D.flsToRois(tbl.getFile(_dind, NucRoiTag, "ROI"))[0];
//		cellRoi=AH_ROIManipulator.flsToRois(tbl.getFile(_dind, CellRoiTag, "ROI"))[0];
		gldRois=ROIManipulator2D.flsToRois(tbl.getFile(_dind, GldRoiTag, "ROI"));
		gldBRoi=gldRois[(int)tbl.getNumericValue(_dind, GldIndTag)];
		allGld=ROIManipulator2D.RoiUnion(gldRois);
		
		if((nucRoi==null)/*||(cellRoi==null)*/||(gldBRoi==null)||(gldRois==null))
			throw new Exception("AFRAP3_GetGolgiData.DoWithDataset:regions are not identified");
		
		int nsdat=subTbl.getRowCount();
		int ex;
		int ey;
		double bdist;
		Point2D.Double gPoint;
		//calculate Golgi distances
		for (int i=0;i<nsdat;i++){
			ex=(int)subTbl.getNumericValue(i,ERES_X_tag);
			ey=(int)subTbl.getNumericValue(i,ERES_Y_tag);
			eresEDM=ROIManipulator2D.makeEDMProcessor(imW, imH, ex,ey);
			eresEDM.setRoi(gldBRoi);
			bdist=eresEDM.getStatistics().min;
			subTbl.setNumericValue(bdist, i, "BiggestDist");
			eresEDM.setRoi(allGld);
			subTbl.setNumericValue(eresEDM.getStatistics().min, i, "ClosestDist");
			if(bdist<1){
				subTbl.setFactorValue("G", i, "ECateg");
			}else if(nucRoi.contains(ex, ey)){
				subTbl.setFactorValue("N", i, "ECateg");
			}else{//calculate on which side of the Golgi ERES is located
				gPoint=this.getCloseststGPoint(eresEDM, bdist, gldBRoi);
				if(!ROIManipulator2D.objOnTheWay(ex, ey,gPoint.getX(),gPoint.getY(), nucRoi)){
					subTbl.setFactorValue("A", i, "ECateg");
				}else{
					subTbl.setFactorValue("B", i, "ECateg");
				}
			}
		}
		
		tbl.svSubTblToTbl(_dind,subTbl,"SubTablesDist", FileUtils.cutExtension(tbl.getFileName(_dind, SubTblTxtTag, "TXT")));
	}
	
	private Point2D.Double getCloseststGPoint(ByteProcessor _imp, double _dist, Roi _gRoi){
		int w=_imp.getWidth();
		int h=_imp.getHeight();
		float[][] px=_imp.getFloatArray();
		
		for (int i=0;i<w;i++){
			for (int j=0;j<h;j++){
				if (!_gRoi.contains(i, j))
					continue;
				if(Math.abs(px[i][j]-_dist)<0.1)
					return new Point2D.Double(i,j);
			}
		}
		
		
//		_imp.setRoi(_gRoi);
//		_imp.setThreshold(_dist, _dist, _imp.getLutUpdateMode());
//
//		
//		_imp.resetRoi();
		return null;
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
		Class<?> clazz = AFRAP3_GetGolgiData.class;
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
		inSummNm="summary_all_form_PostZmRois_CellSumm_Nuc3_All.txt";
		outSummNm="summary_all_form_PostZmRois_CellSumm_GldDist.txt";
//		DEBUG=false;
		
		IJ.runPlugIn(clazz.getName(), "");
	}
}
