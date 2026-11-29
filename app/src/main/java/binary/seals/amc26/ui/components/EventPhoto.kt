package binary.seals.amc26.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import binary.seals.amc26.R
import binary.seals.amc26.ui.theme.IconMuted
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

/**
 * An event photo that fades in once loaded. While loading, without a URL or offline, the Figma
 * placeholder icon shows instead. Give it a size and a background (the placeholder's surface).
 */
@Composable
fun EventPhoto(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    placeholderIconSize: Dp = 40.dp,
    placeholder: @Composable () -> Unit = {
        Icon(
            painter = painterResource(R.drawable.ic_lucide_image),
            contentDescription = null,
            tint = IconMuted,
            modifier = Modifier.size(placeholderIconSize),
        )
    },
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        placeholder()
        if (!imageUrl.isNullOrEmpty()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
