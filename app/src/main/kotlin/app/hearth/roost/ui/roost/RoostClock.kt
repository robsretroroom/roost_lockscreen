package app.hearth.roost.ui.roost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.hearth.roost.firelight.*

// moves to kit 38

object RoostClockSpec {
    /** The time in words, on up to three lines, and in numbers; smaller on a narrow screen. */
    val WORDS = 72.sp; val NUMBERS = 140.sp; val WORDS_NARROW = 48.sp; val NUMBERS_NARROW = 96.sp
    val GAP = 8.dp
    @Composable fun style(size: TextUnit, pal: FirePal): TextStyle = fireTitle(size, pal.text).copy(lineHeight = 1.06.em)
}

/** The big clock of the lockscreen: [day] small above it, and the time in one to three lines that never break by themselves. */
@Composable
fun RoostClock(day: String, lines: List<String>, words: Boolean, pal: FirePal, modifier: Modifier = Modifier, narrow: Boolean = false) = Column(modifier, Arrangement.spacedBy(RoostClockSpec.GAP)) {
    BasicText(day, Modifier.testTag("day"), style = fireText(FireType.ROW, pal.sub), maxLines = 1)
    val size = if (words) (if (narrow) RoostClockSpec.WORDS_NARROW else RoostClockSpec.WORDS) else if (narrow) RoostClockSpec.NUMBERS_NARROW else RoostClockSpec.NUMBERS
    BasicText(lines.joinToString("\n"), Modifier.testTag("clock"), style = RoostClockSpec.style(size, pal), maxLines = lines.size, softWrap = false)
}
