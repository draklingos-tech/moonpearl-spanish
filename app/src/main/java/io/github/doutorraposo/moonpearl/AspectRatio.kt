package io.github.doutorraposo.moonpearl

import android.content.Context
import android.os.Build
import android.view.WindowManager
import kotlin.math.roundToInt

/** The ExtendedAspectRatio values supported by the native zelda3 engine. */
enum class AspectRatio(val iniValue: String, val ratio: Float) {
    STANDARD("4:3", 4f / 3f),
    WIDE_16_10("16:10", 16f / 10f),
    WIDE_16_9("16:9", 16f / 9f),
    WIDE_18_9("18:9", 18f / 9f);

    companion object {
        fun fromIni(value: String?): AspectRatio {
            val tokens = value.orEmpty().split(',').map { it.trim() }
            return tokens.firstNotNullOfOrNull { token -> entries.firstOrNull { it.iniValue == token } } ?: STANDARD
        }

        /** Replaces only the ratio token, keeping modifiers such as extend_y or unchanged_sprites. */
        fun toIni(current: String?, ratio: AspectRatio): String {
            val tokens = current.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
            val hasRatio = tokens.any { isRatioToken(it) }
            if (!hasRatio) return (tokens + ratio.iniValue).joinToString(", ")
            return tokens.joinToString(", ") { if (isRatioToken(it)) ratio.iniValue else it }
        }

        private fun isRatioToken(token: String) =
            entries.any { it.iniValue == token } || Regex("\\d+:\\d+").matches(token)

        /** Picks the widest native mode that fits, capped at the engine's 18:9 support. */
        fun forScreenRatio(screenRatio: Float): AspectRatio {
            if (!screenRatio.isFinite()) return STANDARD
            return entries.lastOrNull { it.ratio <= screenRatio + 0.01f } ?: STANDARD
        }

        fun forScreen(context: Context): AspectRatio = forScreenRatio(screenRatio(context))

        /** Landscape width / height of the whole display, including system bar areas. */
        fun screenRatio(context: Context): Float {
            val (w, h) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val b = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
                b.width() to b.height()
            } else {
                val m = context.resources.displayMetrics
                m.widthPixels to m.heightPixels
            }
            return maxOf(w, h).toFloat() / minOf(w, h)
        }
    }

    /** SNES lines lost at the top and at the bottom when this picture is scaled to cover [screenRatio]. */
    fun croppedLinesPerEdge(screenRatio: Float): Int =
        if (screenRatio <= ratio) 0 else (224 * (1 - ratio / screenRatio) / 2).roundToInt()

    /** SNES columns lost at each side when the screen is narrower than the picture. */
    fun croppedColumnsPerEdge(screenRatio: Float): Int =
        if (screenRatio >= ratio) 0 else (224 * (ratio - screenRatio) / 2).roundToInt()
}

/** App display modes; the first two 16:9 modes keep the engine's world at 4:3. */
enum class AspectRatioMode(
    val engineRatio: AspectRatio,
    val ignoreEngineAspectRatio: Boolean = false,
    val fixed16x9Frame: Boolean = false,
) {
    STANDARD(AspectRatio.STANDARD),
    STRETCHED_16_9(AspectRatio.STANDARD, ignoreEngineAspectRatio = true, fixed16x9Frame = true),
    ZOOM_16_9(AspectRatio.STANDARD, fixed16x9Frame = true),
    NATIVE_16_9(AspectRatio.WIDE_16_9);

    fun applyTo(ini: Ini) {
        ini["General", "ExtendedAspectRatio"] =
            AspectRatio.toIni(ini["General", "ExtendedAspectRatio"], engineRatio)
        ini["General", "IgnoreAspectRatio"] = if (ignoreEngineAspectRatio) "1" else "0"
    }

    companion object {
        fun fromStored(value: String?): AspectRatioMode? = entries.firstOrNull { it.name == value }

        fun fromIni(ratio: String?, ignoreAspectRatio: Boolean): AspectRatioMode = when {
            ignoreAspectRatio -> STRETCHED_16_9
            AspectRatio.fromIni(ratio) == AspectRatio.STANDARD -> STANDARD
            else -> NATIVE_16_9
        }
    }
}

/** Sets ExtendedAspectRatio to the widest supported ratio that fits this device's screen. */
fun Ini.useScreenAspectRatio(context: Context) {
    this["General", "ExtendedAspectRatio"] =
        AspectRatio.toIni(
            this["General", "ExtendedAspectRatio"],
            AspectRatio.forScreenRatio(AspectRatio.screenRatio(context)),
        )
}
