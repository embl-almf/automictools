//rename("origin");
//closeAllExceptOrigin()
run("Set Measurements...", "area mean centroid center display redirect=None decimal=6");
run("Set Scale...", "distance=0 known=0 unit=pixel");
run("Duplicate...", "duplicate channels=1");
run("Gaussian Blur...", "sigma=2");
setAutoThreshold("Default dark");
roiManager("reset");
//run("Analyze Particles...", "size=100-Infinity pixel display clear include add");
run("Analyze Particles...", "size=200-Infinity pixel display clear include add exclude");
run("Set Scale...", "distance=0 known=0 unit=pixel");
run("Set Measurements...", "area mean centroid center display redirect=None decimal=6");
//run("Analyze Particles...", "size=100-Infinity display clear include add");
run("Select All");
run("From ROI Manager");

