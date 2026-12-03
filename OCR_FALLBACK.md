# OCR fallback design (not built)

Use only if the CSC KW app exposes no readable text nodes (check: overlay shows nothing on a real phone, or the node dump has empty text).

Flow: AccessibilityService.takeScreenshot(Display.DEFAULT_DISPLAY, ...) (Android 11+/API 30, needs android:canTakeScreenshot="true")
-> Bitmap -> ML Kit Text Recognition (Arabic is supported by the on-device Latin+Arabic? NOTE: check current ML Kit model list; if Arabic is not
supported, use Tesseract ara traineddata bundled in assets, bigger APK ~15 MB) -> text blocks with bounding boxes
-> same Dictionary.translate -> same overlay draw. Run at most ~2 fps and only after content/scroll events, only while kw.gov.csc.diwani is the foreground package.
Privacy: bitmap stays in memory, never saved or sent; skip frames when the page has password/input focus.
Cost: lower accuracy on small Arabic text, battery use, Android 11+ only, extra ML dependency (internet needed only to download the model if not bundled).
Decision gate: build only after the node-dump test shows no text.
