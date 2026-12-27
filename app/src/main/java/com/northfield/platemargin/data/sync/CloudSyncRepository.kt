package com.northfield.platemargin.data.sync

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.northfield.platemargin.BuildConfig
import com.northfield.platemargin.data.preferences.KitchenPreferences
import com.northfield.platemargin.data.preferences.PreferencesRepository
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userDisplayName: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val statusMessage: String? = null,
)

class CloudSyncRepository(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
) {
    private val json = Json { encodeDefaults = true }
    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    fun refreshAuthState() {
        val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!firebaseReady) {
            _state.update {
                it.copy(
                    isFirebaseConfigured = false,
                    isSignedIn = false,
                    statusMessage = "Local-only mode (Firebase config not active in this build).",
                )
            }
            return
        }
        val auth = runCatching {
            FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }
        }.getOrNull()
        val user = auth?.currentUser
        _state.update {
            it.copy(
                isFirebaseConfigured = true,
                isSignedIn = user != null,
                userEmail = user?.email,
                userDisplayName = user?.displayName,
            )
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<Unit> {
        return withContext(Dispatchers.Main) {
            val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            if (!firebaseReady) {
                return@withContext Result.failure(
                    IllegalStateException("Cloud sync requires google-services.json in this build."),
                )
            }
            val webClientId = resolveDefaultWebClientId()
            if (webClientId.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Google OAuth web client ID is not yet linked in Firebase Console."),
                )
            }

            runCatching {
                val credentialManager = CredentialManager.create(activityContext)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
                val result = credentialManager.getCredential(activityContext, request)
                val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }
                    .signInWithCredential(firebaseCred).await()
                refreshAuthState()
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = err.message ?: "Google Sign-In unavailable.") }
            }.map { }
        }
    }

    fun signOut() {
        runCatching {
            FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }.signOut()
        }
        refreshAuthState()
        _state.update { it.copy(statusMessage = "Signed out. Local kitchen data preserved.") }
    }

    suspend fun syncToCloud(
        dishes: List<MenuDish>,
        subRecipes: List<SubRecipe>,
        ingredients: List<VendorIngredient>,
        prefs: KitchenPreferences,
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            if (!firebaseReady) {
                return@withContext Result.failure(IllegalStateException("Firebase not configured in this build."))
            }
            val auth = FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Sign in with Google first to sync."))

            _state.update { it.copy(isSyncing = true, statusMessage = "Syncing kitchen catalog...") }
            runCatching {
                val db = FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
                val userRoot = db.collection("users").document(uid)
                val now = System.currentTimeMillis()
                val payload = SyncCatalogPayload(dishes, subRecipes, ingredients, prefs, now)
                uploadCatalog(userRoot, payload)
                preferencesRepository.updateLastSyncEpochMs(now)
                _state.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncEpochMs = now,
                        statusMessage = "Synced ${dishes.size} dishes & ${ingredients.size} ingredients.",
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(isSyncing = false, statusMessage = "Sync failed: ${err.message ?: "Offline"}")
                }
            }.map { }
        }
    }

    private data class SyncCatalogPayload(
        val dishes: List<MenuDish>,
        val subRecipes: List<SubRecipe>,
        val ingredients: List<VendorIngredient>,
        val prefs: KitchenPreferences,
        val now: Long,
    )

    private suspend fun uploadCatalog(
        userRoot: DocumentReference,
        catalog: SyncCatalogPayload,
    ) {
        val now = catalog.now
        catalog.dishes.forEach { dish ->
            val payload = mapOf(
                "id" to dish.id,
                "name" to dish.name,
                "payloadJson" to json.encodeToString(dish),
                "updatedAtEpochMs" to now,
            )
            userRoot.collection("records").document("menu_dishes")
                .collection("items").document(dish.id).set(payload).await()
        }
        catalog.subRecipes.forEach { sub ->
            val payload = mapOf(
                "id" to sub.id,
                "name" to sub.name,
                "payloadJson" to json.encodeToString(sub),
                "updatedAtEpochMs" to now,
            )
            userRoot.collection("records").document("sub_recipes")
                .collection("items").document(sub.id).set(payload).await()
        }
        catalog.ingredients.forEach { ing ->
            val payload = mapOf(
                "id" to ing.id,
                "name" to ing.name,
                "payloadJson" to json.encodeToString(ing),
                "updatedAtEpochMs" to now,
            )
            userRoot.collection("records").document("vendor_ingredients")
                .collection("items").document(ing.id).set(payload).await()
        }
        userRoot.collection("preferences").document("kitchen")
            .set(
                mapOf(
                    "kitchenName" to catalog.prefs.kitchenName,
                    "currencySymbol" to catalog.prefs.currencySymbol,
                    "defaultTargetFoodCostPercent" to catalog.prefs.defaultTargetFoodCostPercent,
                    "defaultQFactorPercent" to catalog.prefs.defaultQFactorPercent,
                    "updatedAtEpochMs" to now,
                ),
            ).await()
        userRoot.collection("backups").document("latest")
            .set(
                mapOf(
                    "dishCount" to catalog.dishes.size,
                    "subRecipeCount" to catalog.subRecipes.size,
                    "ingredientCount" to catalog.ingredients.size,
                    "backedUpAtEpochMs" to now,
                ),
            ).await()
    }

    private fun resolveDefaultWebClientId(): String {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }
}
