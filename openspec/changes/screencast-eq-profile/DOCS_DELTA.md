# Docs delta: Equalizer profile per screencast display

Apply these exact additions/removals with the docs agent. Do not copy this file into the docs.

## `docs/FEATURES.md`

1. In section 2 (“Equalizer & Sound”), in the **EQ profiles** bullet (currently ending with
   “...including an exact hashed route key.”), append:

   > Screencast presentations are a separate association surface: while the app is presenting its
   > Now Playing screen on an external display, the profile saver/editor shows a “Use with this
   > display” row keyed by the normalized display name. That profile is applied for the duration of
   > the presentation (taking precedence over output-type/device associations) and the profile that
   > was current before the presentation is restored when it stops; a profile the user selects
   > during the presentation is kept instead.

2. In section 8 (“Network & Integrations”), in the **Screencast without mirroring** bullet,
   append to that bullet:

   > Equalizer profiles can be associated with the active screencast display from the profile
   > saver/editor; the association applies while the display presents and reverts afterwards.

## `docs/MISSING_FEATURES.md`

- In the “12. Cast & Screencast (PRO)” section, replace the final sentence of the **Screencast**
  bullet:

  Current:
  > Remaining gap vs Musicolet: EQ profiles keyed to a screencast display as such; the equalizer follows the actual audio output route (Cast/remote MediaRouter associations are supported).

  Replacement:
  > EQ profiles keyed to a screencast display as such are implemented: while a presentation is
  > active the equalizer offers a “Use with this display” association (normalized display name), the
  > associated profile applies for the presentation and the previous profile is restored when it
  > stops. No remaining screencast gap vs Musicolet.

- In “Appendix A → 7. Equalizer”, update the ssilencce line to mention “screencast-display profile
  associations” after “exact hashed per-device associations”.

## `docs/CODE_MAP.md`

1. Add this new entry in the `core/` section (near `core/audio/AudioOutputObserver.kt` or its own
   `core/screencast` block):

   ```markdown
   - `core/screencast/ScreencastDisplayStateHolder.kt` — Process-scoped active-display bridge.
     - **Purpose:** Publish which external display is currently hosting the screencast presentation without making playback/equalizer code depend on the player UI.
     - **Responsibilities:** Hold `ActiveScreencastDisplay`; derive a stable association key from the normalized display name (id fallback for unnamed displays); set/clear on presentation start/stop.
     - **Inputs:** Display id and name from `ScreencastManager`.
     - **Outputs:** `StateFlow<ActiveScreencastDisplay?>`.
     - **Dependencies:** Kotlin coroutines Flow, `java.util.Locale`.
     - **Consumed by:** `ScreencastManager`, `EqualizerManager`, `EqualizerViewModel`.
     - **Related files:** `playback/equalizer/EqualizerManager.kt`, `ui/screen/player/screencast/ScreencastManager.kt`, `core/model/equalizer/EqProfile.kt`.
     - **Notes:** Display ids are transient; profile keys use `display:<lowercased name>` so associations survive reconnects.
   ```

2. Replace the `core/model/equalizer/EqProfile.kt` entry with:

   ```markdown
   - `core/model/equalizer/EqProfile.kt` - Serializable EQ profile (name, band levels, type/device/display associations, custom/AutoEq).
     - **Purpose:** Persist a named EQ preset.
     - **Responsibilities:** Store levels, broad type associations, optional exact device keys and display keys; validate; localized name/description; custom equals/hashCode.
     - **Inputs:** Name, FloatArray levels, device associations, associated device keys, associated display keys.
     - **Outputs:** JSON-serializable profile for export/import; missing `device_keys`/`display_keys` default empty.
     - **Dependencies:** kotlinx.serialization, AudioDeviceType, R.
     - **Consumed by:** EqualizerManager, EqualizerViewModel, EqualizerScreen.
     - **Related files:** playback/equalizer/EqualizerManager.kt, ui/screen/equalizer/EqualizerViewModel.kt, core/screencast/ScreencastDisplayStateHolder.kt.
     - **Notes:** CUSTOM_PRESET_NAME renders localized "Custom". Old profiles/exports remain compatible.
   ```

3. Replace the `core/model/equalizer/EqOutputAssociationPolicy.kt` entry with:

   ```markdown
   - `core/model/equalizer/EqOutputAssociationPolicy.kt` - Pure exact-display/device/type association resolver.
     - **Purpose:** Keep output-profile matching and overlap normalization deterministic and JVM-probeable.
     - **Responsibilities:** Active display key wins, then exact device key, then type fallback, no-match null; overlap removal for save/edit.
     - **Inputs:** Profile name + type-name/device-key/display-key sets, current type/key/display key.
     - **Outputs:** Matching profile name or null; normalized association.
     - **Dependencies:** Kotlin standard library only.
     - **Consumed by:** EqualizerManager, compiled association probe.
     - **Related files:** EqProfile.kt, EqualizerManager.kt, AudioDevice.kt, core/screencast/ScreencastDisplayStateHolder.kt.
     - **Notes:** Android-free; no match means the current profile is preserved.
   ```

4. In the `playback/equalizer/EqualizerManager.kt` entry, update the **Responsibilities**, **Inputs**,
   **Dependencies** and **Notes** lines to mention the screencast display state:

   - Responsibilities: append “, screencast-display profile override/restore”.
   - Inputs: append `, ScreencastDisplayStateHolder`.
   - Dependencies: append `, ScreencastDisplayStateHolder`.
   - Notes: append “An active screencast display association takes precedence while presenting and restores the pre-presentation profile on stop unless the user changed the profile/curve meanwhile; exact read of the persisted profile avoids StateFlow lag.”

5. In the `ui/screen/equalizer/EqualizerScreen.kt` entry, append to **Responsibilities**:
   “Profile saver/editor also show a “Use with this display” row while a screencast presentation is active.” Update **Notes** accordingly.

6. In the `ui/screen/equalizer/EqualizerViewModel.kt` entry:
   - Responsibilities: append “screencast display pass-through”.
   - Notes: append “Save/edit forward display keys along with type/device keys.”

7. In the `ui/screen/player/screencast/ScreencastManager.kt` entry:
   - Responsibilities: append “publish/clear the active display in `ScreencastDisplayStateHolder`”.
   - Inputs: append `ScreencastDisplayStateHolder`.
   - Dependencies: append `ScreencastDisplayStateHolder`.
   - Related files: append `core/screencast/ScreencastDisplayStateHolder.kt`.

## `AGENTS.md`

1. In “Repository Code Map → core/”, add after the `core/audio/` bullet:

   > - `core/screencast/` — `ScreencastDisplayStateHolder` (active presentation display key/name bridge used by the equalizer).

2. In the `playback/equalizer/` bullet (or the playback line that mentions the equalizer and its
   per-device associations), append: “plus screencast-display profile associations that apply while
   a presentation is active and restore the previous profile afterwards”.

3. In the `ui/` section line for `player/screencast/` (inside the player/screencast description),
   append: “publishes the active display to the equalizer and clears it on stop”.

## `docs/agents/domain.md`

No change: ADR count and doc references are unchanged.

## ADR

No ADR: this is a feature extension of the existing per-output EQ association model (same
DataStore, no new persistence stack, no layering or data-flow change beyond a core state holder).

## Decisions

- Display identity uses the normalized display name (`display:<lowercased, trimmed name>`) because
  `Display.displayId` is transient across reconnects; unnamed displays fall back to `display-id:<id>`,
  which may not survive a reconnect. This matches the brief's “display name/unique id” allowance.
- The screencast association takes precedence over output-type/device associations only while the
  presentation is active, so the existing audio-route behavior is unchanged when no presentation is
  running (default: no association).
- On stop the pre-presentation profile is restored unless the user selected/tweaked a profile during
  the presentation; that explicit choice is kept instead of being overwritten.
- Display associations remain stored and are preserved when a profile is edited while no display is
  presenting; the toggle row is only offered for the display that is currently presenting.
- No Room schema, database version, dependency or permission change.
