package automic.online.jobs;

import java.awt.Color;

import ah.utils.LSMprocessor;
import automic.online.jobdistributors.ZeissKeys;
import automic.table.TableModel;
import ij.ImagePlus;
import ij.gui.ImageWindow;
import ij.gui.Line;
import ij.gui.Overlay;
import ij.gui.ProfilePlot;
import ij.gui.Roi;

public class Job_GetFRAPFinish  extends AbstractJob{
	
	@Override
	protected void getInput(int _dind)throws Exception{
	}
	
	@Override
	protected void runProcessing()throws Exception{
	}
	
	@Override
	protected void writeOutput(int _dind)throws Exception{
		super.writeOutput(_dind);
	}

	@Override
	public void visualise(int _xvis, int _yvis)throws Exception{

	}
	
	@Override
	public void submitCommands(){}
}
