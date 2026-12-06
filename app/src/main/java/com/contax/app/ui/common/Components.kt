package com.contax.app.ui.common

import android.content.Context
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contax.app.R
import com.contax.app.data.model.ContactSource
import com.contax.app.ui.theme.headerGradient
import com.contax.app.ui.theme.isAppDark
import com.contax.app.util.initials

/** یک رنگ آواتار: گرادیان عمودی دایره (بالا → پایین) + رنگ حروف */
data class AvatarTone(val top: Color, val bottom: Color, val fg: Color)

// پالت آواتارهای نرم — در هر دو تم یکسان (رنگ محتوا است، نه رنگ رابط)
val AvatarPalette = listOf(
    AvatarTone(Color(0xFFFFE4EF), Color(0xFFFFC2DA), Color(0xFFD6337A)), // صورتی
    AvatarTone(Color(0xFFDDF8EC), Color(0xFFB4EED6), Color(0xFF159A73)), // نعنایی
    AvatarTone(Color(0xFFE0EAFF), Color(0xFFBAD0FF), Color(0xFF2F5FD0)), // آبی آسمانی
    AvatarTone(Color(0xFFEBE2FF), Color(0xFFD2C1FF), Color(0xFF6A3FD6)), // بنفش روشن
    AvatarTone(Color(0xFFFFEDE0), Color(0xFFFFD2B0), Color(0xFFD2691E)), // هلویی
    AvatarTone(Color(0xFFDFF6F7), Color(0xFFB6E8EC), Color(0xFF0E8A93))  // فیروزه‌ای
)

@Composable
fun ContactAvatar(displayName: String, colorIndex: Int, size: Dp = 44.dp, photoBytes: ByteArray? = null) {
    if (photoBytes != null) {
        val bmp = remember(photoBytes) {
            BitmapFactory.decodeByteArray(photoBytes, 0, photoBytes.size)?.asImageBitmap()
        }
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bitmap = bmp,
                contentDescription = displayName,
                modifier = Modifier.size(size).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            return
        }
    }
    val tone = AvatarPalette[colorIndex.coerceIn(0, AvatarPalette.size - 1)]
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(tone.top, tone.bottom))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials(displayName),
            color = tone.fg,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp
        )
    }
}

@Composable
fun sourceLabel(source: ContactSource): String = when (source) {
    ContactSource.Device -> stringResource(R.string.source_device)
    is ContactSource.Sim -> stringResource(if (source.slot == 1) R.string.source_sim1 else R.string.source_sim2)
    is ContactSource.Account -> when {
        source.type == "com.google" -> stringResource(R.string.source_google)
        source.type.contains("exchange", ignoreCase = true) -> stringResource(R.string.source_exchange)
        else -> source.name.ifBlank { stringResource(R.string.source_account) }
    }
}

/** برچسب منبع: در تم روشن تینت ملایم با متن اشباع، در تم تاریک تینت شفاف با متن روشن */
@Composable
fun SourceBadge(source: ContactSource, modifier: Modifier = Modifier) {
    val dark = isAppDark()
    val accent = when (source) {
        ContactSource.Device -> Color(0xFF2F6BFF)
        is ContactSource.Sim -> Color(0xFF7C5CFF)
        is ContactSource.Account -> if (source.type == "com.google") Color(0xFF1A73E8) else Color(0xFFE07B00)
    }
    val lightFg = when (source) {
        is ContactSource.Sim -> Color(0xFFC9B8FF)
        is ContactSource.Account -> if (source.type == "com.google") Color(0xFFA9C6FF) else Color(0xFFFFC98A)
        else -> Color(0xFFA9C6FF)
    }
    val bg = if (dark) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.13f)
    val fg = if (dark) lightFg else accent
    val icon: ImageVector = when (source) {
        ContactSource.Device -> Icons.Rounded.Smartphone
        is ContactSource.Sim -> Icons.Rounded.SimCard
        is ContactSource.Account ->
            if (source.type == "com.google") Icons.Rounded.Cloud else Icons.Rounded.Business
    }
    Surface(color = bg, contentColor = fg, shape = RoundedCornerShape(50)) {
        Row(
            modifier = modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(
                sourceLabel(source),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/** حالت خالی: آیکون روی دایرهٔ گرادیانی + عنوان بولد + توضیح */
@Composable
fun EmptyState(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(88.dp).background(headerGradient(), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Inbox, contentDescription = null, modifier = Modifier.size(38.dp), tint = Color.White)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        subtitle?.let {
            Text(
                it, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** عنوان بخش با یک میلهٔ گرادیانی کوچک کنارش */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(width = 4.dp, height = 16.dp)
                .background(headerGradient(), RoundedCornerShape(2.dp))
        )
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RadioRow(
    selected: Boolean,
    label: String,
    sub: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.padding(start = 4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            sub?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

fun showToast(context: Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}
