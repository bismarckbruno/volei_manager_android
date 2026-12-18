# Volley Manager 🏐

**Volley Manager** is an Android app built with **Jetpack Compose** and **Room Database** to manage recreational volleyball matches, automate team balancing, track player performance (Elo rating), and keep player rotation fair.

## ✨ Features

### 🎮 Match Management
- **Smart Automatic Team Draw**: The app selects players and balances teams as fairly as possible, mixing participants with different skill levels (using Elo rating) and evenly distributing priority players.
- **Fair Rotation**: Smart waiting queue logic to make sure everyone gets play time.
  - **Match-Based Priority**: When deciding who enters the court or who stays after a loss, **the app prioritizes players who have played fewer matches**.
  - **Streak Handling by Mode**: When the streak limit is reached, the app applies the selected balancing mode: in **Rebalance**, winners are split; in **Rest**, winners may rotate out so waiting teams can play ("King of the Court").
- **Manual Setup**: Dedicated screen to manually choose or adjust team composition.
- **Live Scoreboard**: Real-time score tracking during matches.
- **Best-of Sets**: Rotating groups can play single games or best-of-3/best-of-5 matches, set by set.
- **Short-Handed Team**: Optionally start or keep playing with one team one player short when there aren't enough people.

### 📊 Ranking and Stats
- **Elo System**: Dynamic rating calculated after every match based on opponent strength (K=32, initial Elo 1200).
- **Match History**: Full game log with teams, final score, Elo deltas, and team Elo averages.
- **Sharing**: Export match history as an image for social sharing.
- **Elo Evolution (Premium)**: Per-player Elo chart over time, with recent/all-time views; long histories are grouped by day, week, or month.

### 👥 Players and Group Management
- **Multiple Groups**: Create and manage independent groups (e.g., "Tuesday Volleyball", "Beach Volleyball"), each with its own players, history, and settings.
- **Group Types**: **Recreational** (generic priority-based balancing) or **Fixed Positions** (assign each player's preferred/secondary position — Setter, Outside Hitter, Middle Blocker, Opposite, Libero — with an automatic composition engine that fills required slots and warns when a team's composition is incomplete), plus the tournament types below.
- **Player Profile**: Name, Elo, and priority flag (or position, in Fixed Positions groups).
- **Priority Player (`isPriority`)**: Generic balancing flag that can represent setters, gender balance, skill-tier distribution, or any group-defined criterion.
- **Late Arrival Toll (`dailyToll`)**: Players who arrive late receive extra virtual games calculated from the average games played by present players.
- **Backup and Restore**: Export/import complete data (JSON) or specific tables (CSV).

### 🏆 Tournaments
- **Recreational and Pro Tournaments**: Named teams (2 to 14 players), Pro tournaments also using registered positions.
- **Formats**: Knockout bracket (with byes and an optional 3rd-place match), round robin (single or double), or groups followed by a knockout stage; single-day or league calendar.
- **Setup Wizard**: Format, rules (best of 1/3/5, set points), participants, a balanced Elo-based team draw with optional team captains, and a preview before starting.
- **Dashboard**: Matches, bracket, and standings (FIVB 3/2/1/0 points), with set-by-set scoring; every finished match counts toward history and Elo.
- **Champion Image**: Share the champion as an image.

### 🎨 Customization
- **Theme**: Light, Dark, or System.
- **Optional Display**: Toggle Elo and Late Arrival Toll visibility in UI.

### ☁️ Sign-In, Premium Cloud Sync and Live Spectator Sharing
- **Optional Sign-In**: E-mail/password or Google Sign-In (via **Firebase Authentication**); spectators can also join a group anonymously with an invite code, with no account required.
- **Premium Plans**: Monthly or annual subscription (cloud sync for 1 or up to 5 groups, with a free trial when offered by Google Play) or a one-time **Lifetime supporter** purchase (cloud sync for 1 group), all via **Google Play Billing**.
- **Premium Cloud Sync**: Lets an organizer synchronize a group's players, live scoreboard, match history, and Elo logs across devices through **Firebase/Firestore**.
- **Free Plan**: Up to 3 Recreational/Fixed Positions groups and 1 tournament in progress. If Premium ends, there are 14 days to renew; then the extra groups become read-only (history and backup stay available) and nothing is deleted.
- **Live Spectator Sharing**: Organizers can generate a permanent invite/join code so viewers follow the live scoreboard in real time, and optionally the match history and player Elo, without needing a full account.
- **Team Color Customization**: Premium users can personalize each team's colors (and each tournament team's color), either just for themselves or (as the group organizer) for everyone viewing a synced group.
- **LGPD/GDPR-Aware Deletion**: Deleting a synced group or your account also removes the corresponding cloud data (players, live scoreboard, history, Elo logs, invite codes) from our servers.

## 🛠 Tech Stack
- **Language**: Kotlin
- **UI**: Compose Multiplatform (Material Design 3), shared between Android and iOS (`:shared` module)
- **Architecture**: MVVM — all business logic in `VoleiViewModel`; manual DI via `ViewModelFactory` (no Hilt/Dagger)
- **Navigation**: Custom enum-based navigation (`Screen.GAME`, `HISTORY`, `FAQ`, `ABOUT`) with `AnimatedContent`
- **Local Database**: Room (SQLite) with incremental migrations
- **Cloud/Backend**: Firebase Authentication (sign-in), Firestore (cloud sync/live spectator data), Cloud Functions, Google Play Billing (subscriptions and one-time purchases)
- **Async**: Coroutines & Flow (`viewModelScope`, `Dispatchers.IO`)
- **JSON Serialization**: kotlinx-serialization
- **Annotation Processing**: KSP (Kotlin Symbol Processing)

## 🚀 Running the Project
1. Clone the repository:
   ```bash
   git clone https://github.com/bismarckbruno/volei_manager_android.git
   ```
2. Open the project in **Android Studio**.
3. Sync Gradle and run the app on an emulator or physical device (Android 7.0+ / API 24+).
4. Current Play-targeted SDK levels: **compileSdk 37** and **targetSdk 36** (Android 16).
5. **iOS (in progress, offline-only first release)**: the Xcode project is generated with [XcodeGen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen && cd iosApp && xcodegen generate`) and requires macOS + Xcode. Cloud sync, sign-in and subscriptions are not available on iOS yet. CI builds it in `.github/workflows/ios.yml`.

## ⚙️ Group-Level Rules
- **Team Size**: From 2 to 7 players per side (7 = 6 on court + 1 rotating/libero); 2 to 14 in tournaments.
- **Victory Limit**: Max consecutive wins before the app applies the configured streak rule (split in Rebalance mode, rest rotation in Rest mode).
- **Priority Distribution**: Ensures at least one priority player per team in automatic balancing (when available).

## 🔒 Privacy, Telemetry and Premium Sync
This project is distributed under the **GNU General Public License v3.0 (GPL-3.0)**. The core app keeps data local on the device, and no anonymous telemetry is enabled by default.

An optional, anonymous telemetry feature is available, but only with explicit user consent and a clear opt-in flow. If enabled, it is limited to aggregated app-health and usage diagnostics, with no personal identifiers, names, group data, or match history included. Users may revoke consent at any time from the app settings, and telemetry collection stops once consent is withdrawn.

The app also offers an optional premium tier with cloud synchronization for group data (players, live scoreboard, match history, Elo logs), live spectator sharing via invite code, and team color customization, backed by **Firebase/Firestore**, **Firebase Authentication**, and **Google Play Billing** for subscriptions and one-time purchases. Access to these features requires sign-in (or, for spectators, an anonymous join with a code) and, for premium features, an active subscription or a lifetime purchase. Deleting a synced group or account also deletes the corresponding cloud data, in line with LGPD/GDPR data-deletion expectations.

## 🎯 About the Product

**Volley Manager** is an Android app built for recreational volleyball organizers. It automates team balancing (with Elo + priority), manages the waiting queue fairly, and reduces court-side conflicts.

📖 **Product Documentation:**
- [Product Vision and Personas](docs/product/PERSONAS.md)
- [Business Rules and Algorithms](docs/product/RULES.md)
- [Core Usage Scenarios](docs/product/SCENARIOS.md)

## 🤝 Contributing and Feedback
Contributions are welcome! Feel free to open a pull request.

Found an issue or have an idea? Open an [Issue here](https://github.com/bismarckbruno/volei_manager_android/issues/new/choose).

## ⚖️ Legal Documentation
- [Privacy Policy (EN-US)](https://bismarckbruno.github.io/volei_manager_android/PRIVACY_POLICY)
- [Terms of Use (EN-US)](https://bismarckbruno.github.io/volei_manager_android/TERMS_OF_USE)
- [Privacy Policy (PT-BR)](https://bismarckbruno.github.io/volei_manager_android/PRIVACY_POLICY_PT_BR)
- [Terms of Use (PT-BR)](https://bismarckbruno.github.io/volei_manager_android/TERMS_OF_USE_PT_BR)
- [Privacy Policy (ES-419)](https://bismarckbruno.github.io/volei_manager_android/PRIVACY_POLICY_ES_419)
- [Terms of Use (ES-419)](https://bismarckbruno.github.io/volei_manager_android/TERMS_OF_USE_ES_419)
- [GNU GPL v3.0 License](LICENSE)

## ☕ Support the Project

**Volley Manager** is a free independent project. If the app helps you organize better matches and you want to support future development, consider buying me a coffee.

### Ways to support:

* **GitHub Sponsors:** [Support via GitHub](https://github.com/sponsors/bismarckbruno)
* **PIX:** See options below:

<details>
  <summary><b>Click to show PIX QR code and key</b></summary>
  <br>
  <div align="center">
    <img src="apoio/qr_code_pix.png" width="200" alt="PIX QR Code"><br>
    <sub>Scan the QR code above or use the copy-paste code below:</sub>
    <br><br>
    <p><code>00020126650014br.gov.bcb.pix0136d143999e-2f7a-4ce4-84c3-b3b03b41536e0203Pix5204000053039865802BR5925BRUNO_BISMARCK_DA_SILVA_M6006CAXIAS62210517ApoioVoleiManager63044F13</code></p>
  </div>
</details>

---
*Any amount helps keep both coffee and code flowing!* 🏐
