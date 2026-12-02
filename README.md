# CardWise India

Offline Android app (Kotlin + Jetpack Compose) that tells you which Indian credit card to use for a spend,
ranks cards by value, fees and salary bracket, and measures how well your own wallet covers your spending.

## Tabs (5)
- **Best card**: pick a category and amount. Ranks your cards first, then the best cards you do not own.
- **Compare**: pick any two cards. Cards spring in side by side with a small static VS badge; rows show winners on your own spends, fees, income and categories.
- **Guide**: all cards, filter by salary bracket, type, lifetime free; sort by net yearly value, fee or ease of approval.
- **My cards**: tick the cards you hold. Reach tab shows coverage score, best card per category, gaps, and cards worth adding.
- **Profile**: monthly income and typical spends that drive the rankings.

## Build
1. Install Android Studio (Koala or newer) and open this folder.
2. Let Gradle sync, then press Run, or use Build > Build APK(s).

## Updating card data
All 363 cards live in `app/src/main/assets/cards.json` (parsed by `CardData.kt`). Add a card by adding one JSON object.
Fields: `q` is `detailed` or `headline` (headline = approximate, shown with a warning), `tone` picks the card colour. Rates are percentages of spend
(reward points converted to approximate rupee value); `cap` is the monthly rupee cap; cards sharing a `pool` share one cap.
Data is compiled as of October 2026. Banks change terms often, so verify with the issuer.


Card faces are drawn in code from each card's tone colour. No bank artwork or logos are bundled.

## Data sources
Card names, banks and fees come from cardinsider.com (every issuer page) and paisabazaar.com (bank pages), October 2026. 20 cards have hand-checked reward rules; the rest are marked "Approximate" in the app: reward values are converted from headline points, and caps, fee-waiver spends and income limits are estimates. Discontinued and business/corporate cards were left out. Citibank was left out because its cards moved to Axis.

## Build the APK on GitHub (no Android Studio needed)
The "Build APK" workflow runs on every push (or manually from the Actions tab).
- On success the APK is published to the **apk-build** branch as `CardWise.apk` and attached to the run as the **CardWise-apk** artifact. Open `CardWise.apk` on the apk-build branch, choose Download raw file, copy it to your phone and install it (allow installs from unknown sources when asked).
- Builds use a fixed debug key (`app/cardwise.keystore`) and a rising version number, so each new APK installs over the previous one without uninstalling. Your wallet and spends are kept.
- If a build fails, the error log is pushed to the **build-log** branch.
- With Android Studio instead: open the folder, let Gradle sync, then Build, Build APK(s).
