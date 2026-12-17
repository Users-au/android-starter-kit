package au.users.starter.android

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import au.users.auth.UsersAuClient
import au.users.auth.UsersAuConfiguration
import au.users.auth.UsersAuException
import au.users.auth.UsersAuTokens
import au.users.auth.UsersAuUser
import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class SignInModel(application: Application) : AndroidViewModel(application) {
    data class Session(val tokens: UsersAuTokens, val user: UsersAuUser, val issuer: URI)

    companion object {
        const val CALLBACK = "au.users.starter.android:/oauth/callback"
    }

    private val preferences = application.getSharedPreferences("project", Context.MODE_PRIVATE)
    private var client: UsersAuClient? = null

    var issuer by mutableStateOf(preferences.getString("issuer", "").orEmpty())
    var clientId by mutableStateOf(preferences.getString("clientId", "").orEmpty())
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var session by mutableStateOf<Session?>(null)
        private set

    fun signInIntent(): Intent? {
        if (busy || session != null) return null
        message = null
        val configuration = configure() ?: return null
        val current = setClient(configuration)
        return try {
            val intent = current.signInIntent()
            preferences.edit()
                .putString("issuer", configuration.issuer.toString())
                .putString("clientId", configuration.clientId)
                .apply()
            busy = true
            intent
        } catch (_: UsersAuException) {
            message = "A compatible browser is required for sign-in."
            null
        }
    }

    fun browserUnavailable() {
        busy = false
        message = "A compatible browser is required for sign-in."
    }

    fun completeSignIn(resultCode: Int, data: Intent?) {
        // The Activity result can arrive after the OS recreated the process.
        val current = client ?: configure()?.let(::setClient) ?: run {
            busy = false
            return
        }
        busy = true
        viewModelScope.launch {
            try {
                val tokens = current.completeSignIn(resultCode, data)
                session = Session(tokens, current.userInfo(tokens), current.configuration.issuer)
            } catch (error: UsersAuException) {
                if (error.reason != UsersAuException.Reason.CANCELLED) {
                    message = "Sign-in could not finish. Check the project, client and callback, then try again."
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message = "Sign-in could not finish. Try again."
            } finally {
                busy = false
            }
        }
    }

    fun refresh() {
        val current = client ?: return
        val previous = session ?: return
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try {
                session = previous.copy(tokens = current.refresh(previous.tokens))
                message = "Session refreshed."
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message = "The session could not be refreshed. Sign out and try signing in again."
            } finally {
                busy = false
            }
        }
    }

    fun signOut(): URI? {
        if (busy || session == null) return null
        val logout = client?.configuration?.browserLogoutUri
        session = null
        client?.close()
        client = null
        message = null
        return logout
    }

    fun browserLogoutUnavailable() {
        message = "The app session ended. Open the project’s logout page to end the browser session."
    }

    override fun onCleared() {
        client?.close()
    }

    private fun configure(): UsersAuConfiguration? = try {
        UsersAuConfiguration(issuer.trim(), clientId.trim(), CALLBACK)
    } catch (_: Exception) {
        message = "Enter your project’s HTTPS URL and a public client ID."
        null
    }

    private fun setClient(configuration: UsersAuConfiguration): UsersAuClient {
        client?.close()
        return UsersAuClient(getApplication(), configuration).also { client = it }
    }
}
