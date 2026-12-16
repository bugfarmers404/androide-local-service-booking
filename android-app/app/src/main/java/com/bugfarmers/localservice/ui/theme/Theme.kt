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
    primary=BrandCrimson,onPrimary=Color.White,primaryContainer=Color(0xFFFFDCE4),onPrimaryContainer=Color(0xFF450014),
    secondary=BrandRose,onSecondary=Color.White,secondaryContainer=Color(0xFFFFE0E7),onSecondaryContainer=Color(0xFF3E0A18),
    tertiary=BrandBlush,onTertiary=Color(0xFF39000F),background=Color(0xFFFFF8FA),onBackground=Color(0xFF21161A),
    surface=Color(0xFFFFFBFC),onSurface=Color(0xFF21161A),surfaceVariant=Color(0xFFF6E9ED),onSurfaceVariant=Color(0xFF514047),
    outline=Color(0xFF88737B),error=AppError
)
private val DarkColors = darkColorScheme(
    primary=BrandCrimson,onPrimary=Color.White,primaryContainer=Color(0xFF650019),onPrimaryContainer=Color(0xFFFFDCE4),
    secondary=BrandRoseLight,onSecondary=Color(0xFF390919),secondaryContainer=Color(0xFF67152D),onSecondaryContainer=Color(0xFFFFD9E1),
    tertiary=BrandBlush,onTertiary=Color(0xFF39000F),background=Color(0xFF02060E),onBackground=Color(0xFFFFF6F8),
    surface=Color(0xFF0E0B11),onSurface=Color(0xFFFFF6F8),surfaceVariant=Color(0xFF21141A),onSurfaceVariant=Color(0xFFC5B7BD),
    outline=Color(0xFF59424C),error=Color(0xFFFFA7B7),errorContainer=Color(0xFF54121F),onErrorContainer=Color(0xFFFFD9DE)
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
