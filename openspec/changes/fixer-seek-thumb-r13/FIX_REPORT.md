# FIX_REPORT — fixer-seek-thumb-r13

## Exact cause

`ui/screen/player/aurora/AuroraPlayerScreen.kt`, `PlayerProgress`, non-squiggly branch:
`BoxWithConstraints(Modifier.weight(1f))` wraps the Material3 `Slider` and the two
`thumbOnly` swallow `Box` overlays. `PlayerProgress` is always hosted in a `Column` with
`.verticalScroll(rememberScrollState())`, so the Row/`BoxWithConstraints` receives an
unbounded max height. `Modifier.fillMaxHeight()` on the empty overlay `Box`es is a no-op
with unbounded height, so the overlays measure 0 dp tall and are never hit-testable; the
`Slider` receives every tap and seeks to the tapped track fraction.

## Change

`BoxWithConstraints(Modifier.weight(1f).height(48.dp))` (plus a short comment). The 48 dp
matches the Material3 `Slider` minimum interactive height, so both `.fillMaxHeight()`
overlays now resolve to the full Slider touch area and swallow off-thumb taps while the
existing `thumbCenter = 10.dp + (maxWidth - 20.dp) * fraction`, `gap = 22.dp` geometry is
unchanged. Only `AuroraPlayerScreen.kt` was edited.

## Focused self-review (a11y / perf / codecheck)

- Accessibility: overlays keep `clearAndSetSemantics { }`; the single accessible `SeekBar`
  node (`Slider`) and its bounds/semantics are unchanged. No new labels/strings.
- Performance/battery: no new state, recomposition, polling or background work; only a
  layout height constraint, and hit-testing is active only while `thumbOnly && duration > 0`.
- Behavior preserved: thumb gap still passes touches to the Slider; drag, release-only
  seek, shared cancel pill state, `onSeekingChanged` chrome hold, pref OFF full-track taps,
  `duration <= 0` disabled state, squiggly/MusicSlider and legacy paths are untouched. The
  hidden thin bar is not involved.
- No unrelated edits; `git diff` vs `.orchestra/PATCH_BASE` shows only the one file
  (3 insertions / 1 deletion).

## Evidence

- `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\ktlint.ps1 check app\src\main\java\com\ssilencce\ui\screen\player\aurora\AuroraPlayerScreen.kt` → exit 0.
- `git diff 06f46e52c057a6fead44195b4605c6ae25ca2995 --stat -- app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraPlayerScreen.kt`
  → `1 file changed, 3 insertions(+), 1 deletion(-)`.
- No Gradle or device gate run in this worker (explicit brief: coordinator runs the
  five-task gate after the active emulator lease releases).
