# nav-fw12 tasks

- [x] `NavigationCustomizationItem.isDefault`: ribbon `downloads` becomes opt-in
      (catalogued, not default, not auto-appended on parse); default ribbon is
      home, queue, player, folders, albums, more.
- [x] One-time, marker-gated migration in `Preferences`: untouched run-12
      default ribbon token hides downloads in the ribbon and enables it in the
      More row; deliberate customizations untouched.
- [x] `more` always reachable: parse forces it enabled for the ribbon, the
      editor cannot hide it, and `orderedItems` keeps it within the first 6
      visible ribbon slots.
- [x] Keep the navigation editor, drawer entry and playstore `downloadsOnly`
      hiding working (no strings/schema changes).
- [x] Compile gate (`.orchestra\build-gate.ps1`), focused diff self-review.
- [x] `DOCS_DELTA.md` + `STATUS`.
