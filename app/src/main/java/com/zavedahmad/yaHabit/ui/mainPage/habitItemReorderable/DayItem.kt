package com.zavedahmad.yaHabit.ui.mainPage.habitItemReorderable


import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.zavedahmad.yaHabit.database.entities.DayState
import com.zavedahmad.yaHabit.database.entities.HabitEntity
import com.zavedahmad.yaHabit.R
import com.zavedahmad.yahabit.common.formatNumber.formatNumberToReadable
import java.time.LocalDate


@Composable
fun DayItem(
    date: LocalDate,
    state: DayState,
    repetitionsOnThisDay: Double,
    incrementHabit: () -> Unit = {},
    deleteHabit: () -> Unit = {},
    skipHabit: () -> Unit,
    unSkipHabit: () -> Unit,
    hasNote: Boolean = false,
    dialogueComposable: @Composable (Boolean, () -> Unit) -> Unit,
    interactive: Boolean = false,
    habit: HabitEntity? = null
) {
    val context = LocalContext.current
    val isDialogVisible = remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme
    val visuals = remember(state, colorScheme) { resolveDayVisuals(state, colorScheme) }
    val bgColor = visuals.bgColor
    val textColor = visuals.textColor
    val borderColor = visuals.borderColor
    val makeToast =
        { Toast.makeText(context, "Cannot modify future data", Toast.LENGTH_SHORT).show() }
    val isYesNo = habit?.repetitionPerDay == 1.0 && habit?.isNegative == false
    val buttonAction: List<() -> Unit> = when {
        state == DayState.Error -> listOf({}, {})
        state.isDisabled -> listOf(makeToast, makeToast)
        state == DayState.Skip -> listOf(unSkipHabit, { isDialogVisible.value = true })
        state == DayState.Absolute && isYesNo -> listOf(skipHabit, { isDialogVisible.value = true })
        state == DayState.AbsoluteMore -> listOf(skipHabit, { isDialogVisible.value = true })
        else -> listOf(incrementHabit, { isDialogVisible.value = true })
    }
    var iconComposable: (@Composable () -> Unit) = { }
    var dateColor: Color = colorScheme.primary
    dialogueComposable(isDialogVisible.value, { isDialogVisible.value = false })
    val fontSizeForRepetition = listOf(13, 15)
    val formattedNumber = formatNumberToReadable(number = repetitionsOnThisDay)

    iconComposable = {
        when (visuals.iconKind) {
            DayIconKind.Check -> Icon(Icons.Default.Check, "", tint = textColor)
            DayIconKind.Close -> Icon(Icons.Default.Close, "", tint = textColor)
            DayIconKind.DoubleArrow -> Icon(Icons.Default.DoubleArrow, "", tint = textColor)
            DayIconKind.Number -> Text(
                text = formattedNumber,
                textAlign = TextAlign.Center,
                color = textColor,
                maxLines = 1,
                fontSize = if (formattedNumber.length > 3) {
                    fontSizeForRepetition[0].sp
                } else {
                    fontSizeForRepetition[1].sp
                },
                modifier = Modifier.fillMaxSize()
            )
            DayIconKind.None -> {}
        }
    }
   Box(
        modifier =
            Modifier
                .fillMaxWidth()


    ) {
        Box(
            Modifier
                .clip(MaterialTheme.shapes.medium)
                .background(bgColor)
                .border(width = 1.dp, color = borderColor, shape = MaterialTheme.shapes.medium)



            ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                if (hasNote) {
                    Surface(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(5.dp),
                        tonalElevation = 5.dp,
                        shadowElevation = 100.dp,
                        color = MaterialTheme.colorScheme.tertiary
                    ) {}
                }
                Column(
                    modifier =

                        Modifier
                            .fillMaxSize()
                            .combinedClickable(
                                onLongClick = buttonAction[1],

                                onClick = {
                                    buttonAction[0]()
                                    // println("$state This is state")
                                }
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        /* Text(
                             date.dayOfWeek.name.slice(0..2),
                             style = MaterialTheme.typography.labelSmall
                         )*/
                        Text(
                            date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (interactive) {
                                dateColor
                            } else {
                                textColor
                            }
                        )
                        HorizontalDivider(modifier = Modifier.height(5.dp).fillMaxWidth(0.8f), color =  MaterialTheme.colorScheme.outlineVariant.copy(0.5f), thickness = 0.5.dp)
                    }

                    Column(
                        Modifier
                            .padding(5.dp)
                            .height(25.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {

                        iconComposable()
                    }
                }
            }
        }
    }
}