# MyMealTracker

An Android calorie and macro tracker that analyses photos of your food **on the device** with Gemini Nano. Take a picture of your plate, get calories, carbs, protein, fat and a confidence score, and log it against your daily budget. When the AI isn't sure, type what you ate (`100g rice, 150g paneer, 4 eggs`) for an exact result.

No account, no server, no photo ever leaves your phone.

## Features

- **Photo scan:** snap or pick a photo; Gemini Nano estimates the dish, portion, calories and macros.
- **Confidence score:** every result shows how much to trust it (see [How confidence works](#how-confidence-works)).
- **Manual quantities:** enter foods with weights or counts to get exact numbers. Works offline, even without Gemini Nano.
- **Daily budget:** set calorie and macro goals, or let the profile recommend them.
- **Dashboard:** calorie ring with kcal left or over, macro progress bars and the day's meal list with photo thumbnails.
- **Calendar:** a week strip on the home screen and a full month view, with a progress ring on each day and monthly stats (days logged, average kcal, days on budget).
- **Profile:** BMI, BMR and daily energy burn, activity level and goal (lose, maintain or build muscle), with a recommended calorie and macro plan.
- **Modern UI:** Material 3, dark and light themes, adaptive app icon and splash screen.

## How it works

```
Photo ──► Gemini Nano (ML Kit GenAI Prompt API) ──► JSON: dish, serving, kcal, macros, confidence
                                                         │
Typed quantities ──► QuantityParser ──► FoodDb (offline table, 95% confidence)
                                           └─ unknown food ──► Gemini Nano text estimate (capped at 75%)
                                                         │
                                          Review sheet (rename, ½×–2× portion) ──► Meal log
```

### How confidence works

Gemini Nano does not expose a real probability, so the score is a derived estimate:

| Source | Confidence |
| --- | --- |
| Photo scan | 70% the model's own 0–100 self-rating + 30% a consistency check that `4×carbs + 4×protein + 9×fat` roughly matches the stated calories |
| Manual entry, food in the built-in table | 95% |
| Manual entry, food estimated by Gemini Nano | up to 75% |
| Meal with several foods | calorie-weighted average |

Below 60% the review sheet prompts you to enter exact quantities instead. Treat all numbers as estimates.

### Quantity input

Foods are separated by commas, `+`, `and` or new lines.

| You type | Understood as |
| --- | --- |
| `100g rice`, `rice 100 gm`, `100 rice` | 100 g |
| `1.5 kg chicken` | 1,500 g |
| `4 whole eggs`, `2 roti`, `1 banana` | counted pieces using typical weights (egg 50 g, roti 40 g, banana 120 g, …) |
| `1 cup dal`, `1 katori rice`, `2 tbsp ghee` | household measures (cup 200 g, katori 150 g, tbsp 15 g) |

The preview shows how each item was read, e.g. `4 × egg (≈ 200 g)`. Piece weights live in `FoodDb.kt` and are easy to adjust.

## Requirements

- Android Studio with a recent Android SDK (the project compiles against API 37).
- JDK 17.
- **A device that supports Gemini Nano through AICore** for photo scanning. Support is limited to certain phones, and devices with an unlocked bootloader are not supported. The emulator is not supported. See the [ML Kit GenAI Prompt API docs](https://developers.google.com/ml-kit/genai/prompt/android/get-started) for the current list.
- `minSdk` is 26. On phones without Gemini Nano the app still runs and manual quantity entry works; photo buttons are disabled with an explanation.
- The Gemini Nano model is downloaded once on first launch.

## Build and run

```bash
git clone https://github.com/Akash-singh9860/MyMealTracker.git
```

1. Open the folder in Android Studio and let Gradle sync.
2. Connect a supported device (or use manual entry on any device).
3. Run the `app` configuration.

Or from the command line:

```bash
./gradlew :app:assembleDebug
```

## Project structure

```
app/src/main/java/com/app/mycaloriecounter/
├── MainActivity.kt          Tabs, home screen, scan/manual/review sheets, goals dialog
├── Calendar.kt              Greeting header, week strip, day rings, month calendar
├── ProfileScreen.kt         Profile form, body stats and recommended plan
├── CalorieViewModel.kt      UI state, scan and manual-entry flows, date and profile logic
├── NutritionAnalyzer.kt     Gemini Nano prompts, model download, response parsing, confidence
├── FoodDb.kt                Offline food table and quantity parser
├── Profile.kt               Profile model, BMR / maintenance / macro recommendations
├── MealStore.kt             Local storage for goals, profile, meals and thumbnails
└── ui/theme/                Material 3 colours, shapes and typography
```

## Data and privacy

- Photos are analysed on the device by Gemini Nano. Nothing is uploaded.
- Goals, profile and meals are stored locally in the app's private storage (SharedPreferences and app files). Uninstalling the app removes them.
- Meal photos are saved as small thumbnails alongside each entry; deleting a meal deletes its thumbnail.

## Limitations

- Portion size from a single photo is hard for any model. Expect errors on mixed dishes, sauces and hidden ingredients; use manual quantities for accuracy.
- The built-in food table is a compact set of common foods (including many Indian dishes) with approximate cooked values, not laboratory data.
- Gemini Nano has a small context window (around 4,000 tokens), so each photo is analysed on its own.
- Data is not synced or backed up between devices.

## Disclaimer

MyMealTracker gives rough nutrition estimates and general calorie suggestions based on the Mifflin–St Jeor equation. It is not medical or dietary advice. Talk to a qualified professional before making significant changes to your diet.
