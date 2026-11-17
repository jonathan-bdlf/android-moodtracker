package fr.moodtracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import fr.moodtracker.data.Mood
import fr.moodtracker.ui.theme.CardShape
import fr.moodtracker.ui.theme.MoodThemeValues

/** One UI style card: large radius, white (light) or dark grey (dark) on the app background. */
@Composable
fun MoodCard(
    modifier: Modifier = Modifier,
    brush: Brush? = null,
    shape: Shape = CardShape,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush ?: SolidColor(MoodThemeValues.surfaces.card))
            .padding(contentPadding),
        content = content,
    )
}

/** Soft gradient from the mood colour (top) to the card colour, animated when the mood changes. */
@Composable
fun moodCardBrush(mood: Mood?): Brush {
    val surfaces = MoodThemeValues.surfaces
    val target = mood?.color
        ?.copy(alpha = if (surfaces.isDark) 0.34f else 0.30f)
        ?.compositeOver(surfaces.card)
        ?: surfaces.card
    val top by animateColorAsState(target, label = "moodTint")
    return Brush.verticalGradient(listOf(top, surfaces.card))
}

/** Shape of one row in a One UI grouped list: only the outer corners of the group are rounded. */
fun groupItemShape(index: Int, count: Int): Shape {
    val radius = 26.dp
    return when {
        count == 1 -> CardShape
        index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
        index == count - 1 -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
        else -> RectangleShape
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    )
}
