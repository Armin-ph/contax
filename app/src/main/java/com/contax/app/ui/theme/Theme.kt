package com.contax.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.contax.app.data.model.ThemeMode

/** آیا تم فعلی برنامه تاریک است؟ (مطابق انتخاب کاربر: سیستم / روشن / تاریک) */
val LocalAppDark = staticCompositionLocalOf { false }

@Composable
fun isAppDark(): Boolean = LocalAppDark.current

// ───────────────────────── Light: آبی • بنفش • سفید ─────────────────────────
private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6BFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF0B2E7A),
    secondary = Color(0xFF7C5CFF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9E2FF),
    onSecondaryContainer = Color(0xFF2B1A7A),
    tertiary = Color(0xFF00A88F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCF2EA),
    onTertiaryContainer = Color(0xFF00382F),
    background = Color(0xFFF1F3FD),
    onBackground = Color(0xFF151A2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF151A2E),
    surfaceVariant = Color(0xFFE8ECFA),
    onSurfaceVariant = Color(0xFF555D78),
    outline = Color(0xFFC9CFE3),
    outlineVariant = Color(0xFFE3E7F5),
    error = Color(0xFFE23B5A),
    errorContainer = Color(0xFFFFE1E7),
    onError = Color(0xFFFFFFFF)
)

// ───────────────────────── Dark: سرمه‌ای عمیق با همان لهجهٔ آبی/بنفش ─────────────────────────
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FB0FF),
    onPrimary = Color(0xFF0A2A73),
    primaryContainer = Color(0xFF1E3E8E),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFB9A6FF),
    onSecondary = Color(0xFF2A1470),
    secondaryContainer = Color(0xFF3B2A80),
    onSecondaryContainer = Color(0xFFE9E0FF),
    tertiary = Color(0xFF6FDCC6),
    onTertiary = Color(0xFF00382F),
    tertiaryContainer = Color(0xFF0F4F44),
    onTertiaryContainer = Color(0xFFBDF3E8),
    background = Color(0xFF0D1020),
    onBackground = Color(0xFFE4E6F2),
    surface = Color(0xFF161A2C),
    onSurface = Color(0xFFE4E6F2),
    surfaceVariant = Color(0xFF222740),
    onSurfaceVariant = Color(0xFFB4BACF),
    outline = Color(0xFF3C4260),
    outlineVariant = Color(0xFF2A3048),
    error = Color(0xFFFF8A9E),
    errorContainer = Color(0xFF5C1A2A),
    onError = Color(0xFF3B0A14)
)

/** گوشه‌های گردتر و نرم‌تر برای حس iOS-مانند */
private val ContaxShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

// ───────────────────────── گرادیان‌های برند (آبی → بنفش) ─────────────────────────
private val HeaderGradientLight = listOf(Color(0xFF3B7BFF), Color(0xFF7C5CFF))
private val HeaderGradientDark = listOf(Color(0xFF2F5BD8), Color(0xFF5B3DC8))
private val SoftTopLight = listOf(Color(0xFFE3E8FF), Color(0xFFF1F3FD))
private val SoftTopDark = listOf(Color(0xFF1A2142), Color(0xFF0D1020))

/** گرادیان سربرگ‌های موجی، دکمهٔ افزودن و چیپ فعال؛ در تم تاریک کمی عمیق‌تر */
@Composable
fun headerGradient(): Brush =
    Brush.linearGradient(if (isAppDark()) HeaderGradientDark else HeaderGradientLight)

/** گرادیان ملایم بالای صفحهٔ مخاطبین — در رنگ پس‌زمینه محو می‌شود */
@Composable
fun softTopGradient(): Brush =
    Brush.verticalGradient(if (isAppDark()) SoftTopDark else SoftTopLight)

@Composable
fun ContaxTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // هماهنگی رنگ آیکون‌های نوار وضعیت/ناوبری با تمِ فعال برنامه.
    // (تغییر تم داخل برنامه باعث Recreate شدن اکتیویتی نمی‌شود،
    //  پس باید اینجا رنگ آیکون‌ها را با تم هماهنگ نگه داریم)
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(dark) {
            val window = view.context.findActivity().window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
            onDispose { }
        }
    }

    CompositionLocalProvider(LocalAppDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            shapes = ContaxShapes,
            content = content
        )
    }
}

/**
 * سبک آیکون‌های نوار وضعیت برای صفحهٔ فعلی:
 * [lightIcons] = true → آیکون‌های سفید، برای صفحاتی که گرادیان سربرگشان پشت نوار وضعیت کشیده می‌شود.
 * باید در ریشهٔ UI (با دانستن route فعلی) فراخوانی شود تا ترتیب افکت‌ها مشکل‌ساز نشود.
 */
@Composable
fun StatusBarStyle(lightIcons: Boolean) {
    val view = LocalView.current
    val dark = isAppDark()
    if (!view.isInEditMode) {
        DisposableEffect(lightIcons, dark) {
            val window = view.context.findActivity().window
            val controller = WindowCompat.getInsetsController(window, view)
            // در تم تاریک همیشه آیکون سفید؛ در تم روشن فقط روی صفحاتی که سربرگ گرادیانی پشت نوار وضعیت می‌رود
            controller.isAppearanceLightStatusBars = !(lightIcons || dark)
            controller.isAppearanceLightNavigationBars = !dark
            onDispose { }
        }
    }
}

/** یافتن Activity از دل Context (برای کنترل Window/Insets) */
private tailrec fun Context.findActivity(): Activity =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> error("Could not find activity from context: $this")
    }
