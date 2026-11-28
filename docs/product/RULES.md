# Business Rules and Algorithms

This document maps product rules to user pains and expected outcomes.

## Rule Matrix

| Feature / Rule | Current Behavior | User Pain Addressed |
| --- | --- | --- |
| **Automatic team balancing** | Builds teams trying to keep competitive parity using Elo averages and priority distribution. | "Clique" teams and repeated mismatch complaints. |
| **Priority flag (`isPriority`)** | Guarantees at least one priority player per team (when available). | Unbalanced role/attribute distribution (setters, gender balance, etc.). |
| **Late-arrival toll (`dailyToll`)** | If a player arrives after the first match, a daily toll is applied as the average number of matches already played that day. | Perception that late arrivals "cut the line" for court time. |
| **Victory streak limit** | Configurable integer from 2 to 7 (default often 3; 2 and 3 commonly used). | Same team dominating the court for too long. |
| **Streak handling: Rebalance mode** | When streak limit is hit, winning team is split for the next round. | Long winning runs with little team turnover. |
| **Streak handling: Rest mode** | When streak limit is hit and there are at least two full teams in queue, winners can rest one round and waiting teams enter. | Queue frustration when many players are waiting. |
| **Queue fairness** | Entry/stay logic favors players with fewer matches played. | "I barely played today" complaints. |
| **Scoreboard (optional usage)** | Match score can be tracked in-app but is not mandatory. | Groups that want flexible formality (casual vs. tracked sessions). |
| **Onboarding flow for new groups** | Configuration is emphasized before starting game flow, with a "Step X of N" indicator. | Early-session misconfiguration and rushed starts. |
| **Match format** | Single set (default), best of 3 or best of 5, chosen in onboarding or group rules. In sets mode the victory button closes the set and the match ends when a team reaches the needed sets; requires the scoreboard. | Groups that play longer matches in sets without tracking them on paper. |
| **Short-handed team** | Optional (group rules, off by default): with 2N − 1 players present a game starts with one team of N and one of N − 1; manual setup accepts a one-player difference. | Days with an odd number of people, without a fake player or leaving someone out. |
| **Tournaments** | Named teams drawn by Elo (with manual adjustment), in knockout, round robin or groups + knockout; single-set, best-of-3 or best-of-5 games; FIVB standings. | Running the group's tournaments without spreadsheets or paper. |

## Privacy and Social Safety Notes

- Ranking/stat sharing should be treated as opt-in social behavior.
- Group comfort may vary; avoid broadcasting individual performance without explicit agreement.
- Product communication should position Elo as a balancing aid, not as public judgment.

## Product Constraints (Current Scope)

- No external scoreboard integration yet.
- Focus is recreational groups and amateur tournaments, not official tournament operations (no scoresheets, referees or external registration).
- Team and queue behavior are group-configurable but still centered on fairness and flow.
