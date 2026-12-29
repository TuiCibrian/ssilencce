# QA session `qa-playback-fw12e` (RUN 12 fw12e final QA chunk)

## Why

Final on-device QA of the fw12e playback-interruption/resilience work
(`playback-interrupt-fw12e`) on the supplied final integration DebugApk using the sole
silent `ssilencce-mcp` emulator lease. QA-only: no source fixes, no rebuilds, no maintained
docs edits.

## What changes

- Report-only evidence, scripts, QA report and summary under own openspec/runtime folders.
- Five cases: (1) background + screen off >=10 min deep idle / uid idle / restricted standby,
  (2) transient audio focus + ducking via a second requester, (3) spurious becoming-noisy /
  route flap with speaker vs real active-output loss if simulable, (4) `am kill` in background
  then restart with session recovery intent checks, (5) Settings > Advanced > Playback
  diagnostics entries + Copy/Share/Clear + bounded size.
- Complete raw/logical baseline capture before mutation, exact baseline restore, guest sync,
  graceful emulator stop and release marker.
