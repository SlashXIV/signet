package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gabrielifrim.signet.core.ui.R

@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight): Font = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val SourceSerif4Family: FontFamily = FontFamily(
    variableFont(R.font.source_serif_4_var, FontWeight.Normal),
    variableFont(R.font.source_serif_4_var, FontWeight.SemiBold),
    variableFont(R.font.source_serif_4_var, FontWeight.Bold),
)

val SourceSans3Family: FontFamily = FontFamily(
    variableFont(R.font.source_sans_3_var, FontWeight.Normal),
    variableFont(R.font.source_sans_3_var, FontWeight.Medium),
    variableFont(R.font.source_sans_3_var, FontWeight.SemiBold),
    variableFont(R.font.source_sans_3_var, FontWeight.Bold),
)

val SourceCodeProFamily: FontFamily = FontFamily(
    variableFont(R.font.source_code_pro_var, FontWeight.Normal),
    variableFont(R.font.source_code_pro_var, FontWeight.SemiBold),
    variableFont(R.font.source_code_pro_var, FontWeight.Bold),
)

/** Styles nommés par usage (DESIGN.md § 3). */
@Immutable
data class SignetTypography(
    val poster: TextStyle,
    val title: TextStyle,
    val section: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val action: TextStyle,
    val folio: TextStyle,
    val eyebrow: TextStyle,
)

fun signetTypography(isDark: Boolean): SignetTypography {
    val bodyWeight = if (isDark) FontWeight.Medium else FontWeight.Normal
    return SignetTypography(
        poster = TextStyle(
            fontFamily = SourceSerif4Family,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.5).sp,
        ),
        title = TextStyle(
            fontFamily = SourceSerif4Family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
        ),
        section = TextStyle(
            fontFamily = SourceSans3Family,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        body = TextStyle(
            fontFamily = SourceSans3Family,
            fontWeight = bodyWeight,
            fontSize = 15.sp,
            lineHeight = if (isDark) 23.sp else 22.sp,
        ),
        caption = TextStyle(
            fontFamily = SourceSans3Family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        action = TextStyle(
            fontFamily = SourceSans3Family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        folio = TextStyle(
            fontFamily = SourceCodeProFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = "tnum",
        ),
        eyebrow = TextStyle(
            fontFamily = SourceSans3Family,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.9.sp,
        ),
    )
}
