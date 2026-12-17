package au.users.starter.android

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val model = ViewModelProvider(this)[SignInModel::class.java]
        val signIn = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            model.completeSignIn(result.resultCode, result.data)
        }
        setContent {
            StarterScreen(
                model = model,
                onSignIn = {
                    model.signInIntent()?.let {
                        try {
                            signIn.launch(it)
                        } catch (_: ActivityNotFoundException) {
                            model.browserUnavailable()
                        }
                    }
                },
                onSignOut = {
                    model.signOut()?.let { logout ->
                        try {
                            startActivity(Intent(Intent.ACTION_VIEW, logout.toString().toUri()))
                        } catch (_: ActivityNotFoundException) {
                            model.browserLogoutUnavailable()
                        }
                    }
                },
                copyCallback = {
                    getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("OAuth callback", SignInModel.CALLBACK))
                },
            )
        }
    }
}

@Composable
private fun StarterScreen(model: SignInModel, onSignIn: () -> Unit, onSignOut: () -> Unit, copyCallback: () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFB4C4FF), surface = Color(0xFF141824))
    } else {
        lightColorScheme(primary = Color(0xFF264ED8), surface = Color(0xFFF2F4FA))
    }
    val uri = LocalUriHandler.current
    MaterialTheme(colorScheme = colors) {
        Scaffold { inset: PaddingValues ->
            Box(Modifier.fillMaxWidth().padding(inset), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(
                            Modifier.size(52.dp).background(colors.primary, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("U", color = colors.onPrimary, style = MaterialTheme.typography.titleLarge)
                        }
                        Text("Users.au", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Connect your Android app to hosted sign-in.", color = colors.onSurfaceVariant)
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            val session = model.session
                            if (session == null) {
                                Setup(model, onSignIn, copyCallback)
                            } else {
                                Text("Signed in", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(session.user.name ?: session.user.preferredUsername ?: "Users.au account",
                                    style = MaterialTheme.typography.titleMedium)
                                session.user.email?.let { Text(it) }
                                Text("Account ID · ${session.user.sub}", fontFamily = FontFamily.Monospace)
                                Text(session.issuer.toString(), style = MaterialTheme.typography.bodySmall)
                                if (session.tokens.refreshToken != null) {
                                    Button(model::refresh, Modifier.fillMaxWidth(), enabled = !model.busy) {
                                        ActionText("Refresh session", model.busy)
                                    }
                                }
                                OutlinedButton(onSignOut, Modifier.fillMaxWidth(), enabled = !model.busy) {
                                    Text("Sign out")
                                }
                            }
                        }
                    }
                    model.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    TextButton({ uri.openUri("https://docs.users.au/integrations/android-client") }) {
                        Text("Android integration guide")
                    }
                }
            }
        }
    }
}

@Composable
private fun Setup(model: SignInModel, onSignIn: () -> Unit, copyCallback: () -> Unit) {
    var copied by rememberSaveable { mutableStateOf(false) }
    Text("Connect your project", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    OutlinedTextField(model.issuer, { model.issuer = it }, Modifier.fillMaxWidth(),
        enabled = !model.busy, label = { Text("Project URL") },
        placeholder = { Text("https://your-project.users.au") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
    OutlinedTextField(model.clientId, { model.clientId = it }, Modifier.fillMaxWidth(),
        enabled = !model.busy, label = { Text("Public client ID") },
        placeholder = { Text("Paste the OAuth client ID") }, singleLine = true)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Registered callback", fontWeight = FontWeight.SemiBold)
        Text(SignInModel.CALLBACK, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        TextButton(onClick = {
            copyCallback()
            copied = true
        }) {
            Text(if (copied) "Copied" else "Copy callback")
        }
    }
    Button(onSignIn, Modifier.fillMaxWidth(), enabled = !model.busy) {
        ActionText("Sign in", model.busy)
    }
}

@Composable
private fun ActionText(label: String, busy: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (busy) CircularProgressIndicator(Modifier.size(14.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}
