# Tasks

- [x] Confirm the 3 NewApi errors are the only `getInteger(String, int)` uses in `LameMp3Transcoder.kt`.
- [x] Replace the sample-rate, channel-count and PCM-encoding fallback reads with `containsKey`-guarded single-arg `getInteger` equivalents, preserving `UNSET` / `ENCODING_PCM_16BIT` defaults.
- [x] Format the touched file (ktlint) and confirm no other changes.
- [x] Run the shared compile gate (`.orchestra/build-gate.ps1`, `:app:compileGithubDebugKotlin`) — exit 0.
- [x] Self-review the diff (only `readParams` fallback reads changed; no two-arg `getInteger` remains).
