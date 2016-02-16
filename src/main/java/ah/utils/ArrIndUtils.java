package ah.utils;

public abstract class ArrIndUtils{
	public static int[] getTrueInd(boolean[] _flags){
		int size=0;
		for (boolean f:_flags)
			if(f)
				size++;

		int[] res=new int[size];
		int ia=0;

		int bsize=_flags.length;
		for (int i=0;i<bsize;i++)
			if(_flags[i]){
				res[ia]=i;
				ia++;
			}
		
		return res;
	}
	
	public static boolean[] getFlagsArr(int[] _inds, int _size){
		boolean[] res=new boolean[_size];
		for (int i=0;i<_size;i++)
			res[i]=false;
		
		if (_inds==null) return res;
		for (int id:_inds)
			res[id]=true;
		
		return res;
		
	}
	
	public static int getMaxInt(int[] _cand){
		int maxv=Integer.MIN_VALUE;
		for (int c:_cand){
			if (c>maxv)
				maxv=c;
		}
		return maxv;
	}

	public static int getMinInt(int[] _cand){
		int minv=Integer.MAX_VALUE;
		for (int c:_cand){
			if (c<minv)
				minv=c;
		}
		return minv;
	}

}
