# fixer-high-fw12g tasks

- [x] H1: generic geometry-based legacy controls bounds (side column vs bottom block) with
      padded content box; never collapse the visible band to 1 px; confine legacy side-column
      lyric tap area to the free band; verify every landscape legacy layout XML.
- [x] H2 (brief M2): over-video white (`AuroraDesign.foreground`) tint + icon shadow for legacy
      lyrics navigation top controls; no-video lyrics unchanged; corner button and bottom bar
      stay white.
- [x] H3: apply translucency in text and shadow colors instead of `graphicsLayer` alpha so the
      wide shadow is never clipped (translations, plain lines, non-current navigation lines).
- [x] H4: host legacy video lyrics overlay/hidden overlay/controller in the padded
      `insetsConsumer` host when present (Expressive landscape) so system bars, cutout and
      navigation ribbon are respected.
- [x] M1: re-apply the video lyrics sheet drag lock after `onPanelCollapsed`/`onPanelExpanded`,
      scope the lock to scrollable over-video lyrics (navigation/plain) and keep normal sheet
      dragging when no video lyrics are shown.
- [x] M2: plain block reserves the hidden bottom bar + safe/navigation-ribbon bottom inset and
      vertically centers short plain lyrics inside the 160 dp viewport.
- [x] Format touched Kotlin, run shared build gate for all three flavors + own
      `assembleGithubDebug`; single focused self-review.
- [x] Silent emulator proof with own baseline capture/restore: legacy Default landscape visible
      and hidden lyrics (non-blank line), landscape tap on lyric opens navigation and tap on a
      control still works, legacy light-theme navigation over video, translation/plain/scrolled
      navigation shadow proof, plain hidden/visible, Expressive landscape hidden bar + corner
      button, navigation scroll after collapse/expand, portrait legacy + Aurora regression.
- [x] Restore exact baseline, verify raw/logical hashes, guest sync, graceful emulator stop with
      actual qemu exit, write DEVICE_RELEASED, DOCS_DELTA.md and STATUS.
