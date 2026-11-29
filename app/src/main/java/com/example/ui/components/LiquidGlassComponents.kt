package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.festival.FestivalCatalog
import com.example.ui.theme.KannadaFontFamily
import com.example.ui.theme.LocalStrangrGlass
import com.example.ui.theme.OnlineMint
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StrangrGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalStrangrGlass.current
    val particleCount = when (glass.decorationDensity) {
        "minimal" -> 10
        "rich" -> 26
        else -> 16
    }

    val drift = if (glass.reducedMotion) {
        0f
    } else {
        val duration = when (glass.animationIntensity) {
            "low" -> 14000
            "high" -> 6000
            else -> 9500
        }
        val transition = rememberInfiniteTransition(label = "festival_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(glass.bgStart, glass.bgEnd)))
    ) {
        // Subtle ambient non-interactive Canvas layer behind UI
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.accent.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.14f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.18f, h * 0.14f),
                radius = w * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.accent.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.78f),
                    radius = w * 0.6f
                ),
                center = Offset(w * 0.85f, h * 0.78f),
                radius = w * 0.6f
            )

            val fest = glass.festivalId
            if (fest != null) {
                for (i in 0 until particleCount) {
                    val fx = ((i * 73 + 19) % 100) / 100f
                    val fy = ((i * 47 + 11) % 100) / 100f
                    val x = w * fx + cos(drift + i) * 14f
                    val y = h * fy + sin(drift + i * 0.7f) * 12f
                    val radius = if (i % 3 == 0) 6f else 3.5f
                    val particleColor = when (fest) {
                        "diwali", "ganesh_chaturthi", "ugadi", "pongal" ->
                            if (i % 2 == 0) Color(0xFFF59E0B).copy(alpha = 0.34f) else Color(0xFFFB7185).copy(alpha = 0.25f)
                        "christmas" -> Color.White.copy(alpha = 0.45f)
                        "halloween" -> if (i % 2 == 0) Color(0xFFF97316).copy(alpha = 0.28f) else Color(0xFFA855F7).copy(alpha = 0.28f)
                        "kannada_rajyotsava" -> if (i % 2 == 0) Color(0xFFD32F2F).copy(alpha = 0.24f) else Color(0xFFFBC02D).copy(alpha = 0.35f)
                        "independence_day", "republic_day" ->
                            when (i % 3) {
                                0 -> Color(0xFFFF9933).copy(alpha = 0.28f)
                                1 -> Color(0xFF138808).copy(alpha = 0.25f)
                                else -> Color(0xFF1D4ED8).copy(alpha = 0.22f)
                            }
                        else -> glass.accent.copy(alpha = 0.25f)
                    }
                    drawCircle(color = particleColor, radius = radius, center = Offset(x, y))
                }
                if (fest == "halloween") {
                    val webPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.22f, 0f)
                        moveTo(0f, 0f)
                        lineTo(w * 0.16f, w * 0.14f)
                        moveTo(0f, 0f)
                        lineTo(0f, w * 0.22f)
                    }
                    drawPath(webPath, color = glass.accent.copy(alpha = 0.22f), style = Stroke(width = 2f))
                }
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalStrangrGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(glass.glassSurface)
        .border(1.dp, glass.glassBorder, shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
        .padding(16.dp)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun FestivalBannerChip(modifier: Modifier = Modifier) {
    val glass = LocalStrangrGlass.current
    val banner = glass.festivalBannerText ?: return
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = glass.accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, glass.accent.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                glass.festivalKannadaText?.let { kannada ->
                    Text(
                        text = kannada,
                        fontFamily = KannadaFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = "Festival Theme",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AvatarBadge(
    label: String,
    colorHex: String,
    size: Dp = 44.dp,
    showOnlineDot: Boolean = false,
    online: Boolean = false
) {
    val bg = remember(colorHex) { FestivalCatalog.parseColorOrNull(colorHex) ?: Color(0xFF7768EE) }
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.72f)))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(if (online) OnlineMint else Color(0xFF94A3B8))
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

fun formatFriendCount(count: Int): String = when {
    count <= 0 -> "0"
    count <= 5 -> count.toString()
    else -> "5+"
}

@Composable
fun SaveAccountLockCard(
    featureName: String,
    onSaveAccount: () -> Unit,
    onMaybeLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "Save your account to unlock",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$featureName requires a saved Anonymous ID so your connections, invitations, and groups stay synced safely.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onMaybeLater,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("maybe_later_button")
                ) {
                    Text("Maybe Later")
                }
                Button(
                    onClick = onSaveAccount,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_my_account_button")
                ) {
                    Text("Save My Account")
                }
            }
        }
    }
}

@Composable
fun SaveAccountDialog(
    currentAnonymousId: String,
    onCheckAvailability: suspend (String) -> Result<Boolean>,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var anonymousId by remember { mutableStateOf(currentAnonymousId) }
    var passphrase by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var availabilityMsg by remember { mutableStateOf<String?>(null) }
    var isAvailable by remember { mutableStateOf<Boolean?>(null) }
    var showConfirmation by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val validFormat = Regex("^[a-zA-Z0-9_]{3,24}$").matches(anonymousId.trim())
    val validPassword = passphrase.length >= 6

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = OnlineMint,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("Account Saved") },
            text = {
                Text("Welcome! Your Anonymous ID @${anonymousId.trim()} is active. Connected Users, Private Groups, and your permanent QR code are now unlocked.")
            },
            confirmButton = {
                Button(onClick = onDismiss) { Text("Continue") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Your Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose a unique Anonymous ID (3–24 letters, numbers, or underscores; no spaces) and a local recovery passphrase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = anonymousId,
                    onValueChange = {
                        anonymousId = it
                        isAvailable = null
                        availabilityMsg = null
                    },
                    label = { Text("Anonymous ID") },
                    placeholder = { Text("e.g. midnight_owl_99") },
                    singleLine = true,
                    isError = anonymousId.isNotEmpty() && !validFormat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("anonymous_id_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                checking = true
                                onCheckAvailability(anonymousId)
                                    .onSuccess { avail ->
                                        isAvailable = avail
                                        availabilityMsg = if (avail) "ID is available" else "Already taken"
                                    }
                                    .onFailure { err ->
                                        isAvailable = false
                                        availabilityMsg = err.message
                                    }
                                checking = false
                            }
                        },
                        enabled = validFormat && !checking
                    ) {
                        if (checking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Check ID")
                        }
                    }
                    availabilityMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAvailable == true) OnlineMint else MaterialTheme.colorScheme.error
                        )
                    }
                }
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Account Passphrase (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    isError = passphrase.isNotEmpty() && !validPassword,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        checking = true
                        val checkRes = onCheckAvailability(anonymousId)
                        checking = false
                        checkRes.onSuccess { avail ->
                            if (avail) {
                                onSave(anonymousId.trim())
                                showConfirmation = true
                            } else {
                                isAvailable = false
                                availabilityMsg = "Already taken"
                            }
                        }.onFailure { err ->
                            isAvailable = false
                            availabilityMsg = err.message
                        }
                    }
                },
                enabled = validFormat && validPassword && !checking,
                modifier = Modifier.testTag("confirm_save_account_button")
            ) {
                Text("Save Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AppTourDialog(
    onComplete: () -> Unit
) {
    val steps = listOf(
        "Welcome to Strangr Connect" to "Connect anonymously with strangers in Random Chat or explore curated Topic Rooms right away.",
        "Chats & Connected Users" to "Head to Chats for Random matching or Connected Users once you save your Anonymous ID. Scan QR codes from the top-right header.",
        "Topic Rooms & Private Groups" to "Topic Room messages disappear after 7 days. Save your account to join Private Groups with full WhatsApp-style messaging.",
        "Permissions When You Need Them" to "Microphone, Camera, and Notifications are only requested when you record a voice note, scan a QR code, start a call, or enable alerts."
    )
    var stepIndex by remember { mutableIntStateOf(0) }
    val (title, body) = steps[stepIndex]

    AlertDialog(
        onDismissRequest = onComplete,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Step ${stepIndex + 1} of ${steps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (stepIndex < steps.lastIndex) stepIndex++ else onComplete()
                }
            ) {
                Text(if (stepIndex < steps.lastIndex) "Next" else "Get Started")
            }
        },
        dismissButton = {
            TextButton(onClick = onComplete) {
                Text("Skip")
            }
        }
    )
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val quickReasons = listOf("Harassment or abuse", "Spam or unwanted links", "Inappropriate content", "Impersonation")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickReasons.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (reason == preset) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { reason = preset }
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Details (min 3 chars)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason) },
                enabled = reason.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
