# Tasks

- [x] Add the shared 260 ms FastOutSlowIn Aurora navigation motion spec.
- [x] Animate the More secondary row (`AnimatedVisibility`, expand/shrink + fade).
- [x] Animate the mini-player peek with the shared spec and cancel the running animator.
- [x] Animate quick-search bottom margins and list/FAB bottom paddings.
- [x] Animate the ribbon selection indicator and background.
- [x] Slide the library drawer in from the left while fading the scrim.
- [x] Remove the More (`library`) drawer entry; ignore persisted `library` keys.
- [x] Reorder drawer defaults (Library, Discover, Sound & system).
- [x] Remove the drawer subtitle and boxed logo.
- [x] Drop the duplicate unavailable Composers row.
- [x] Expose `bottomSearchAccessoryHeight`; add it to the mini-player peek and library margins.
- [x] Decide the accessory synchronously per destination and expose `navigationHeightWithInsets` as Compose state.
- [x] Set Aurora host horizontal padding to zero; the shared `QuickSearchBar` owns 12 dp.
- [x] Make the collapsed player container invisible and add a dispatch-level sheet drag guard so only mini-player gestures expand the sheet.
- [x] Compile through the semaphore gate and self-review.
- [x] Write DOCS_DELTA and STATUS.
