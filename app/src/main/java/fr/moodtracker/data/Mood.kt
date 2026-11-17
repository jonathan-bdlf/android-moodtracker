package fr.moodtracker.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import fr.moodtracker.R

/** The five moods, from worst to best. [level] is what gets stored in the database. */
enum class Mood(
    val level: Int,
    val label: String,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val iconFilled: Int,
    val color: Color,
) {
    VERY_BAD(
        1, "Très mal",
        R.drawable.ic_sentiment_very_dissatisfied, R.drawable.ic_sentiment_very_dissatisfied_fill,
        Color(0xFFE5534B),
    ),
    BAD(
        2, "Mal",
        R.drawable.ic_sentiment_dissatisfied, R.drawable.ic_sentiment_dissatisfied_fill,
        Color(0xFFF08A3C),
    ),
    MEH(
        3, "Bof",
        R.drawable.ic_sentiment_neutral, R.drawable.ic_sentiment_neutral_fill,
        Color(0xFFE9C46A),
    ),
    GOOD(
        4, "Bien",
        R.drawable.ic_sentiment_satisfied, R.drawable.ic_sentiment_satisfied_fill,
        Color(0xFF8CC265),
    ),
    VERY_GOOD(
        5, "Très bien",
        R.drawable.ic_sentiment_very_satisfied, R.drawable.ic_sentiment_very_satisfied_fill,
        Color(0xFF3DA35D),
    );

    companion object {
        fun fromLevel(level: Int): Mood? = entries.firstOrNull { it.level == level }
    }
}

/** Colour for text and icons drawn on top of a mood colour (readable on all five). */
val OnMoodColor = Color(0xFF1B1B1F)
