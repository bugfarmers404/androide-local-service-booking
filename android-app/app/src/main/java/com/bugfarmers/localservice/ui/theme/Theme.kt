package com.bugfarmers.localservice.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColors = lightColorScheme(
    primary=BrandIndigo,onPrimary=Color.White,primaryContainer=Color(0xFFE0E7FF),
    secondary=BrandTeal,tertiary=BrandAmber,background=Color(0xFFF8FAFC),surface=Color.White,
    surfaceVariant=Color(0xFFEEF2F7),outline=Color(0xFFCBD5E1),error=AppError
)
private val DarkColors = darkColorScheme(
    primary=BrandIndigoDark,onPrimary=Color(0xFF1E1B4B),primaryContainer=Color(0xFF3730A3),
    secondary=BrandTealDark,tertiary=Color(0xFFFBBF24),background=Color(0xFF0F172A),surface=Color(0xFF1E293B),
    surfaceVariant=Color(0xFF273449),outline=Color(0xFF475569),error=Color(0xFFFCA5A5)
)
private val BookingShapes=Shapes(
    extraSmall=RoundedCornerShape(8.dp),small=RoundedCornerShape(14.dp),medium=RoundedCornerShape(20.dp),large=RoundedCornerShape(24.dp),extraLarge=RoundedCornerShape(28.dp)
)

object AppSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val screen: Dp = 20.dp
}

@Composable
fun LocalServiceBookingTheme(darkTheme:Boolean=isSystemInDarkTheme(),content:@Composable ()->Unit) {
    MaterialTheme(colorScheme=if(darkTheme)DarkColors else LightColors,typography=BookingTypography,shapes=BookingShapes,content=content)
}
