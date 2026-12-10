package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Grille d’espacements et rayons emboîtés de Signet (DESIGN.md § 3). */
object SignetSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val minTouch = 48.dp
}

object SignetShapes {
    val page = RoundedCornerShape(4.dp)
    val chip = RoundedCornerShape(8.dp)
    val card = RoundedCornerShape(12.dp)
    val sheet = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
}
