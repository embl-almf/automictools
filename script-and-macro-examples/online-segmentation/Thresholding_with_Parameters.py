from ij import IJ

#@ImagePlus (label="Input Image") inputImage
#@Integer( label="Lower Threshold", value=125, persist=false,required=true) threshold

#@OUTPUT ImagePlus (label="Output Image") outputImage
print(threshold)

outputImage=inputImage.duplicate()
#print(threshold);
IJ.setRawThreshold(outputImage,threshold, 255);
IJ.run(outputImage,"Convert to Mask","")

