#@ File (label = "SubScript File Path") scriptFile
#@ ScriptService scriptService


inputs={'lowerThreshold':2, 'upperThreshold':5}
scriptModule = scriptService.run(scriptFile, False,inputs).get()

inputs={'upperThreshold':6}
scriptModule = scriptService.run(scriptFile, False,inputs).get()

inputs={}
scriptModule = scriptService.run(scriptFile, False,inputs).get()