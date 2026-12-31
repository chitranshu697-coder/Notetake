package com.morph.app.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeTokens

@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MorphThemeTokens.colors

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MorphGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Column {
                Text(
                    text = "Account",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "Account & Cloud Sync",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        if (state.session != null) {
            // Signed In Card
            val session = state.session!!
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphSectionBadge(text = "Connected")
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = session.email,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Notes, Focus History, Calendar Events, and Reminders stay offline on this phone and sync automatically across all your signed-in devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MorphPillButton(
                        label = if (state.isLoading) "Syncing..." else "Sync All Data",
                        icon = Icons.Rounded.CloudSync,
                        primary = true,
                        onClick = { if (!state.isLoading) viewModel.syncAllNow() },
                        modifier = Modifier.weight(1f)
                    )
                    MorphPillButton(
                        label = "Sign Out",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        primary = false,
                        onClick = { if (!state.isLoading) viewModel.signOut() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            // Sign In / Create Account Card
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphSectionBadge(text = if (isSignUpMode) "New Account" else "Sign In")
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MorphPillButton(
                        label = "Sign In",
                        primary = !isSignUpMode,
                        onClick = { isSignUpMode = false },
                        modifier = Modifier.weight(1f)
                    )
                    MorphPillButton(
                        label = "Create Account",
                        primary = isSignUpMode,
                        onClick = { isSignUpMode = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlassAuthInput(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Email address"
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassAuthInput(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Password (min 6 characters)",
                    isPassword = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (state.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colors.accentSolid,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    MorphPillButton(
                        label = if (isSignUpMode) "Create Free Account" else "Sign In",
                        primary = true,
                        onClick = {
                            if (isSignUpMode) viewModel.signUp(email, password)
                            else viewModel.signIn(email, password)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (state.statusMessage != null) {
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = state.statusMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            }
        }

        if (state.errorMessage != null) {
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = state.errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            }
        }

        MorphGlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            MorphSectionBadge(text = "Privacy")
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your notes, events, and reminders are encrypted with AES-256-GCM on your phone before syncing to the cloud database, so cloud tables only store unreadable ciphertext. Signing out saves to the cloud and clears local data from this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun GlassAuthInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false
) {
    val colors = MorphThemeTokens.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.badgeSurface.copy(alpha = 0.6f))
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(listOf(colors.glassBorderStart, colors.glassBorderEnd)),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textTertiary
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentSolid),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
