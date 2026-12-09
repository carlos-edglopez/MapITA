# AGENTS.md: MapITA

Instructions for any coding agent (Claude Code, Codex, Cursor, Copilot, etc.) working on this repository.
**Read `docs/PLAN.md` before starting any task.** It holds the full plan, phases, and decisions.

## Communication
- Answer team members in **neutral Spanish**. Write code, comments, and commit messages in **English**.
- Keep answers direct: say **which file/folder** each change goes in and briefly explain why.
- Do not make large, unrequested changes to files outside the current task.

## Project
MapITA is an Android app for indoor navigation and orientation on the campus of the Instituto Tecnológico de Aguascalientes (ITA).
Users: institutional members (MEMBER: students and teachers, treated the same) and temporary visitors who sign in with a QR pass (VISITOR).
**There is no admin role** (dropped for time). Data that only staff would manage (`areas`, `qrPasses`) is created by hand in the Firebase console.
The role is derived from the sign-in method: email/password = MEMBER, anonymous = VISITOR. It is not stored in Firestore.

## Registration rule (institutional email only)
- Only emails ending in `@aguascalientes.tecnm.mx` can register or sign in with email/password.
- The check lives in `util/InstitutionalEmail.kt`. Register and Login both use it before calling Firebase.
- After registering, the app calls `sendEmailVerification()`. Unverified users stay on a "verify your email" screen with resend and "I already verified" (`reload()` + `getIdToken(true)`) actions.
- Firestore rules enforce the same rule on the server: the email domain must match and `email_verified` must be true. Client checks alone are not enough.
  Deadline is very tight: prefer clean, modular, stable solutions. Avoid over-engineering.

## Stack
- Kotlin, Jetpack Compose, Material 3. Package: `com.roblex.mapita`. minSdk 29.
- MVVM with no DI framework (no Hilt/Koin). Use plain repositories and `viewModel()`, with a factory only when needed.
- Firebase Auth (email/password, plus anonymous sign-in for QR visitors) and Cloud Firestore.
- Firebase libraries come from the BoM and use the **main modules, not the `-ktx` modules**.
- Navigation: `navigation-compose` with string routes defined in `util/Routes.kt` (see **Navigation** below).
- All dependency versions live in `gradle/libs.versions.toml`.

## Folder structure
```
app/src/main/java/com/roblex/mapita/
├── MainActivity.kt          # only MainActivity lives here
├── data/
│   ├── model/               # data classes (User, Area, Review, QrPass, ...)
│   └── repository/          # Firebase access (AuthRepository, AreaRepository, ...)
├── ui/
│   ├── MapItaApp.kt         # Scaffold + NavHost + bottom bar
│   ├── MapItaViewModel.kt   # app-wide session state
│   ├── components/          # reusable composables (BottomNavBar, SearchBar, cards...)
│   ├── theme/
│   └── <screen>/            # one folder per screen: <Screen>Screen.kt + <Screen>ViewModel.kt
└── util/                    # constants, routes, helpers
```
Screen folders: `splash`, `onboarding`, `login`, `register`, `verifyemail`, `resetpassword`, `map`, `area`, `route`, `schedule`, `profile`, `settings`, `contact`, `help`, `legal`.
Extra screens inside a folder: `schedule/ClassDetailScreen.kt`, `schedule/ClassEditScreen.kt`, `profile/ChangePasswordScreen.kt`.
Every screen already exists in `main` as a placeholder (`ui/components/PlaceholderScreen.kt`). Replace its content in your branch; do not create a second file for the same screen.
`DELETE_ME` files are only notes. Never depend on them.

## Navigation
- All routes live in `util/Routes.kt` and are already defined for every phase:
    - Constants are route **patterns** for `composable(...)` (e.g. `Routes.AREA = "area/{areaId}"`).
    - Functions build the **concrete** route for `navigate(...)` (e.g. `Routes.area(areaId)`, `Routes.route(areaId)`, `Routes.classEdit()`). Never build route strings by hand.
    - Argument keys live in `Routes.Args`. Legal document types live in `Routes.LegalType` (`terms`, `privacy`, `license`).
- Every destination is already registered in `ui/MapItaApp.kt`. The start destination is `Routes.SPLASH`.
- **Screen signatures are the contract between phases.** Screens receive their arguments and navigation callbacks (`onBack`, `onAreaClick`, `onGoToRoom`, ...) as parameters. Never pass the `NavController` to a screen.
- Keep the existing parameters of your screens. Adding a callback means editing `MapItaApp.kt`, so tell the team first.
- `clearAndNavigate(route)` (private in `MapItaApp.kt`) navigates and clears the back stack. Use it after Splash, sign-in, email verification, and sign-out.
- The bottom bar pops up to `Routes.MAP`, because Splash and Login are removed from the back stack after signing in.

## Code conventions
- **Everything in English:** classes, functions, variables, packages, comments, resource names, Firestore collections and fields.
- **User-facing text is never hardcoded.** Put it in `strings.xml` in all three languages:
    - `values/` (Spanish, the default)
    - `values-en/`
    - `values-pt/`
      Every new string must be added to all three files.
- Each ViewModel exposes one immutable `UiState` (a data class) through `StateFlow`:
  ```kotlin
  private val _uiState = MutableStateFlow(LoginUiState())
  val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
  ```
  Screens collect it with `collectAsStateWithLifecycle()`.
- Every UiState models **loading, empty, and error** states. Never assume data is non-null.
- Firebase calls are `suspend` functions in repositories (`Task.await()`), launched from `viewModelScope`. Never block the main thread.
- Screens get their data as parameters or from their ViewModel. Do not call Firebase from composables.
- Reusable UI goes in `ui/components/`.
- Use Material 3 components and theme colors (`MaterialTheme.colorScheme`). Do not hardcode colors.

## Firestore model
```
users/{uid}                      name, email (created on the first sign-in with a verified email)
qrPasses/{passId}                name, expiresAt (Timestamp), active (Boolean), createdBy
visitors/{uid}                   passId, joinedAt
areas/{areaId}                   name, description, building, x, y (0..1 on the campus image), ...
areas/{areaId}/reviews/{id}      authorUid, rating, text, createdAt
schedules/{uid}/subjects/{id}    name, teacher, colorIndex
schedules/{uid}/classes/{id}     subjectId, days (ISO 1..7), start, end (minutes), room, areaId
```
- `areas` and `qrPasses` are read-only for the app. They are created and edited in the Firebase console.
- Security rules enforce visitor expiration with server time (`request.time`). Do not rely only on client checks.

## QR visitor access
- One QR = one shared temporary pass (`qrPasses/{passId}`). The QR contains `mapita://pass/{passId}`.
- Scanning uses the Google code scanner (`play-services-code-scanner`), so no camera permission is needed.
- Flow: sign in anonymously → validate the pass → create `visitors/{uid}`.
- The session observes the pass in real time and with a timer. When it expires or `active == false`:
    1. Delete `visitors/{uid}`.
    2. Delete the anonymous user and sign out.
    3. Navigate back to Login with a message. Never call `finish()`.
- Visitors can view Map, Area (with reviews), and Route. They cannot see Schedule or write reviews.

## Map and routes
- The campus is an image with markers at normalized coordinates (0..1), so it works in portrait, in landscape, and with zoom.
- Routes come from a walkable-path graph stored as JSON in `assets/`. Dijkstra computes the route, and a `Canvas` draws it as a `Path`.
- The user picks the starting point. No GPS.

## Rubric checklist (keep in mind for every change)
- Material Design, clear hierarchy, no typos, reusable components.
- Custom app icon. Landscape support on Map, Area, and Schedule. Three languages with an in-app selector.
- BottomNavigation (Map · Schedule · Profile), top-bar actions, external apps via `Intent` (email, phone, SMS/WhatsApp, links) in Contact.
- Firebase Auth and Firestore with full CRUD (reviews, schedule classes) off the main thread.
- Stability: null, empty, and loading states handled. Debug-only dependencies stay in `debugImplementation`.

## Git workflow
- Each member works on their own branch and merges into `main` through a PR or a reviewed merge.
- **Do not edit Gradle files, `MapItaApp.kt`, `Routes.kt`, or another member's screen folder without telling the team.** These are the usual sources of merge conflicts.
- `google-services.json` is committed on purpose. Never commit keystores or `local.properties`.
- Keep commits small, with English messages, e.g. `feat(login): add email sign-in`.
