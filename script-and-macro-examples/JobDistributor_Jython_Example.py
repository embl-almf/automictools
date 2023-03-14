
'''
Created on 14 March 2023

@author: Aliaksandr Halavatyi
'''

from net.imagej import ImageJ

from automic.online.jobdistributors import JobDistributor_Abstract
from automic.online.jobs import Job_Default
from automic.online.jobs.common import Job_AutofocusInit_Commander
from automic.online.jobs.frap import Job_GetMultipleBleachRois_Script_Commander
from automic.online.jobs.common import Job_RecordFinish



#@ ImageJ ij2


class My_JobDistributor_In_Jython(JobDistributor_Abstract):


    def __init__(self):
        Job_Default.ij2=ij2
        '''
        Constructor
        
        '''
        #print 'Constructor for Jython class implementing JobDistributor'
        pass
    
    
    def fillJobList(self):
        self.addImageJob(Job_AutofocusInit_Commander,                "AF--",  "AF",  True);
        self.addImageJob(Job_GetMultipleBleachRois_Script_Commander, "Selection--", "Selection", True);
        self.addImageJob(Job_RecordFinish,                           "PA--", "PA",   True);

        

if __name__ in ('__main__','__builtin__'):
    
    distributorToRun=My_JobDistributor_In_Jython()
    distributorToRun.run('')
    
    
