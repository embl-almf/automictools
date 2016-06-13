package process.cellseg;

import java.awt.Color;
import java.util.List;
import java.util.Random;

import automic.utils.ArrIndUtils;
import automic.utils.roi.ROIManipulator2D;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.plugin.ZProjector;
import ij.process.ImageProcessor;
import ij.process.ImageStatistics;

public class CellSelector{
	public static double sm_width=1;
	
	public static final Color SEL_COLOR=Color.YELLOW;
	public static final Color PASS_COLOR=Color.CYAN;
	public static final Color NONFILT_COLOR=Color.RED;
	
	private static Random randomizer=new Random();
	
	private ZProjector MaxPr;
	
	int numberOfCells;
	private CellDescriptor[] candidateCells;
	boolean[] passedFlags;
	int selectedIndex=-1;
	
	private CellSelector(){
		MaxPr=new ZProjector();
		MaxPr.setMethod(ZProjector.MAX_METHOD);
	}
	
	
	public CellSelector(CellDescriptor[] _cells){
		this();
		candidateCells=_cells;
		numberOfCells=candidateCells.length;
		passedFlags=new boolean[numberOfCells];
		for (int i=0;i<numberOfCells;i++)
			passedFlags[i]=true;
	}
	
	public CellSelector(Roi[] _cellRois){
		this(CellDescriptor.convertCellRois(_cellRois));
	}
	 
	public boolean[] getPassedFlags(){
		return passedFlags;
	}
	
	public int getPassedNumber(){
		return ArrIndUtils.getNTrue(passedFlags);
	}
	
	public int selectRandomPassedCellIndex(){
		int[] passedIndexes=ArrIndUtils.getTrueInd(passedFlags);
		int passedCount=passedIndexes.length;
		if (passedCount<1) return -1;
		selectedIndex=passedIndexes[randomizer.nextInt(passedCount)];
		return selectedIndex;
	}
	
	public CellDescriptor selectRandomPassedCell(){
		int index=this.selectRandomPassedCellIndex();
		if(index<0)return null;
		return candidateCells[index];
	}
	
	public void selectCellFluorescenceRange(ImageProcessor _processor,double _minimumRange){
		ImageStatistics statistics;
		for(int i=0;i<numberOfCells;i++){
			if(!passedFlags[i])continue;
			_processor.setRoi(candidateCells[i].getCellRoi());
			statistics=ImageStatistics.getStatistics(_processor, ImageStatistics.MIN_MAX, null);
			passedFlags[i]=((statistics.max-statistics.min)>_minimumRange);
		}
		_processor.resetRoi();
	}
	
	public void selectCellFluorescenceRangeOnMaxProjection(ImagePlus _image,double _minimumRange){
		MaxPr.setImage(_image);
		MaxPr.doProjection();
		ImagePlus projectedImage=MaxPr.getProjection();
		//IJ.run(projectedImage, "Median...", "radius="+sm_width);
		this.selectCellFluorescenceRange(projectedImage.getProcessor(),_minimumRange);
	}
	
	public void selectParticleNumber(String _particleTag, int _minParticleCount, int _maxParticleCount){
		List<Roi> particleList;
		int particleCount;
		for(int i=0;i<numberOfCells;i++){
			if(!passedFlags[i])continue;
			particleList=candidateCells[i].getObjectRoiList(_particleTag);
			if (particleList==null){
				passedFlags[i]=false;
				continue;
			}
			particleCount=particleList.size();
			passedFlags[i]=((particleCount>=_minParticleCount)&&(particleCount<=_maxParticleCount));
		}
	}
	
	public void selectParticleAreaFraction(String _particleTag, ImageProcessor _processor,double _minFraction, double _maxFraction){
		List<Roi> particleList;

		double particleArea;
		double cellArea;
		double ratio;
		for(int i=0;i<numberOfCells;i++){
			if(!passedFlags[i])continue;
			CellDescriptor cell=candidateCells[i];
			_processor.setRoi(cell.getCellRoi());
			cellArea=_processor.getStatistics().area;
			particleArea=0;
			particleList=cell.getObjectRoiList(_particleTag);
			if (particleList==null){
				passedFlags[i]=false;
				continue;
			}
			for (Roi particle:particleList){
				_processor.setRoi(particle);
				particleArea+=_processor.getStatistics().area;
			}
			ratio=particleArea/cellArea;
			passedFlags[i]=((ratio>=_minFraction)&&(ratio<=_maxFraction));
		}

		
		
		_processor.resetRoi();
		
	}
	
	public void paintCells(){
		Roi cellRoi;
		for (int i=0;i<numberOfCells;i++){
			cellRoi=candidateCells[i].getCellRoi();
			if(selectedIndex==i){
				cellRoi.setStrokeColor(SEL_COLOR);
			}else if(passedFlags[i]){
				cellRoi.setStrokeColor(PASS_COLOR);
			}else{
				cellRoi.setStrokeColor(NONFILT_COLOR);
			}
		}
	}
	
	public Overlay getOverlay()throws Exception{
		this.paintCells();
		Overlay result=new Overlay();
		List<Roi> adList;
		for (int i=0;i<numberOfCells;i++){
			adList=candidateCells[i].getRoiListCoded(i);
			for (Roi roi:adList){
				result.add((Roi)roi.clone());
			}
		}
		return result;
	}
	
	
	//!!!take out of here later
	public ImagePlus segmentGolgies(ImagePlus golgiStackImage ,String _golgiTag)throws Exception{
		IJ.run(golgiStackImage, "Set Scale...", "distance=0 known=0 pixel=1 unit=pixel"); //showuld work golgiStack.setCalibration(new Calibration());
		MaxPr.setImage(golgiStackImage);
		MaxPr.doProjection();
		ImagePlus projectedImage=MaxPr.getProjection();
		//IJ.run(projectedImage, "Median...", "radius="+sm_width);
		
		CellDescriptor cell;
		Roi[] golgiRois;
		for(int i=0;i<numberOfCells;i++){
			cell=candidateCells[i];
			golgiRois=GolgiSegm.SegGolgi(projectedImage, cell.getCellRoi(), 1, 1);
			ROIManipulator2D.paintRoisStroke(golgiRois, Color.PINK);
			cell.setObjectRois(golgiRois, _golgiTag);
		}
		
		return projectedImage;
	}
	

}
