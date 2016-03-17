package process.spotseg;

import java.util.Random;

import ah.utils.ArrIndUtils;
import ah.utils.ROIManipulator3D;
import mcib3d.geom.Object3D;
import mcib3d.geom.Objects3DPopulation;

public class RoiSelector3D extends RoiFilter3D{
	//default string to store selection information inside ROIs
	public static final String selTag="Selected";
	public static final String filtTag="Filtered";
	public static final String nonFiltTag="";
	
	
	protected boolean[] Selected;
	
	public RoiSelector3D(Objects3DPopulation _r3pop){
		super(_r3pop);
		Selected=new boolean[nObj];
		for (int i=0;i<nObj;i++)
			Selected[i]=false;
	}
	
	public void setCommentTags(){
		Object3D curObj;
		for (int i=0;i<nObj;i++){
			curObj=this.objects.getObject(i);
			if(Selected[i]){
				curObj.setComment(selTag);
				continue;
			}
			if(Selected[i]){
				curObj.setComment(filtTag);
				continue;
			}
			curObj.setComment(nonFiltTag);
		}
	}
	
	public void saveWithTags(String _pth, String _fnmNoExt){
		this.setCommentTags();
		ROIManipulator3D.populToFl(_pth, _fnmNoExt, this.getObjects());
	}
	
	public boolean[] getSelectedFlags(){
		return Selected;
	}
	
	public int[] getSelInds(){
		return ArrIndUtils.getTrueInd(Selected);
	}
	
	public int getNSelected(){
		return ArrIndUtils.getNTrue(Selected);
	}
	
	/**
	 * 
	 * @param _nsel number of objects to select
	 */
	public void selectObjects(int _nsel)throws Exception{
		Random rand=new Random();
		
		int[] passedInds=this.getPassedInds();
		int nPassed=passedInds.length;
		
		if (nPassed>_nsel)
			throw new Exception("RoiSelector3D.selectObjects: specified number of objects to select bigger that number of available objects");
		
		int testInd;
		for (int i=0;i<_nsel;i++){
			testInd=rand.nextInt(nPassed);

			while(Selected[testInd])
				testInd=rand.nextInt(nPassed);
			
			Selected[testInd]=true;
		}
	}
}
