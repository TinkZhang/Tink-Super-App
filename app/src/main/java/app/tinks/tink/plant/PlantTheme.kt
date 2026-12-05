package app.tinks.tink.plant

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

internal object PlantColors {
    val Background = Color(0xFFF4FAF2)
    val CardSurface = Color(0xFFFFFFFF)
    val CardBorder = Color(0xFFDCECD6)
    val PrimaryGreen = Color(0xFF2E8B57)
    val PrimaryGreenDark = Color(0xFF1F6B41)
    val PrimaryGreenSoft = Color(0xFFE4F4E7)
    val AccentAmber = Color(0xFFFFB74D)
    val AccentAmberSoft = Color(0xFFFFF6E5)
    val AccentAmberBorder = Color(0xFFFFDFB0)
    val TextPrimary = Color(0xFF1D3324)
    val TextSecondary = Color(0xFF56705D)
    val SlotLockedBg = Color(0xFFEDF2EC)
    val SlotLockedBorder = Color(0xFFD8E2D7)
    val SilhouetteGrey = Color(0xFFBDC9BE)
    val SilhouetteGreyDark = Color(0xFFA7B6A9)
    val CameraOverlay = Color(0xCC0D1B12)
}

/**
 * Draws one of 6 playful grey botanical silhouettes for locked PlantDex slots (#001-#200).
 */
@Composable
internal fun LockedPlantSilhouette(
    variant: Int,
    modifier: Modifier = Modifier,
    tint: Color = PlantColors.SilhouetteGrey,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = w * 0.07f, cap = StrokeCap.Round)

        when (variant % 6) {
            0 -> {
                // Sprout with two leaves
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.84f),
                    end = Offset(cx, h * 0.44f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round,
                )
                val leftLeaf = Path().apply {
                    moveTo(cx, h * 0.52f)
                    cubicTo(w * 0.22f, h * 0.48f, w * 0.16f, h * 0.24f, w * 0.34f, h * 0.22f)
                    cubicTo(w * 0.46f, h * 0.22f, cx, h * 0.38f, cx, h * 0.52f)
                    close()
                }
                val rightLeaf = Path().apply {
                    moveTo(cx, h * 0.48f)
                    cubicTo(w * 0.78f, h * 0.44f, w * 0.84f, h * 0.20f, w * 0.66f, h * 0.18f)
                    cubicTo(w * 0.54f, h * 0.18f, cx, h * 0.34f, cx, h * 0.48f)
                    close()
                }
                drawPath(leftLeaf, tint)
                drawPath(rightLeaf, tint)
            }
            1 -> {
                // Five-petal flower
                val petalRadius = w * 0.16f
                val orbit = w * 0.20f
                for (i in 0 until 5) {
                    val angle = Math.toRadians((i * 72 - 90).toDouble())
                    val px = cx + (orbit * kotlin.math.cos(angle)).toFloat()
                    val py = h * 0.38f + (orbit * kotlin.math.sin(angle)).toFloat()
                    drawCircle(color = tint, radius = petalRadius, center = Offset(px, py))
                }
                drawCircle(
                    color = PlantColors.SlotLockedBg,
                    radius = w * 0.10f,
                    center = Offset(cx, h * 0.38f),
                )
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.56f),
                    end = Offset(cx, h * 0.86f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round,
                )
            }
            2 -> {
                // Round leafy tree
                drawCircle(color = tint, radius = w * 0.26f, center = Offset(cx, h * 0.36f))
                drawCircle(color = tint, radius = w * 0.18f, center = Offset(w * 0.32f, h * 0.44f))
                drawCircle(color = tint, radius = w * 0.18f, center = Offset(w * 0.68f, h * 0.44f))
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.07f, h * 0.52f),
                    size = Size(w * 0.14f, h * 0.34f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                )
            }
            3 -> {
                // Broad tropical leaf
                val leaf = Path().apply {
                    moveTo(cx, h * 0.14f)
                    cubicTo(w * 0.82f, h * 0.28f, w * 0.80f, h * 0.68f, cx, h * 0.76f)
                    cubicTo(w * 0.20f, h * 0.68f, w * 0.18f, h * 0.28f, cx, h * 0.14f)
                    close()
                }
                drawPath(leaf, tint)
                drawLine(
                    color = PlantColors.SlotLockedBg,
                    start = Offset(cx, h * 0.28f),
                    end = Offset(cx, h * 0.72f),
                    strokeWidth = w * 0.05f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.74f),
                    end = Offset(cx, h * 0.88f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round,
                )
            }
            4 -> {
                // Four-leaf clover
                val r = w * 0.15f
                val d = w * 0.15f
                drawCircle(tint, r, Offset(cx - d, cy - d))
                drawCircle(tint, r, Offset(cx + d, cy - d))
                drawCircle(tint, r, Offset(cx - d, cy + d * 0.6f))
                drawCircle(tint, r, Offset(cx + d, cy + d * 0.6f))
                drawLine(
                    color = tint,
                    start = Offset(cx, cy + d),
                    end = Offset(cx, h * 0.88f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round,
                )
            }
            else -> {
                // Potted cactus / succulent
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.13f, h * 0.20f),
                    size = Size(w * 0.26f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
                )
                val leftArm = Path().apply {
                    moveTo(cx - w * 0.12f, h * 0.48f)
                    lineTo(w * 0.24f, h * 0.48f)
                    lineTo(w * 0.24f, h * 0.34f)
                }
                val rightArm = Path().apply {
                    moveTo(cx + w * 0.12f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.28f)
                }
                drawPath(leftArm, tint, style = stroke)
                drawPath(rightArm, tint, style = stroke)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.22f, h * 0.72f),
                    size = Size(w * 0.44f, h * 0.15f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                )
            }
        }
    }
}
