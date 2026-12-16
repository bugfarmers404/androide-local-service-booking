package com.bugfarmers.localservice.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bugfarmers.localservice.R

@OptIn(ExperimentalTextApi::class)
private fun manrope(weight:FontWeight)=Font(
    resId=R.font.manrope_variable,
    weight=weight,
    variationSettings=FontVariation.Settings(weight=weight,style=FontStyle.Normal)
)

@OptIn(ExperimentalTextApi::class)
private val ManropeFont = FontFamily(
    manrope(FontWeight.Normal),
    manrope(FontWeight.Medium),
    manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold),
    manrope(FontWeight.ExtraBold)
)
private val AppFont = if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.O) ManropeFont else FontFamily.SansSerif

val BookingTypography = Typography(
    displayLarge = TextStyle(fontFamily=AppFont,fontSize=36.sp,lineHeight=42.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.8).sp),
    displayMedium = TextStyle(fontFamily=AppFont,fontSize=32.sp,lineHeight=39.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.6).sp),
    displaySmall = TextStyle(fontFamily=AppFont,fontSize=28.sp,lineHeight=35.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.4).sp),
    headlineLarge = TextStyle(fontFamily=AppFont,fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.5).sp),
    headlineMedium = TextStyle(fontFamily=AppFont,fontSize=24.sp,lineHeight=30.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-0.3).sp),
    headlineSmall = TextStyle(fontFamily=AppFont,fontSize=21.sp,lineHeight=27.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-0.2).sp),
    titleLarge = TextStyle(fontFamily=AppFont,fontSize=19.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-0.15).sp),
    titleMedium = TextStyle(fontFamily=AppFont,fontSize=17.sp,lineHeight=23.sp,fontWeight=FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily=AppFont,fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium,letterSpacing=0.1.sp),
    bodyLarge = TextStyle(fontFamily=AppFont,fontSize=16.sp,lineHeight=24.sp,letterSpacing=0.05.sp),
    bodyMedium = TextStyle(fontFamily=AppFont,fontSize=15.sp,lineHeight=22.sp),
    bodySmall = TextStyle(fontFamily=AppFont,fontSize=13.sp,lineHeight=19.sp),
    labelLarge = TextStyle(fontFamily=AppFont,fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,letterSpacing=0.15.sp),
    labelMedium = TextStyle(fontFamily=AppFont,fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.Medium,letterSpacing=0.15.sp),
    labelSmall = TextStyle(fontFamily=AppFont,fontSize=12.sp,lineHeight=16.sp,fontWeight=FontWeight.Medium,letterSpacing=0.2.sp)
)
