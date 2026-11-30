package com.example.recipie

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** On-device persistence (SharedPreferences + JSON). No extra dependencies needed. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("recipie_store", Context.MODE_PRIVATE)

    fun loadPantry(): List<PantryItem> = runCatching {
        val arr = JSONArray(prefs.getString("pantry", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            PantryItem(o.getString("name"), o.optBoolean("on", true))
        }
    }.getOrDefault(emptyList())

    fun savePantry(list: List<PantryItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("on", it.on)) }
        prefs.edit().putString("pantry", arr.toString()).apply()
    }

    fun loadCustomCuisines(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("custom_cuisines", "[]"))
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    fun saveCustomCuisines(list: List<String>) {
        prefs.edit().putString("custom_cuisines", JSONArray(list).toString()).apply()
    }

    fun loadSavedRecipes(): List<Recipe> = runCatching {
        val arr = JSONArray(prefs.getString("saved_recipes", "[]"))
        (0 until arr.length()).map { Recipe.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    /** Epoch millis until which the AI is known to be rate limited (daily free quota). 0 = not blocked. */
    fun loadBlockedUntil(keyId: Int): Long =
        if (prefs.getInt("ai_blocked_key", 0) == keyId) prefs.getLong("ai_blocked_until", 0L) else 0L

    /** The block is remembered per API key, so switching keys starts fresh. */
    fun saveBlockedUntil(millis: Long, keyId: Int) {
        prefs.edit().putLong("ai_blocked_until", millis).putInt("ai_blocked_key", keyId).apply()
    }

    /** The last generated batch plus the inputs it was made from, so reopening the app costs no requests. */
    fun loadLastBatch(): Pair<String, List<Recipe>> = runCatching {
        val o = JSONObject(prefs.getString("last_batch", "{}") ?: "{}")
        val arr = o.optJSONArray("recipes") ?: JSONArray()
        o.optString("sig", "") to (0 until arr.length()).map { Recipe.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault("" to emptyList())

    fun saveLastBatch(sig: String, list: List<Recipe>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("last_batch", JSONObject().put("sig", sig).put("recipes", arr).toString()).apply()
    }

    fun saveSavedRecipes(list: List<Recipe>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("saved_recipes", arr.toString()).apply()
    }

    fun loadAuthorName(): String = prefs.getString("author_name", "") ?: ""

    fun saveAuthorName(name: String) {
        prefs.edit().putString("author_name", name).apply()
    }

    /** recipe.key -> Firestore document id, for recipes this device has shared. */
    fun loadShared(): Map<String, String> = runCatching {
        val o = JSONObject(prefs.getString("shared_map", "{}") ?: "{}")
        o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())

    fun saveShared(map: Map<String, String>) {
        prefs.edit().putString("shared_map", JSONObject(map).toString()).apply()
    }

    /** Community recipes whose "saves" counter this device already bumped (once per recipe). */
    fun loadCountedSaves(): Set<String> = prefs.getStringSet("counted_saves", emptySet()) ?: emptySet()

    fun addCountedSave(id: String) {
        prefs.edit().putStringSet("counted_saves", loadCountedSaves() + id).apply()
    }

    /** Keys of saved recipes that came from somebody else's community post (these can't be re-shared). */
    fun loadCommunityKeys(): Set<String> = prefs.getStringSet("community_keys", emptySet())?.toSet() ?: emptySet()

    fun saveCommunityKeys(keys: Set<String>) {
        prefs.edit().putStringSet("community_keys", keys).apply()
    }

    fun loadMaxIngredients(): Int = prefs.getInt("max_ingredients", 6)

    fun saveMaxIngredients(max: Int) {
        prefs.edit().putInt("max_ingredients", max).apply()
    }

    fun loadTastes(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("selected_tastes", "[]"))
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    fun saveTastes(list: List<String>) {
        prefs.edit().putString("selected_tastes", JSONArray(list).toString()).apply()
    }

    fun loadCustomTastes(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString("custom_tastes", "[]"))
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    fun saveCustomTastes(list: List<String>) {
        prefs.edit().putString("custom_tastes", JSONArray(list).toString()).apply()
    }

    fun loadMaxMinutes(): Int? = prefs.getInt("max_minutes", 0).takeIf { it > 0 }

    fun saveMaxMinutes(minutes: Int?) {
        prefs.edit().putInt("max_minutes", minutes ?: 0).apply()
    }

    fun loadDifficulty(): String = prefs.getString("selected_difficulty", "Any") ?: "Any"

    fun saveDifficulty(diff: String) {
        prefs.edit().putString("selected_difficulty", diff).apply()
    }

    fun loadRestrictions(): List<DietaryItem> = runCatching {
        val arr = JSONArray(prefs.getString("dietary_restrictions", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            DietaryItem(o.getString("name"), o.optBoolean("on", true))
        }
    }.getOrDefault(listOf(
        DietaryItem("Pork", false),
        DietaryItem("Peanuts", false),
        DietaryItem("Dairy", false),
        DietaryItem("Gluten", false),
        DietaryItem("Shellfish", false)
    ))

    fun saveRestrictions(list: List<DietaryItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("on", it.on)) }
        prefs.edit().putString("dietary_restrictions", arr.toString()).apply()
    }

    fun loadCart(): List<CartItem> = runCatching {
        val arr = JSONArray(prefs.getString("cart_items", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            CartItem(o.getString("name"), o.optBoolean("bought", false), o.optString("recipeTitle", ""))
        }
    }.getOrDefault(emptyList())

    fun saveCart(list: List<CartItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("name", it.name).put("bought", it.bought).put("recipeTitle", it.recipeTitle))
        }
        prefs.edit().putString("cart_items", arr.toString()).apply()
    }

    fun loadCookbooks(): List<Cookbook> = runCatching {
        val arr = JSONArray(prefs.getString("cookbooks", "[]"))
        (0 until arr.length()).map { Cookbook.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    fun saveCookbooks(list: List<Cookbook>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("cookbooks", arr.toString()).apply()
    }
}
