package com.fooddelivery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.fooddelivery.R

internal val Wine = Color(0xFF6E2738)
internal val Linen = Color(0xFFFAEFDB)
internal val Stitch = Color(0xFFE1AA78)

private val LightColors = lightColorScheme(
    primary = Color(0xFF873348), onPrimary = Color.White,
    primaryContainer = Color(0xFFF6DCE0), onPrimaryContainer = Color(0xFF651D34),
    secondary = Color(0xFF465942), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E9DA), onSecondaryContainer = Color(0xFF30412E),
    background = Color(0xFFF7F1E7), onBackground = Color(0xFF27251F),
    surface = Color(0xFFFFFCF6), onSurface = Color(0xFF27251F),
    surfaceVariant = Color(0xFFF0E4D5), onSurfaceVariant = Color(0xFF62574B),
    outline = Color(0xFF857568), outlineVariant = Color(0xFFE1D5C7),
    error = Color(0xFF9F292C)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB1C3), onPrimary = Color(0xFF532032),
    primaryContainer = Color(0xFF542535), onPrimaryContainer = Color(0xFFFFDDE4),
    secondary = Color(0xFFBDCFB3), onSecondary = Color(0xFF253323),
    secondaryContainer = Color(0xFF334131), onSecondaryContainer = Color(0xFFE3E9DA),
    background = Color(0xFF211B18), onBackground = Color(0xFFF8EBDE),
    surface = Color(0xFF2C2421), onSurface = Color(0xFFF8EBDE),
    surfaceVariant = Color(0xFF3B302B), onSurfaceVariant = Color(0xFFDFCBBD),
    outline = Color(0xFFAE9688), outlineVariant = Color(0xFF54433B)
)

private val Serif = FontFamily(Font(R.font.cormorant_garamond))
private val Sans = FontFamily(Font(R.font.inter))

private val MenuTypography = Typography(
    displayLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 60.sp, lineHeight = 56.sp),
    displayMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 46.sp),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 41.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 35.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp)
)

@Composable
fun FoodDeliveryTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MenuTypography,
        content = content
    )
}
