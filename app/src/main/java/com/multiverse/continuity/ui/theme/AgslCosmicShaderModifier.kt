package com.multiverse.continuity.ui.theme

import android.content.Context
import android.graphics.RuntimeShader
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import kotlinx.coroutines.isActive

/**
 * Major Wave 20 (`v9.0.0`) #5:
 * Battery-Aware 120Hz AGSL Cosmic / TVA Temporal Loom Shaders.
 *
 * - Runs subtle VSYNC-paced GPU `RuntimeShader` accents on Android 13+ (API 33+) 120Hz displays.
 * - Automatically disables when:
 *   1. User disables shaders in Settings (`enabled == false`)
 *   2. Pure `#000000` AMOLED Black mode is active (`pureAmoledBlack == true`)
 *   3. System Battery Saver is active (`PowerManager.isPowerSaveMode == true`)
 *   4. System Reduced Motion / Remove Animations is enabled (`ANIMATOR_DURATION_SCALE <= 0f`)
 */
object AgslCosmicShaderPolicy {

    const val AGSL_COSMIC_LOOM_SOURCE = """
        uniform float2 iResolution;
        uniform float iTime;
        uniform float4 accentPrimary;
        uniform float4 accentSecondary;

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / max(iResolution, float2(1.0, 1.0));
            float waveA = sin(uv.x * 4.2 + iTime * 0.85 + uv.y * 2.1) * 0.5 + 0.5;
            float waveB = cos(uv.y * 3.6 - iTime * 0.65 + uv.x * 1.7) * 0.5 + 0.5;
            float loom = smoothstep(0.18, 0.92, waveA * 0.6 + waveB * 0.4);
            float4 mixed = mix(accentPrimary, accentSecondary, loom);
            float alpha = (0.055 + 0.065 * loom) * mixed.a;
            return half4(mixed.rgb * alpha, alpha);
        }
    """

    fun shouldActivateShader(
        userEnabled: Boolean,
        pureAmoledBlack: Boolean,
        isPowerSaveMode: Boolean,
        animatorDurationScale: Float,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        if (!userEnabled) return false
        if (pureAmoledBlack) return false
        if (sdkInt < Build.VERSION_CODES.TIRAMISU) return false
        if (isPowerSaveMode) return false
        if (animatorDurationScale <= 0.01f) return false
        return true
    }

    fun isAllowedOnDevice(
        context: Context,
        userEnabled: Boolean,
        pureAmoledBlack: Boolean
    ): Boolean {
        val powerSave = runCatching {
            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        }.getOrDefault(false)
        val animScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        return shouldActivateShader(
            userEnabled = userEnabled,
            pureAmoledBlack = pureAmoledBlack,
            isPowerSaveMode = powerSave,
            animatorDurationScale = animScale
        )
    }
}

fun Modifier.agslCosmicLoomAccent(
    enabled: Boolean,
    pureAmoledBlack: Boolean,
    primaryAccent: Color,
    secondaryAccent: Color
): Modifier = composed {
    val context = androidx.compose.ui.platform.LocalContext.current
    val allowed = remember(context, enabled, pureAmoledBlack) {
        AgslCosmicShaderPolicy.isAllowedOnDevice(context, enabled, pureAmoledBlack)
    }
    if (!allowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }

    var timeSeconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(allowed) {
        if (!allowed) return@LaunchedEffect
        val startNs = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { nowNs ->
                timeSeconds = ((nowNs - startNs) / 1_000_000_000.0).toFloat()
            }
        }
    }

    val runtimeShader = remember {
        runCatching { RuntimeShader(AgslCosmicShaderPolicy.AGSL_COSMIC_LOOM_SOURCE) }.getOrNull()
    } ?: return@composed this

    this.drawWithCache {
        runtimeShader.setFloatUniform(
            "iResolution",
            size.width.coerceAtLeast(1f),
            size.height.coerceAtLeast(1f)
        )
        runtimeShader.setFloatUniform(
            "accentPrimary",
            primaryAccent.red,
            primaryAccent.green,
            primaryAccent.blue,
            1f
        )
        runtimeShader.setFloatUniform(
            "accentSecondary",
            secondaryAccent.red,
            secondaryAccent.green,
            secondaryAccent.blue,
            1f
        )
        val brush = ShaderBrush(runtimeShader)
        onDrawBehind {
            runtimeShader.setFloatUniform("iTime", timeSeconds)
            drawRect(brush = brush)
        }
    }
}
