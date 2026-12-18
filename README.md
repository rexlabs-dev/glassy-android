# GLASSY Keyboard

A privacy-focused Android keyboard with a Soft Liquid Glass UI.

**Current state: Phase 4 (glass design), awaiting phone testing. Sounds are not built yet.**

## Project files

| File | Purpose |
|---|---|
| `settings.gradle.kts` | Module list and download repositories |
| `build.gradle.kts` | Build plugins |
| `gradle/libs.versions.toml` | All versions in one place |
| `gradle.properties` | Build memory and AndroidX setting |
| `gradlew`, `gradle/wrapper/` | Gradle 9.5.0 launcher, with download checksum |
| `core/` | Pure Kotlin logic and its tests |
| `app/build.gradle.kts` | Android SDK levels, version, dependencies, optional debug signing |
| `app/src/main/AndroidManifest.xml` | App and keyboard registration; no permissions requested |
| `app/src/main/res/xml/method.xml` | Keyboard metadata and English subtype |
| `app/src/main/res/xml/data_extraction_rules.xml` | Excludes app data from backup and transfer |
| `app/src/main/res/values*/`, `drawable/`, `mipmap-anydpi/` | Text, colors, themes and placeholder icon |
| `.../ime/GlassyInputMethodService.kt` | Sends key presses to the focused field; switches keyboards |
| `.../ime/KeyboardView.kt` | Custom-drawn keys, multi-touch, Backspace repeat |
| `.../ime/GlassBackground.kt` | Simulated glass pane (gradient and glows; no screen reading) |
| `.../ime/KeyIcons.kt` | Original line icons |
| `.../ime/EmojiPanel.kt` | Basic emoji grid; no search or history |
| `core/.../Keys.kt`, `Geometry.kt` | Layouts and key positions |
| `core/.../Field.kt`, `KeyboardState.kt`, `Deletion.kt`, `Emoji.kt` | Field types, Shift, safe deletion, emoji list |
| `app/src/androidTest/`, `.github/workflows/emulator.yml`, `scripts/emulator_test.sh` | Android 15 emulator tests |
| `core/.../KeyboardSwitch.kt` | Order of keyboard-switch fallbacks, with tests |
| `.../MainActivity.kt`, `.../ui/` | Setup screen and activation status |
| `app/src/test/` | Manifest safety tests |
| `scripts/check_source.sh` | Rejects logging, networking APIs and committed key files |
| `scripts/check_apk.sh` | Rejects unapproved permissions in the built APK |
| `.github/workflows/android.yml` | Cloud build |

## Build

GitHub Actions runs on pushes to `main` and `phase-2-setup` and on pull requests:
source checks, unit tests, lint, debug APK, permission check, upload.
Manual runs become available once the workflow is on `main`.

On a machine with the Android SDK and JDK 17: `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

## Install on an Android phone

1. Open the successful run under **Actions**, signed in to GitHub.
2. Download `glassy-debug-apk` and extract the ZIP.
3. Open `app-debug.apk` and allow installation from that app when asked.
4. Open GLASSY Keyboard, tap **Enable keyboard**, then **Select keyboard**.

## Debug and release builds

A **debug** build is for testing and is signed with a debug key. A **release** build is
optimized (R8, shrunk), not debuggable and signed with a private key. The **Release build** workflow makes `glassy-release-apk`.
Until a real release key is added as GitHub Secrets, it is signed with the debug key: fine for installing on your phone, **not** for a store.

## Optional stable debug key

Without it, each cloud build is signed differently, so uninstall the old app before installing a new one.
To create one in Termux, with `gh` signed in. Type passwords only at the prompts, never in chat:

```bash
pkg install openjdk-17 gh
cd ~
keytool -genkeypair -keystore glassy-debug.keystore -storetype PKCS12 \
  -alias glassy-debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=GLASSY Debug"
base64 -w0 glassy-debug.keystore | gh secret set DEBUG_KEYSTORE_BASE64 -R OWNER/REPO
gh secret set DEBUG_KEYSTORE_PASSWORD -R OWNER/REPO
```

Keep the keystore file private and never add it to the repository. It is for debug builds only.

## Progress

- [x] Phase 1: analysis and plan
- [ ] Phase 2: setup (awaiting build and phone test)
- [ ] Phase 3: functional keyboard (awaiting phone test)
- [ ] Phase 4: visuals and accessibility
- [ ] Phase 5: sound
- [ ] Phase 6: settings, haptics, appearance
- [ ] Phase 7: testing
- [ ] Phase 8: delivery (release build in progress)

## Phone test for Phase 3

- [ ] Letters, Shift, double-tap Caps Lock
- [ ] Backspace, including holding it, selected text and emoji
- [ ] Space, Enter, and Send/Search/Next in real apps
- [ ] Numbers, both symbol pages, emoji
- [ ] Email, URL, number, phone and password fields
- [ ] Portrait and landscape: nothing cut off or hidden
- [ ] Fast typing with two thumbs loses no letters
- [ ] Globe key switches keyboard; long press shows the list

## Phone test for 1.0.0-rc10

- [ ] Opening the app: the icon pops up with rings of glass, then WELCOME rises letter by letter with "to GLASSY KEYBOARD" under it, then the main screen fades in (it plays on every fresh start of the app, not when you turn the phone)
- [ ] Bottom bar: a glass lens stretches toward the tab you tap and settles back; the tabs under it grow and take the accent colour; it follows your finger while you swipe the pages
- [ ] Pages fold away (smaller, fading, slightly tilted) instead of only sliding
- [ ] Switches stretch like a drop when flipped; buttons and tiles squeeze when pressed

The motion is made with Compose animations only (no extra libraries or permissions). It runs on the main thread, so a debug build may look less smooth than the final release build.

## Phone test for 1.0.0-rc9

- [ ] Bottom row: ?123, then a comma key with a small smiley on top, then the globe, space, full stop, Enter
- [ ] Tapping the comma types ","; pressing and holding it (about half a second) opens the emoji panel and does not type a comma
- [ ] Appearance > Font: "Find fonts on dafont.com" and "Import font" are full-width buttons, text not squeezed

## Phone test for 1.0.0-rc8

- [ ] Each page has a header with an icon and a one-line description; every card has an icon and a short explanation
- [ ] Test page: numbered setup steps turn into a check mark when done; status pill is green when GLASSY is the active keyboard
- [ ] Appearance page: the keyboard picture at the top follows your wallpaper, font, thickness, number row and suggestions
- [ ] Font buttons are written in their own font; sliders show their value
- [ ] If the phone language is Indonesian, the whole app is in Indonesian

## Phone test for 1.0.0-rc7

- [ ] Appearance > Font > "Find fonts on dafont.com" opens the site in your browser
- [ ] Download a font there, then Import font and choose the downloaded .zip: a "Mine" button appears and the keyboard uses it
- [ ] A .ttf or .otf file still imports; a wrong file shows the error message

This app has no INTERNET permission; the browser does the downloading.

## Phone test for 1.0.0-rc6

- [ ] Appearance > Choose photo: after picking, a crop screen opens; drag and pinch, then "Use this part"; the keyboard shows exactly that part
- [ ] Cancel on the crop screen keeps the old wallpaper
- [ ] Font: each style changes the key labels; the sample line updates
- [ ] Thickness slider changes how thin or bold the labels are (thin to bold)
- [ ] Import font (.ttf or .otf) adds a "Mine" button and uses that font

Imported fonts are copied into the app's private storage and never sent anywhere; check that you may use the font.

## Phone test for 1.0.0-rc5

- [ ] ?123 page: digits, then @ # $ _ & - + ( ) /, then =\< * " ' : ; ! ? and Backspace
- [ ] =\< page: ~ ` | • √ π ÷ × § ∆, then £ ¢ € ¥ ^ ° = { } \, then % © ® ™ ✓ [ ]
- [ ] Holding Backspace deletes repeatedly with no repeated click (one click at the first press)

## Phone test for 1.0.0-rc4

- [ ] Key sound page: buttons 1 to 5 each play a different click when tapped
- [ ] The chosen number stays highlighted and is used when typing
- [ ] Import sound still works, and "Use built-in sound" returns to the chosen number

Sounds 2 to 5 were cut from recordings supplied by the owner (rights not verified by me).

## Phone test for 1.0.0-rc3

- [ ] Glass look in the app (cards, buttons, floating bottom bar) in light and dark theme
- [ ] Sliding between pages feels smooth; note which page if it stutters
- [ ] Everything still works on each page

The app on the phone is a debug build, which Compose runs much slower than a release build.

## Phone test for 1.0.0-rc1

- [ ] Bottom bar: Test keyboard, Key sound, Appearance; each page scrolls smoothly
- [ ] Settings still work: sound, import, wallpaper, clear glass, number row
- [ ] Bold letters switch changes the keys (applies when the keyboard next opens)
- [ ] Typing feels smooth, with no stutter while pressing and holding keys

## Phone test for 0.9.0

- [ ] Settings → Keyboard wallpaper: choose a photo, adjust blur and fade, go back to liquid glass
- [ ] Keys and top bar stay readable over the photo in light and dark theme

## Phone test for 0.8.0

- [ ] Settings: sound on/off, volume, preview, import (max 1 s, 500 KB), built-in again
- [ ] Vibration, number row and word suggestions switches take effect
- [ ] Clear glass: what shows through in chat apps, and whether blur appears

Sound presets and appearance themes are not built yet. Holding the emoji key no longer
toggles blur; use the Clear glass setting.

## Phone test for 0.7.0

- [ ] Suggestions appear while typing Indonesian and English words; tap applies one
- [ ] No suggestions on password, email, web or number fields

Word list: `app/src/main/assets/words.txt`, adapted from FrequencyWords (CC BY-SA 4.0, see
`words_LICENSE.txt`), rebuilt with `scripts/build_wordlist.py`. Nothing typed is learned or stored.

## Phone test for 0.6.0

- [ ] Clipboard is off until turned on (icon at the top left)
- [ ] Copied text and links appear; tap pastes; pin, delete and "Off and erase" work
- [ ] No clipboard button on password fields

Clipboard history is opt-in and local. Unpinned items expire after 1 hour (removed from
storage the next time the list is read). Text marked sensitive by the source app is skipped.
Images and screenshots are not saved.

## Phone test for 0.5.0

- [ ] Key sound while typing and while holding Backspace (phone not on silent)
- [ ] Frequent emoji above the keys; microphone top right
- [ ] No emoji bar or microphone on password fields

Emoji use counts (emoji only) are stored on the phone. `res/raw/key_click*.wav` are short
cuts of recordings supplied by the owner; check their rights before sharing the app publicly.

## Phone test for 0.4.1

- [ ] Number row types 1 to 0 (hidden in landscape)
- [ ] Microphone key opens voice typing and returns afterwards (hidden for passwords, email, web)
- [ ] Holding the emoji key reports blur on, off or not available

Known gaps: auto-capitalization and double-space period.

## Phone test for Phase 4

- [ ] Readable in light and dark theme, portrait and landscape
- [ ] Keys shrink and glow when pressed, without lag
- [ ] TalkBack reads each key and double-tap types it

### Phone test for 1.0.0-rc11 (lighter liquid motion)
- Tap a tab: the bright glass lens should stretch and bulge toward the new tab, then settle with a small wobble.
- Page change should feel light (small shrink and fade, no tilt). Tell us if it still stutters.

### Phone test for 1.0.0-rc12 (jelly tab bar)
- The glass lens is gone. A jelly indicator under the chosen tab stretches, gets thin, wobbles and settles when you change tab.
- Pages now slide plainly (no parallax): neighbouring pages must never peek in at the screen edges.

### Phone test for 1.0.0-rc14 (release build)
- Download `glassy-release-apk` (not the debug one). Uninstall the debug app first if it was signed with another key.
- Check: keyboard opens, typing and sounds work, animations feel smoother than debug.
- If anything crashes only here, tell us: R8 may have removed something.

Note on the release test: the emulator tests on the release build keep GLASSY's own class names (the tests call them directly).
So they prove resources, manifest, the keyboard service and the trimmed libraries work, but not that renaming GLASSY code is safe.
Please also test the release APK by hand on the phone.

## Release signing key (one time)
`make-release-key.yml` creates the key once. The password is typed by the owner into the GitHub Secret
`RELEASE_KEYSTORE_PASSWORD` (never in chat or in a file). The key file is protected by that password, is kept as an
artifact for 1 day only, and the owner copies `RELEASE_KEYSTORE_BASE64.txt` into the Secret `RELEASE_KEYSTORE_BASE64`.
Keep a backup of `glassy-release.keystore` and the password: if either is lost, installed apps can no longer be updated.

### Next-word suggestions (1.0.0-rc16)
After a finished word and a space, the bar offers up to 3 words that usually follow, from the fixed table
`app/src/main/assets/next_words.txt` (about 150 common Indonesian and English words). It does **not** learn from
what you type, stores nothing and is off in password, number, address and no-suggestions fields, like the other
suggestions. Phone test: type `terima ` and tap `kasih`. Words not in the table show no suggestion.

### Direct Boot (1.0.0-rc17)
The keyboard service is marked `directBootAware`, so it can start after a restart before the first unlock. In that
state app storage is locked, so it runs on built-in defaults (no saved theme, font, photo or custom sound) and keeps
no clipboard history or recent emoji. After you unlock, the next time the keyboard opens it reads your settings again.
The app screen itself is not Direct Boot aware. CI checks the manifest flags; the real locked state is not tested in
CI, so please test it once: restart the phone, and at the lock screen open any text field that shows the keyboard.

### 1.0.0-rc18
Version bump only: the code is identical to 1.0.0-rc17. It is a new release APK signed with the same release key.

### 1.0.0-rc19
- **Key shape:** rounded (standard), square, pill, cut corners, or no box at all.
- **Colours:** choose between liquid glass and plain, and pick a colour for the keyboard background and for the keys.
- **More suggestions:** up to five completions while typing and six next-word suggestions after a space, swipeable
  when there are more than three. The next-word table grew from 158 to 364 words.
- **Emoji suggestions:** typing a word such as `nangis` or `cry` offers the matching emoji. It comes from a fixed
  table inside the app (`emoji_words.txt`), learns nothing and stores nothing. It can be switched off.

### 1.0.0-rc22

- Emoji pictures are now Microsoft Fluent Emoji (3D, MIT licence, `app/src/main/assets/fluent_LICENSE.txt`) instead of Twemoji. The Indonesian flag, which Fluent does not have, stays Twemoji (CC-BY 4.0). They show only inside this keyboard; what is typed is the plain emoji, so other people see their own emoji.

### 1.0.0-rc21

- Emoji in the emoji panel and in the suggestion strip are drawn with Twemoji pictures that ship inside the app (graphics by Twitter/X and contributors, CC-BY 4.0; licence in `app/src/main/assets/twemoji_LICENSE.txt`). What is typed is still the plain emoji, so other apps show it in their own style.
- Apple's emoji artwork is not used because it is licensed only for Apple's own products.

### 1.0.0-rc20
- **Simpler look:** the app screens now use plain, flat colours in the style of an iPhone app (grouped cards, a normal
  tab bar, standard switches) instead of the liquid glass effect. The keyboard keeps its own optional liquid glass look.
- **Shorter Appearance page:** colours and key shape stay open; wallpaper, glass, font and keys sit in rows that open when tapped.
