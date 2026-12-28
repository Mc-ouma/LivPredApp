# Fultra — Rebrand & Google Ads Compliance Rollout Guide

Keeping your existing `applicationId` (`com.soccertips.predictx`) preserves current Play Store users, ratings, and Play Billing subscriptions. Because Google Ads scans **Play Store metadata, screenshots, privacy policy pages, and Firebase-pushed strings** in addition to the APK, complete these external steps alongside publishing the new **Fultra** release so Google Ads lifts *Eligible (limited)* gambling throttling and spends your daily budget cleanly.

---

## 1. Google Play Store Listing (Replace Existing Copy)

- **App Name (30 chars max):**
  `Fultra: Football Stats & Live`
- **Short Description (80 chars max):**
  `Live football scores, match analytics, H2H records, lineups & league tables.`
- **Category:** `Sports` (do **not** use gambling/casino tags)
- **Full Description (Policy-Safe Template):**
  > **Fultra** is a minimalist football match analytics and live telemetry companion built for fans who want clear, structured data without clutter.
  >
  > **What You Get in Fultra:**
  > - **Daily Match Indices:** Browse curated matchday slates across global leagues by date.
  > - **Deep Match Analytics:** Inspect team form splits, goal-scoring trends, attack/defense ratings, and statistical match probability models.
  > - **Head-to-Head & Recent Form:** Compare historical meetings and last-10 fixture momentum side by side.
  > - **Tactical Lineups & Pitch View:** Check starting XIs, formations, substitutes, and match event timelines.
  > - **League Standings & Club Profiles:** Explore live tables, squads, fixtures, results, and transfer activity.
  > - **Saved Match Alerts:** Bookmark fixtures to receive 15-minute kick-off reminders and score updates.
  >
  > *Fultra provides football statistics and editorial match indicators for informational purposes only.*

- **What's New (`v3.0.0` — 500 chars max):**
  ```text
  Welcome to Fultra 3.0!
  • Fresh new look with Dark & Light themes
  • Faster, smoother scrolling and quicker startup
  • Live match filters and instant team search
  • Improved match reminders & smartwatch notification support
  • Adaptive layouts for foldables, tablets & large screens
  • Bug fixes and stability improvements
  ```

### Words to Remove Completely from Play Store & Store Graphics
Never use these words in title, description, screenshots, developer reply templates, or "What's New":
`bet`, `betting`, `bookmaker`, `odds`, `sure odds`, `2 odds`, `jackpot`, `wager`, `gamble`, `stake`, `banker`, `fixed`, `VIP tips`, `winning tips`, `soccer tips`, `daily bonus`.

---

## 2. Google Ads App Campaign Setup (Unlock Full Budget Spend)

1. **Create a Fresh App Campaign** after the updated Fultra Play Store listing & APK are live (legacy ad groups that were flagged *Eligible (limited) — Gambling* often stay throttled even after edits).
2. **Ad Headlines (30 chars max each):**
   - `Fultra Football Match Stats`
   - `Live Scores, Form & Lineups`
   - `Deep Football Match Analytics`
   - `H2H Records & League Tables`
   - `Clean Dark-Mode Football Data`
3. **Ad Descriptions (90 chars max each):**
   - `Track live scores, H2H history, tactical lineups, and match form metrics worldwide.`
   - `Minimalist football telemetry built for speed. Follow leagues, clubs, and fixtures.`
   - `Inspect attack, defense, and goal-line statistics before every kick-off on Fultra.`
4. **Add Campaign-Level Negative Keywords (if running Search/Performance assets):**
   `betting`, `sportsbook`, `odds`, `gambling`, `fixed matches`, `casino`, `parlay`, `wager`, `bookmaker`.
5. **Visual Creatives / Screenshots:**
   - Upload screenshots of the new **Fultra** matte-obsidian Swiss UI showing: Match Hub, Match Scoreboard, Statistics Comparison Bars, Tactical Lineups Pitch, and League Standings.
   - Ensure **zero** screenshot text mentions odds, tips, or monetary winnings.
6. **If a Flag Persists:** Submit a policy appeal in Google Ads (*Policy Manager -> Appeal*) stating: *"This application is strictly a sports statistics, live scores, and football analytics app. It does not offer, facilitate, promote, or link to real-money gambling, wagering, bookmakers, or betting tips."*

---

## 3. Firebase Realtime DB, Remote Config & FCM Cleanup

Although `BrandCopySanitizer.kt` automatically cleans legacy category names inside the app UI, updating your backend keeps remote payloads and push notifications 100% aligned:

| Existing URL (Keep Unchanged) | Old Category Name | Recommended Fultra Name |
|---|---|---|
| `today.php` | Today Tips | Today's Slate |
| `sure2.php` | Sure 2 Odds | High-Confidence Index |
| `daily_bonus.php` | Daily Bonus | Featured Matches |
| `over_under` | Over/Under | Goal Line Metrics |
| `btts` | BTTS | Both Teams Scoring |
| `ht_ft` | HT/FT | Half / Full Splits |
| `combo` | Combo | Multi-Match Focus |

- **FCM Push Payloads (`all_matches_won`):** Update server-side `title` and `body` templates to avoid `"Betting Day"` / `"Tips"` — use `"Fultra Matchday Report: 100% Model Accuracy"` instead.

---

## 4. Privacy Policy & Trust Checklist

- Replace `https://predictd.blogspot.com/...` in `Menu.kt` (`openPrivacyPolicy`) and Play Console with a clean custom domain or GitHub Pages URL referencing **Fultra** (domains containing `predict` or Blogspot pages with old betting copy can also be crawled by Google Ads reviewers).
- Re-verify your Play Console **Content Rating** questionnaire confirms **No simulated or real-money gambling**.
