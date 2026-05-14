package com.spentry.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Spentry playful palette — gradients pair these in cards/hero surfaces.
// Each "Pop" is the bright lead, "PopDark" is the deeper companion.

val Violet = Color(0xFF7C5CFF)
val VioletDark = Color(0xFF5A3FE0)
val Pink = Color(0xFFFF6BB5)
val PinkDark = Color(0xFFE34F95)
val Coral = Color(0xFFFF8A65)
val CoralDark = Color(0xFFE56A45)
val Mint = Color(0xFF3DDC97)
val MintDark = Color(0xFF26B07A)
val Sky = Color(0xFF4FC3F7)
val SkyDark = Color(0xFF2196D6)
val Sun = Color(0xFFFFC857)
val SunDark = Color(0xFFE0A93B)
val Rose = Color(0xFFFF5C8A)
val RoseDark = Color(0xFFE03A6A)

val IncomeGreen = Color(0xFF1FB85A)
val ExpenseRed = Color(0xFFE53E5E)
val TransferBlue = Color(0xFF3D8BFD)

object SpentryGradients {
    val Hero = listOf(Violet, Pink)
    val Income = listOf(Mint, MintDark)
    val Expense = listOf(Rose, Coral)
    val Transfer = listOf(Sky, Violet)
    val Sunset = listOf(Sun, Coral)
    val Aurora = listOf(Sky, Mint)
    val Berry = listOf(Pink, Violet)

    val Palette = listOf(Hero, Income, Expense, Transfer, Sunset, Aurora, Berry)
}

fun List<Color>.asBrush(): Brush = Brush.linearGradient(this)
