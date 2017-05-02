package automic.parameters.examples;


import java.util.Set;

import automic.parameters.ParameterCollection;
import automic.parameters.ParameterType;
import automic.utils.logger.Logger;
import automic.utils.logger.TextWindowLogger;

//import ij.ImageJ;

public abstract class CreateAndPrintParameterCollection {

	
	
	
	public static void main(String[] args) {

		// start ImageJ
		/*new ImageJ();*/

		//create logger and set it as application logger
		Logger logger=new TextWindowLogger("Parameter collection output");
	
		//create collection
		ParameterCollection newCollection=new ParameterCollection();
		
		//fill with parameters
		//simple string
		newCollection.addParameter("Image Tag", null, 					"Default string",	ParameterType.STRING_PARAMETER); 	
		//file path
		newCollection.addParameter("File path", "C:/tempDat/Image.tif",	null, 				ParameterType.FILEPATH_PARAMETER);
		//folder path
		newCollection.addParameter("Folder path","C:/tempDat/Image.tif",null, 				ParameterType.FOLDERPATH_PARAMETER);
		//numeric integer Value
		newCollection.addParameter("Channel Index",1,2, 									ParameterType.INT_PARAMETER);
		//numeric floating point Value
		newCollection.addParameter("Some coefficient",null,3.14,							ParameterType.DOUBLE_PARAMETER);
		//boolean value
		newCollection.addParameter("Quality control flag", true, null, 						ParameterType.BOOL_PARAMETER);
		
		//now add some parameters with selection options. All base types are supported
		
		//choice from strings
		String[] segmentationMethods=new String[]{"Threshold","Local Threshold","TopHat"};
		newCollection.addSelectionParameter("My Segmentation method", "TopHat", null, 		ParameterType.STRING_PARAMETER, segmentationMethods);
		//choice from integers
		Integer[] squares=new Integer[]{1,4,9,16,25};//for primitive types (e.g. number) have to use Object wrapper classes to define arrays of possible values
		newCollection.addSelectionParameter("My Square", 9, 16, 							ParameterType.INT_PARAMETER,	squares);
		
		//choice from integers
		Double[] numbers=new Double[]{3.0,3.01,3.02};//for primitive types (e.g. number) have to use Object wrapper classes to define arrays of possible values
		newCollection.addSelectionParameter("My Double", 3.010, 3.00,							ParameterType.DOUBLE_PARAMETER,	numbers);

		
		logger.sendInfoMessage("Initial definition of parameters");
		/*	printing individual parameters to the logger
		 * 	this code is here for clarity
		 * 	the same can be done with ParameterCollection.printParametersToLogger(Logger) method
		 */
		Set<String> parameterKeys=newCollection.getParametersIndetifiers();
		for (String key:parameterKeys){
			logger.sendMessage(key+": "+newCollection.getParameterStringValue(key));
			//logger.sendMessage(key+": "+newCollection.getParameterValue(key));
			/*
			 * getParameterStringValue(key) returns string representation of parameter value
			 * getParameterValue(key) returns native object (type specific) representation of parameter value
			 */
		}
		
		//set underfined parameters values from default
		newCollection.setUndefinedValuesFromDefaults();
		//and now print parameters again
		logger.sendInfoMessage("Underfined values set from defaults");
		newCollection.printParametersToLogger(logger);
		
		//modify values and catch exceptions when something goes wrong
		//defining local function to implement the logics
		logger.sendInfoMessage("test Parameter modifications");
		
		changeParameterAndCatchException(newCollection, "Slice Index", 3, logger);//ERROR: no parameter with such key is defined
		
		changeParameterAndCatchException(newCollection, "Channel Index", 3, logger);//CORRECT
		changeParameterAndCatchException(newCollection, "Channel Index", 3.1, logger);//ERROR: new value does not match expected type
		
		changeParameterAndCatchException(newCollection, "My Segmentation method", "Threshold", logger);//CORRECT
		changeParameterAndCatchException(newCollection, "My Segmentation method", "Weka", logger);//ERROR: new value is not in the list of possible values
		
		changeParameterAndCatchException(newCollection, "My Square", 25, logger);//CORRECT
		changeParameterAndCatchException(newCollection, "My Square", 27, logger);//ERROR: new value is not in the list of possible values

		changeParameterAndCatchException(newCollection, "My Double", 3.02, logger);//CORRECT
		changeParameterAndCatchException(newCollection, "My Double", 3.03, logger);//ERROR: new value is not in the list of possible values
		
	}
	
	private static void changeParameterAndCatchException(ParameterCollection _collection, String _parameterKey, Object _newValue, Logger _logger){
		try{
			_collection.setParameterValue(_parameterKey, _newValue);
			_logger.sendMessage(String.format("Value of parameter %s is changed to %s", _parameterKey,_collection.getParameterStringValue(_parameterKey)));
		}catch (RuntimeException _ex){
			_logger.sendErrorMessage(String.format("Value of parameter %s can not be chenged to to %s. Problem is: %s", _parameterKey,_newValue, _ex.getMessage()));
		}
	}
	
}


