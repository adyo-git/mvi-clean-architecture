# MVI + Clean Architecture — Android example (lean)

A tiny Android app that fetches users from
[JSONPlaceholder](https://jsonplaceholder.typicode.com/users) and renders
them in a list. Built as a learning scaffold:

- Starts from the **Android Studio "Empty Activity" (Compose)** template as shipped
  in Android Studio **2026.1.3** — see
  [developer.android.com/studio/projects/create-project](https://developer.android.com/studio/projects/create-project)
  and
  [developer.android.com/studio/projects/templates](https://developer.android.com/studio/projects/templates).
- Adds **Retrofit/Moshi** and **Coroutines** on top.
- Splits code into **Clean Architecture** layers: `domain` ← `data` + `presentation`.
- Drives the UI with **MVI**: `Intent → State → View`.
- **No Hilt, no KSP, no codegen.** DI is a hand-rolled `ServiceLocator`,
  Moshi runs via reflection. Fewer moving parts, no annotation processors,
  faster builds, no Gradle sync fights.

Public API, no auth — clone, press ▶, see 10 users on screen.

---

## Stack

| Thing | Version |
| --- | --- |
| Android Gradle Plugin | 9.3.3 |
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01 |
| min / target / compile SDK | 28 / 37 / 37 |
| Retrofit | 3.0.0 |
| Moshi | 1.15.1 (reflection, via `moshi-kotlin`) |
| Coroutines | 1.9.0 |

Note the absence of Hilt, KSP, OkHttp (direct), and Moshi codegen. The
previous version of this scaffold had all four — see the git history for
the "Tier 1 + Tier 3" rewrite that removed them.

---

## Package layout

```
com.example.mviclean
├── MainActivity.kt                     hosts UsersScreen (no Hilt annotations)
├── ServiceLocator.kt                   builds Moshi/Retrofit/UserApi/Repo/UseCase
├── domain/                             ← pure Kotlin, no Android, no Retrofit
│   ├── model/User.kt
│   ├── repository/UserRepository.kt    interface the data layer implements
│   └── usecase/GetUsersUseCase.kt      one business action
├── data/
│   ├── remote/
│   │   ├── UserApi.kt                  Retrofit service
│   │   └── dto/UserDto.kt              wire shape + toDomain() mapping
│   └── repository/UserRepositoryImpl.kt fetches DTOs, maps to domain
├── presentation/users/
│   ├── UsersContract.kt                Intent / State (no Effect — Tier 1 cut)
│   ├── UsersViewModel.kt               reducer + companion Factory
│   └── UsersScreen.kt                  Compose UI, sends Intents, reads State
└── ui/theme/                           stock template theme — unchanged
    ├── Color.kt
    ├── Theme.kt                        MviCleanTheme (name follows project name)
    └── Type.kt
```

Dependencies point **inwards**: `presentation` and `data` know about `domain`;
`domain` knows about nothing. Swap Retrofit for Ktor, or JSONPlaceholder for
your own API, and the domain + VM don't change.

### Why MVI here

- **One state object.** The UI is a pure function of `UsersState`. No partial
  updates leaking across callbacks.
- **One entrypoint.** The VM only exposes `handle(intent: UsersIntent)`.
  Every user action maps to an Intent — easy to test, easy to log.

### Why a ServiceLocator instead of Hilt

- Hilt + KSP + AGP + Kotlin version compatibility is the single biggest cause
  of "it won't sync" in a fresh scaffold. Deleting it removes that risk.
- The `ServiceLocator` is ~30 lines and does the same job: it builds the
  dependency graph once and hands it out. You lose scoping and test-replacement
  affordances; add Hilt back the moment you need either.

---

## Building it piece by piece

Steps are ordered so each one only appears when the previous step
creates a need for it. Nothing is added "just because it's part of the
pattern" — the pattern falls out of the ordering.

### 1. Create the blank project

`File → New → New Project…` → **Empty Activity** (Compose). Name `MviClean`
(Studio uses this for the generated theme — `MviClean` → `MviCleanTheme`),
package `com.example.mviclean`, min SDK **28**, Kotlin DSL. Finish, sync, run.
You should see *Hello Android!*.

From here on, only `MainActivity.kt` and the build files are edited; the
template's `ui/theme/`, icons, XML themes, and manifest are left alone.

### 2. Render a hardcoded list in `MainActivity`

Inside the `MviCleanTheme { }` block, replace the `Scaffold { Greeting(...) }`
with:

```kotlin
val users = listOf("Alice", "Bob", "Carol")
LazyColumn { items(users) { Text(it, Modifier.padding(16.dp)) } }
```

Confirms rendering works. No new files, no deps.

### 3. Introduce a `User` type

Strings aren't enough — a user has a name, email, company. Create
`domain/model/User.kt`:

```kotlin
data class User(val id: Int, val name: String, val email: String, val company: String)
```

Change the hardcoded list to `List<User>`. This is the first file in
`domain/`; nothing depends on it yet, but everything added below will.

### 4. Move the list into a `ViewModel`

A `val` inside a composable is lost on rotation and can't show a loading
spinner. Add to `libs.versions.toml` + `app/build.gradle.kts`:

- `androidx-lifecycle-viewmodel-compose`
- `kotlinx-coroutines-android`

Create `UsersViewModel` with a `MutableStateFlow<List<User>>` exposed as
`StateFlow`. In the composable, read it with
`val users by viewModel.state.collectAsStateWithLifecycle()`.

Data is still hardcoded — it just lives in a lifecycle-aware place now.

### 5. Replace `List<User>` with `UsersState`

The UI also needs to render loading and error. One state object instead
of three flows:

```kotlin
data class UsersState(
    val isLoading: Boolean = false,
    val users: List<User> = emptyList(),
    val error: String? = null,
)
```

Change the VM's `StateFlow` to `StateFlow<UsersState>`. The composable
becomes a `when` over `state`.

### 6. Add a single `handle(intent)` entry point to the VM

The VM needs a way to receive actions from the UI (load, retry, later:
click, refresh). Rather than growing public methods, use a sealed intent
set and one dispatcher. Create `presentation/users/UsersContract.kt`:

```kotlin
sealed interface UsersIntent { data object Load : UsersIntent }
```

Add to the VM:

```kotlin
fun handle(intent: UsersIntent) { when (intent) { UsersIntent.Load -> load() } }
```

The VM's `init { }` calls `handle(Load)`. This is the whole MVI contract
on the VM side.

### 7. Add the Retrofit call + a DTO

Replace the hardcoded data with the JSONPlaceholder API. Add to the deps:
`retrofit`, `retrofit-converter-moshi`, `moshi`, `moshi-kotlin` (reflection
— no annotation processors). Add to the manifest:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Create:

- `data/remote/UserApi.kt` — `interface UserApi { @GET("users") suspend fun getUsers(): List<UserDto> }`
- `data/remote/dto/UserDto.kt` — the wire shape + a `toDomain(): User` mapper.

Keeping the JSON shape in a DTO means a server-side field rename doesn't
touch the domain model.

### 8. Hide the API behind a `UserRepository`

The VM shouldn't know Retrofit exists. The domain owns the abstraction;
the data layer implements it.

- `domain/repository/UserRepository.kt` — `interface UserRepository { suspend fun getUsers(): List<User> }`
- `data/repository/UserRepositoryImpl.kt` — takes a `UserApi`, calls it,
  maps DTOs to `User`.

### 9. Extract business logic into a `GetUsersUseCase`

Rules like "sort by name" aren't fetch logic and aren't render logic.
Create `domain/usecase/GetUsersUseCase.kt`:

```kotlin
class GetUsersUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(): List<User> = repository.getUsers().sortedBy { it.name }
}
```

The VM now depends on `GetUsersUseCase` instead of `UserRepository`.

### 10. Instantiate the graph with a `ServiceLocator`

`UsersViewModel(GetUsersUseCase(UserRepositoryImpl(Retrofit.create<UserApi>(...))))`
is not something the VM should assemble itself, and Compose's `viewModel()`
can't build it either. Create `ServiceLocator.kt` at the root package: an
`object` with `by lazy` fields for Moshi, Retrofit, `UserApi`,
`UserRepository`, and `GetUsersUseCase`.

Give the VM a factory:

```kotlin
companion object {
    val Factory = viewModelFactory {
        initializer { UsersViewModel(ServiceLocator.getUsersUseCase) }
    }
}
```

The composable obtains the VM with
`viewModel(factory = UsersViewModel.Factory)`.

(For a bigger app, swap this out for Hilt — mechanical: `@HiltAndroidApp`
+ `@HiltViewModel` + `@Provides` methods in place of `by lazy`.)

### 11. Final wiring in `MainActivity`

Move the composable from `MainActivity` into
`presentation/users/UsersScreen.kt`. `MainActivity` now contains only:

```kotlin
setContent {
    MviCleanTheme { UsersScreen() }
}
```

Delete the `Greeting` composable and its `@Preview` — nothing calls them.
The `MviCleanTheme` wrapper from the template stays.

Press ▶. Ten users. Toggle airplane mode, hit Retry to exercise the error
branch.

---

## How the pieces talk to each other

```
┌─────────────────────────────┐
│  UsersScreen (Compose)      │
│   state = collectAsState…   │
│   onRetry = handle(Load)    │
└──────────────┬──────────────┘
               │ Intent
               ▼
┌─────────────────────────────┐
│  UsersViewModel             │  reducer, built via Factory
│   _state.update { … }       │  that reaches into ServiceLocator
└──────────────┬──────────────┘
               │ invoke()
               ▼
┌─────────────────────────────┐
│  GetUsersUseCase            │  business rule (sortedBy name)
└──────────────┬──────────────┘
               │
               ▼
┌─────────────────────────────┐
│  UserRepositoryImpl         │  maps DTO → domain
└──────────────┬──────────────┘
               │ GET /users
               ▼
┌─────────────────────────────┐
│  UserApi (Retrofit)         │
└─────────────────────────────┘
```

---

## Where to take it next

- **Bring Hilt back** once you have more than one screen or want to replace
  the use case in tests. The migration is mechanical: delete `ServiceLocator`,
  add `@HiltAndroidApp` + `@AndroidEntryPoint` + `@HiltViewModel`, and move
  the `by lazy` graph into `@Provides` methods.
- **Loading cache:** add Room + a second repository source, keep the domain
  interface unchanged.
- **Navigation:** add `androidx.navigation:navigation-compose` and a detail
  screen that reuses the same MVI pattern.
- **Testing:** unit-test `UsersViewModel` by feeding it a fake
  `GetUsersUseCase` (plain constructor — no DI framework in the way) and
  asserting against emitted `UsersState`s.

---

## Troubleshooting Gradle sync

| Symptom | Fix |
| --- | --- |
| `Unresolved reference: KotlinJsonAdapterFactory` | Make sure `implementation(libs.moshi.kotlin)` is present — that's the reflection artifact where `KotlinJsonAdapterFactory` lives. Don't confuse with `moshi-kotlin-codegen` (KSP). |
| `No value passed for parameter 'name'` on a Moshi data class | You forgot the `KotlinJsonAdapterFactory` in the Moshi builder (needed for reflection-based deserialization of Kotlin data classes). |
| Build hangs on configuration cache | `./gradlew --no-configuration-cache clean` once, then let Studio sync again. |

---

## References

- [Create a project in Android Studio](https://developer.android.com/studio/projects/create-project)
- [Templates reference](https://developer.android.com/studio/projects/templates)
- [Jetpack Compose quick start](https://developer.android.com/develop/ui/compose/setup)
- [Jetpack Compose basics codelab](https://developer.android.com/codelabs/jetpack-compose-basics)
- [Create your first Android app codelab](https://developer.android.com/codelabs/basic-android-kotlin-compose-first-app)
- [Community mirror of the stock templates](https://github.com/sebastiancarlos/android-studio-new-project-original-templates)
