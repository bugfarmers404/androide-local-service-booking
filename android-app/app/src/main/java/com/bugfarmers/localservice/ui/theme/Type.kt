package com.bugfarmers.localservice.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BookingTypography = Typography(
    displayLarge = TextStyle(fontSize=32.sp,lineHeight=40.sp,fontWeight=FontWeight.Bold),
    headlineLarge = TextStyle(fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize=24.sp,lineHeight=30.sp,fontWeight=FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize=20.sp,lineHeight=26.sp,fontWeight=FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize=18.sp,lineHeight=24.sp,fontWeight=FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize=16.sp,lineHeight=23.sp),
    bodyMedium = TextStyle(fontSize=15.sp,lineHeight=21.sp),
    labelLarge = TextStyle(fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium),
    labelMedium = TextStyle(fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.Medium)
)
