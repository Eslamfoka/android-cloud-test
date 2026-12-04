# CSC Mock (branch `csc-mock`)

UI-only mock of the Kuwait CSC app (`kw.gov.csc.diwani`) for testing the
[CSC-English-View](https://github.com/Eslamfoka/csc-english-overlay) accessibility overlay on
emulators. **No network, no login, no real data** — sample/placeholder data only.

## Why

The overlay only attaches to package `kw.gov.csc.diwani`, so this mock ships with that
applicationId and reproduces the real app's accessibility structure (labelled containers +
text-free icon children) and its three reference screens: home (3 sections + cards), drawer
(expanding gold rows with chevrons), private-permission form. All Arabic strings are the exact
dictionary keys the overlay translates.

## Build / APK

CI (`.github/workflows/build.yml`) builds on every push and publishes `CSC-Mock.apk` to the
`csc-mock-latest` release in this repo. Nothing here touches the real app or the overlay repo.
