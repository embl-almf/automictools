package other;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class testArraySorting {
	
	
	
public static void main(String[] args)throws Exception{
	List<Integer> testList=new ArrayList<Integer>();
	testList.add(2);
	testList.add(5);
	testList.add(3);
	
	
	Integer[] testArray= testList.toArray(new Integer[testList.size()]);
	for (int t:testArray) {
		System.out.println(t);
		
	}
	
	Arrays.sort(testArray);
	
	for (int t:testArray) {
		System.out.println(t);
		
	}
	
	
	return;
}
}