# AGENTS.md — Voleizin (Vôlei Manager)

Android app (Kotlin + Jetpack Compose + Room) for managing recreational volleyball matches.  
Package: `com.bismarck.voleimanager.app` · Min SDK 24 · Target SDK 36

---

## Architecture

**MVVM with manual DI** — no Hilt/Dagger. The entire DI chain is wired in `MainActivity`:

```
AppDatabase.getDatabase(context)
  → VoleiRepository(dao)
    → VoleiViewModel(application, repository)   [via VoleiViewModelFactory]
```

**Single ViewModel** (`ui/viewmodel/VoleiViewModel.kt`) holds all runtime state as `StateFlow`/`MutableStateFlow`. There is no other ViewModel.

**Navigation** is custom enum-based (no `NavController`):
```kotlin
enum class Screen { GAME, HISTORY, FAQ, ABOUT }
viewModel.navigateTo(Screen.HISTORY)
```
Screen switching is handled inside `VoleiManagerApp.kt` via `AnimatedContent`.

---

## Key Source Layout

**Multiplatform migration (in progress, iOS via Compose Multiplatform):** pure domain code lives in
the KMP module `:shared` (`shared/src/commonMain/kotlin`, same `com.bismarck.voleimanager.app.*`
packages), the Android app stays in `:app` and depends on it. Currently in `:shared`: all
`data/model/` entities and `util/` `EloCalculator`, `TeamBalancer`, `TollCalculator`,
`PositionAssigner`, `AuthValidation`, `TextSearch`, `FaqSearch`. Code in `commonMain` must not use
`java.*`/`android.*` — use `expect`/`actual` (e.g. `util/TextFormatting.kt` with `androidMain` /
`iosMain` actuals) or `kotlin.uuid.Uuid` for `publicId`. Tests for that code go in
`shared/src/commonTest` using `kotlin.test`. Paths below are relative to the package root of
whichever module holds them.

| Path | Purpose |
|------|---------|
| `data/model/` | Room entities: `Player`, `MatchHistory`, `GroupConfig`, `PlayerEloLog`, `TournamentTeam`, `TournamentTeamMember`, `TournamentMatch`, `GroupLog` |
| `data/VoleiDao.kt` | Single DAO for all tables |
| `data/VoleiRepository.kt` | Thin wrapper over DAO; exposes Flow properties + suspend funs |
| `ui/viewmodel/VoleiViewModel.kt` | All business logic, game state, import/export |
| `ui/VoleiManagerApp.kt` | Root composable, nav drawer, dialogs, screen routing |
| `ui/game/GameScreen.kt` | Game screen UI (~1100 lines) |
| `ui/AppScreens.kt` | History, FAQ, About screens |
| `ui/theme/Theme.kt` | Material 3 theme + `LocalExtendedColors` custom CompositionLocal |
| `util/EloCalculator.kt` | Elo delta: K=32, team-average-based |
| `util/TeamBalancer.kt` | Utility (less used — main balancing is inline in ViewModel) |

---

## Data & Group Scoping

Every entity uses `groupName: String` as a soft foreign key. The ViewModel filters global flows per the active group:

```kotlin
val currentGroupPlayers = combine(players, _currentGroupConfig) { list, config ->
    list.filter { it.groupName == config.groupName }
}
```

When adding a new entity, always pass `groupName` explicitly. Renaming/deleting a group cascades manually via `VoleiRepository.renameGroup` / `deleteGroup`.

---

## Domain Concepts

- **`isPriority`** (`Player`) — a generic "distribute evenly" flag. The app guarantees at least one priority player per team before filling remaining slots. Each group defines its own meaning: some use it for setters (levantadores), others to ensure gender balance (e.g. at least one woman per team), others to spread players of a known skill tier. The label is intentionally neutral in the data model.
- **`dailyToll` / `tollDate`** (`Player`) — late-arrival penalty (pedágio). Calculated as the average games played by already-present players at the moment a new player checks in. Resets daily (compared against `yyyy-MM-dd`).
- **Elo** — default 1200.0. Delta = `EloCalculator.calculateEloChange(winnerAvgElo, loserAvgElo)`.  Each match logs one `PlayerEloLog` entry per player for chart history.
- **Streak / victoryLimit** — tracked in `_currentStreak` / `_streakOwner`. When `currentStreak >= config.victoryLimit`, winning team is split in `startNextRound()`.
- **`MatchHistory.teamA/teamB`** — comma-separated player names (sorted alphabetically), not IDs.
- **`GroupType`** (`GroupConfig.groupType`) — *tipo de grupo*, distinct from `BalancingMode`. Values: `RECREATIONAL` (2–7 per team; 7 = 6 on court + 1 rotating/libero; victory limit 2–7 via `GroupType.maxVictoryLimit`), `FIXED_POSITIONS` (2–7, positions), `TOURNAMENT_RECREATIONAL` and `TOURNAMENT_PRO` (2–14, bracket-based). Tournament types are immutable after group creation and have no balancing mode; `RECREATIONAL` ↔ `FIXED_POSITIONS` convert freely and stored positions are kept even when inactive.
- **`PlayerPosition` / `PositionRole`** — Levantador (armador), Ponteiro & Oposto (ataque), Central & Líbero (defesa). `TeamComposition.requiredSlots(teamSize)` holds the minimum composition for team sizes 2–7; líbero counts as central below 6 players. Players with no position at all are wildcards ("coringa").
- **`GroupType.supportsPriority` = `!usesPositions`** — `isPriority` only applies to `RECREATIONAL` / `TOURNAMENT_RECREATIONAL`; in position-based types the composition rules replace it. `GroupType.selectableTypes` lists the types offered at group creation (all four); `GroupType.convertibleTypes(current)` lists what `GroupConfigDialog` may offer (tournaments only list themselves).
- **`PositionAssigner`** (`util/`) — engine for `FIXED_POSITIONS`. Fills required slots from most-restrictive to least, in tiers (preferred → secondary → wildcard → attack → defense), breaking ties by Elo balance. Slots filled below the secondary tier are reported in `unfilledSlots`, which drives the non-blocking "composição incompleta" warning. `assignPositionsToExistingTeam` recomputes the map after substitutions/side swaps; `describeComposition` feeds the manual setup indicator. `splitByElo` divides a group into two Elo-balanced halves (used by the streak-break rebalance).
- **`GroupConfig.guaranteeSetter`** (default `true`, DB v8) — only meaningful when `usesPositions`; shown in `GroupConfigDialog` in place of "Mín. 1 prioridade" for `FIXED_POSITIONS`. When on, the playmaker (armador) slot is resolved before all others via `setterFirstRank`, so a setter from the waiting queue (or the losing team's own setter, who naturally sits ahead of the queue in the candidate pool) fills it first; only if none is available does an attacker convert to setter, then a defender as last resort. When off, the playmaker slot is treated as an extra attack slot and filled strictly by queue order.
- **`GroupConfig.setterSystem`** (`SetterSystem` `FIVE_ONE` default / `FOUR_TWO`, DB v18) — 5x1 vs 4x2 (two setters per team). Only effective (`GroupConfig.twoSetters`) for `FIXED_POSITIONS` with 6–7 players per team (`SetterSystem.isAvailable`); the stored value is kept otherwise. In 4x2 `TeamComposition.requiredSlots(..., twoSetters = true)` turns the opposite slot into a second PLAYMAKER slot (`TeamSlot.isSecondSetter`). Guarantee/queue-jump (`setterFirstRank`, `pickToCoverComposition`) applies to only one setter per team; the second comes from best positional fit. "Garantir levantador" stays locked on at 6–7 players.
- **Assigned positions** — `VoleiViewModel._assignedPositions` (`playerId -> PlayerPosition`) and `_compositionIncomplete` are populated only when `config.type.usesPositions`; they are persisted in `GameStateSnapshot` and cleared on reset. The `RECREATIONAL` code path in `startNextRound*` is branched explicitly so it stays unchanged. In `FIXED_POSITIONS`, the streak-break rebalance branch (`startNextRoundRebalance`) splits the kept winners in half by Elo (`splitByElo`) and completes each half's missing slots from the waiting queue (`pickToCoverComposition`), instead of the recreational even-split logic.
- **Tournaments (`TOURNAMENT_RECREATIONAL` / `TOURNAMENT_PRO`)** — choosing a tournament type in the group onboarding jumps straight to `ONBOARDING_STEP_COMPLETE` and the GAME screen shows `ui/tournament/TournamentHome`: the 5-step setup wizard (`GroupConfig.tournamentSetupStep`: format+calendar → rules incl. team size → participants → teams → preview) continues the same "Etapa X de 7" progress (name and type are steps 1–2, `TOURNAMENT_ONBOARDING_OFFSET`; Back on the format step returns to the type step). The participants step can add a new player (auto-selected via `TournamentManager.markAsParticipants`) or copy players from another local group (`copyPlayersFromGroup`: name, current Elo, priority, positions; same-name players are not duplicated), then the dashboard (tabs Jogos · Chave · Classificação, tabs depend on `TournamentFormat`) and the set-by-set match screen. State/logic live in `ui/viewmodel/TournamentManager` (owned by `VoleiViewModel` as `viewModel.tournament`, same `viewModelScope`; not a second ViewModel); pure rules in `util/TournamentEngine` (balanced draw by Elo with setters/priority spread first, seeded knockout with byes + 3rd place, circle-method round robin, snake pools, FIVB 3/2/1/0 standings, set closing). Settings live in `GroupConfig` (`tournamentFormat`, `tournamentCalendar` SINGLE_DAY/LEAGUE, `matchFormat` BO1/3/5, `regularSetPoints`, `tiebreakSetPoints`, `thirdPlaceMatch`, `tournamentGroupCount`, `qualifiersPerGroup`, `doubleRoundRobin`, `tournamentParticipantIds`, `tournamentCaptainIds` (DB v21: "cabeças de time", long-press in the participants step, at most one per team — `drawBalancedTeams(captainIds)` places them first), `tournamentStarted`). After the start, `movePlayer`/`markAsParticipants` still work (substitutions, late arrivals via "Times e jogadores"); only format/bracket/seeds are locked. Live-match serve/last point/rotation are `TournamentManager.liveIndicators` (in memory on the organizer, published as `liveServingSide`/`liveLastPointSide`/`liveRotationSide` in `RemoteTournamentState`, reset on each set). Teams/members/matches use `tournament_teams` (`poolIndex`), `tournament_team_members`, `tournament_matches` (`scheduledDate` for LEAGUE). Each finished tournament match writes a normal `MatchHistory` (with `teamAId/teamBId`, `teamALabel/teamBLabel`, `setScores`, sets in `teamAScore/teamBScore` for BO3/BO5) and Elo logs, exactly like a recreational match. Group-stage end auto-generates the knockout (`TournamentEngine.knockoutSeedsFromPools`). Display name of a team = `customName` or "Time <teamKey>".
- **Tournament premium sync** — the organizer publishes `RemoteTournamentState` to `cloudGroups/{id}/liveState/tournament` (teams by `teamKey`, matches by local id as `matchKey`); an Auxiliar never edits locally — it publishes `RemoteTournamentRequest` (START_MATCH / ADJUST_POINTS / CLOSE_SET / CANCEL_MATCH) to `liveState/tournamentRequest`, applied only by the organizer (same pattern as `pendingFinishWinner`). Spectators read-only. Both docs are covered by the existing `liveState/{docId}` Firestore rule and deleted with the group by `deleteCloudGroup`; no backend change needed.
- **Cloud backup & restore ("Restaurar grupos da nuvem")** — while an own group is synced (`isCloudSynced`, `remoteRole == null`, this device is the active admin, signed in), `VoleiViewModel.startCloudBackupUploader` keeps a full copy of it (the same `BackupData` as the .vlz export, `buildGroupBackup`) in `cloudGroups/{id}/backup` (`meta` + `chunk_N` docs, `splitCloudBackup` in `CloudModels.kt`, written in one batch, 20 s debounce, skipped when unchanged). `CloudRestoreSection` on the cloud screen lists the account's copies (`CloudSyncService.listOwnedGroupBackups`, query `where ownerUid == uid`) and `restoreCloudGroup` imports one through the normal import path (`prepareBackupForImport` → `performImportWithDedup` → `importTournamentData` → `finalizeGroupImport`) keeping `publicId = cloudGroupId`; a name clash gets a " (2)" suffix, and if the group is still active in the cloud it comes back synced and `transferAdminSession` makes this device the admin. Firestore rules: `allow list` on `cloudGroups` for the owner and `backup/{docId}` read/write for the owner; `recursiveDelete` already removes the copy when the group or account is deleted.
- **Several accounts on one phone + Premium from the account** — each saved account lives in its own `FirebaseApp` instance (`FirebaseAccounts` in `:app`: the default app plus named `account_N` apps, so Firebase keeps every session; `AuthManager`/`CloudSyncManager`/`CloudFunctionsManager`/`LivePresenceManager` always use the active one). `AuthService.savedAccounts` / `switchAccount` / `prepareNewAccountLogin` / `cancelNewAccountLogin` back the "Trocar de conta" / "Adicionar outra conta" items in `DrawerAccountHeader`. Groups are scoped by `GroupConfig.accountUid` (DB v24): `VoleiRepository.setAccountScope` filters `allGroupConfigs`/`getAllGroupConfigs`/`getAllGroupNames` (the `OnDevice` variants ignore it), `saveGroupConfig` stamps new groups with the active account, and `VoleiViewModel.applyAccountScope` runs at start and on every account change (the account claims unowned groups, then its first group loads). The anonymous Spectator session counts as "no account" (`AppAuthUser.accountUid`). Signing out (and deleting the account) removes that account from the phone and **deletes its groups locally** (cloud data stays; the dialogs say so). Group names stay unique per phone: `createGroup` refuses a name owned by another account and imports/restores rename it. Premium = Play purchases on this device **or** the account's `users/{uid}` entitlement (`activeEntitlement` until `expiresAt`, `lifetimeEntitlement` without `revokedAt`, read into `AppAuthUser` and resolved by `accountPlanTierOf`). Backend: `linkPurchaseToken` keeps a purchase with the first account that linked it (unless that user no longer exists), and the rules forbid clients from writing either entitlement.
- **Short-handed team (`GroupConfig.allowShortTeam`, DB v20, default off)** — toggled in `GroupConfigDialog` ("Permitir time com um a menos", hidden for tournaments). When on (`allowsShortTeam`: not a tournament and `teamSize > 2`), `minPlayersToStart` becomes `2N − 1`: `startNewAutomaticGame` puts `min(present, 2N)` players on court (one team with N − 1), `EmptyStateCard` unlocks start/next round, and `ManualSetupScreen` accepts a one-player difference (reports the larger team as `teamSize`). Next rounds already fill teams from the queue and keep a team short when the queue runs out. During a match, `movePlayerToOtherTeam` (offered in `SubstitutionDialog` as "Só mudar para o Time X") moves a player from the larger team to the smaller one, never opening a gap bigger than 1. Elo stays average-based (no handicap). Synced to Auxiliar/Spectator through `setGroupMeta` → `GroupVisibility.allowShortTeam`.
- **Match format in rotating groups (`GroupConfig.matchFormat`, BO1 default)** — chosen in the team-size onboarding step (`MatchFormatSelector`) and in `GroupConfigDialog`; synced via `setGroupMeta` → `GroupVisibility.matchFormat`. `GroupConfig.usesSets` = not a tournament + scoreboard on + BO3/BO5. Then the victory button reads "VENCEU O SET" and calls `VoleiViewModel.closeSetOrFinish`: the leading team closes the set (`_currentSetScores`, persisted in `GameStateSnapshot.setScores` and `LiveGameState.setScores`), the score resets, and `finishGame` runs only when a team reaches `setsToWin`, recording sets in `teamAScore/teamBScore` plus `setScores`/`matchFormat` in `MatchHistory`. `MatchSetsStrip` shows the sets above the team cards.
- **Free plan limits (`util/FreePlanLimits`, DB v22)** — without Premium: up to 3 own RECREATIONAL/FIXED_POSITIONS groups and 1 own tournament *in progress* (a finished tournament doesn't count; groups followed via code don't count). The limit only blocks *creating* a group (`VoleiViewModel.createGroup` → `groupLimitPaywall` → `GroupLimitPaywallDialog`); existing groups are never touched. With Premium, a group created at the limit gets `GroupConfig.premiumOnly`. When Premium ends, `evaluatePlanLocks` starts a 14-day grace (`plan_lapse_date` pref, `PlanGraceBanner`), then sets `lockedByPlan` on the extra groups — the person picks which stay active (`ChoosePlanGroupsDialog`, `plan_keep_active` pref), default = the premiumOnly ones. A locked group shows `LockedGroupCard` instead of the game (history and backup export still work); nothing is deleted. Renewing Premium unlocks everything. `PlanTermsNote` explains this on the Premium screen.
- **Free trial and Premium moments** — `BillingManager` reads each offer's pricing phases: the shown price is the *recurring* (last) phase and a free phase becomes `SubscriptionOffer.freeTrialDays` (`isoPeriodDays`). `findSubscriptionOffer` prefers the trial offer (Play only returns it to eligible users); `freeTrialDays` drives "Testar 7 dias grátis" in `GroupLimitPaywallDialog`, `PremiumMomentDialog` and `FreeTrialHighlight` (Premium screen). Trial offers are configured in the Play Console, not in code. `VoleiViewModel.premiumMoment` (`PremiumMoment`): `LIVE_AFTER_MATCHES` after the 3rd match of the day in an own, non-synced rotating group (at most once every 30 days, `offer_live_last` pref) and `TOURNAMENT_FINISHED` once per finished tournament (`offer_tournament_done` pref); never for Premium users.
- **Lifetime supporter ("Apoiador vitalício", phase 4)** — one-time in-app product `BillingProductIds.LIFETIME` (`premium_lifetime`, created in the Play Console as a one-time product, not a subscription). `BillingManager` queries it as `INAPP` next to the subscriptions, exposes it as a `SubscriptionOffer` (`basePlanId = BASE_PLAN_LIFETIME`, no period/trial) and merges SUBS + INAPP purchases into `activeProductIds`. It grants `hasPremiumAccess` and `CloudPlanTier.SINGLE` forever (an active MULTI subscription wins while it lasts); `VoleiViewModel.isLifetimeSupporter`, `hasActiveSubscription`, `lifetimeOffer`, `purchaseLifetime` (same login + verified e-mail gating). Backend (`volei_manager_backend`): `linkPurchaseToken` validates it with `purchases.products.get` and stores `users/{uid}.lifetimeEntitlement` (never touched by subscription RTDNs); `effectiveTier`/`maxSyncedGroupsForUser` combine it with `activeEntitlement`; refunds (`voidedPurchaseNotification`) set `revokedAt` and deactivate excess cloud groups. Premium screen: `LifetimeOptionRow` under the plans, with a "cancel your subscription" warning for current subscribers.
- **Premium extras (phase 3)** — *Elo evolution*: tapping a player in History → Jogadores (for Spectators only when the organizer shares Elo) opens `PlayerEloEvolutionSheet` (`ui/components/EloEvolutionUi.kt`, data from `util/EloEvolution.forPlayer`: one point per match, local logs by `playerId`, cloud logs by name; period toggle Recente (last `RECENT_DAYS` = 30 days, at least `RECENT_MIN_MATCHES` = 10 matches; default) / Tudo via `EloEvolution.recent(todayIso)`; the dashed line is the player's average in the period and "Variação" = selected point − that average (`changeFromAverage`); absolute values keep the cross-player comparison; above `MAX_CHART_POINTS` = 200 matches `EloEvolution.chart()` draws one point per game day, then per week (Mon–Sun) or month — Elo at the end of the group, a light band for its min–max, and the header shows dates instead of match numbers; the x axis always shows dates); unlocked for Premium users and for followers of a synced group, otherwise a faded sample + CTA (`paywall_shown` source `elo_evolution`). *Tournament team color*: `TournamentTeam.colorName` (DB v23, `TeamAccentColor` name, null = side default), set via `TournamentManager.updateTeamColor` from `SingleTeamColorPicker` in `TournamentTeamEditSheet` (Premium; source `team_color`), synced as `RemoteTournamentTeam.color`; `resolveTournamentTeamColors` picks the match card colors and never lets both sides share one. *Champion image*: "Compartilhar campeão" on `ChampionCard` renders `ChampionShareContent` (`ui/tournament/ChampionShareImage.kt`) via `captureComposableAsPng` and shares it with `VoleiViewModel.shareImage`; free for everyone (it spreads the app), Premium only drops the "Feito com o Voleizin" footer (`showFooter`).
- **Tournament match screen** reuses the rotating-game pieces: `ActiveTeamCard` (with `showStreak = false`, `showAvgElo = false`, `winLabel`), `VsSwapButton`, `BigScoreboardToggleButton` and `BigScoreboardScreen` (all `internal` in `GameScreen.kt`), with the same mirrored cards (top card players-first).
- **Wizard progress** — `ui/components/WizardProgress` ("Etapa X de N" + thin bar) is shown in the group onboarding of every type (`GroupOnboardingProgress` in `GameScreen.kt`; the balancing step only counts when `supportsBalancingMode`) and in the tournament setup wizard.
- **Position badges** — `PositionUi.kt`'s `PlayerPositionBadges` renders both preferred and secondary position badges side by side (secondary with less emphasis); shown wherever a player's name appears in `FIXED_POSITIONS` groups (main screen, waiting list, manual setup, history), replacing the priority star which is `RECREATIONAL`-only. In the active game, `AssignedPositionBadge` borders indicate fit: no border = assigned to preferred position, dashed = secondary, solid 1dp = neither/no positions registered (wildcard); explained via a single unified long-press tooltip per row.

---

## Database Migrations

DB version is currently **24** (`shared/src/commonMain/.../data/AppDatabase.kt`, Room KMP). `exportSchema = false`.  
When adding columns, add a `Migration(old, new)` object overriding `migrate(connection: SQLiteConnection)`
(use `connection.execSQL` / `prepare`+`step`, never `SupportSQLiteDatabase`) and add it to `ALL_MIGRATIONS`.
In tests, run a migration on a legacy `SupportSQLiteDatabase` via the `asConnection()` helper in `MigrationTestSchemas.kt`.  
`fallbackToDestructiveMigration()` is enabled as a safety net — avoid relying on it for release.  
Each migration should have a matching `MigrationXToYTest.kt` in `app/src/test/.../data/`, following
the existing pattern: build up to the previous version via the real migration chain (starting from
`createVersion6Database` in `MigrationTestSchemas.kt`), apply the new migration, then open with Room
at the new version to catch schema mismatches.

**Stable public IDs (`publicId`)**: `Player` and `GroupConfig` each have a `publicId: String` field
(UUID v4, generated once via `kotlin.uuid.Uuid.random().toString()` as the constructor default,
backed by a unique index). This is separate from the local PK (`Player.id` autoGenerate int,
`GroupConfig.groupName` — a user-editable string) and exists specifically to prepare for a future
cloud-sync feature (e.g. "live" group tracking) that needs an identity stable across renames,
re-imports, and device changes. When adding new "anchor" entities that a future backend might need
to reference directly, follow the same convention rather than relying on the local PK.

---

## Theme & Colors

- `AppTheme` supports dynamic color (Android 12+), plus custom light/dark/contrast schemes.
- Team B cards use `LocalExtendedColors.current.anotherPrime` (a custom `ColorFamily` provided via `CompositionLocalProvider`). Always use this instead of hardcoding for Team B color.
- History share bitmap rendering disables dynamic color (`dynamicColor = false`) to guarantee brand colors.

---

## Preferences

User settings are persisted in `SharedPreferences("volei")` directly from the ViewModel (no DataStore):

| Key | Type | Default |
|-----|------|---------|
| `theme` | String (`ThemeMode` enum name) | `SYSTEM` |
| `show_elo` | Boolean | false |
| `show_toll` | Boolean | false |
| `is_supporter` | Boolean | false |
| `team_color` | String (`TeamColorTheme` enum name) | `DEFAULT` |
| `telemetry_enabled` | Boolean | false |

---

## Telemetry (opt-in, Firebase Analytics + Crashlytics)

The app ships an **optional, anonymous** telemetry feature (`util/TelemetryManager.kt`), matching the
promise in `PRIVACY_POLICY.md` section 2: it is off by default and only turns on after the user
explicitly consents (`TelemetryConsentDialog`, shown once on first run, reachable again from the nav
drawer menu — same `Switch` pattern as `show_elo`/`show_toll`).

- **Gating**: `AndroidManifest.xml` sets `firebase_analytics_collection_enabled` /
  `firebase_crashlytics_collection_enabled` to `false` by default. `TelemetryManager.applyConsent`
  is the only place that flips Firebase collection on/off at runtime, driven by the
  `telemetry_enabled` SharedPreferences flag (loaded/persisted in `VoleiViewModel` exactly like the
  other prefs above). Revoking consent also calls `resetAnalyticsData()`.
- **No PII, ever**: every logging method on `TelemetryManager` is typed (no free-form
  `logEvent("string", bundle)` calls elsewhere in the codebase) and only accepts enums/counts
  (e.g. `groupType`, `teamSize`, `csvType`) — never player names, group names, or match content.
  When adding a new business event, add a new typed method to `TelemetryManager` instead of calling
  Firebase directly from the ViewModel.
- **Missing `google-services.json`**: the Firebase Gradle plugins (`google-services`,
  `firebase-crashlytics`) are only applied in `app/build.gradle.kts` when that file exists locally
  (same conditional pattern as `keystore.properties`/`signingConfigs`). The Firebase Gradle BoM +
  library dependencies are always included, and `TelemetryManager` wraps every Firebase access in a
  try/catch so the app builds and runs normally without a configured Firebase project — telemetry
  is just a safe no-op in that case (see `TelemetryManagerTest.kt`).
- Currently instrumented events: `group_created`, `match_finished`, `teams_rebalanced`,
  `streak_break_rebalance`, `backup_exported`/`backup_imported`, `csv_exported`/`csv_imported`,
  the Premium funnel `paywall_shown` (`source`: group_limit, live_moment, tournament_moment, premium_screen, elo_evolution, team_color) →
  `purchase_started` (`plan_tier`: SINGLE/MULTI/LIFETIME, `is_annual`, `with_trial`) → `premium_purchased` (only for new purchases, `AcknowledgedPurchase.isNew`), plus
  `Crashlytics.recordException` on import/export failures.

---

## Build & Run

- **Build system**: Gradle KTS + Version Catalog at `gradle/libs.versions.toml`
- **Shared module tests**: `.\gradlew.bat :shared:testAndroidHostTest` (commonTest on the JVM). iOS
  targets (`iosArm64`, `iosSimulatorArm64`) only compile on macOS; they are skipped on Windows and
  checked by `.github/workflows/ios.yml` (`:shared:iosSimulatorArm64Test`).
- **Annotation processing**: KSP (not kapt) — Room compiler is `ksp(libs.androidx.room.compiler)`
- **Run**: Open in Android Studio → Sync Gradle → Run on emulator or device (Android 7.0+)
- **No CI scripts** or test commands beyond the default `./gradlew test` / `./gradlew connectedAndroidTest`
- **Release signing**: `app/build.gradle.kts` wires a `release` `signingConfig` from a local, git-ignored
  `keystore.properties` (template at `keystore.properties.template`). Copy the template, point it at the
  **one** release keystore that has always been used for this app, and never regenerate/replace that
  keystore — signing a release with a different key than the previous one makes the update
  uninstallable for existing users (Play rejects/`INSTALL_FAILED_UPDATE_INCOMPATIBLE`s the mismatched
  APK, forcing them to uninstall first). Prefer `./gradlew bundleRelease` (uses this fixed config)
  over Android Studio's "Generate Signed Bundle" wizard, which encourages re-picking a keystore file
  by hand each time.

---

## Patterns to Follow

- All DB writes go through `VoleiRepository`; never access `VoleiDao` directly from the UI layer.
- Launch coroutines from `viewModelScope`; use `Dispatchers.IO` for DB/file operations.
- Dialog visibility is managed by local `var show* by remember { mutableStateOf(false) }` in `VoleiManagerApp`.
- Export/import uses `FileProvider` (`${context.packageName}.fileprovider`) — see `AndroidManifest.xml` for the provider declaration.
- CSV parsing uses the custom `smartSplit()` function (handles quoted commas); don't use `.split(",")` on raw CSV lines.
- Platform services are injected into `VoleiViewModel` as interfaces from `shared/.../platform/` (`PreferencesStore`, `Telemetry`, `FileService`/`FileRef`, `AppLog`), with Android defaults (`SharedPreferencesStore`, `FirebaseTelemetry`, `AndroidFileService`) so the factory/tests are unchanged. Don't call `getSharedPreferences`, `TelemetryManager`, `android.util.Log`, `Intent`/`FileProvider` or `Uri` from the ViewModel; add a method to the interface instead. Also injected: `DeviceInfo`, `GoogleSignInService`, `PurchaseLauncher` (takes a `PlatformHost`, e.g. `AndroidPlatformHost(context)`) and `onPlatformInit`. History-image capture (`View`/`Bitmap`) lives in the UI layer (`ui/HistoryImageExport.kt`) and hands PNG bytes to `VoleiViewModel.shareHistoryImage`. Still pending: `Context`/`getString(R.string?)` (resources-migration) and the Firebase/Billing singletons (`AuthManager`, `CloudSyncManager`, `BillingManager`, phase 3).
- Strings and drawables live in shared/src/commonMain/composeResources/ (alues, alues-es, alues-pt-rBR, drawable), accessed via Res.string.* / Res.drawable.* (import com.bismarck.voleimanager.app.resources.*, org.jetbrains.compose.resources.stringResource/painterResource/vectorResource). Only pp_name, google_web_client_id, launcher icons and xml/ stay in :app/res (Manifest). Outside composables use StringProvider (AppStrings; the ViewModel takes it as strings) - never context.getString. Strings use only %1$s/%1$d, \n and plain quotes (no \'). Robolectric tests can't load Compose resources: pass strings = KeyStringProvider.
- VoleiViewModel lives in shared/commonMain (plain ViewModel, no Android imports; check with .\gradlew.bat :shared:compileCommonMainKotlinMetadata, which catches JVM-only APIs the Android compile accepts). It receives every service via constructor with no defaults: AuthService/CloudSyncService/CloudFunctionsService/LivePresenceService/BillingService (Firebase/Play objects on Android, Unavailable* no-ops elsewhere), SpreadsheetCodec, StringProvider, etc. On Android build it with createVoleiViewModel(application, repository) (ui/viewmodel/VoleiViewModelFactory.kt); tests use createVoleiViewModel(app, repo, KeyStringProvider). Use ioDispatcher instead of Dispatchers.IO.
- Dates/times go through `AppDateTime` (`shared/.../util/AppDateTime.kt`, kotlinx-datetime, local time zone) — never `SimpleDateFormat`/`Date`/`Calendar`/`System.currentTimeMillis()` in code meant to be multiplatform. Persisted formats are fixed: `yyyy-MM-dd` (`PlayerEloLog.date`, `tollDate`) and `dd/MM/yyyy HH:mm` (`MatchHistory.date`).
- JSON (backup `.vlz`, saved game state, undo snapshot) uses kotlinx-serialization via `AppJson` (`shared/.../util/AppJson.kt`), never Gson. Its config (`encodeDefaults=true`, `explicitNulls=false`, `ignoreUnknownKeys`) keeps the format compatible with the legacy Gson output — covered by `AppJsonCompatibilityTest`. From `:app`, always pass `X.serializer()` explicitly (the serialization plugin is only applied in `:shared`).
- `CreateGroupDialog` asks for **name + group type**; the balancing mode is chosen later, in the onboarding flow (`ONBOARDING_STEP_GROUP_TYPE` → `ONBOARDING_STEP_BALANCING_MODE` → team size → ...).
- `GroupConfigDialog` field order is: group type → balancing mode → players per team → victory limit → min one priority (**only when the type supports priority**) → scoreboard. Destructive type changes (team size clamp or match in progress) require an explicit confirmation and cancel the running match.
- All screens/dialogs/theme live in shared/commonMain (ui/**, same packages); :app only keeps MainActivity, the ViewModel factory and Android helpers. UI code must not use Context, LocalConfiguration, Toast, Intent, BackHandler, java.util.Locale/NumberFormat or ndroid.graphics.Bitmap: use LocalPlatformActions.current (openUrl, shareText, showToast, requestReview, openStoreListing, setLandscapeLocked, loadAvatarForEditing, captureComposableAsPng; Android impl AndroidPlatformActions in :app, provided in MainActivity), 
ememberIsLandscape()/
ememberScreenWidthDp(), PlatformBackHandler, 
ememberDocumentPicker/
ememberImagePicker, ormatDecimal/ormatInteger/ormatCurrency/currentLanguage() and ImageBitmap (avatar/QR helpers are expect in util/AvatarImage.kt). supportsCloud/supportsBilling flags exist on PlatformActions but the UI is not gated by them yet (ios-app-shell). iOS actuals are stubs until ios-actuals.
- iOS: shared/src/iosMain holds the actuals (IosServices.kt, IosPlatformActions.kt, PlatformUi.ios.kt, AvatarImage.ios.kt) and MainViewController.kt (builds the ViewModel with Unavailable* cloud services; cloud/billing are off in the 1st iOS release). The Xcode project is generated from iosApp/project.yml with XcodeGen (not versioned); CI .github/workflows/ios.yml builds it on macos-latest. iosMain cannot be compiled on Windows, so changes there are only validated by CI. Not implemented on iOS yet: .xlsx codec, QR code, history image capture (captureComposableAsPng), landscape lock.
- Position labels/badges live in `ui/components/PositionUi.kt` (`positionLabel`, `positionShortLabel`, `PositionBadge`, `TeamCompositionIndicator`) — reuse them instead of formatting enum names inline.
