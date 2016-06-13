package process.track;
import java.awt.Rectangle;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import automic.utils.roi.ROIManipulator2D;
//import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.process.ShortProcessor;
import ij.process.ShortStatistics;
import unsorted.DataGrid;
import ij.gui.Roi;
import ij.gui.ShapeRoi;
import ij.plugin.filter.ThresholdToSelection;
import ij.plugin.frame.RoiManager;


 
/**
 * class to track focal adhesions
 * input: ImagePlus with 16 bit count masks, on each slice FAs labelled from 1 to nfa; output folder to save results
 * output: Modified ImagePlus where numbers of FAs match for different time points
 * @author Aliaksandr.Halavatyi
 */
public class ParticleTracker{
	private class FAmatch{
		int fanum;
		int [] prevind;
		int [] currind;
		int [] nextind;
		
		public FAmatch(int _n){
			fanum=_n;
			prevind=new int[fanum];//-1:de novo formation;-2:split
			currind=new int[fanum];
			nextind=new int[fanum];//-1: death; -2:disappears due to merge
			
			for(int j=0; j<fanum; j++)
				prevind[j]=currind[j]=nextind[j]=0;
		}
	}
	
	private class SelPart{
		public int SliceInd;
		public int SpotVal;
		public double x;
		public double y;
		public Roi proi;
	}
	
	List<SelPart> StartPart=null;
	List<SelPart> EndPart=null;
	
	/**output path*/
	private static String out_pth="";
	
	/**file with statistics of focal adhesion appearance*/
	private static File start_fl;
	
	/**file name statistics of focal adhesion disappearance*/
	private static File end_fl;

	/**file with summary statistics over time*/
	private static File sum_fl;
	
	private static boolean txtoutput=true;
	
	private static BufferedWriter buffl;
	
	//private static RoiManager RMan;	

	private static ThresholdToSelection ThrToSel=new ThresholdToSelection();

	/**size of crop rectangle to look for matches*/
	private static int cr_size=0;					 

													//counts total,current,next
	int fatotnum=0;			//FA number
	int newcurnum=0;					//new focal adhesions
	int splitcurnum=0;				//splitting events
	int mergcurnum=0;					//merging events
	int endcurnum=0;					//disappearing focal adhesions

	/**ImageProcessor for the current (reference) image*/
	ShortProcessor pthis;							
	/**ImageProcessor for the next (to process) image*/
	ShortProcessor pnext;							

	/**match indexes structure for the current image*/
	FAmatch mthis;									
	/**match indexes structure for the next image*/
	FAmatch mnext;									
	/**ShapeROIs of the current slice*/
	ShapeRoi [] rthis;
	/**ShepeROIs of the next slice*/
	ShapeRoi [] rnext;

	/**column delimiter in text files*/
	private static char delim='\t';
	
	/**decimal delimiter in text files*/
	//private static char decim='.';

	
	/**
	 * Constructor for Track_FAs. Creates an instance of the class.
	 * Analysis parameters to be specified here
	 * 
	 * @param _opth directory to save output files
	 * @param _crsize size of crop rectangle to look for matches
	 */
	public ParticleTracker(String _opth, int _crsize, boolean _wr_txt){
		
		out_pth=_opth;
		
		cr_size=_crsize;
		
		txtoutput=_wr_txt;
	}

	/**
	 * makes array shape ROIs from the ROI manager
	 * 
	 * @param	_trMan	ROI manager to process	
	 * @return	array of ShapeROIs. null if manager is null or empty 	
	 */
	public ShapeRoi [] ManagerAsShapes(RoiManager _trMan){
		if (_trMan==null)
			return null;
		int rnum=_trMan.getCount();
		if (rnum==0)
			return null;
		Roi [] rs=_trMan.getRoisAsArray();
		ShapeRoi [] r_res=new ShapeRoi[rnum];
		for(int j=0; j<rnum; j++){
			if (rs[j] instanceof ShapeRoi)
				r_res[j]=(ShapeRoi)rs[j];
			else	
				r_res[j]=new ShapeRoi(rs[j]);
		}
		return r_res;
	}
	
	
	/**
	 * creates array of shape ROIs based on the count mask
	 * 
	 * @param	_pmsk input image with count mask
	 * @param	_sel if not null defines analysis region	
	 * @return	array of Rois or null if no Rois were identified 	
	 * @throws	IOException if input does not correspond to what is expected.
	 */
	public ShapeRoi [] CntMasksToSRois(ShortProcessor _pmsk, ShapeRoi _sel)/*  throws IOException */{
		
		//check for the correct image and method input
		
		if (_sel!=null)
			_pmsk.setRoi(_sel);//supposed to clear any selection if _sel==null
		else
			_pmsk.resetRoi();
		
		int[] histogram=_pmsk.getHistogram();	
		int curintens=0;
		int maxintens=(int)(new ShortStatistics(_pmsk, ShortStatistics.MIN_MAX, null).max);
		RoiManager trMan=ROIManipulator2D.getEmptyRm();//new RoiManager(true);
		
		//trMan.runCommand("Reset");
		Roi croi;
		Rectangle crect;
		//_imsk.updateAndRepaintWindow();//test
		
		while (curintens<maxintens){
			curintens++;
			if (histogram[curintens]==0)continue;
			_pmsk.setThreshold(curintens,curintens, _pmsk.getLutUpdateMode());
			croi=ThrToSel.convert(_pmsk);
			if (croi!=null){//test if it really gives null
				crect=croi.getBounds();
				if((crect.getWidth()>0)&&(crect.getWidth()>0)){
					if (!(croi instanceof ShapeRoi))//convert to ShapeRoi if not yet done
						croi=new ShapeRoi(croi);
					if(_sel==null)
						trMan.addRoi(croi);
					else{
						crect=((ShapeRoi)croi).and(_sel).getBounds();
						if((crect.getWidth()>0)&&(crect.getHeight()>0))
							trMan.addRoi(croi);
					}
				}
			}
			
		}
		_pmsk.resetThreshold();
		return ManagerAsShapes(trMan);
	}
	
	public ShapeRoi getRoiByValue(ShortProcessor _pmsk, int _val,Roi _analysisRegion){
		if(_analysisRegion==null)
			_pmsk.resetRoi();
		else
			_pmsk.setRoi(_analysisRegion);
		
		if (_pmsk.getHistogram()[_val]==0) return null;
		
		_pmsk.setThreshold(_val,_val, _pmsk.getLutUpdateMode());
		Roi croi=ThrToSel.convert(_pmsk);
		if (croi==null) return null;
		Rectangle crect=croi.getBounds();
		if((crect.getWidth()==0)||(crect.getHeight()==0)) return null;

		return new ShapeRoi(croi);
	}
	
	public ShapeRoi getRoiByValue(ShortProcessor _pmsk, int _val){
		return this.getRoiByValue(_pmsk, _val,null);
		
	}

	public ShapeRoi getRoiByValue(ImageStack _stk, int _stkInd, int _val){

		return this.getRoiByValue((ShortProcessor)_stk.getProcessor(_stkInd), _val);
	}

	
	/**
	 * finds ShapeRoi that corresponds to overlap between two rois which also supposed to be shaperois. 
	 * 
	 * @param	_roi1 first operand
	 * @param	_roi2 second operand	
	 * @return	Returns null if rois do not overlap or the result of "AND" operation 	
	 */
	public ShapeRoi RoiOverlap (ShapeRoi _roi1, ShapeRoi _roi2){

		ShapeRoi sroi1=(ShapeRoi)(_roi1.clone());
		sroi1.and(_roi2);
		Rectangle crect=sroi1.getBounds();
		if((crect.getWidth()>0)&&(crect.getWidth()>0))
			return sroi1;
		else
			return null;
	}
	
	/**
	 * finds ShapeRoi that corresponds to overlap of array of ROIs which also supposed to be ShapeROIs. 
	 * 
	 * @param	_rois array of input ROIs
	 * @param	_ind indexes of the selected ROIs in the array or null	
	 * @return	Returns null if ROIs do not overlap or the result of "AND" operation 	
	 */
	public ShapeRoi RoiOverlap (ShapeRoi [] _rois, int [] _ind){
		if (_rois==null)
			return null;
		int tot_rnum=_rois.length;
		ShapeRoi r_res;
		
		if (_ind==null){//process all ROIs in array
			if (tot_rnum==0)
				return null;
			r_res=_rois[0];
			for(int j=1; j<tot_rnum; j++){
				r_res=RoiOverlap(r_res,_rois[j]);
				if (r_res==null)
					return null;
			}
			return r_res;
		}
		else{//process selected ROIs in array
			int tot_inum=_ind.length;//how many ROIs are selected
			if (tot_inum==0)
				return null;
			r_res=_rois[_ind[0]];
			for(int j=1; j<tot_inum; j++){
				r_res=RoiOverlap(r_res,_rois[_ind[j]]);
				if (r_res==null)
					return null;
			}
			return r_res;
		}
	}

	/**
	 * finds ShapeRoi that corresponds to union two ROIs which also supposed to be ShapeRois. 
	 * 
	 * @param	_roi1 first operand
	 * @param	_roi2 second operand	
	 * @return	Returns the result of "OR" operation 	
	 */
	public ShapeRoi RoiUnion (ShapeRoi _roi1, ShapeRoi _roi2)throws Exception{
		if ((_roi1==null)||(_roi2==null)){
			throw new Exception("Null input in the union function");
			//return null;
		}
		ShapeRoi sroi1=(ShapeRoi)(_roi1.clone());
		return sroi1.or(_roi2);
	}

	/**
	 * finds ShapeRoi that corresponds to Union of array of ROIs which also supposed to be ShapeROIs. 
	 * 
	 * @param	_rois array of input ROIs
	 * @param	_ind indexes of the selected ROIs in the array or null	
	 * @return	Returns the result of "OR" operation. Returns null if at least one of the input ROIs is null 	
	 */
	public ShapeRoi RoiUnion (ShapeRoi [] _rois, int [] _ind)throws Exception{
		if (_rois==null)
			return null;
		int tot_rnum=_rois.length;
		ShapeRoi r_res;
		
		if (_ind==null){//process all ROIs in array
			if (tot_rnum==0)
				return null;
			r_res=_rois[0];
			for(int j=1; j<tot_rnum; j++){
				r_res=RoiUnion(r_res,_rois[j]);
				if (r_res==null)
					return null;
			}
			return r_res;
		}
		else{//process selected ROIs in array
			int tot_inum=_ind.length;//how many ROIs are selected
			if (tot_inum==0)
				return null;
			r_res=_rois[_ind[0]];
			for(int j=1; j<tot_inum; j++){
				r_res=RoiUnion(r_res,_rois[_ind[j]]);
				if (r_res==null)
					return null;
			}
			return r_res;
		}
	}

	/**
	 * get subset of ROIs that overlap with given target. Input and output are supposed to be ShapeRois  
	 * 
	 * @param	_target reference ROI to be compared with others
	 * @param	_candidates list of potential candidates to match
	 * @return 	array of "candidates" that overlap with "target" or null if no overlap is found    
	 */
	public ShapeRoi[] OverlSubsRoi(ShapeRoi _target, ShapeRoi [] _candidates){

		RoiManager trMan=new RoiManager(true);
		trMan.runCommand("Reset");
		if ((_target==null)||(_candidates==null))
			return null;
		int l_cand=_candidates.length;
		for(int j=0; j<l_cand; j++)
			if (RoiOverlap(_target, _candidates[j])!=null)
				trMan.addRoi(_candidates[j]);
		if (trMan.getCount()==0)
			return null;		// no overlaps were identified
		
		return ManagerAsShapes(trMan);
	}

	/**
	 * find the biggest ROI among candidates
	 * @param _candidates
	 * @return biggest ROI or null if problems occur
	 */
	public ShapeRoi BiggestRoi(ShapeRoi [] _candidates){
		if (_candidates==null)
			return null;
		int cnum=_candidates.length;
		if (cnum==0)
			return null;

		ShapeRoi best_roi=_candidates[0];
		int best_size=getRoiSize(pthis, best_roi);;
		int test_size=0;
		
		for(int j=1; j<cnum; j++){
			test_size=getRoiSize(pthis, _candidates[j]);
			if (test_size>best_size){
				best_size=test_size;
				best_roi=_candidates[j];
			}
		}
		return best_roi;
	}
	
	/**
	 * find one ROI among candidates who has the biggest overlap with reference  
	 * 
	 * @param	_target reference ROI to be compared with others
	 * @param	_candidates list of potential candidates to match. All candidates are supposed to have some overlap.
	 * @return 	ROI which represents the best match     
	 */
	public ShapeRoi BiggestOverl(ShapeRoi _target, ShapeRoi [] _candidates){

		if ((_target==null)||(_candidates==null))
			return null;
		int cnum=_candidates.length;
		if (cnum==0)
			return null;
		
		ShapeRoi best_roi=_candidates[0];
		int best_ov_size=0;
		int test_ov_size=0;
		ShapeRoi test_ov=RoiOverlap(_target,_candidates[0]);
		best_ov_size=getRoiSize(pthis, test_ov);
		
		for(int j=1; j<cnum; j++){
			test_ov=RoiOverlap(_target,_candidates[j]);
			test_ov_size=getRoiSize(pthis, test_ov);
			if (test_ov_size>best_ov_size){
				best_ov_size=test_ov_size;
				best_roi=_candidates[j];
			}
		}
		return best_roi;
	}

	/**
	 * find one ROI among candidates who is the closest to the reference 
	 * 
	 * @param	_target reference ROI to be compared with others
	 * @param	_candidates list of potential candidates to match. All candidates are supposed to have some overlap.
	 * @return 	the closest ROI. null if problems occur     
	 */
	public ShapeRoi ClosestSRoi(ShapeRoi _target, ShapeRoi [] _candidates){

		if ((_target==null)||(_candidates==null))
			return null;
		int cnum=_candidates.length;
		if (cnum==0)
			return null;
		
		ShapeRoi best_roi=_candidates[0];
		double best_dist;
		double test_dist;
		best_dist=getRoiDist(pthis, _target, _candidates[0]);
		
		for(int j=1; j<cnum; j++){
			test_dist=getRoiDist(pthis, _target, _candidates[j]);
			if (test_dist<best_dist){
				best_dist=test_dist;
				best_roi=_candidates[j];
			}
		}
		return best_roi;
	}
	
	/**
	 * constructs ShapeROI for the limiting rectangle centred in (_xcent,_ycent). Sets this ROI to ImageProcessor 
	 * 
	 * @param	_pcur current image processor
	 * @param	_xcent x position of the rectangle centre
	 * @param	_ycent y position of the rectangle centre
	 * @return 	_constructed ROI. Returns null if the selected centre is out of image bounds   
	 */
	public ShapeRoi LimRect(ShortProcessor _pcur, int _xcent, int _ycent){
		
		int w=_pcur.getWidth();
		int h=_pcur.getHeight();		
		if ((_xcent<0)||(_ycent<0)||(_xcent>=w)||(_ycent>=h)){
			_pcur.resetRoi();
			return null;
		}
		int xrect=_xcent-(cr_size-1)/2;
		int yrect=_ycent-(cr_size-1)/2;
		int wrect=cr_size;
		int hrect=cr_size;
		
		//now put dimensions to the image limits
		if(xrect<0)		xrect=0;
		if(yrect<0)		yrect=0;
		if((xrect+wrect)>=w)	wrect=w-xrect-1;
		if(yrect+hrect>=h)		hrect=h-yrect-1;			
		
		ShapeRoi rct=new ShapeRoi(new Roi(xrect,yrect,wrect,hrect));
		_pcur.setRoi(rct);
		
		return rct;
	}
	
	/**
	 * get value of the count mask for the ROI 
	 * 
	 * @param	_pcur current processor with masks
	 * @param	_sroi corresponding ShapeRoi
	 * @return 	if minimum and maximum values in the ROI are the same return this value, otherwise return 0   
	 */
	public int getRoiValue(ShortProcessor _pcur, ShapeRoi _sroi)throws Exception{
		if((_pcur==null)||(_sroi==null))
			return 0;
		_pcur.setRoi(_sroi);
		ShortStatistics sstat=new ShortStatistics(_pcur,ShortStatistics.MIN_MAX,null);
		int m=(int)sstat.min;
		if (((int)sstat.max==m)&&(m>0))
			return m;
		else
			throw new Exception("Match error between count mask and the corresponding ROI");
	}
	
	
	
	/**
	 * put indexes that correspond to ROIs to the array 
	 * 
	 * @param	_pcur current processor with masks
	 * @param	_srois [] corresponding array of ShapeRois
	 * @param	_inds [] predefined integer array for indexes should be the same size as size of _srois
	 */
	public void getRoisIndexes(ShortProcessor _pcur, ShapeRoi [] _srois, int [] _inds)throws Exception{
		if((_pcur==null)||(_srois==null)||(_inds==null)){
			throw new Exception("Match error between count mask and the corresponding ROI when assigning array of indexes");
		}
		int cnum=_srois.length;
		if (_inds.length!=cnum)
			throw new Exception("Size of array for indexes should match soze of ROI arrays when assigning indexes");
		for(int j=0; j<cnum; j++)
			_inds[j]=getRoiValue(_pcur,_srois[j]);
		
	}
	
	/**
	 * get size of the ROI in pixels 
	 * 
	 * @param	_pcur current processor with masks
	 * @param	_sroi corresponding ShapeRoi
	 * @return 	size of the ROI, 0 if problems occur   
	 */
	public int getRoiSize(ShortProcessor _pcur, ShapeRoi _sroi){
		if(_sroi==null)
			return 0;
		_pcur.setRoi(_sroi);
		return (int)(new ShortStatistics(_pcur, ShortStatistics.AREA, null).area);
	}

	/**
	 * get distance between centres of two ROIs in pixels 
	 * 
	 * @param	_pcur current processor
	 * @param	_sroi1 first ShapeRoi
	 * @param	_sroi2 second ShapeRoi
	 * @return 	distance between ROIs, very big number if problems occur   
	 */
	public double getRoiDist(ShortProcessor _pcur, ShapeRoi _sroi1, ShapeRoi _sroi2){

		if ((_pcur==null)||(_sroi1==null)||(_sroi2==null))
			return Double.POSITIVE_INFINITY;
		_pcur.setRoi(_sroi1);
		ShortStatistics stat1=new ShortStatistics(_pcur,ShortStatistics.CENTROID,null);
		_pcur.setRoi(_sroi2);
		ShortStatistics stat2=new ShortStatistics(_pcur,ShortStatistics.CENTROID,null);
		double dist=Math.pow(stat1.xCentroid-stat2.xCentroid,2)+Math.pow(stat1.yCentroid-stat2.yCentroid,2);
		
		return Math.sqrt(dist);
	}
	
	/**
	 * assigns new value to the region on the count mask. First checks for consistency between  region and mask 
	 * 
	 * @param	_pcur current processor with masks
	 * @param	_sroi corresponding ShapeRoi
	 * @param	_inew new index to fill in
	 */
	public void setRoiValue(ShortProcessor _pcur, ShapeRoi _sroi, int _inew)throws Exception{

		if (getRoiValue(_pcur,_sroi)!=0){
			_pcur.setColor(_inew);
			_pcur.fill(_sroi);
			return;
		}
		else
			throw new Exception("Match error between count mask and the corresponding ROI");
	}
	
/**
 * finds first position of the given number in the array of integers 
 * @param _arr array to search
 * @param _val value to find
 * @return the position of value in the array or -1 if such number is not found
 */
	public int getArrPos(int [] _arr, int _val){
		int ln=_arr.length;
		for (int j=0; j<ln; j++)
			if (_arr[j]==_val)
				return j;
		return -1;
	}
	
	/**
	 * matches focal adhesions for two images
	 * 
	 * @throws	IOException if input does not correspond to what is expected.
	 */
	private void match2slices() throws Exception {
		rnext=CntMasksToSRois(pnext,null);
		int facurnum=(rthis==null)?0: rthis.length;
		int fanextnum=(rnext==null)?0: rnext.length;
		mnext=new FAmatch(fanextnum);
		if(fanextnum>0)
			getRoisIndexes(pnext, rnext, mnext.currind);//fill in initial indexes
		
		//check for overlaps
		int c_ind,n_ind;
		ShapeRoi froi, cr_rect, nroi;
		ShapeRoi [] candr,candd;//candidates for match with cropping rectangle, direct
		ShortStatistics nstat;
		
		//step1 for each FA on the current step find the best match on the previous
		for(int j=0; j<facurnum; j++){//loop thorough all adhesions in this frame
			c_ind=mthis.currind[j];
			froi=rthis[j];///!!!! check with indexes
			pnext.setRoi(froi);
			nstat=new ShortStatistics(pnext,ShortStatistics.CENTROID,null);
			cr_rect=LimRect(pnext,(int)nstat.xCentroid,(int)nstat.yCentroid);
			candr=OverlSubsRoi(cr_rect, rnext);
			if (candr==null){//no overlap with cropping rectangle, FA dies
				mthis.nextind[j]=-1;
			}
			else{//overlap with cropping rectangle exists
				candd=OverlSubsRoi(froi, candr);//find direct overlap(s) with current ROI
				if (candd==null){//no direct overlap find closest by distance
					nroi=this.ClosestSRoi(froi, candr);
				}else if (candd.length==1){//one direct overlap
					nroi=candd[0];
				}else{//cand.length>1 more than one overlap exists
					nroi=this.BiggestOverl(froi, candd);
				}
 				n_ind=getRoiValue(pnext, nroi);
				mthis.nextind[j]=n_ind;
				mnext.prevind[this.getArrPos(mnext.currind, n_ind)]=c_ind;
			}
		}
		
		//step 2. Identify and classify appearing FAs
		for(int j=0; j<fanextnum; j++){//loop though all adhesions in the next frame
			if(mnext.prevind[j]==0){//this FA was not selected on next step to match with any of FAs on the current step
				nroi=rnext[j];
				candd=OverlSubsRoi(nroi, rthis);
				if(candd==null)//no overlap; de novo birth of FA
					mnext.prevind[j]=-1;
				else//overlap exists, merge event
					mnext.prevind[j]=-2;
			}
		}

		//step 3. Classify merge and death events
		int cnt;
		for(int i=0; i<fanextnum; i++){
			if(mnext.prevind[i]>0){
				n_ind=mnext.currind[i];
				cnt=0;//count how many occurrences of this index is in the current.nextind
				for(int j=0; j<facurnum; j++){
					if (mthis.nextind[j]==n_ind)
						cnt++;
				}
				switch (cnt){
					case 0://can not be, produce error
						throw new Exception("Index mismatch");
					case 1://one to one assignment, ok, just check index match
						int k=getArrPos(mthis.nextind,n_ind);
						if (mthis.currind[k]!=mnext.prevind[i])
							throw new Exception("Index mismatch");
						break;
					default: //two or more assignments. Check merge and death events.
						nroi=rnext[i];
						candr=new ShapeRoi[cnt];
						int [] ncand = new int [cnt];
						int [] icand = new int [cnt];
						int ka=0;
						for(int j=0; j<facurnum; j++){
							if (mthis.nextind[j]==n_ind){
								candr[ka]=rthis[j];
								ncand[ka]=j;
								icand[ka]=mthis.currind[j];
								ka++;
							}
						}
						//now find how many of them overlap
						candd=OverlSubsRoi(nroi, candr);
						if(candd==null){//no overlaps, find the closest to continue, others die
							froi=ClosestSRoi(nroi, candr);
							c_ind=getRoiValue(pthis,froi);
							int kk=0; //count how many going to continue
							for(int u=0; u<cnt; u++){
								if(icand[u]==c_ind){//this will continue
									mthis.nextind[ncand[u]]=n_ind;
									mnext.prevind[i]=icand[u];
									kk++;
								}
								else{//others will die
									mthis.nextind[ncand[u]]=-1;
								}
							}
							if(kk!=1)
								throw new Exception("Error on alignment step 3");
						}else if (candd.length==1){//one overlap. One that overlaps continues, others die
							froi=candd[0];
							c_ind=getRoiValue(pthis,froi);
							int kk=0; //count how many going to continue
							for(int u=0; u<cnt; u++){
								if(icand[u]==c_ind){//this will continue
									mthis.nextind[ncand[u]]=n_ind;
									mnext.prevind[i]=icand[u];
									kk++;
								}
								else{//others will die
									mthis.nextind[ncand[u]]=-1;
								}
							}
							if(kk!=1)
								throw new Exception("Error on alignment step 3");

						}else{//more than one overlap. One that is the biggest continues, others overlapping merge, non-overlapping die
							froi=BiggestRoi(candd);
							c_ind=getRoiValue(pthis,froi);
							int kk=0; //count how many going to continue
							for(int u=0; u<cnt; u++){
								if(icand[u]==c_ind){//this will continue
									mthis.nextind[ncand[u]]=n_ind;
									mnext.prevind[i]=icand[u];
									kk++;
								}
								else{//decide merge or disappear
									if(RoiOverlap(nroi,candr[u])==null)//no overlap, die
										mthis.nextind[ncand[u]]=-1;
									else//overlap exists, merge
										mthis.nextind[ncand[u]]=-2;
								}
							}
							if(kk!=1)
								throw new Exception("Error on alignment step 3");
						}
						break;
				}
			}
		}
		
		//step 4. redraw next, change indexes and update files
		for(int i=0; i<fanextnum; i++){
			if (mnext.prevind[i]==0){//error. Previous index can not be 0
				throw new Exception("Problem with previous indexes");
			}else if(mnext.prevind[i]<0){//new focal adhesion
				fatotnum++;
				mnext.currind[i]=fatotnum;
				setRoiValue(pnext, rnext[i],fatotnum);
			}else{//mnext.prevind[i]>0; existing FA=>continue track
				mnext.currind[i]=mnext.prevind[i];
				setRoiValue(pnext, rnext[i],mnext.currind[i]);
			}
		}
		return;
	}

	/**
	 * runs tracking for the stack of 16-bit mask images 
	 * 
	 * @param	_imask	initial image to segment
	 * @throws	IOException if the input image does not correspond to what is expected.
	 */
	public void matchstack(ImagePlus _imask,String _out_nm) throws Exception {
		StartPart=new ArrayList<SelPart>();
		EndPart=new ArrayList<SelPart>();
		//check for the correct image and method input
		if ((_imask.getType()!=ImagePlus.GRAY16)||(_imask.isHyperStack())||(_imask.getNDimensions()!=3))
			throw new IOException();

		ImageStack smask=_imask.getStack();
		int tnum=smask.getSize();

		//create statistics DataGrid for events counting
		DataGrid dg_sum=new DataGrid(tnum,6);
		DataGrid.setDelims("\t");							//change delimiter symbol
		dg_sum.setHeaderValue(0, "Timepoint");
		dg_sum.setHeaderValue(1, "Total.FA.counter");
		dg_sum.setHeaderValue(2, "New");
		dg_sum.setHeaderValue(3, "Split");
		dg_sum.setHeaderValue(4, "Merge");
		dg_sum.setHeaderValue(5, "Disappear");
		
		CreateTxtFls(_out_nm);
		
		pthis=(ShortProcessor)smask.getProcessor(1);
		rthis=CntMasksToSRois(pthis,null);
		fatotnum=rthis.length;
		mthis=new FAmatch(fatotnum);
		for (int i=0; i<fatotnum;i++){//re-index FAs on the first frame
			setRoiValue(pthis, rthis[i], i+1);
			mthis.currind[i]=i+1;
		}
		//getRoisIndexes(pthis, rthis, mthis.currind);//fill in initial indexes
		WriteTxtEvent(start_fl, mthis.currind, "FromBeginning", 0);
		
		_imask.updateAndRepaintWindow();//!!!test
		
		//set statistical values for the first time point
		dg_sum.setValue(0, 0, 0);
		dg_sum.setValue(0, 1, fatotnum);
		dg_sum.setValue(0, 2, 0);
		dg_sum.setValue(0, 3, 0);
		dg_sum.setValue(0, 4, 0);
		dg_sum.setValue(0, 5, 0);
		
		
		for (int j=0; j<tnum-1; j++){//n-1 comparisons are needed for stack of n slices
			//
			//System.out.println(j);
			//
			pnext=(ShortProcessor)smask.getProcessor(j+2);//processors are counted from 1!!!
			match2slices();

			WriteTxtFls(mthis,mnext,j);
			this.SaveStartEnd(mthis,mnext,j);
			_imask.updateAndRepaintWindow();///!!!test
			
			//update Statistical DataGrid and counters;
			dg_sum.setValue(j+1, 0, j+1);
			dg_sum.setValue(j+1, 1, fatotnum);
			dg_sum.setValue(j+1, 2, newcurnum);
			dg_sum.setValue(j+1, 3, splitcurnum);
			dg_sum.setValue(j, 4, mergcurnum);
			dg_sum.setValue(j, 5, endcurnum);
			
			pthis=pnext;
			mthis=mnext;
			rthis=rnext;
			//IJ.log("Tracked slice "+(j+1)+" of "+tnum);
		}
		if (txtoutput)
			dg_sum.writeToFile(sum_fl);
		WriteTxtEvent(end_fl, mnext.currind, "TillEnd", tnum-1);
		return;			
	}
	
	/**
	 * creates test files for adhesion appearance and disappearance, writes header line
	 * @throws IOException if problems during writing occur
	 */
	private void CreateTxtFls(String _out_nm) throws IOException {
		if (!txtoutput) return;
		
		
		start_fl=new File(out_pth,_out_nm+"_start.txt");
		start_fl.setReadable(true);
		start_fl.setWritable(true);
		end_fl=new File(out_pth,_out_nm+"_end.txt");
		end_fl.setReadable(true);
		end_fl.setWritable(true);
		sum_fl=new File(out_pth,_out_nm+"_sum.txt");

		
		if (start_fl.exists())
	    	start_fl.delete();
		start_fl.createNewFile();
		buffl = new BufferedWriter(new FileWriter(start_fl));
		buffl.write("FA.num");
		buffl.write(delim);
		buffl.write("Appear.Timepoint");
		buffl.write(delim);
		buffl.write("Appear.type");
    	buffl.close();

		if (end_fl.exists())
	    	end_fl.delete();
		end_fl.createNewFile();
		buffl = new BufferedWriter(new FileWriter(end_fl));
		buffl.write("FA.num");
		buffl.write(delim);
		buffl.write("Disapp.Timepoint");
		buffl.write(delim);
		buffl.write("Disapp.type");
    	buffl.close();

	}

	/**
	 * writing text files to track current appearance/disappearance events
	 * @param _mcurr
	 * @param _mnext
	 * @param _currtind
	 * @throws IOException
	 */
	private void WriteTxtFls(FAmatch _mcurr, FAmatch _mnext, int _currtind) throws Exception {
		if (!txtoutput) return;
		
		if (!((start_fl.exists())&&(end_fl.exists())))
			throw new IOException();
		newcurnum=splitcurnum=endcurnum=mergcurnum=0;
		
		//disappearance of existing FAs
		int ncurr=_mcurr.fanum;
		buffl = new BufferedWriter(new FileWriter(end_fl,true));
		for (int j=0; j<ncurr; j++){
			if (_mcurr.nextind[j]==0){
				throw new Exception("Problem with next indexes");
			}else if(_mcurr.nextind[j]<0){
				buffl.newLine();
				buffl.write(Integer.valueOf(_mcurr.currind[j]).toString());
				buffl.write(delim);
				buffl.write(Integer.valueOf(_currtind).toString());
				buffl.write(delim);
				if (_mcurr.nextind[j]==-1){
					buffl.write("death");
					endcurnum++;
				}
				if (_mcurr.nextind[j]==-2){
					buffl.write("merge");
					mergcurnum++;
				}
			}
		}
		buffl.close();
		
		//appearance of new FAs
		int nnext=_mnext.fanum;
		buffl = new BufferedWriter(new FileWriter(start_fl,true));		
		for (int j=0; j<nnext; j++){
			if (_mnext.prevind[j]==0){
				throw new Exception("Problem with previous indexes");
			}else if(_mnext.prevind[j]<0){
				buffl.newLine();
				buffl.write(Integer.valueOf(_mnext.currind[j]).toString());
				buffl.write(delim);
				buffl.write(Integer.valueOf(_currtind+1).toString());
				buffl.write(delim);
				if (_mnext.prevind[j]==-1){
					buffl.write("new");
					newcurnum++;
				}
				if (_mnext.prevind[j]==-2){
					buffl.write("split");
					splitcurnum++;
				}
			}
		}
		buffl.close();
	    return;
	}
	
	private void SaveStartEnd(FAmatch _mcurr, FAmatch _mnext, int _currtind) throws Exception {
		
		//disappearance of existing FAs
		int ncurr=_mcurr.fanum;
		for (int j=0; j<ncurr; j++){
			if (_mcurr.nextind[j]==0){
				throw new Exception("Problem with next indexes");
			}else if(_mcurr.nextind[j]==-1){
				SelPart pr=new SelPart();
				pr.SliceInd=_currtind;
				pr.SpotVal=_mcurr.currind[j];
				pr.proi=this.getRoiByValue(pthis, _mcurr.currind[j]);
				Rectangle rect=pr.proi.getBounds();
				pr.x=rect.getCenterX();
				pr.y=rect.getCenterY();
				EndPart.add(pr);
			}
		}
		
		//appearance of new FAs
		int nnext=_mnext.fanum;
		for (int j=0; j<nnext; j++){
			if (_mnext.prevind[j]==0){
				throw new Exception("Problem with previous indexes");
			}else if(_mnext.prevind[j]==-1){
				SelPart pr=new SelPart();
				pr.SliceInd=_currtind+1;
				pr.SpotVal=_mnext.currind[j];
				pr.proi=this.getRoiByValue(pnext, _mnext.currind[j]);
				Rectangle rect=pr.proi.getBounds();
				pr.x=rect.getCenterX();
				pr.y=rect.getCenterY();
				StartPart.add(pr);
				
			}
		}
	    return;
	}
	
	public void LinkTracks(ImagePlus _simg,int _missingTNum, double _linkRad)throws Exception{
		int endSlice,startSlice;
		ShapeRoi rend,rstart;
		ShortProcessor pr_end;
		int endVal, mStartVal;
		SelPart mStartPoint;
		
		ImageStack stk=_simg.getStack();
		
		
		for (int i=0;i<EndPart.size();i++){
			SelPart endp=EndPart.get(i);
			
			endSlice=endp.SliceInd;
			pr_end=(ShortProcessor)stk.getProcessor(endSlice+1);
			rend=this.getRoiByValue(stk,endSlice+1, endp.SpotVal);
			endVal=endp.SpotVal;
			mStartPoint=null;
			for (SelPart startp:StartPart){
				startSlice=startp.SliceInd;
				if(startSlice>endSlice+_missingTNum)break;
				if(startSlice<endSlice+1)continue;
				rstart=this.getRoiByValue(stk,startSlice+1, startp.SpotVal);
				if (this.getRoiDist(pr_end, rend, rstart)<_linkRad){
					mStartPoint=startp;
					break;
				}
			}
			if(mStartPoint==null)continue;
			mStartVal=mStartPoint.SpotVal;
			
			for (int j=mStartPoint.SliceInd;j<stk.getSize();j++){
				ShortProcessor pr=(ShortProcessor)stk.getProcessor(j+1);
				ShapeRoi rr=this.getRoiByValue(stk, j+1, mStartVal);
				if(rr==null) continue;
				this.setRoiValue(pr, rr, endVal);
			}
			
			
			for (SelPart endpr:EndPart){
				if (endpr.SpotVal==mStartVal)
					endpr.SpotVal=endVal;
			}
			
			StartPart.remove(mStartPoint);
		}
	}
	
	/**
	 * 
	 * @param _fl 
	 * @param _fainds
	 * @param _ev
	 * @param _tind
	 * @throws IOException if problems with writing text
	 */
	private void WriteTxtEvent(File _fl, int [] _fainds, String _ev, int _tind) throws IOException {
		if(!txtoutput)return;
		
		int fanum=_fainds.length;
		buffl = new BufferedWriter(new FileWriter(_fl,true));
		for (int j=0; j<fanum; j++){
			buffl.newLine();
			buffl.write(Integer.valueOf(_fainds[j]).toString());
			buffl.write(delim);
			buffl.write(Integer.valueOf(_tind).toString());
			buffl.write(delim);
			buffl.write(_ev);
		}
		buffl.close();
	}
}
