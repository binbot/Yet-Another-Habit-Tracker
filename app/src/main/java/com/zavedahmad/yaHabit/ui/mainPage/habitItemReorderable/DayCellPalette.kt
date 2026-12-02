package com.zavedahmad.yaHabit.ui.mainPage.habitItemReorderable

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.zavedahmad.yaHabit.database.entities.DayState

internal enum class DayIconKind { Check, Close, DoubleArrow, Number, None }

internal data class DayVisuals(
    val bgColor: Color,
    val textColor: Color,
    val borderColor: Color,
    val iconKind: DayIconKind
)

internal fun resolveDayVisuals(state: DayState, cs: ColorScheme): DayVisuals = when (state) {
    DayState.AbsoluteMore ->
        DayVisuals(cs.primaryContainer.copy(0.3f), cs.primary, cs.primary.copy(0.5f), DayIconKind.Number)
    DayState.AbsoluteMoreDisabled ->
        DayVisuals(cs.inverseSurface.copy(0.3f), cs.onSurface.copy(0.5f), cs.inverseSurface.copy(0.1f), DayIconKind.Number)
    DayState.Absolute ->
        DayVisuals(cs.primary, cs.onPrimary, cs.primary, DayIconKind.Check)
    DayState.Partial ->
        DayVisuals(cs.primaryContainer.copy(0.5f), cs.primary, cs.primary.copy(0.3f), DayIconKind.Number)
    DayState.NegativeCount ->
        DayVisuals(cs.primaryContainer.copy(0.5f), cs.primary, cs.primary.copy(0.3f), DayIconKind.Number)
    DayState.NegativeCountDisabled ->
        DayVisuals(cs.inverseSurface.copy(0.2f), cs.onSurface.copy(0.3f), cs.inverseSurface.copy(0.1f), DayIconKind.Number)
    DayState.NotNeeded ->
        DayVisuals(cs.surfaceVariant.copy(0.3f), cs.primary.copy(0.5f), cs.primary.copy(0.2f), DayIconKind.Check)
    DayState.NotNeededDisabled ->
        DayVisuals(cs.surfaceVariant.copy(0.15f), cs.onSurface.copy(0.3f), cs.primary.copy(0.1f), DayIconKind.Check)
    DayState.AbsoluteDisabled ->
        DayVisuals(cs.inverseSurface.copy(0.5f), cs.onSurface.copy(0.5f), cs.inverseSurface.copy(0.1f), DayIconKind.Check)
    DayState.PartialDisabled ->
        DayVisuals(cs.inverseSurface.copy(0.2f), cs.onSurface.copy(0.3f), cs.inverseSurface.copy(0.1f), DayIconKind.Number)
    DayState.IncompleteDisabled ->
        DayVisuals(cs.inverseSurface.copy(0.05f), cs.onSurfaceVariant.copy(0.3f), cs.inverseSurface.copy(0.05f), DayIconKind.Close)
    DayState.NoteDisabled ->
        DayVisuals(cs.secondaryContainer.copy(0.3f), cs.onSecondaryContainer.copy(0.7f), cs.secondaryContainer.copy(0.1f), DayIconKind.Close)
    DayState.FailedDisabled ->
        DayVisuals(Color(0xFFF44336).copy(alpha = 0.1f), Color(0xFFF44336).copy(alpha = 0.3f), Color(0xFFF44336).copy(alpha = 0.1f), DayIconKind.Number)
    DayState.Incomplete ->
        DayVisuals(cs.surfaceVariant, cs.onSurfaceVariant, cs.primary.copy(0.5f), DayIconKind.Close)
    DayState.Note ->
        DayVisuals(cs.secondaryContainer, cs.onSecondaryContainer, cs.secondary, DayIconKind.Close)
    DayState.Skip ->
        DayVisuals(cs.tertiaryContainer, cs.onTertiaryContainer, cs.tertiary, DayIconKind.DoubleArrow)
    DayState.SkipDisabled ->
        DayVisuals(cs.tertiaryContainer.copy(0.4f), cs.onTertiaryContainer.copy(0.5f), cs.tertiary, DayIconKind.DoubleArrow)
    DayState.Failed ->
        DayVisuals(Color(0xFFF44336).copy(alpha = 0.2f), Color(0xFFF44336), Color(0xFFF44336), DayIconKind.Number)
    DayState.Error ->
        DayVisuals(cs.error, cs.onError, cs.primary, DayIconKind.None)
}
