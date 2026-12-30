package app.hearth.roost.ui.roost

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.hearth.roost.firelight.*

// moves to kit 38

object RoostCardSpec { val WIDTH = 332.dp; val PAD = 16.dp; val COVER_WIDTH = 80.dp; val COVER_HEIGHT = 120.dp; val COVER_RADIUS = 14.dp; val LINE = 160.dp; val LAST = 18.dp
    /** In the middle of the screen, while the game starts. */
    const val STARTING_SCALE = 1.4f; const val GLIDE_MS = 500 }

/** The game played last, or the one that starts: then it says "Starting" and has the kit's loading line. */
@Composable
fun RoostCard(title: String, played: String, cover: Bitmap?, starting: Boolean, pal: FirePal, modifier: Modifier = Modifier, animate: Boolean = true) {
    val shape = RoundedCornerShape(FireSpec.CARD_RADIUS); val art = RoundedCornerShape(RoostCardSpec.COVER_RADIUS)
    Row(modifier.width(RoostCardSpec.WIDTH).fireGlass(pal, shape).padding(RoostCardSpec.PAD), Arrangement.spacedBy(RoostCardSpec.PAD), Alignment.CenterVertically) {
        Box(Modifier.size(RoostCardSpec.COVER_WIDTH, RoostCardSpec.COVER_HEIGHT).clip(art)) {
            if (cover != null) Image(cover.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else FireMissingCover(title, pal, Modifier.fillMaxSize(), showTitle = false)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
            BasicText(if (starting) "STARTING" else "LAST PLAYED", style = fireCaps(pal.sub), maxLines = 1)
            BasicText(title, style = fireTitle(FireType.CARD_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            // the line keeps its height, so nothing moves when it changes
            Box(Modifier.height(RoostCardSpec.LAST), contentAlignment = Alignment.CenterStart) {
                if (starting) FireLoadingLine(pal, Modifier.width(RoostCardSpec.LINE), animate = animate) else if (played.isNotEmpty()) BasicText(played, style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
            }
        }
    }
}

/** The person's own picture, blurred before, under Hearth's veil. */
@Composable
fun RoostPicture(picture: Bitmap, pal: FirePal) {
    Image(picture.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    Box(Modifier.fillMaxSize().background(pal.bg.copy(alpha = if (pal.isDark) 0.42f else 0.72f)))
}

/** What rises behind the lockscreen while a button is held: the warm light for A, the game's artwork, blurred before (the kit's fireGlow), for X. */
@Composable
fun RoostLight(pal: FirePal, warm: () -> Float, art: () -> Float, glow: Bitmap?) {
    if (glow != null) Box(Modifier.fillMaxSize().alpha(art())) {
        Image(glow.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High)
        // the words stay readable on any picture
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to pal.bg.copy(alpha = 0.85f), 0.4f to pal.bg.copy(alpha = 0.55f), 1f to pal.bg.copy(alpha = 0.55f))))
    }
    Box(Modifier.fillMaxSize().alpha(warm()).drawBehind { drawRect(Brush.radialGradient(0f to pal.lightNear.copy(alpha = 0.5f), 0.6f to pal.lightFar.copy(alpha = 0.26f), 1f to Color.Transparent, center = Offset(size.width / 2f, size.height * 1.1f), radius = maxOf(size.width, size.height) * 0.95f)) })
}

/** The embers of a button combination: one for each press it has, lit as they come. */
@Composable
fun RoostEmbers(lit: Int, of: Int, pal: FirePal, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(FireSpec.GAP), Alignment.CenterVertically) {
    repeat(of) { FireEmberDot(it < lit, pal, size = 14.dp) }
}
