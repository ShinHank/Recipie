<div align="center">

<img src="docs/assets/recipie-icon-idle.gif" width="150" />

<br />

<img src="docs/assets/recipie-wordmark-idle-dark.gif" alt="recipie" width="600" />

### *Open the fridge. Tell it what you've got. Dinner happens.*

**An Android app that turns the random things in your pantry into real recipes, then lets you save them, shop for what's missing, and share them with a community of cooks.**

![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-D93A1C?style=for-the-badge&logo=kotlin&logoColor=white)
![Gemini](https://img.shields.io/badge/Gemini-via_Firebase_AI_Logic-FFC83D?style=for-the-badge&logoColor=1E1A17)
![Firebase](https://img.shields.io/badge/Firebase-Auth_%2B_Firestore-1E1A17?style=for-the-badge&logo=firebase&logoColor=FFC83D)
![Platform](https://img.shields.io/badge/Platform-Android-1F9D55?style=for-the-badge&logo=android&logoColor=white)

</div>

---

## 🥘 The Idea

It's 7 PM. You have two eggs, half an onion, some rice, and a bottle of soy sauce. Every recipe site wants you to go shopping first.

**Recipie flips that.** Add what you *actually have* to your pantry, flick on the ingredients you want to use tonight, pick a mood, and the app asks Gemini for recipes built around your stuff. If something is missing, one tap puts it on your shopping list.

---

## 📱 Take a Look

Recipie has four main pages, all one tap away from the bottom bar. Each page has its own color, so you always know where you are.

<table>
  <tr>
    <td align="center" valign="top" width="25%">
      <b>🏠 Home</b><br />
      <sub>Your pantry. Add what's in the fridge, switch ingredients on for tonight, then tap <i>Find recipes</i> or <i>Cook a specific dish</i>.</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <b>🌍 Community</b><br />
      <sub>Recipes and cookbooks shared by other cooks. Sort by newest or most saved, and save the ones you like.</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <b>🔖 Saved</b><br />
      <sub>Your recipes and cookbooks, all in one place. Search, filter, share, or edit any of them.</sub>
    </td>
    <td align="center" valign="top" width="25%">
      <b>🛒 Shopping</b><br />
      <sub>Missing ingredients land here, labeled with the recipe they're for. Tick them off as you buy.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top">
      <img src="docs/screenshots/home.jpg" alt="Home page showing the pantry and the Find recipes button" width="100%" />
    </td>
    <td align="center" valign="top">
      <img src="docs/screenshots/community.jpg" alt="Community page showing shared recipes" width="100%" />
    </td>
    <td align="center" valign="top">
      <img src="docs/screenshots/saved.jpg" alt="Saved page showing saved recipes" width="100%" />
    </td>
    <td align="center" valign="top">
      <img src="docs/screenshots/shopping.jpg" alt="Shopping page showing a list of ingredients to buy" width="100%" />
    </td>
  </tr>
</table>

---

## 🔍 Features in Action

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <b>💡 Ideas for tonight</b><br />
      <sub>Gemini builds recipes around what you have. The top pick shows how many of your ingredients it uses, and <i>Generate more</i> brings fresh ideas.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <b>✏️ Edit or write your own</b><br />
      <sub>Tweak a saved recipe or create one from scratch: title, time, difficulty, cuisine, and ingredients.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <b>📚 Cookbooks</b><br />
      <sub>Group your saved recipes into cookbooks, like playlists for dinner. Share a whole cookbook with the community.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top">
      <img src="docs/screenshots/ideas-for-tonight.jpg" alt="Ideas for tonight screen with a top pick recipe" width="100%" />
    </td>
    <td align="center" valign="top">
      <img src="docs/screenshots/edit-recipe.jpg" alt="Edit recipe screen" width="100%" />
    </td>
    <td align="center" valign="top">
      <img src="docs/screenshots/create-cookbook.jpg" alt="Create cookbook dialog" width="100%" />
    </td>
  </tr>
</table>

> 🚫 **Heads up on the Home page:** ingredients you've marked as dietary restrictions (like the squid above) show a no-entry icon and are kept out of every recipe.
---

## ✨ Everything You Can Do

| | Feature | What it does |
|---|---|---|
| 🧺 | **Smart Pantry** | Keep a permanent pantry. Switch ingredients on or off per cook, search them, select all or none, and drag to reorder. |
| 🍳 | **Cook from what you have** | Gemini generates recipes from your active ingredients. Each batch comes back in a single request, with a different "angle" per recipe (quick weeknight, one-pot, cozy soup, a creative twist, and more). |
| 🎯 | **Cook a specific dish** | Craving something particular? Name the dish and get an authentic version. This ignores your pantry and lists everything the dish needs. |
| 🎛️ | **Tune the vibe** | Filter by **cuisine** (plus your own custom ones), **difficulty**, **max cooking time**, **max number of ingredients**, and **flavour profile** (sweet, salty, sour, bitter, umami, spicy, or your own). |
| 🚫 | **Dietary guardrails** | Mark restrictions like pork, peanuts, dairy, gluten, or shellfish. They go into the prompt as strict rules, and a second check on the device drops any recipe that still contains a restricted ingredient. |
| 🔖 | **Saved recipes and cookbooks** | Save your favourites and group them into your own cookbooks, like playlists for dinner. Create your own recipes or edit saved ones in the built-in editor. |
| 🛒 | **Shopping cart** | Missing ingredients go on a shopping list with cleaned-up names ("2 tbsp finely chopped fresh ginger" becomes "Ginger"). Tick items off as you buy them. |
| 🌍 | **Community feed** | Publish recipes and whole cookbooks, browse what others cooked, sort by newest or most saved, and save the good ones. Unshare any time. |
| 👤 | **Accounts** | Browse anonymously right away, then upgrade to email or **Google sign-in** without losing your data. |

---

## 🧠 Under the Hood

Recipie is built around a few decisions that keep it fast, cheap, and friendly.

**🔐 No API key in the app.**
Gemini is called through **Firebase AI Logic**. The key lives in your Firebase project, and the app authenticates with `google-services.json` and App Check. Nothing secret ships in the APK.

**📦 One request, many recipes.**
The free tier counts *requests*, not recipes, so each batch returns several recipes in one call (`RECIPES_PER_REQUEST`). That stretches your daily quota.

**🚦 Failures are explained.**
Errors are sorted into `DAILY_QUOTA`, `RATE_LIMITED`, `API_KEY`, `NETWORK`, `OVERLOADED`, `BAD_RESPONSE` and `OTHER`, so the UI can say something useful instead of dumping raw API text. Per-minute limits are waited out automatically (up to 30 seconds). Daily limits are **never** retried, because that would only burn quota. A daily block is remembered on the device.

**💾 Reopening the app costs nothing.**
The last generated batch is stored alongside a signature of the inputs that made it, so you get your recipes back without another request.

**🧹 Strict output.**
The model is asked for JSON only (`responseMimeType = application/json`). The response is parsed defensively, and cuisines are resolved against a known list, so an invented or misspelled cuisine becomes `Any` and the filters stay clean.

**📱 Offline-first storage.**
Pantry, saved recipes, cookbooks, cart, and preferences live on the device in `SharedPreferences` with JSON. There are no extra dependencies.

**☁️ Community on Firestore.**
Shared recipes and cookbooks are stored in `shared_recipes` and `shared_cookbooks`. Document IDs are deterministic, so sharing the same recipe twice can't create duplicates. Queries sort on a single field, so no composite index is needed, and the filters (cuisine, difficulty, time, search) run on the device. Each device bumps a recipe's "saves" counter at most once.

---

## 🗺️ Project Map

```
src/main/java/com/example/recipie/
├── MainActivity.kt      ← app shell, navigation stack, all top-level state
├── HomeScreen.kt        ← pantry, filters, cuisines, tastes, restrictions
├── ResultsScreen.kt     ← generated recipe cards
├── SavedScreen.kt       ← saved recipes and cookbooks
├── CartScreen.kt        ← shopping list
├── CommunityScreen.kt   ← community feed and your shared posts
├── AccountScreen.kt     ← sign in, register, username, sign out
├── RecipeEditor.kt      ← create or edit your own recipes
├── RecipeAI.kt          ← Gemini prompts, retries, error classification, parsing
├── Community.kt         ← Firebase Auth and Firestore repository
├── GoogleAuth.kt        ← Google account picker (Credential Manager)
├── Store.kt             ← on-device persistence
├── Models.kt            ← Recipe, Cookbook, PantryItem, helpers
├── Components.kt, Ui.kt, Icons.kt, Colors.kt, ui/theme/   ← design system
└── res/                 ← launcher icons, wordmarks (cream, tomato, dark)

docs/
├── assets/              ← animated logo and wordmark (README)
└── screenshots/         ← app screenshots (README)
```

**Navigation:** Home → Results · Saved · Cart · Community · Account

---

## 🎨 The Look

A warm, kitchen-counter palette with chunky type.

| | Name | Hex |
|---|---|---|
| 🍅 | Tomato | `#D93A1C` |
| 🌼 | Mustard | `#FFC83D` |
| 🌿 | Mint | `#BFE3CB` |
| 🍑 | Peach | `#FFC2B0` |
| 🥛 | Cream | `#FFF3E6` |
| 🖤 | Ink | `#1E1A17` |

Dynamic color is turned off on purpose, so Recipie looks like Recipie on every phone.

---

## 🚀 Getting Started

> This archive contains the app's `src/` folder. Drop it into an Android Studio project (package `com.example.recipie`) that has the Compose, Firebase, and Credential Manager dependencies set up.

1. **Create a Firebase project** and register the Android app (`com.example.recipie`).
2. **Enable** Firebase AI Logic (Gemini Developer API), Authentication (Anonymous, Email/Password, and Google), and Cloud Firestore.
3. **Add your SHA-1** fingerprint to the Firebase app. Google sign-in needs it.
4. **Download `google-services.json`** into your `app/` module. It also generates the `default_web_client_id` that Google sign-in reads.
5. **Set Firestore rules** so users can write only their own posts. Non-owners should be allowed only to increment `saves` by one.
6. **Run it** on a device or emulator with internet access.

If you switch Firebase projects, bump `AI_BLOCK_ID` in `MainActivity.kt` to clear any remembered quota block.

---

## 🧂 A Few Kitchen Rules

- The prompts ask for **no rare ingredients** and **no dishes that need professional handling** (nothing that could be poisonous if prepared wrong).
- Steps stay short, with **times and heat levels** that add up to the total cooking time.
- Recipes you saved from the community **can't be re-shared**, so credit stays with the original cook.

---

<div align="center">

### Made with 🍅 and a nearly empty fridge.

*Cook what you have. Share what you love.*

</div>
