# CSC English View (overlay)

Separate Android app. Does not modify, repackage or call the official CSC KW app (kw.gov.csc.diwani).
An AccessibilityService limited to that package reads visible Arabic label text, looks it up in dictionary.json,
and draws the English text over it in a click-through overlay. Touches pass through to the real app.

Privacy: ignores editable/password fields; ignores text containing digits for the "unmapped" list; no network permission, no storage of screen text
(only short digit-free unknown labels, kept on the phone, shared only if the user taps Share).

Steps: v0.1 skeleton + dictionary from first screens -> real-phone test -> user shares unmapped list -> extend dictionary -> repeat.
Known risks: (1) if the app exposes no text nodes (e.g. canvas-rendered), fall back to screenshot OCR (AccessibilityService.takeScreenshot, Android 11+) - not built yet;
(2) the app may flag overlays; (3) Android only; (4) Accessibility must be granted by each colleague (Android 13+ sideloaded apps need "Allow restricted settings" first).
Build: GitHub Actions, artifact csc-english-overlay-apk.
