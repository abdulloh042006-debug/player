package com.shaxsiy.player.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaxsiy.player.R
import com.shaxsiy.player.ui.theme.NeonCyan
import com.shaxsiy.player.ui.theme.TextPrimary
import com.shaxsiy.player.ui.theme.TextSecondary
import java.util.Locale

private val tileColors = listOf(
    Color(0xFF83DBCB),
    Color(0xFFC5B6FF),
    Color(0xFFF0AECF),
    Color(0xFFB0CEFF),
    Color(0xFFF0CC9C)
)
private val words = Regex("[\\p{L}\\p{N}]+(?:[ʻʼ‘’'\\u0060][\\p{L}\\p{N}]+)*")
private val noArtist = setOf("unknown", "unknown artist", "<unknown>", "noma’lum", "nomaʻlum", "noma'lum")

@Composable
fun PlayerBrandBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.ic_player_brand),
            contentDescription = null,
            modifier = Modifier.size(42.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Shaxsiy Pleyer",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Musiqa kutubxonasi",
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Decorative, deterministic identity card that requires no account or network access. */
@Composable
fun MusicIdentityTile(
    label: String,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    val normalized = remember(label) { label.trim().lowercase(Locale.ROOT) }
    val initials = remember(normalized) {
        if (normalized in noArtist) "" else words.findAll(normalized).take(2).map {
            val word = it.value
            word.substring(0, Character.charCount(word.codePointAt(0))).uppercase(Locale.ROOT)
        }.joinToString("")
    }
    val accent = if (active) NeonCyan else tileColors[Math.floorMod(normalized.hashCode(), tileColors.size)]
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), Color(0xFF151A2E)))
            )
            .border(1.dp, accent.copy(alpha = if (active) 0.7f else 0.34f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (initials.isBlank() || active) {
            Icon(fallbackIcon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        } else {
            // The full name is already shown next to the tile, so the decoration is not read twice.
            Text(
                text = initials,
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.clearIdentitySemantics()
            )
        }
    }
}

private fun Modifier.clearIdentitySemantics(): Modifier =
    clearAndSetSemantics {}
