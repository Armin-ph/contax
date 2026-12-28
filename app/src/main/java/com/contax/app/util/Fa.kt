package com.contax.app.util

import android.content.res.Configuration
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * دیجیت فارسی/عربی — آگاه از زبان برنامه (Locale-aware).
 *
 * در زبان فارسی اعداد لاتین به رقم‌های فارسی (۰-۹) و در زبان عربی به رقم‌های
 * عربی‌هندی (٠-٩) تبدیل می‌شوند. در بقیهٔ زبان‌ها (انگلیسی، اسپانیایی، فرانسوی،
 * آلمانی، پرتغالی، ژاپنی، چینی و روسی) همان اعداد لاتین بدون تغییر می‌مانند.
 */
object Fa {
    private val FA_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    /** زبان جاری برنامه — پیش‌فرض فارسی */
    @Volatile
    private var appLanguage: AppLanguage = AppLanguage.FA

    /**
     * همگام‌سازی زبان برنامه با کانفیگ اکتیویتی.
     * در MainActivity.onCreate (پیش از setContent) فراخوانی می‌شود؛
     * با تغییر زبان، اکتیویتی ساخته از نو می‌شود و این تابع دوباره اجرا می‌شود.
     */
    fun syncLocale(configuration: Configuration) {
        appLanguage = AppLanguage.fromConfiguration(configuration)
    }

    /** همگام‌سازی زبان برنامه از لوکیل اعمال‌شده در AppCompat (منبع معتبر per-app locale) */
    fun syncLanguage(languageTag: String?) {
        appLanguage = AppLanguage.fromTag(languageTag)
    }

    /** زبان جاری برنامه */
    val currentLanguage: AppLanguage
        get() = appLanguage

    /** Locale جاری برای قالب‌بندی تاریخ و عدد */
    val currentLocale: Locale
        get() = appLanguage.locale

    /** آیا زبان فعلی برنامه فارسی است؟ (تقویم جلالی و ارقام فارسی) */
    val isPersian: Boolean
        get() = appLanguage == AppLanguage.FA

    /** آیا زبان فعلی برنامه عربی است؟ (ارقام عربی‌هندی) */
    val isArabic: Boolean
        get() = appLanguage == AppLanguage.AR

    /** آیا زبان فعلی راست‌به‌چپ است؟ (فارسی و عربی) */
    val isRtl: Boolean
        get() = appLanguage == AppLanguage.FA || appLanguage == AppLanguage.AR

    private fun mapDigits(s: String, digits: CharArray): String {
        return buildString {
            for (c in s) append(if (c in '0'..'9') digits[c - '0'] else c)
        }
    }

    fun str(s: String): String = when (appLanguage) {
        AppLanguage.FA -> mapDigits(s, FA_DIGITS)
        AppLanguage.AR -> mapDigits(s, AR_DIGITS)
        else -> s
    }

    fun num(n: Number): String = str(n.toString())
}

/**
 * Pure-Kotlin Gregorian → Jalali (Persian) date conversion.
 * No dependency on android.icu so it compiles on every SDK level.
 */
object JalaliDate {
    data class JDate(val year: Int, val month: Int, val day: Int) // month 1..12

    private val G_MONTH_DAYS = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    fun fromMillis(ms: Long): JDate {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        return gregorianToJalali(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun gregorianToJalali(gy0: Int, gm: Int, gd: Int): JDate {
        var gy = gy0
        val jy0 = if (gy <= 1600) 0 else 979
        gy -= if (gy <= 1600) 621 else 1600
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 365 * gy +
            (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 400) / 400 -
            80 + gd + G_MONTH_DAYS[gm - 1]
        var jy = jy0 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }
        return JDate(jy, jm, jd)
    }
}

private val JALALI_MONTHS = arrayOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

/**
 * تاریخ متناسب با زبان برنامه:
 * فارسی: «۱ فروردین ۱۴۰۴، ۰۹:۳۰» (تقویم جلالی) — بقیهٔ زبان‌ها: قالب و نام ماهِ
 * همان زبان با تقویم میلادی (مثلاً «Jan 5, 2025 09:30» در انگلیسی).
 */
fun formatJalali(ms: Long, withTime: Boolean = true): String = try {
    if (Fa.isPersian) {
        val j = JalaliDate.fromMillis(ms)
        val base = "${j.day} ${JALALI_MONTHS[j.month - 1]} ${j.year}"
        if (withTime) {
            val c = Calendar.getInstance()
            c.timeInMillis = ms
            val hh = c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
            val mm = c.get(Calendar.MINUTE).toString().padStart(2, '0')
            Fa.str("$base، $hh:$mm")
        } else {
            Fa.str(base)
        }
    } else {
        val locale = Fa.currentLocale
        val skeleton = if (withTime) "yMMMdHm" else "yMMMd"
        val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
        Fa.str(SimpleDateFormat(pattern, locale).format(Date(ms)))
    }
} catch (t: Throwable) {
    SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(ms))
}

/** فارسی: «۱ فروردین» — بقیهٔ زبان‌ها: «Jan 5» به زبان خودشان */
fun formatJalaliShort(ms: Long): String = try {
    if (Fa.isPersian) {
        val j = JalaliDate.fromMillis(ms)
        Fa.str("${j.day} ${JALALI_MONTHS[j.month - 1]}")
    } else {
        val locale = Fa.currentLocale
        val pattern = DateFormat.getBestDateTimePattern(locale, "MMMd")
        Fa.str(SimpleDateFormat(pattern, locale).format(Date(ms)))
    }
} catch (t: Throwable) {
    SimpleDateFormat("MM/dd", Locale.getDefault()).format(Date(ms))
}

/** فارسی: «۲ مگابایت» — انگلیسی: «2 MB» — فرانسوی: «2 Mo» — روسی: «2 МБ» */
fun formatSize(kb: Double): String {
    val (mb, kbUnit, byteUnit) = when (Fa.currentLanguage) {
        AppLanguage.FA -> Triple("مگابایت", "کیلوبایت", "بایت")
        AppLanguage.AR -> Triple("ميجابايت", "كيلوبايت", "بايت")
        AppLanguage.FR -> Triple("Mo", "Ko", "o")
        AppLanguage.RU -> Triple("МБ", "КБ", "Б")
        AppLanguage.ES, AppLanguage.DE, AppLanguage.PT_BR,
        AppLanguage.JA, AppLanguage.ZH_CN, AppLanguage.EN -> Triple("MB", "KB", "B")
    }
    return when {
        kb >= 1024 -> "${Fa.str(trim1(kb / 1024))} $mb"
        kb >= 1 -> "${Fa.num(kb.toInt())} $kbUnit"
        else -> "${Fa.num((kb * 1024).toInt())} $byteUnit"
    }
}

private fun trim1(v: Double): String {
    val r = Math.round(v * 10.0) / 10.0
    return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
}

/** «۵ دقیقه پیش» / «5 min ago» / «hace 5 min» — به زبان جاری برنامه */
fun relativeTime(ms: Long, now: Long = System.currentTimeMillis()): String {
    val diff = now - ms
    val minutes = diff / 60000
    val l = Fa.currentLanguage
    val min = { Fa.num(minutes) }
    val hr = { Fa.num(minutes / 60) }
    val day = { Fa.num(minutes / 1440) }
    val mon = { Fa.num(minutes / 43200) }
    return when (l) {
        AppLanguage.FA -> when {
            minutes < 1 -> "همین حالا"
            minutes < 60 -> "${min()} دقیقه پیش"
            minutes < 1440 -> "${hr()} ساعت پیش"
            minutes < 43200 -> "${day()} روز پیش"
            minutes < 525600 -> "${mon()} ماه پیش"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.AR -> when {
            minutes < 1 -> "الآن"
            minutes < 60 -> "قبل ${min()} دقيقة"
            minutes < 1440 -> "قبل ${hr()} ساعة"
            minutes < 43200 -> "قبل ${day()} يوم"
            minutes < 525600 -> "قبل ${mon()} شهر"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.ES -> when {
            minutes < 1 -> "Ahora mismo"
            minutes < 60 -> "hace ${min()} min"
            minutes < 1440 -> "hace ${hr()} h"
            minutes < 43200 -> "hace ${day()} ${if (minutes / 1440 == 1L) "día" else "días"}"
            minutes < 525600 -> "hace ${mon()} ${if (minutes / 43200 == 1L) "mes" else "meses"}"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.FR -> when {
            minutes < 1 -> "À l’instant"
            minutes < 60 -> "il y a ${min()} min"
            minutes < 1440 -> "il y a ${hr()} h"
            minutes < 43200 -> "il y a ${day()} ${if (minutes / 1440 == 1L) "jour" else "jours"}"
            minutes < 525600 -> "il y a ${mon()} mois"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.DE -> when {
            minutes < 1 -> "Gerade eben"
            minutes < 60 -> "vor ${min()} Min."
            minutes < 1440 -> "vor ${hr()} Std."
            minutes < 43200 -> "vor ${day()} ${if (minutes / 1440 == 1L) "Tag" else "Tagen"}"
            minutes < 525600 -> "vor ${mon()} ${if (minutes / 43200 == 1L) "Monat" else "Monaten"}"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.PT_BR -> when {
            minutes < 1 -> "Agora mesmo"
            minutes < 60 -> "há ${min()} min"
            minutes < 1440 -> "há ${hr()} h"
            minutes < 43200 -> "há ${day()} ${if (minutes / 1440 == 1L) "dia" else "dias"}"
            minutes < 525600 -> "há ${mon()} ${if (minutes / 43200 == 1L) "mês" else "meses"}"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.JA -> when {
            minutes < 1 -> "たった今"
            minutes < 60 -> "${min()} 分前"
            minutes < 1440 -> "${hr()} 時間前"
            minutes < 43200 -> "${day()} 日前"
            minutes < 525600 -> "${mon()} か月前"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.ZH_CN -> when {
            minutes < 1 -> "刚刚"
            minutes < 60 -> "${min()} 分钟前"
            minutes < 1440 -> "${hr()} 小时前"
            minutes < 43200 -> "${day()} 天前"
            minutes < 525600 -> "${mon()} 个月前"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.RU -> when {
            minutes < 1 -> "Только что"
            minutes < 60 -> "${min()} мин назад"
            minutes < 1440 -> "${hr()} ч назад"
            minutes < 43200 -> "${day()} дн. назад"
            minutes < 525600 -> "${mon()} мес. назад"
            else -> formatJalali(ms, withTime = false)
        }
        AppLanguage.EN -> when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${min()} min ago"
            minutes < 1440 -> "${hr()} hr ago"
            minutes < 43200 -> "${day()} ${if (minutes / 1440 == 1L) "day" else "days"} ago"
            minutes < 525600 -> "${mon()} ${if (minutes / 43200 == 1L) "month" else "months"} ago"
            else -> formatJalali(ms, withTime = false)
        }
    }
}

fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when (parts.size) {
        0 -> if (Fa.isRtl) "؟" else "?"
        1 -> parts[0].take(1)
        else -> parts[0].take(1) + parts[1].take(1)
    }
}

/**
 * نمایش زیبای شماره تلفن.
 * علامت LRM (U+200E) در ابتدا و انتها باعث می‌شود شماره در متن راست‌به‌چپ،
 * چپ‌به‌راست و بدون جابه‌جایی گروه‌های عددی نمایش داده شود.
 * ارقام فقط در زبان فارسی (فارسی) و عربی (عربی‌هندی) تبدیل می‌شوند.
 */
fun formatPhone(raw: String): String {
    val digits = buildString {
        for (c in raw) if (c in '0'..'9') append(c)
    }
    val grouped = when {
        digits.length == 11 && digits.startsWith("0") ->
            "${digits.substring(0, 4)} ${digits.substring(4, 7)} ${digits.substring(7, 9)} ${digits.substring(9, 11)}"
        digits.length == 12 && digits.startsWith("98") ->
            "+98 ${digits.substring(2, 5)} ${digits.substring(5, 8)} ${digits.substring(8, 12)}"
        digits.length == 10 && digits.startsWith("9") ->
            "+98 ${digits.substring(0, 3)} ${digits.substring(3, 6)} ${digits.substring(6, 10)}"
        else -> raw
    }
    return "\u200E" + Fa.str(grouped) + "\u200E"
}

/** Persian-aware avatar palette index */
fun avatarColorIndex(seed: String): Int {
    var h = 0
    for (c in seed) h = h * 31 + c.code
    return Math.abs(h) % 6
}

/** Normalize phone numbers for comparison: +98/0098 → 0, strip non-digits, Persian digits → latin */
object PhoneNormalizer {
    fun normalize(raw: String): String {
        val sb = StringBuilder()
        for (c in raw) {
            when (c) {
                in '۰'..'۹' -> sb.append('0' + (c - '۰'))
                in '٠'..'٩' -> sb.append('0' + (c - '٠'))
                in '0'..'9' -> sb.append(c)
            }
        }
        var s = sb.toString()
        s = when {
            s.startsWith("0098") -> "0" + s.substring(4)
            s.startsWith("98") && s.length >= 12 -> "0" + s.substring(2)
            s.startsWith("9") && s.length == 10 -> "0" + s
            else -> s
        }
        return s
    }

    fun isIrMobile(raw: String): Boolean = normalize(raw).matches(Regex("^09\\d{9}$"))
}
