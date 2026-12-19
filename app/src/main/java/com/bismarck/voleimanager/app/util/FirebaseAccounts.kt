package com.bismarck.voleimanager.app.util

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.database
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.functions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Várias contas do app logadas no mesmo celular. O Firebase Auth guarda um único usuário por
 * [FirebaseApp], então cada conta salva vive na sua própria instância ("vaga"): a padrão
 * ([FirebaseApp.DEFAULT_APP_NAME], a conta que já existia antes desta função) e instâncias
 * nomeadas `account_<n>` criadas com as mesmas opções do projeto. Cada vaga guarda a sua sessão
 * sozinha (o Firebase persiste o login por nome de instância), então trocar de conta é só trocar
 * a vaga ativa — sem pedir a senha de novo.
 *
 * [AuthManager], [CloudSyncManager], [CloudFunctionsManager] e [LivePresenceManager] pegam
 * Auth/Firestore/Functions/Database daqui, sempre da vaga ativa.
 */
object FirebaseAccounts {
    private const val TAG = "FirebaseAccounts"
    private const val PREFS_NAME = "firebase_accounts"
    private const val KEY_SLOTS = "slots"
    private const val KEY_ACTIVE = "active"
    private const val NAMED_SLOT_PREFIX = "account_"

    val DEFAULT_SLOT: String = FirebaseApp.DEFAULT_APP_NAME

    private var appContext: Context? = null

    private val _activeSlot = MutableStateFlow(DEFAULT_SLOT)
    val activeSlot: StateFlow<String> = _activeSlot.asStateFlow()

    /** Muda quando uma vaga é criada/removida, para a lista de contas ser refeita. */
    private val _slots = MutableStateFlow(listOf(DEFAULT_SLOT))
    val slots: StateFlow<List<String>> = _slots.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val prefs = prefs() ?: return
        val saved = prefs.getString(KEY_SLOTS, null)
            ?.split(",")?.map { it.trim() }?.filter { it.startsWith(NAMED_SLOT_PREFIX) }
            .orEmpty()
        _slots.value = listOf(DEFAULT_SLOT) + saved
        val active = prefs.getString(KEY_ACTIVE, DEFAULT_SLOT) ?: DEFAULT_SLOT
        _activeSlot.value = if (active in _slots.value) active else DEFAULT_SLOT
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun persist() {
        prefs()?.edit()
            ?.putString(KEY_SLOTS, _slots.value.filter { it != DEFAULT_SLOT }.joinToString(","))
            ?.putString(KEY_ACTIVE, _activeSlot.value)
            ?.apply()
    }

    /** Instância do Firebase da vaga [slot], criada na primeira vez com as opções do projeto. */
    fun appFor(slot: String): FirebaseApp? {
        if (isRunningInUnitTest) return null
        return try {
            if (slot == DEFAULT_SLOT) return FirebaseApp.getInstance()
            FirebaseApp.getApps(appContext ?: return null).firstOrNull { it.name == slot }
                ?: FirebaseApp.initializeApp(appContext!!, FirebaseApp.getInstance().options, slot)
        } catch (e: Exception) {
            Log.d(TAG, "Firebase indisponível para a vaga $slot: ${e.message}")
            null
        }
    }

    fun authFor(slot: String): FirebaseAuth? = appFor(slot)?.let { runCatching { Firebase.auth(it) }.getOrNull() }
    fun auth(): FirebaseAuth? = authFor(_activeSlot.value)
    fun firestore(): FirebaseFirestore? = appFor(_activeSlot.value)?.let { runCatching { Firebase.firestore(it) }.getOrNull() }
    fun functions(): FirebaseFunctions? = appFor(_activeSlot.value)?.let { runCatching { Firebase.functions(it) }.getOrNull() }
    fun database(): FirebaseDatabase? = appFor(_activeSlot.value)?.let { runCatching { Firebase.database(it) }.getOrNull() }

    fun activate(slot: String) {
        if (slot !in _slots.value) return
        _activeSlot.value = slot
        persist()
    }

    /** Vaga sem ninguém logado para entrar com outra conta: reaproveita uma vazia ou cria uma. */
    fun emptySlotForNewAccount(): String {
        _slots.value.firstOrNull { authFor(it)?.currentUser == null }?.let { return it }
        var n = 1
        while ("$NAMED_SLOT_PREFIX$n" in _slots.value) n++
        val slot = "$NAMED_SLOT_PREFIX$n"
        _slots.value = _slots.value + slot
        persist()
        return slot
    }

    /** Tira a vaga da lista (a padrão nunca sai, só fica vazia). Quem chama já fez o sign-out. */
    fun removeSlot(slot: String) {
        if (slot == DEFAULT_SLOT) return
        _slots.value = _slots.value - slot
        if (_activeSlot.value == slot) _activeSlot.value = DEFAULT_SLOT
        runCatching { FirebaseApp.getInstance(slot).delete() }
        persist()
    }
}
