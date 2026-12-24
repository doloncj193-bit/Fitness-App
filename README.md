# FitnessApp — Home Screen

Minhaj-er design onujayi banano Android Home screen (Kotlin + Jetpack Compose).

## Android Studio-te run koro

1. Repo clone koro (ba ZIP extract koro).
2. `setup-wrapper.bat` double-click kore run koro (Gradle wrapper jar download hobe — binary file bole repo-te push kora jayni).
3. Android Studio → **Open** → project folder select koro.
4. Gradle sync shesh hote dao (prothombar internet lagbe, dependencies download hobe).
5. Phone USB connect kore ba emulator select kore **Run ▶** press koro.

## Ja ja ache

- Greeting (time onujayi Morning/Afternoon/Evening/Night) + profile photo + notification icon
- Weekly date selector (Sat–Fri, ajker date auto select, tap kore date change kora jay)
- Today's Workout card + Start workout button
- Daily Nutrition: kcal ring + Protein/Carbs/Fat progress + Calculate button
- Next meal list: meal check tap kore complete/incomplete kora jay
- Floating bottom navigation: Home / Workout / Meal / Profile

## Note

- App-er naam ekhon placeholder **FitnessApp**, greeting-e **Rahim** design onujayi rakha ache — pore change kora jabe.
- Workout/meal/profile image design theke crop kore code-e Base64 embed kora ache (`EmbeddedImages.kt`), jate GitHub theke clone korei run hoy; final app-e original image drawable diye replace korte hobe.
- Start workout / Calculate / View plan button ekhon placeholder (click-e kichu hoy na), karon shudhu Home screen develop kora hoyeche.
- Minimum Android 7.0 (API 24), target Android 15 (API 35).
