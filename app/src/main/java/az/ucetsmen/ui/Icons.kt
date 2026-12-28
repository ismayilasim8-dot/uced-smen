package az.ucetsmen.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Small stroke icons (24×24 grid), same shapes as in the design mockup. */
object Ic {
    private fun stroke(name: String, vararg paths: String, width: Float = 2f): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.White),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun fill(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { addPath(pathData = addPathNodes(it), fill = SolidColor(Color.White)) }
        }.build()

    private const val CIRCLE13 = "M4,13a8,8 0 1,0 16,0a8,8 0 1,0 -16,0"

    val timer by lazy { stroke("timer", CIRCLE13, "M12,9v4l2,2M10,2h4") }
    val chart by lazy { stroke("chart", "M4,20V10M10,20V4M16,20v-8M22,20H2") }
    val list by lazy { stroke("list", "M8,6h13M8,12h13M8,18h13M3,6h0.01M3,12h0.01M3,18h0.01") }
    val gear by lazy {
        stroke(
            "gear", "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0",
            "M12,2v3M12,19v3M4.9,4.9l2.1,2.1M17,17l2.1,2.1M2,12h3M19,12h3M4.9,19.1L7,17M17,7l2.1,-2.1",
        )
    }
    val play by lazy { fill("play", "M8,5.2v13.6a1,1 0 0,0 1.52,0.85l10.6,-6.8a1,1 0 0,0 0,-1.7L9.52,4.35A1,1 0 0,0 8,5.2z") }
    val pen by lazy { stroke("pen", "M4,20h4L19,9l-4,-4L4,16v4z", width = 2.2f) }
    val plus by lazy { stroke("plus", "M12,5v14M5,12h14", width = 2.6f) }
    val export by lazy { stroke("export", "M12,3v12M7,10l5,5 5,-5M5,21h14") }
    val left by lazy { stroke("left", "M15,18l-6,-6 6,-6", width = 2.4f) }
    val right by lazy { stroke("right", "M9,18l6,-6 -6,-6", width = 2.4f) }
    val check by lazy { stroke("check", "M5,12l5,5 9,-10", width = 2.8f) }
    val info by lazy { stroke("info", "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0", "M12,11v5M12,7.5v0.5") }
    val up by lazy { stroke("up", "M12,19V6M6,11l6,-6 6,6", width = 2.4f) }
    val globe by lazy {
        stroke("globe", "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0", "M3,12h18M12,3c2.5,2.6 3.8,5.6 3.8,9s-1.3,6.4 -3.8,9c-2.5,-2.6 -3.8,-5.6 -3.8,-9S9.5,5.6 12,3z")
    }
    val arrowRight by lazy { stroke("arrowRight", "M5,12h14M13,6l6,6 -6,6", width = 2.4f) }
    val trash by lazy { stroke("trash", "M4,7h16M9,7V4h6v3M6,7l1,13h10l1,-13") }
    val bell by lazy { stroke("bell", CIRCLE13, "M12,9v4l2,2M5,3L2,6M19,3l3,3", width = 2.2f) }
    val share by lazy {
        stroke("share", "M3,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0", "M15,6a3,3 0 1,0 6,0a3,3 0 1,0 -6,0", "M15,18a3,3 0 1,0 6,0a3,3 0 1,0 -6,0", "M8.7,10.7l6.6,-3.4M8.7,13.3l6.6,3.4")
    }
    val copy by lazy { stroke("copy", "M9,9h11v11H9z", "M15,9V4H4v11h5") }
    val faceId by lazy {
        stroke(
            "faceId", "M4,8V6a2,2 0 0,1 2,-2h2M4,16v2a2,2 0 0,0 2,2h2M16,4h2a2,2 0 0,1 2,2v2M16,20h2a2,2 0 0,0 2,-2v-2",
            "M9,10v0.01M15,10v0.01M9.5,15a3.5,3.5 0 0,0 5,0",
        )
    }
    val calendar by lazy { stroke("calendar", "M4,7a2,2 0 0,1 2,-2h12a2,2 0 0,1 2,2v12a2,2 0 0,1 -2,2H6a2,2 0 0,1 -2,-2z", "M16,3v4M8,3v4M4,11h16") }
    val moon by lazy { stroke("moon", "M12,3a7.5,7.5 0 0,0 8.3,12.4A9,9 0 1,1 12,3z") }
    val help by lazy { stroke("help", "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0", "M9.5,9a2.5,2.5 0 1,1 3.5,2.3c-0.6,0.3 -1,0.9 -1,1.7M12,17v0.01") }
    val hand by lazy { stroke("hand", "M8,13V5.5a1.5,1.5 0 0,1 3,0V12M11,11.5v-2a1.5,1.5 0 0,1 3,0V12M14,10.5a1.5,1.5 0 0,1 3,0V12M17,11.5a1.5,1.5 0 0,1 3,0V16a6,6 0 0,1 -6,6h-2a6,6 0 0,1 -5,-2.7L4.4,15.4a1.5,1.5 0 0,1 2.4,-1.8L8,15") }
    val close by lazy { stroke("close", "M6,6l12,12M18,6L6,18", width = 2.2f) }
    val phone by lazy { stroke("phone", "M9.5,2h5a2.5,2.5 0 0,1 2.5,2.5v15a2.5,2.5 0 0,1 -2.5,2.5h-5a2.5,2.5 0 0,1 -2.5,-2.5v-15a2.5,2.5 0 0,1 2.5,-2.5zM11,18h2") }
    val calc by lazy { stroke("calc", "M7,3h10a2,2 0 0,1 2,2v14a2,2 0 0,1 -2,2H7a2,2 0 0,1 -2,-2V5a2,2 0 0,1 2,-2zM8,7h8v3H8zM8,14h.01M12,14h.01M16,14h.01M8,17.5h.01M12,17.5h.01M16,17.5h.01") }
    val trophy by lazy { stroke("trophy", "M8,21h8M12,17v4M7,4h10v5a5,5 0 0,1 -10,0z", "M17,5h3v2a3,3 0 0,1 -3,3M7,5H4v2a3,3 0 0,0 3,3") }
    val shareUp by lazy { stroke("shareUp", "M12,3v12M8,7l4,-4 4,4M5,12v7a2,2 0 0,0 2,2h10a2,2 0 0,0 2,-2v-7") }
    val battery by lazy { stroke("battery", "M7,4h10a1,1 0 0,1 1,1v15a1,1 0 0,1 -1,1H7a1,1 0 0,1 -1,-1V5a1,1 0 0,1 1,-1zM10,2h4M12,9l-2,4h4l-2,4") }
}
