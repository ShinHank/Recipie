package com.example.recipie

import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A recipe somebody published to the community feed. */
data class SharedRecipe(
    val id: String,
    val recipe: Recipe,
    val authorId: String,
    val authorName: String,
    val createdAt: Long,
    val saves: Long,
    val minutes: Int?
)

/**
 * Community feed on Cloud Firestore. Users are signed in anonymously (no account screen needed), so
 * Firestore rules can tell "my recipe" from "somebody else's".
 *
 * Collection `shared_recipes`, one document per shared recipe. The query only sorts on one field, so no
 * composite index is needed; the filters (cuisine, difficulty, time, search...) run on the device.
 */
object CommunityRepo {
    private const val COLLECTION = "shared_recipes"
    private const val FETCH_LIMIT = 200L

    enum class Sort { NEWEST, MOST_SAVED }

    private val db get() = Firebase.firestore
    private val auth get() = Firebase.auth

    /** Current user id, signing in anonymously the first time. */
    suspend fun uid(): String {
        auth.currentUser?.uid?.let { return it }
        return auth.signInAnonymously().await().user?.uid ?: error("Sign-in failed")
    }

    /** Email of the signed-in account, or null when browsing anonymously / signed out. */
    fun email(): String? = auth.currentUser?.takeIf { !it.isAnonymous }?.email

    /** Username of the signed-in account (Firebase display name), or null if none is set yet. */
    fun username(): String? = auth.currentUser?.takeIf { !it.isAnonymous }?.displayName?.ifBlank { null }

    suspend fun setUsername(name: String) {
        val user = auth.currentUser ?: return
        user.updateProfile(userProfileChangeRequest { displayName = name.trim().take(30) }).await()
    }

    /** Signs in with a Google ID token. Keeps an anonymous session's data by linking when possible. */
    suspend fun signInWithGoogle(idToken: String, googleName: String?) {
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        val user = auth.currentUser
        if (user != null && user.isAnonymous) {
            try {
                user.linkWithCredential(cred).await()
            } catch (e: FirebaseAuthUserCollisionException) {
                // This Google account already exists: just sign into it.
                auth.signInWithCredential(cred).await()
            }
        } else {
            auth.signInWithCredential(cred).await()
        }
        if (username() == null && !googleName.isNullOrBlank()) setUsername(googleName)
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    /** Creates an account. If the user is browsing anonymously, the account is attached to it so nothing is lost. */
    suspend fun register(email: String, password: String, username: String) {
        val user = auth.currentUser
        if (user != null && user.isAnonymous) {
            user.linkWithCredential(EmailAuthProvider.getCredential(email.trim(), password)).await()
        } else {
            auth.createUserWithEmailAndPassword(email.trim(), password).await()
        }
        setUsername(username)
    }

    suspend fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() = auth.signOut()

    /** Publishes [recipe]. Returns the document id (needed later to unshare). */
    suspend fun publish(recipe: Recipe, authorName: String): String {
        val uid = uid()
        // Stable id: sharing the same recipe twice from one user can't create duplicates.
        val id = UUID.nameUUIDFromBytes("$uid|${recipe.key}".toByteArray()).toString()
        val data = hashMapOf<String, Any?>(
            "title" to recipe.title.trim().take(120),
            "time" to recipe.time.take(60),
            "minutes" to minutesOf(recipe.time),
            "difficulty" to recipe.difficulty.take(20),
            "cuisine" to recipe.cuisine.take(40),
            "ingredients" to recipe.ingredients.take(40).map { it.take(120) },
            "steps" to recipe.steps.take(40).map { it.take(500) },
            "authorId" to uid,
            "authorName" to authorName.trim().take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "saves" to 0L
        )
        db.collection(COLLECTION).document(id).set(data).await()
        return id
    }

    suspend fun unpublish(id: String) {
        db.collection(COLLECTION).document(id).delete().await()
    }

    suspend fun fetch(sort: Sort): List<SharedRecipe> {
        val field = if (sort == Sort.NEWEST) "createdAt" else "saves"
        val snap = db.collection(COLLECTION)
            .orderBy(field, Query.Direction.DESCENDING)
            .limit(FETCH_LIMIT)
            .get().await()
        return snap.documents.mapNotNull { parse(it) }
    }

    /** Recipes shared by the signed-in account (one equality filter, so no index needed). */
    suspend fun fetchMine(): List<SharedRecipe> {
        val uid = uid()
        return db.collection(COLLECTION).whereEqualTo("authorId", uid).get().await()
            .documents.mapNotNull { parse(it) }
    }

    private fun parse(d: DocumentSnapshot): SharedRecipe? {
        val title = d.getString("title") ?: return null
        @Suppress("UNCHECKED_CAST")
        val ingredients = (d.get("ingredients") as? List<String>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val steps = (d.get("steps") as? List<String>).orEmpty()
        if (ingredients.isEmpty()) return null
        return SharedRecipe(
            id = d.id,
            recipe = Recipe(
                title = title,
                time = d.getString("time") ?: "Time not specified",
                difficulty = d.getString("difficulty") ?: "Easy",
                ingredients = ingredients,
                steps = steps,
                cuisine = d.getString("cuisine") ?: "Any"
            ),
            authorId = d.getString("authorId").orEmpty(),
            authorName = d.getString("authorName")?.ifBlank { null } ?: "Anonymous cook",
            createdAt = d.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
            saves = d.getLong("saves") ?: 0L,
            minutes = d.getLong("minutes")?.toInt()
        )
    }

    /** +1 to the public "saves" counter. Rules only allow exactly this change from non-owners. */
    suspend fun registerSave(id: String) {
        db.collection(COLLECTION).document(id).update("saves", FieldValue.increment(1)).await()
    }

    /** Publishes a cookbook with its recipes to the community. */
    suspend fun publishCookbook(cookbook: Cookbook, recipes: List<Recipe>, authorName: String): String {
        val uid = uid()
        val id = UUID.nameUUIDFromBytes("$uid|cb|${cookbook.id}".toByteArray()).toString()
        val recipesJson = JSONArray()
        recipes.forEach { recipesJson.put(it.toJson()) }
        val data = hashMapOf<String, Any?>(
            "name" to cookbook.name.trim().take(100),
            "description" to cookbook.description.trim().take(300),
            "recipes" to recipesJson.toString(),
            "authorId" to uid,
            "authorName" to authorName.trim().take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "saves" to 0L
        )
        db.collection("shared_cookbooks").document(id).set(data).await()
        return id
    }

    suspend fun unpublishCookbook(id: String) {
        db.collection("shared_cookbooks").document(id).delete().await()
    }

    suspend fun fetchCookbooks(sort: Sort): List<SharedCookbook> {
        val field = if (sort == Sort.NEWEST) "createdAt" else "saves"
        val snap = db.collection("shared_cookbooks")
            .orderBy(field, Query.Direction.DESCENDING)
            .limit(FETCH_LIMIT)
            .get().await()
        return snap.documents.mapNotNull { parseCookbook(it) }
    }

    private fun parseCookbook(d: DocumentSnapshot): SharedCookbook? {
        val name = d.getString("name") ?: return null
        val rawRecipes = d.getString("recipes") ?: "[]"
        val recipeArr = runCatching { JSONArray(rawRecipes) }.getOrDefault(JSONArray())
        val recipes = (0 until recipeArr.length()).mapNotNull {
            runCatching { Recipe.fromJson(recipeArr.getJSONObject(it)) }.getOrNull()
        }
        return SharedCookbook(
            id = d.id,
            name = name,
            description = d.getString("description").orEmpty(),
            recipes = recipes,
            authorId = d.getString("authorId").orEmpty(),
            authorName = d.getString("authorName")?.ifBlank { null } ?: "Anonymous cook",
            createdAt = d.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
            saves = d.getLong("saves") ?: 0L
        )
    }

    suspend fun registerCookbookSave(id: String) {
        db.collection("shared_cookbooks").document(id).update("saves", FieldValue.increment(1)).await()
    }

    /** Short message for the UI. */
    fun message(e: Throwable): String = when {
        e is androidx.credentials.exceptions.NoCredentialException ->
            "No Google account found on this device. Add one in Android settings."
        e is androidx.credentials.exceptions.GetCredentialException ->
            "Google sign-in failed. Check that it's enabled in Firebase and your SHA-1 is added."
        e is FirebaseNetworkException -> "No connection. Check your internet and try again."
        e is FirebaseAuthInvalidCredentialsException -> "Wrong email or password, or the email isn't valid."
        e is FirebaseAuthInvalidUserException -> "No account found for that email."
        e is FirebaseAuthUserCollisionException -> "That email already has an account. Use Sign in instead."
        e is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
        e is FirebaseAuthException && e.errorCode == "ERROR_OPERATION_NOT_ALLOWED" ->
            "This sign-in method isn't enabled in the Firebase console."
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Not allowed. Check Firestore rules, App Check, and that Anonymous sign-in is enabled."
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Can't reach the server right now. Try again."
        else -> e.message?.take(140) ?: "Something went wrong."
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}
