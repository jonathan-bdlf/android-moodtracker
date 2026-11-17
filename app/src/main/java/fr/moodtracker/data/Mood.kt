package fr.moodtracker.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import fr.moodtracker.R

/** The five moods, from worst to best. [level] is what gets stored in the database. */
enum class Mood(
    val level: Int,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val iconFilled: Int,
    val color: Color,
) {
    VERY_BAD(
        1, R.string.mood_very_bad,
        R.drawable.ic_sentiment_very_dissatisfied, R.drawable.ic_sentiment_very_dissatisfied_fill,
        Color(0xFFEF4B4B),
    ),
    BAD(
        2, R.string.mood_bad,
        R.drawable.ic_sentiment_dissatisfied, R.drawable.ic_sentiment_dissatisfied_fill,
        Color(0xFFFF8A3D),
    ),
    MEH(
        3, R.string.mood_meh,
        R.drawable.ic_sentiment_neutral, R.drawable.ic_sentiment_neutral_fill,
        Color(0xFFFFC93C),
    ),
    GOOD(
        4, R.string.mood_good,
        R.drawable.ic_sentiment_satisfied, R.drawable.ic_sentiment_satisfied_fill,
        Color(0xFF7CCB4F),
    ),
    VERY_GOOD(
        5, R.string.mood_very_good,
        R.drawable.ic_sentiment_very_satisfied, R.drawable.ic_sentiment_very_satisfied_fill,
        Color(0xFF22B573),
    );

    companion object {
        fun fromLevel(level: Int): Mood? = entries.firstOrNull { it.level == level }
    }
}

/** Colour for text and icons drawn on top of a mood colour (readable on all five). */
val OnMoodColor = Color(0xFF1B1B1F)
