# Habito

Habito is a habit tracker built with Kotlin Multiplatform and Compose Multiplatform.

- V1 ships **Android only**, but the **iOS and JVM (desktop) targets must keep compiling**.
- Every `expect` needs an `actual` in `androidMain`, `iosMain` **and** `jvmMain`. The one exception is `HabitDatabaseConstructor`: Room's KSP processor generates its `actual`s.
- Modules: `:shared` (all app code), `:androidApp`, `:desktopApp`, and `iosApp/` (Xcode project).
- Package root: `com.victorenache.habito`.

## Architecture

Everything lives in `shared/src/commonMain/kotlin/com/victorenache/habito/` unless it is platform-specific.

| Package | Contents |
|---|---|
| `data/local` | Room entities (`HabitEntity`, `HabitEntryEntity`), DAOs, `HabitDatabase`, `Converters`, `expect` `HabitDatabaseConstructor` |
| `data/repository` | Repository implementations (`HabitRepositoryImpl`) and entity ↔ domain mapping |
| `domain/model` | Plain domain models (`Habit`, `HabitEntry`, `HabitStats`, …) |
| `domain/repository` | Repository interfaces (`HabitRepository`) |
| `domain/usecase` | Pure logic such as `StreakCalculator`, unit-tested in `shared/src/commonTest` |
| `ui/<feature>` | `XScreen` + `XViewModel` + `XUiState` per feature (`home`, `details`, `addHabitScreen`, …) |
| `ui/components` | Shared composables (bottom bar, progress ring, sheets, …) |
| `ui/theme` | Design tokens, typography, `HabitoTheme`, `parseHexColor` |
| `ui/Routes.kt` | `@Serializable` type-safe navigation routes; the `NavHost` is in `App.kt` |
| `di` | Koin: `sharedModule` plus `expect val platformModule` (actuals in `di/AndroidModule.kt`, `IosModule.kt`, `JvmModule.kt`, which build the database) |

Layering rules:

- The UI never touches Room directly. It goes through the `domain/repository` interfaces.
- Domain never depends on Room or Compose.
- Reads are `Flow`. Writes are `suspend`.
- Screens take state and callbacks. Only the top-level `XScreen` touches the ViewModel (`koinViewModel()` + `collectAsStateWithLifecycle()`). It passes state and lambdas down to a private `XContent` and other stateless composables.
- Register new ViewModels, repositories and use cases in `di/SharedModule.kt`.

## Design system (`ui/theme`)

- **Dark only.**
- Use tokens from `ui/theme/Color.kt`. **Never put raw hex in components.**
  - `Canvas`: page background
  - `SurfaceLow`: cards
  - `SurfaceHigh`: sheets and raised elements
  - `SurfaceRow`: list rows (Today habit rows under their progress fill, Settings rows)
  - `Hairline`: dividers and empty segments
  - `Ink` / `InkMuted` / `InkFaint`: primary, secondary and faint text
  - `Danger`: at-risk states and destructive actions (e.g. "Delete all data") only
  - `Accent`: system UI only (primary app actions). Not the bottom bar: its active tab is `Ink`, inactive `InkMuted`.
- Habit colours come from `habit.colorHex` via `parseHexColor(...)`. **Never use them for system UI.** `Accent` is never used for habit content. App chrome (top bars, bottom bar, the coach mark, section labels) stays neutral: `Ink` / `InkMuted`.

### Shapes and surfaces (`ui/theme/Shape.kt`)

- **Never write `RoundedCornerShape(n.dp)` in a component.** Use `HabitoShapes`, by role:
  - `Card` (16dp): cards on `SurfaceLow` (`SectionCard`, Detail stats, calendar), dialogs on `SurfaceHigh`, chat bubbles, the coach input.
  - `Row` (14dp): habit rows, `PlainRow`s, full-width buttons.
  - `Control` (10dp): tappable rows and options inside a card.
  - `Small` (8dp): inline text buttons and calendar days.
  - `Pill`: chips and choice pills.
- **The habit row is drawn in one place: `ui/components/HabitRowView`.** Today and the Add/Edit preview both use it; don't build look-alikes. It is a `HabitoShapes.Row` on `SurfaceRow` whose background fills from the left with the habit colour at 20%, as wide as today's progress, with a 34dp plus circle at 16% (or a check when done).
- **No colour spines** (no thin coloured bar on the edge of a card or row) and **no tinted squares behind icons**. Habit identity is the tinted icon and the fill.
- Lists outside Today (Settings) use `RowGroup` + `PlainRow`: plain text rows on `SurfaceRow`, with a 12sp `InkMuted` group label. No decorative icons in them.
- Celebrations and highlights for a habit (e.g. the milestone banner) look like a fully filled habit row.

### Typography (`ui/theme/Type.kt`)

- **Two typefaces**, bundled in `shared/src/commonMain/composeResources/font/` (both OFL; licenses in `composeResources/files/licenses/`):
  - **Bricolage Grotesque**: `displaySmall` and `titleLarge` only (Medium, slightly negative letter spacing), plus progress numbers.
  - **Instrument Sans**: every other style.
- **Two font weights only:** `FontWeight.Normal` (400) and `FontWeight.Medium` (500). Only these two files exist per family.
- Always use the `MaterialTheme.typography` styles built by `habitoTypography()`. **Never set `fontFamily` in components.**
- **Progress numbers** (header count, streaks, stats, `x/y` progress) use `style.asNumbers()`, e.g. `MaterialTheme.typography.displaySmall.asNumbers()`. That gives Bricolage Grotesque Medium with tabular figures (`fontFeatureSettings = "tnum"`), so digits don't shift as they change. Not for dates, times or numbers inside sentences.
- New font files: lowercase underscore names (`family_weight.ttf`), static instances, 400 and 500 only.

## Icons

- `material-icons-extended` **does not exist** for Compose Multiplatform 1.8+. Don't add it.
- Icons are Lucide SVGs converted to vector drawables in `shared/src/commonMain/composeResources/drawable/`. Use them with `painterResource(Res.drawable.<name>)` and tint them at the call site.
- In the XML, `strokeColor` must be `#FFFFFF` (**never `currentColor`**) so that tinting works.
- **No emoji or text glyphs as icons** ("⋯", "✓", "+"): use a drawable. The only emoji in the code are the legacy map in `HabitIconKeys.fromStored`.
- **Habit icons:** `Habit.icon` stores a key from `domain/model/HabitIconKeys` (e.g. `"book"`). `ui/theme/HabitIcon` maps it to `habit_<key>.xml`. Draw it with `HabitIconView`: 21dp, tinted with the habit colour, nothing behind it. Adding an icon means a new key in `HabitIconKeys.ALL`, a `habit_<key>.xml` drawable and an entry in `HabitIcon`. Never rename a key, because it's persisted.

## Build

- The versions are in `gradle/libs.versions.toml`. **Always use version catalog aliases** (`libs.…`) and never hardcode coordinates in build scripts.
- Kotlin `2.4.10` pairs with KSP `2.3.10`. Don't "fix" the KSP version to match Kotlin.
- Room needs `kspCommonMainMetadata` plus per-target KSP configurations (`kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`, `kspJvm`). These go in the `dependencies {}` block of `shared/build.gradle.kts`. Add a matching `ksp<Target>` entry for any new target. Room schemas are exported to `shared/schemas/`. Bump the DB version and add a migration when entities change.
- Before adding a dependency, verify that the version actually exists (Maven Central / Google Maven).

Commands (use `./gradlew` from Git Bash, `.\gradlew` from PowerShell):

- `./gradlew :shared:jvmTest` runs the common and JVM unit tests.
- `./gradlew :androidApp:assembleDebug` builds the Android app.
- `./gradlew :shared:testAndroidHostTest` runs the Android host tests.
- `./gradlew :desktopApp:run` runs the desktop app.

## Rules

- All code, comments and UI copy are in **English**.
- Respect window insets with `WindowInsets.safeDrawing` / `navigationBars` / `imePadding()`. The root `Scaffold` uses `contentWindowInsets = WindowInsets(0)`, so each screen handles its own insets.
- Don't add dependencies silently. Name any new dependency, with its version, in your summary.
- After making changes, run `./gradlew :shared:jvmTest` and `./gradlew :androidApp:assembleDebug`. Fix any failures before finishing.
- After each completed task, commit to the main branch (`master`) with a clear message.
