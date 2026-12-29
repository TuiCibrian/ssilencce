# Risk QA 04 — Lyrics A-B and whole-song translation

Fresh opencode session. Run only this chunk. No case has been run by the planning worker.

## Mandatory environment

- Target only the `ssilencce-mcp` AVD; one QA session at a time. Confirm no other QA session owns
  the AVD; if it is busy, stop and report.
- Start/stop only through
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1 start`
  / `stop -KillEmulator` (invocation only). Require `-no-audio` and the default GPU, no
  `-no-window`/swiftshader/angle. Never edit the launcher. Reuse a running `ssilencce-mcp` after
  the identity check.
- Never touch another AVD, the physical POCO, or PC audio.
- Before playback and after every app/emulator relaunch:
  `C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe -s <serial> shell cmd audio set-volume 3 0`
  and `... shell cmd audio adj-mute 3`. Verify `STREAM_MUSIC` muted/0; verify playback only via
  `dumpsys media_session`/UI, never by listening.
- Evidence root:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\risk-04\`.
- QA is evidence-only: no app/source/config/test/version edits, no Gradle builds, no history
  changes. Temporary fixtures and probes live only in the evidence folder. Do not add test
  configurations.
- If the same interaction fails three times, stop and report; do not loop.
- This chunk needs the GitHub debug build, logcat access, and a target translation language model
  (use **English → Spanish**, `es`; download it in-app if prompted). No export/image-quality checks.

Record the installed integrated run-9 build (APK SHA-256, package `com.ssilencce.debug`, version)
and the AVD/serial at start. Do not install another build.

## Fixtures (under the evidence folder)

Create a 40-line synced lyrics pair for one song that is at least 20 seconds long. Use line `N`
starting at `(N-1) * 0.5 s`, so line 1 = 0.0 s, line 10 = 4.5 s, line 20 = 9.5 s, line 40 = 19.5 s.

- `risk40.lrc`: 40 `[mm:ss.xx]R9 line N` lines. This is the fallback for A-B and automatic
  translation.
- `risk40.ttml`: the same 40 original lines with an inline Spanish translation on every line
  (`ES line N`), for the manual-precedence check. Minimal shape (repeat the `<p>` 40 times):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<tt xmlns="http://www.w3.org/ns/ttml"
    xmlns:ttm="http://www.w3.org/ns/ttml#metadata"
    xmlns:itunes="http://music.apple.com/lyrics">
  <body>
    <div begin="0s" end="20s">
      <p begin="0s" end="0.5s" itunes:key="L1">R9 line 1<span ttm:role="x-translation" xml:lang="es">ES line 1</span></p>
      <p begin="0.5s" end="1.0s" itunes:key="L2">R9 line 2<span ttm:role="x-translation" xml:lang="es">ES line 2</span></p>
      <!-- ... L3 ... L40 ... -->
    </div>
  </body>
</tt>
```

Push both files to the AVD Downloads and load them through the app: Now Playing → lyrics → overflow
→ **Lyrics source** → **Choose LRC/TTML file…** (the picker requires `.lrc` or `.ttml`). Record the
loaded line count and the first/last timestamps. Use the TTML for all cases if it parses; if the
TTML translations do not render, keep it for case 3 and use the LRC for cases 1–2, recording the
limitation. Do not claim embedded-translation coverage if the TTML did not load.

Record the fixture SHA-256 and keep the line/timestamp table in `notes.md`.

## Cases

### 1. A-B repeat from selected synced lines loops the correct range — PASS/FAIL

1. Play the fixture song and open the lyrics. Long-press line 10, then tap line 20 so both are
   selected (the sheet shows the selected count).
2. Open **Repeat…** → **Repeat selected lines**. Record the toast and the player A-B chip.
3. Sample `dumpsys media_session` positions around B: approximately 8.0 s, 10.5 s and 11.5 s.
   Repeat the wrap observation for a second cycle.

Expected: the toast/chip range is the first selected line's start to the last selected line's end
(about `00:04.5`–`00:10.0`, formatted by the app); at B the player seeks back to A and keeps
playing, so the post-wrap position is at/after A and below A + 2 s. Two cycles wrap the same way;
no gap/stop. Open **Repeat…** → **Clear A-B repeat**; the chip disappears and the song continues
past B without wrapping.

If the selection lands on different lines, record the actual first/last line timestamps and judge
the same first-start/last-end rule. Do not judge the sheet's look or highlight.

### 2. Whole-song translation call count and line alignment for ~40 lines — PASS/FAIL

1. Load the 40-line TTML (or LRC) as the song's lyrics. Open the translation editor, target
   **Spanish**, and clear logcat: `adb logcat -c`.
2. Tap **Translate automatically**. If the model-download prompt appears, confirm it (record the
   Wi-Fi-only choice and whether the download completed). Wait for the completion message.
3. Capture `adb logcat -d -s LyricsTranslation:D` and read the debug line
   `Translated 40 lyric lines in N ML Kit call(s)`.
4. Read the saved document from
   `run-as com.ssilencce.debug cat files/lyrics_translations/<songId>_es.json` (or list the
   directory before/after to find the new file).

Expected: the automatic run issues a whole-song request (one call, or a small number only if the
text exceeds the 4000-character budget; record N). N must not be one call per line. The saved
document has exactly 40 lines in positional order: each `original` equals `R9 line N` at the same
index, each `translation` is non-blank, and there is no dropped/duplicated/shifted line. The editor
shows 40 original/field pairs. Blank/instrumental lines, if present in the fixture, stay blank and
do not shift the rest.

If language identification or the model download fails, record the exact message and mark the case
BLOCKED (environment); do not mark it PASS and do not substitute a different app build.

### 3. Forced line-count mismatch fallback alignment + manual per-line precedence — PASS/FAIL

**3a. Deterministic translator probe (evidence-only).**

1. Copy the real
   `app/src/mlkit/java/com/ssilencce/data/local/translation/WholeSongLyricsTranslator.kt`
   into `risk-04/probe/` and record that its SHA-256 equals the repository file.
2. In the same probe folder, add Kotlin stubs
   `android.util.Log.d(tag, msg)` (print `LOG ...`) and `com.ssilencce.BuildConfig.DEBUG = true`,
   and a `Main.kt` that calls the copied translator under `runBlocking` with 40 input lines
   (include two blank lines). The fake translate function must:
   - return 39 lines for the first whole-song request (forced mismatch);
   - return one translated line per requested line for every context/single-line request.
3. Compile the copy + stubs + Main with the cached Kotlin compiler (no Gradle task, no project test
   source set). A tested host invocation is:
   `java -cp "<kotlin-compiler-embeddable-2.3.21.jar>;<kotlin-stdlib-2.3.21.jar>;<kotlin-reflect-2.3.20.jar>;<kotlinx-coroutines-core-jvm-1.11.0.jar>" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -classpath "<kotlin-stdlib.jar>;<coroutines.jar>" -d out <sources...>`
   using the jars found under `%USERPROFILE%\.gradle\caches\modules-2\files-2.1`. Run `MainKt`
   with `out` on the classpath.
4. The probe must print `PROBE_PASS` only when: output size == input size (40), both blank input
   positions stay blank, every non-blank output index contains that index's translated marker (no
   shift), the fallback was logged, and the call count is the expected `1 + translatable lines`
   (context fallback), not 40 isolated lines from the start.

If no Kotlin compiler can be assembled on the host, mark 3a BLOCKED with the attempted command and
do **not** claim the mismatch was verified.

**3b. Manual per-line precedence (in-app).**

1. With the TTML loaded and **Show translation** enabled, confirm an embedded `ES line N` appears
   for a line without a saved manual translation.
2. Open the translation editor, leave all fields empty except line 7, enter `MANUAL LINE 7`, save.
3. Show the translation and inspect the saved JSON.

Expected: line 7 renders `MANUAL LINE 7`; the other lines fall back to their embedded `ES line N`
translations; line 7 does not show both texts at once, and no line shifts or disappears. The saved
document contains one non-blank per-line translation at index 6 and blanks elsewhere. This is the
manual-per-line precedence over the embedded fallback.

## Result and handoff

Write `notes.md` under the evidence folder with build/serial/mute data, fixture hashes and line
table, logcat excerpts, saved JSON excerpts, position samples, a case table with PASS/FAIL,
BLOCKED items with reasons, and any finding IDs `R9-R4-<case>`. A failure stops this chunk: report
it, do not start `risk-05`. Fixer → compile re-gate → failed-only retest.

Leave the AVD running and silent.
