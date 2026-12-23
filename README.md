# DCInside Custom Morphe Patches

Standalone Morphe patch source (Morphe Patcher 2.9.0, `software.morphe.patches` 2.3.1)
with custom DCInside patches. It is designed to be loaded as a second patch source
alongside AmpleReVanced's patches.

## Patches

| Patch | Description | What it does |
| --- | --- | --- |
| Enable wildcard block | Adds wildcard blocking for post titles and nicknames. | Replaces the first `contains(Ljava/lang/Object;)Z` checks in the block filter, block state, and block values filter with `WildcardMatcher.matchesAny`, and replaces the Kotlin word-contains call with `WildcardMatcher.containsOrWildcardMatch`. `*` and `?` work in blocked values. |
| Disable comment list block | Disables block filtering in comment lists and comment notifications. | Makes the comment-list filter always return `false` and redirects the two notification block-check calls to `WildcardMatcher.isBlockedForCommentNotification` (always `false`). |
| Hide DCInside UI | Hides DCInside splash/main branding and titles, and moves the auto-refresh button next to the menu button. | Controlled by one toggle (`dcinside_custom_hide_dcinside_ui`, default on, KO "디시 숨기기" / EN "Hide DCInside UI"). Hides the startup splash icon in `HomeActivity` by replacing its `DCSplashTheme` window background with the solid `windowSplashScreenBackground` color and, on Android 12+, hiding the `SplashScreenView` icon in the `SplashScreen` exit listener (and removing the splash view immediately so startup is not delayed). Hides the `dcinside.com` overlay `ImageView` in `main_appbar`/`main_toolbar` (`fragment_main_basic.xml` and `fragment_main_split.xml`) with `INVISIBLE` so neighboring toolbar buttons do not shift. Removes the centered logo drawable from the split empty placeholder. Hides only the `toolbar_title` TextView inside the `list_toolbar` gallery list toolbar (`DcListToolbar.setTitle`) and the `post_read_toolbar` toolbar (`DcToolbar.setTitle`, leaving the smaller `read_header_subject` title untouched) using alpha `0f` instead of `GONE`, so hidden titles remain laid out and clickable. Translates the gallery list auto-refresh/pause icon (`toolbar_left_icon` in `DcListToolbar`) next to the toolbar navigation/menu button and raises its Z above the centered title block so it stays visible and receives touch events. Turning the toggle off refreshes all of these views, saved alpha/visibility, window background, translation, and Z back to their original state. |

Compatibility: `com.dcinside.app.android` version `5.3.42` (XAPK), matching
`dcinside-v5.3.42.xapk`.

## Collision avoidance

- Extension module: `extensions/dcinside-custom` -> `extensions/dcinside-custom.mpe`
  (does **not** reuse AmpleReVanced's `extensions/dcinside.mpe`).
- Extension Java packages: `app.morphe.extension.dcinsidecustom.block`, `.main`, `.splash`,
  `.split`, `.title`, `.toolbar`, and `.settings`.
- Patch Kotlin packages: `app.morphe.patches.dcinsidecustom.block`, `.main` (fingerprints),
  `.split` (fingerprints), `.title` (title hook and fingerprints), `.ui` (the
  `Hide DCInside UI` patch), `.settings`, and `...shared`.
- Each patch only calls `extendWith("extensions/dcinside-custom.mpe")` and depends on
  the internal `customSettingsPatch`, which registers `CustomSettings.init` from
  `Application.onCreate` and injects three toggles under `Morphe Settings -> Features`
  (`Enable wildcard block`, `Disable comment list block`, `Hide DCInside UI`). Injected
  toggles use Ample's `MorpheSwitchPreference` (resolved reflectively from the shared
  extension) so their rows and switches match Ample's own switches.
- Patch names and descriptions match the legacy patches where applicable, so they do not
  collide with AmpleReVanced's DCInside patch names.

## 5.3.42 fingerprints

R8 renamed most of the 5.2.7 targets in 5.3.42, so the fingerprints are structural.

| Fingerprint | 5.2.7 target | 5.3.42 target |
| --- | --- | --- |
| `BlockFilterFingerprint` | `Lcom/dcinside/app/realm/e$a;.b(Lcom/dcinside/app/realm/e;String;String;String;String;)Z` | `Lvy0;.b(Lwy0;String;String;String;String;)Z` (static; 2 `Lyk9;.contains(Object)` calls + `Lw7b;.s0(CharSequence, CharSequence, Z)Z` word-contains) |
| `BlockStateFingerprint` | `Lcom/dcinside/app/read/reply/more/BlockState$a;.a(String;String;String;String;)Lcom/dcinside/app/read/reply/more/BlockState;` | `Lv11;.a(String;String;String;String;)Lcom/dcinside/app/read/reply/more/BlockState;` (static; 3 `Lyk9;.contains(Object)` calls) |
| `BlockValuesFilterFingerprint` | `Lcom/dcinside/app/settings/block/d;.d(Z;String;String;String;String;String;)Z` | `Lx11;.c(Z;String;String;String;String;String;)Z` (2 `Set.contains(Object)` calls + `Lw7b;.s0(...)Z` word-contains) |
| `CommentListFilterFingerprint` | `Lcom/dcinside/app/settings/block/d;.c(Lcom/dcinside/app/response/j;)Z` | `Lx11;.a(Luv9;)Z` (same class as block-values filter; single argument that is not `PostItem`; delegates to `Lx11;.c`) |
| `CommentNotificationFilterFingerprint` | `Lcom/dcinside/app/msg/MessagingService;.L(Ljava/util/Map;)V` | `Lcom/dcinside/app/msg/MessagingService;.c(Lcom/google/firebase/messaging/RemoteMessage;)V` (two 5-register `invoke-static` block-check calls to `Lvy0;.b`) |
| `PostContainerOnCreateFingerprint` / `PostContainerOnResumeFingerprint` | Split post container activity | `onCreate(Bundle)` referencing layout `0x7f0e004b` (`activity_post_container_split`) and its `onResume()` |
| `ListToolbarSetTitleFingerprint` | `DcListToolbar.setTitle(CharSequence)` | AppCompat `Toolbar` subclass with `getTitleText()CharSequence` + `setTitleCompoundRight(Drawable)` markers; `setTitle(CharSequence)` invokes super `Toolbar.setTitle` |
| `ListToolbarOnAttachedToWindowFingerprint` | `DcListToolbar.onAttachedToWindow()` | Same `DcListToolbar` markers; `onAttachedToWindow()` invokes super `Toolbar.onAttachedToWindow`. Registers the auto-refresh button relocator (`AutoRefreshRelocator`), which tracks `toolbar_left_icon` (`0x7f0b1265`) inside `toolbar_overlay` (`0x7f0b1266`) via a layout listener, translates it to the overlay start while the toggle is on, and raises its Z above the centered title block so it is not covered or blocked for touches (`translationX = 0` and original Z when off). |
| `ReadToolbarSetTitleFingerprint` | `DcToolbar.setTitle(CharSequence)` | AppCompat `Toolbar` subclass with `getTitleView()TextView` + `setInfoTitle(CharSequence)` markers; `setTitle(CharSequence)` invokes super `Toolbar.setTitle` |
| `MainFragmentOnViewCreatedFingerprint` | Main fragment `onViewCreated(View, Bundle)` | `Lwe6;.onViewCreated` (class has `RecyclerView`, `AppBarLayout`, and `StateAnnounceView` fields; method invokes `DcToolbar`, `RecyclerView`, and `StateAnnounceView` markers). Injects `MainLogoHider.apply(view)`, which hides the untagged `index_dc_logo` `ImageView` sibling of `main_toolbar` with `INVISIBLE`. |

The word-contains helper accepts both the 5.3.42 3-argument shape
`(CharSequence, CharSequence, Z)Z` and the 5.2.7 5-argument synthetic default bridge
`(CharSequence, CharSequence, Z, I, Object)Z`.

## Project layout

```
settings.gradle.kts / build.gradle.kts / gradle.properties / gradle/libs.versions.toml
gradle/wrapper/                         Gradle 9.9.4 wrapper
patches/build.gradle.kts                Morphe patches plugin metadata and dependencies
patches/stub/                           Android API compile stubs
patches/src/main/kotlin/app/morphe/patches/dcinsidecustom/
  shared/Constants.kt                   Compatibility (DCInside 5.3.42 XAPK)
  block/WildcardUserBlockPatch.kt       "Enable wildcard block"
  block/DisableCommentListBlockPatch.kt "Disable comment list block"
  block/fingerprints/*.kt               Structural fingerprints and helpers
  main/fingerprints/*.kt                Main fragment / main logo fingerprints
  split/fingerprints/*.kt               Split post container fingerprints
  title/TitleViewHook.kt                Title TextView return hook helper
  title/fingerprints/*.kt               Toolbar title / attach fingerprints
  ui/HideDcInsideUiPatch.kt             "Hide DCInside UI"
  settings/CustomSettingsPatch.kt       Internal settings init hook
extensions/proguard-rules.pro
extensions/dcinside-custom/             Extension module -> extensions/dcinside-custom.mpe
  src/main/java/app/morphe/extension/dcinsidecustom/block/WildcardMatcher.java
  src/main/java/app/morphe/extension/dcinsidecustom/main/MainLogoHider.java
  src/main/java/app/morphe/extension/dcinsidecustom/splash/*.java
  src/main/java/app/morphe/extension/dcinsidecustom/split/SplitEmptyLogoHider.java
  src/main/java/app/morphe/extension/dcinsidecustom/title/*.java
  src/main/java/app/morphe/extension/dcinsidecustom/toolbar/AutoRefreshRelocator.java
  src/main/java/app/morphe/extension/dcinsidecustom/settings/*.java
patches-bundle.json                     Morphe Manager bundle metadata (template; updated by CI)
.github/workflows/release.yml           Builds the .mpp, creates a GitHub Release, updates bundle JSON
```

## Building locally

Requirements:

- JDK 17 or 21 (`JAVA_HOME` set).
- Android SDK; create `local.properties` (ignored by git):

  ```properties
  sdk.dir=C:/Users/<you>/AppData/Local/Android/Sdk
  ```

No GitHub Packages token is required: the `software.morphe.patches` plugin is resolved
from the Gradle Plugin Portal, and Morphe Patcher (`io.github.morpheapp:morphe-patcher`)
and SMALI are resolved from Maven Central / JitPack.

Build:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.13.1+2"
.\gradlew.bat :patches:buildAndroid --no-daemon
```

Output: `patches/build/libs/patches-<version>.mpp` (current version `1.3.0`).

The `.mpp` bundles `classes.dex` (the three public patches) and
`extensions/dcinside-custom.mpe` (the extension classes).

## Using with Morphe Manager

Load the produced `.mpp` (or add this repository's `patches-bundle.json` / GitHub
Release as an additional patch source) alongside AmpleReVanced's patches, then select
the DCInside 5.3.42 XAPK. The patches are additive and do not depend on any
AmpleReVanced patch.

## Releasing

1. Replace `OWNER` in `patches/build.gradle.kts` (`about.source`) and in the
   `patches-bundle.json` template with your GitHub username/org.
2. Push to `main` (or run the **Release** workflow manually).
3. The workflow builds `patches-<version>.mpp` (no GitHub Packages token needed),
   creates or updates the `v<version>` GitHub Release with the `.mpp` asset, writes
   `patches-bundle.json` with the release URL/version/timestamp, and commits it back
   with `[skip ci]`.
4. To publish a new release, bump `version` in `gradle.properties` and push.

The workflow only uses the automatic `secrets.GITHUB_TOKEN` for publishing the release
and commits; no GitHub Packages permission or other secrets are needed.
