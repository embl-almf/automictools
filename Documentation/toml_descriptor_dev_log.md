# TOML Descriptor Dev Log

Status: active development log

This note tracks the ongoing AutoMicTools TOML-backed descriptor work:
- what changed
- what can be tested locally in VS Code
- what is still pending

## Goal

Introduce a TOML-backed descriptor state for AutoMicTools that:
- preserves the current descriptor behavior
- stores descriptor-specific state under `tool.automic`
- keeps the shared experiment TOML as the canonical experiment recipe
- supports a future bootstrap-once, reload-later workflow

## Phase 1

Phase 1 is intentionally narrow:
- add state model classes
- add a narrow TOML bridge for `tool.automic`
- add `ParameterCollection` mapping helpers
- verify the foundation locally

No live descriptor/runtime behavior was changed in this phase.

## Implemented changes

### New state model classes

- `src/main/java/automic/online/jobdistributors/toml/AutomicTomlState.java`
- `src/main/java/automic/online/jobdistributors/toml/AutomicDistributorState.java`
- `src/main/java/automic/online/jobdistributors/toml/AutomicCommanderState.java`
- `src/main/java/automic/online/jobdistributors/toml/AutomicJobState.java`

### New helpers

- `src/main/java/automic/online/jobdistributors/toml/ParameterCollectionTomlAdapter.java`
- `src/main/java/automic/online/jobdistributors/toml/AutomicTomlStateBuilder.java`

### Narrow `tool.automic` TOML bridge

- `src/main/java/automic/online/jobdistributors/toml/AutomicTomlReader.java`
- `src/main/java/automic/online/jobdistributors/toml/AutomicTomlWriter.java`

### Local verification code

- `src/test/java/automic/online/jobdistributors/toml/AutomicTomlPhase1SelfTest.java`

## Phase 2

Phase 2 extends the live descriptor flow without removing the current setup path:
- add TOML mode/path settings to the distributor startup parameters
- load shared `paths.output_root` and `tool.automic` state after the startup dialog
- prefill or skip microscope-commander/job dialogs depending on TOML mode
- expose the normal AutoMic job metadata (`file_tag`, `column_tag`, `visualize`) inside the job setup flow
- keep `experiment_tag` supported internally and in TOML for specialized distributors/jobs, but do not show it in the standard job dialogs
- persist the resolved descriptor state back into `tool.automic`

### Runtime integration changes

- `src/main/java/automic/online/jobdistributors/JobDistributor_Abstract.java`
  - adds `Current` / `TOML_create` / `TOML_reload`
  - loads shared `output_root` from TOML
  - preloads distributor, commander, and per-job state from `tool.automic`
  - keeps the current dialogs in create/bootstrap mode
  - skips them in reload mode when TOML-backed state exists
  - falls back to dialogs in reload mode if no matching TOML-backed state exists yet
  - keeps the startup dialog authoritative for mode, TOML path, and experiment folder
  - writes the resolved state back to `tool.automic`
  - normalizes previously saved lowercase mode values for compatibility
  - replaces the old monitor wait box with a status dialog showing the watched folder and active file tags
- `src/main/java/automic/online/jobs/Job_Default.java`
  - adds `getExperimentTag()` for TOML persistence
- `src/main/java/automic/parameters/gui/ParameterGuiManager.java`
  - selection parameters now show the current stored value instead of always defaulting to the first choice
- `src/main/java/automic/online/jobdistributors/toml/AutomicSharedTomlReader.java`
  - minimal helper for shared TOML values outside `tool.automic`
- `src/main/java/automic/online/jobdistributors/toml/AutomicSharedTomlWriter.java`
  - writes the shared `[paths].output_root` back into the experiment TOML

### Additional verification code

- `src/test/java/automic/online/jobdistributors/toml/AutomicTomlPhase2SelfTest.java`

## What Phase 1 verifies

- `ParameterCollection` -> string map -> `ParameterCollection`
- `AutomicTomlState` -> TOML text -> `AutomicTomlState`
- updating an existing TOML text by replacing only the `tool.automic` subtree

## How to test in VS Code

Open a terminal in:

`C:\Users\gunkel\git\AutoMicTools`

### 1. Compile the Phase 1 and Phase 2 self-tests and dependencies

```powershell
New-Item -ItemType Directory -Force -Path .\_phase1_build | Out-Null
javac -d .\_phase1_build -sourcepath ".\src\main\java;.\src\test\java" .\src\test\java\automic\online\jobdistributors\toml\AutomicTomlPhase1SelfTest.java .\src\test\java\automic\online\jobdistributors\toml\AutomicTomlPhase2SelfTest.java
```

### 2. Run the self-tests

```powershell
java -cp .\_phase1_build automic.online.jobdistributors.toml.AutomicTomlPhase1SelfTest
java -cp .\_phase1_build automic.online.jobdistributors.toml.AutomicTomlPhase2SelfTest
```

### Expected output

```text
AutomicTomlPhase1SelfTest passed
AutomicTomlPhase2SelfTest passed
```

### 3. Optional project compile

```powershell
mvn -q -DskipTests compile
```

Current local caveat:
- on this workstation Maven may still print a warning/error about
  `C:\Users\gunkel\.m2\repository\xml-apis\xml-apis-ext\1.3.04\xml-apis-ext-1.3.04.jar`
  being empty
- the Phase 2 Java-side symbol errors were resolved; the remaining Maven noise
  is tied to the local dependency cache, not the new TOML-descriptor code

## Current limitations

- the new monitoring dialog still needs a real Fiji runtime confirmation
- reload behavior still depends on the existing hard-wired descriptor registration order
- there is not yet a dedicated Fiji runtime end-to-end test for the new TOML-backed flow
- the Phase 1 TOML reader/writer is intentionally narrow and only understands
  the `tool.automic` subtree patterns written by the new writer
- there is no longer a separate `Edit TOML-backed configuration` checkbox; the intended model is now:
  - `Current` = normal dialogs
  - `TOML_create` = dialogs shown, then persist to TOML
  - `TOML_reload` = skip commander/job dialogs when matching TOML-backed state exists

## Next planned slice

Phase 3 / runtime polish:

1. do a real Fiji runtime verification of create vs reload behavior
2. confirm the new monitoring dialog wording in the real runtime

## Notes

- Phase 1 was implemented to be testable directly in VS Code without building a
  Fiji plugin package each time.
- This is intentional: the state model and TOML bridge should stay easy to
  develop and verify outside the ImageJ/Fiji runtime.
