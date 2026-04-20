'''
Created on 3 October 2024
@authors: Aliaksandr Halavatyi (EMBL)
'''

import os, sys


from net.imagej import ImageJ
from ij.gui import Overlay
from automic.online.jobdistributors import JobDistributor_Abstract
from automic.online.jobs import Job_Default
from automic.online.jobs.common import Job_AutofocusInit_Commander, Job_AutofocusInit_LocalMax_Commander
from automic.parameters import ParameterCollection, ParameterType

#@ ImageJ ij2

debug=False


class Job_Selection_Folder_Demo(Job_Default):

    def getJobName(self):
        return 'Job_Selection_Folder_Demo'

    def __init__(self):
        super(Job_Selection_Folder_Demo, self).__init__()
        #option1: request monitored folder as a static variable in JobDefault class
        print 'Monitored path printed during Job initialisation: ', Job_Default.watchTablePath
        
        #option2: get selection subfolder from the new image file. If you need initialise model server using this path,
        #you can do it in preProcessOnline(self) (see below)
        self.selectionSubFolder=None
        #REMARK: there is no possibility to know selection sobfolder until first selection fole is acquired.
        #WARNING: currenty there is a possibility that user will restart ZenScript without restarting JobDistributor in Fiji. 
        #In this case monitored folder will remain the same, but selection subfolder will change
    
    def cleanIterOutput(self):
        pass    
    
    def preProcessOnline(self):
        print 'this method is called each time new image is saved'
        newImgFile=self.getNewImgFile()
        thisSelectionSubFolder=newImgFile.getParent()
        
        if (self.selectionSubFolder is None) or (self.selectionSubFolder!=thisSelectionSubFolder):
            self.selectionSubFolder=thisSelectionSubFolder
            print 'Selection subfolder printed during the first call of selection Job: ', self.selectionSubFolder 
            ###!!!do your initialisation using Selection SubFolder Here. It will be called only once per experiment
            
    def preProcessOffline(self):
        pass

    
    def runProcessing(self):
        pass
        return True        
    
    def createOverlay(self):
        o=Overlay()
        
        
        return o
    
    def visualise(self, _xvis,_yvis):
        pass        
        
    
    def postProcessSuccess(self):
        pass        
    
    
    def postProcessFail(self):
        pass        
 
    def createJobParameters(self):
        
        jobCollection=ParameterCollection()
        
 

        return jobCollection
    

    def parseInputParameterValues(self, _jobParameterCollection):
        pass



class JobDistributor_Folder_Demo(JobDistributor_Abstract):


    def __init__(self):
        '''
        Constructor. No need to change anything here. Keep as it is.
        
        '''
        Job_Default.ij2=ij2
    
    
    def fillJobList(self):
        '''
        Here one needs to specify which analysis jobs need to be performed on which images.
        Each analysisJob is specified as a separate Java class.
        There is also a possibility to customise the jobs using scripting languages.
        Input parameters for addImageJob method
        - reference to the Job Java class
        - Unique string tag identifying target image files for this job.
        - Column name tag for the AutoMic summary table.
        - Boolean variable iddicating whether results of the online analysis should be displayed 
        
        '''
        self.addImageJob(Job_AutofocusInit_LocalMax_Commander,    "AF--",  "AF",  True)
        self.addImageJob(Job_Selection_Folder_Demo,               "Selection--",  "Selection",  True)
        


if __name__ in ('__main__','__builtin__'):
    
    distributorToRun=JobDistributor_Folder_Demo()
    distributorToRun.run('')
