package `in`.evorez.executing.ui.navigation

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Hardware-accelerated optical refraction & backdrop blur helpers.
 * Uses AGSL RuntimeShader on Android 13+ (API 33) and RenderEffect blur on Android 12+ (API 31),
 * gracefully falling back to layered translucent rendering on API 26-30.
 */
object LiquidGlassShader {

    private const val AGSL_REFRACTION = """
        uniform shader contents;
        uniform float2 resolution;
        uniform float2 lensCenter;
        uniform float2 lensHalfSize;
        uniform float strength;

        half4 main(float2 fragCoord) {
            float2 d = abs(fragCoord - lensCenter) - lensHalfSize;
            float dist = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
            if (dist < 14.0 && strength > 0.01) {
                float edgeFactor = smoothstep(14.0, -18.0, dist);
                float2 dir = normalize(fragCoord - lensCenter + float2(0.0001, 0.0001));
                float2 offset = dir * edgeFactor * strength * 4.5;
                float2 samplePos = clamp(fragCoord - offset, float2(0.0, 0.0), resolution - float2(1.0, 1.0));
                return contents.eval(samplePos);
            }
            return contents.eval(fragCoord);
        }
    """

    fun createLensRefractionModifier(
        enabled: Boolean,
        lensCenterX: Float,
        lensCenterY: Float,
        lensHalfWidth: Float,
        lensHalfHeight: Float,
        strength: Float
    ): Modifier {
        if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || strength <= 0.01f) {
            return Modifier
        }
        return lensRefractionApi33(lensCenterX, lensCenterY, lensHalfWidth, lensHalfHeight, strength)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun lensRefractionApi33(
        lensCenterX: Float,
        lensCenterY: Float,
        lensHalfWidth: Float,
        lensHalfHeight: Float,
        strength: Float
    ): Modifier = Modifier.graphicsLayer {
        if (size.width > 1f && size.height > 1f) {
            val shader = RuntimeShader(AGSL_REFRACTION).apply {
                setFloatUniform("resolution", size.width, size.height)
                setFloatUniform("lensCenter", lensCenterX, lensCenterY)
                setFloatUniform("lensHalfSize", lensHalfWidth, lensHalfHeight)
                setFloatUniform("strength", strength)
            }
            renderEffect = RenderEffect
                .createRuntimeShaderEffect(shader, "contents")
                .asComposeRenderEffect()
        }
    }

    fun createBackdropBlurModifier(enabled: Boolean, radiusPx: Float): Modifier {
        if (!enabled || radiusPx <= 0.5f || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return Modifier
        }
        return backdropBlurApi31(radiusPx)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun backdropBlurApi31(radiusPx: Float): Modifier = Modifier.graphicsLayer {
        renderEffect = RenderEffect
            .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }
}
