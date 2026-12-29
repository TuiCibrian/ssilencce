# queue-persist-fw12e tasks

- [x] Read protocol/brief/lease; inspect persistence code paths and capture full populated baseline before mutation
- [x] Build pre-fix measurement DebugApk via shared gate and reproduce drag reorder loss after fast force-stop + cold relaunch
- [x] Implement immediate coalesced commits in `PersistentStorage` (no 500 ms debounce, no per-frame writes)
- [x] Serialize durable Room+prefs writes with commit on IO and direct active-queue write ordering in `PlaybackStateWriter`
- [x] Restore from active named queue snapshot first with queue-scoped shuffle state/order; legacy queue fallback + binding repair
- [x] Await durable persistence for explicit queue commands (block move/special shuffle/switch)
- [x] Build fixed measurement APK, verify fixed fast-close + cold relaunch and representative force-stop shuffle/Play next paths on silent device, restore exact baseline + verify raw/logical equality + guest sync + graceful stop/wait qemu exit + release lease (full five-path close matrix remains final QA)
- [x] Format check (`scripts/ktlint.ps1 check`, exit 0), shared gate all three flavors (BUILD SUCCESSFUL, log newer than source), focused self-review (shared gate owns stop under its single slot; no manual `--stop` or rebuild)
- [x] Write DOCS_DELTA.md / QA_REPORT.md / STATUS DONE
