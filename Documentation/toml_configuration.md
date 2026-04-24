# TOML Configuration

## Purpose

AutoMicTools can now use a TOML-backed configuration layer in addition to the
 traditional interactive setup.

The shared experiment configuration stays outside the AutoMic namespace, while
AutoMic-specific state is stored under:

```toml
[tool.automic]
```

## Run Modes

### Current / unchanged

Uses the original AutoMicTools behavior.

- no TOML load
- no TOML save
- standard dialogs only

### TOML_create

Uses TOML as a backing store for the normal visible setup flow.

- loads an existing TOML if present
- prefills the standard AutoMicTools dialogs where possible
- shows editable `AutoMic file tag` and `AutoMic column tag` fields for each
  job
- runs the normal setup dialogs
- writes the resolved state back to TOML

This is the intended authoring and repair or update mode.

### TOML_reload

Uses TOML as a strict reload source.

- loads the selected TOML
- validates whether the saved state is complete enough for the current
  distributor
- skips the visible setup dialogs if validation succeeds
- falls back to `TOML_create` if validation fails

## Shared TOML Fields

AutoMicTools currently reuses this shared field:

```toml
[paths]
output_root = "D:/example/run"
```

In the AutoMicTools UI this corresponds to:

- `Experiment folder`

## AutoMic TOML Layout

The AutoMic-specific state is stored under `tool.automic`.

Example:

```toml
[paths]
output_root = "D:/example/run"

[tool.automic]
schema_version = 1

[tool.automic.distributor]
descriptor_class = "automic.online.jobdistributors.commander.imaging.JobDistributor_MicroscopeCommander_AF_LowZoom"
bootstrap_complete = true

[tool.automic.distributor.parameters]
"Image File Extension" = "lsm"
"Analyse changed files" = "false"
"Show Demo" = "true"
"Save Parameters" = "true"
"Show jobdistributor configuration" = "false"
"Microscope commander" = "Zen Black microscope"

[tool.automic.microscope_commander]
commander_class = "automic.online.microscope.ZenBlackCommander"

[tool.automic.microscope_commander.parameters]
"Polling interval (milliseconds)" = "1000"

[tool.automic.jobs.AF]
job_class = "automic.online.jobs.common.Job_AutofocusInit_Commander"
file_tag = "AF--"
column_tag = "AF"
visualize = true
experiment_tag = ""

[tool.automic.jobs.AF.parameters]
"Maximum displacement (pixels)" = "300"
```

In the current implementation, each AutoMic job is stored under a stable
internal step key derived from the distributor registration. The editable
`column_tag` value is stored as job metadata and is not used as the TOML job
identity key.

## Step Identity And Tag Ownership

Across the wider pipeline concept, the stable identity belongs to the workflow
step, not to the AutoMic watcher tags.

- the internal TOML job key represents the stable step identity
- `file_tag` is AutoMic watcher metadata for that step
- `column_tag` is AutoMic table metadata for that step

This means:

- changing `column_tag` in `TOML_create` does not change the internal step key
- `TOML_reload` reuses the saved tags from TOML
- if tags are changed upstream at pipeline level, the intended reconciliation
  path is `TOML_create`, where the user can see and adjust the AutoMic tags
  explicitly rather than having them changed silently during a strict reload

## What `TOML_reload` Checks

`TOML_reload` currently validates:

- `[paths].output_root`
- the distributor class
- distributor startup parameters
- microscope commander class and saved parameters
- one saved job entry per registered step
- job class plus non-empty saved `file_tag` and `column_tag` values for each
  registered step
- saved job parameters for each registered job

If one or more of these pieces are missing or incompatible, reload is treated as
incomplete and AutoMicTools offers `TOML_create` with the same TOML as prefill.

The incomplete reload dialog currently explains that the selected TOML cannot be
used for strict `TOML_reload` and lists the missing or incompatible pieces
before offering `TOML_create`.

## Current Scope

The current implementation is intentionally conservative.

- `Current / unchanged` remains the original path
- `TOML_create` mirrors the standard setup flow instead of introducing a second
  custom setup UI
- tag editing is currently limited to `TOML_create`
- `TOML_reload` is strict and does not silently guess missing values
- `experiment_tag` remains internal and is not shown as a generic dialog field

## Notes

- AutoMic state is written back only in `TOML_create`
- `TOML_reload` is intended for quiet reuse of a complete saved configuration
- `plugins.config` menu entries and SciJava `@Plugin` entries are separate
  registration mechanisms; TOML support does not change that distinction
