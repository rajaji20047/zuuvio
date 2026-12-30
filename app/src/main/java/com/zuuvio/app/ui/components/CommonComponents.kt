package com.zuuvio.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.zuuvio.app.R
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.data.reikai.Haptic
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun rememberNuvioSafeBottomPadding(extraBottom: Dp = 96.dp): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return navBottom + extraBottom
}

fun Modifier.nuvioTopSafePadding(): Modifier =
    this.statusBarsPadding().displayCutoutPadding()

@Composable
fun ZuuvioAsyncImage(
    primaryUrl: String?,
    fallbackUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    fallbackTitle: String? = null
) {
    var useFallback by remember(primaryUrl, fallbackUrl) { mutableStateOf(primaryUrl.isNullOrBlank()) }
    val activeUrl = if (useFallback) fallbackUrl else (primaryUrl ?: fallbackUrl)
    val context = LocalContext.current

    if (activeUrl.isNullOrBlank()) {
        Box(
            modifier = modifier.background(Brush.verticalGradient(listOf(NuvioSurfaceElevated, NuvioSurface))),
            contentAlignment = Alignment.Center
        ) {
            if (!fallbackTitle.isNullOrBlank()) {
                Text(
                    text = fallbackTitle.take(28),
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        return
    }

    val request = remember(activeUrl) {
        ImageRequest.Builder(context)
            .data(activeUrl)
            .crossfade(220)
            .allowHardware(true)
            .precision(Precision.INEXACT)
            .listener(onError = { _, _ ->
                if (!useFallback && !fallbackUrl.isNullOrBlank() && fallbackUrl != activeUrl) {
                    useFallback = true
                }
            })
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier,
        loading = {
            Box(modifier = Modifier.fillMaxSize().background(NuvioSurfaceElevated))
        },
        error = {
            Box(modifier = Modifier.fillMaxSize().background(NuvioSurface), contentAlignment = Alignment.Center) {
                if (!fallbackTitle.isNullOrBlank()) {
                    Text(
                        text = fallbackTitle.take(24),
                        style = MaterialTheme.typography.labelSmall,
                        color = NuvioTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    )
}

@Composable
fun ZuuvioAsyncImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    fallbackTitle: String? = null
) {
    val context = LocalContext.current
    if (url.isNullOrBlank()) {
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(
                    listOf(NuvioSurfaceElevated, NuvioSurface)
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            if (!fallbackTitle.isNullOrBlank()) {
                Text(
                    text = fallbackTitle.take(28),
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        return
    }

    val request = remember(url) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(220)
            .allowHardware(true)
            .precision(Precision.INEXACT)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NuvioSurfaceElevated)
            )
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NuvioSurface),
                contentAlignment = Alignment.Center
            ) {
                if (!fallbackTitle.isNullOrBlank()) {
                    Text(
                        text = fallbackTitle.take(24),
                        style = MaterialTheme.typography.labelSmall,
                        color = NuvioTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    )
}

/**
 * Reikai FlixTopBar: Left logo + animated brush-stroke slash screen title,
 * Right dark frosted glass icon buttons (Downloads & Search by default).
 */
@Composable
fun ReikaiTopBar(
    title: String = "Movies",
    onOpenSearch: (() -> Unit)? = null,
    onOpenDownloads: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    val view = LocalView.current
    val drawProgress = remember(title) { Animatable(0f) }
    LaunchedEffect(title) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .nuvioTopSafePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_zuuvio_logo),
                contentDescription = "Zuuvio",
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
            Box(
                modifier = Modifier
                    .drawBehind {
                        val p = drawProgress.value
                        if (p > 0f) {
                            val w = size.width
                            val h = size.height
                            drawLine(
                                color = accent.copy(alpha = 0.9f),
                                start = Offset(0f, h + 3.dp.toPx()),
                                end = Offset(w * p, h + 1.5.dp.toPx()),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            val bladeStart = Offset(-3.dp.toPx(), h * 0.85f)
                            val bladeEnd = Offset(
                                bladeStart.x + (w + 6.dp.toPx()) * p,
                                bladeStart.y - (h * 0.55f) * p
                            )
                            drawLine(
                                color = accent.copy(alpha = 0.28f),
                                start = bladeStart,
                                end = bladeEnd,
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (trailingContent != null) {
                trailingContent()
            }
            if (onOpenDownloads != null) {
                ReikaiGlassCircleIconButton(
                    onClick = {
                        ZuuvioHaptics.perform(view, Haptic.TICK)
                        onOpenDownloads()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Sources & Downloads",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (onOpenSearch != null) {
                ReikaiGlassCircleIconButton(
                    onClick = {
                        ZuuvioHaptics.perform(view, Haptic.TICK)
                        onOpenSearch()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ReikaiGlassCircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassBtnScale"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Reikai SectionHeader: left vertical accent bar (3.5.dp x 16.dp) + bold title + "See all >" link.
 */
@Composable
fun ReikaiSectionHeader(
    title: String,
    subtitle: String? = null,
    showAccentBar: Boolean = true,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (showAccentBar) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(17.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(9.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NuvioTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showAccentBar) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.85f))
                    )
                }
            }
        }

        if (subtitle != null && onActionClick != null) {
            Spacer(Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary,
                    fontWeight = FontWeight.Medium,
                    softWrap = false,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = NuvioTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Reikai Hero Spotlight Carousel:
 * Full-bleed edge-to-edge backdrop -> multi-stop fade into #000000 -> NEW/SOON pill & IMDb yellow badge ->
 * 29.sp ExtraBold Title -> 2-line Overview -> White stadium "View details" CTA pill + "..." button -> HeroDots.
 */
/**
 * Nuvio-style title logo artwork with crisp text fallback when logo PNG is loading or unavailable.
 */
@Composable
fun MediaTitleLogoOrText(
    title: String,
    logoUrl: String?,
    maxLogoHeight: Dp = 74.dp,
    maxLogoWidth: Dp = 250.dp,
    modifier: Modifier = Modifier,
    fallbackContent: @Composable () -> Unit
) {
    val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotBlank() }
    if (cleanLogo == null) {
        fallbackContent()
        return
    }
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(cleanLogo)
            .crossfade(true)
            .precision(Precision.INEXACT)
            .build(),
        contentDescription = title,
        contentScale = ContentScale.Fit,
        alignment = Alignment.BottomStart,
        loading = { fallbackContent() },
        error = { fallbackContent() },
        modifier = modifier
            .heightIn(max = maxLogoHeight)
            .widthIn(max = maxLogoWidth)
    )
}

@Composable
fun HeroSpotlightCarousel(
    items: List<MediaItem>,
    onPlay: (MediaItem) -> Unit,
    onInfo: (MediaItem) -> Unit,
    onWatchlist: (MediaItem) -> Unit,
    isSaved: (MediaItem) -> Boolean,
    showNewSoonTags: Boolean = true,
    showHeroOverview: Boolean = true,
    showRatingBadges: Boolean = true,
    preferBackdrop: Boolean = true,
    compactMetadata: Boolean = false,
    showDetailsButton: Boolean = true,
    heroHeight: Dp = 520.dp
) {
    if (items.isEmpty()) return
    val view = LocalView.current
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(items.size) {
        if (items.size > 1) {
            while (true) {
                delay(7000)
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            val heroUrl = if (preferBackdrop) (item.backdropUrl ?: item.posterUrl) else (item.posterUrl ?: item.backdropUrl)
            val saved = isSaved(item)
            val statusBadge = if (showNewSoonTags) resolveReleaseTag(item.year) else null

            Box(modifier = Modifier.fillMaxSize()) {
                ZuuvioAsyncImage(
                    url = heroUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    fallbackTitle = item.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Reikai top vignette (so top bar stays legible) + bottom smooth fade to pure black
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.56f),
                                0.25f to Color.Transparent,
                                0.48f to Color.Transparent,
                                0.72f to bgColor.copy(alpha = 0.72f),
                                0.88f to bgColor.copy(alpha = 0.96f),
                                1.0f to bgColor
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 84.dp, end = 20.dp, bottom = 52.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Metadata row: NEW/SOON pill + IMDb rating badge + MediaType • Year
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (statusBadge != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (statusBadge == "NEW") accent else Color(0xFF3F51B5))
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                Text(
                                    text = statusBadge,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                        if (showRatingBadges) {
                            item.rating?.let { r ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(horizontal = 6.dp, vertical = 2.5.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.rating_imdb),
                                        contentDescription = "IMDb",
                                        modifier = Modifier.height(12.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(
                                        text = "%.1f".format(r),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        val meta = buildList {
                            add(if (item.type == MediaType.MOVIE) "Movie" else "Series")
                            item.year?.let { add(it) }
                            if (item.genres.isNotEmpty()) add(item.genres.first())
                        }.joinToString(" • ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Title Logo PNG (official Nuvio look) with bold text fallback
                    MediaTitleLogoOrText(
                        title = item.title,
                        logoUrl = item.logoUrl,
                        maxLogoHeight = if (compactMetadata) 58.dp else 76.dp,
                        maxLogoWidth = 250.dp
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = if (compactMetadata) 25.sp else 29.sp,
                            lineHeight = if (compactMetadata) 29.sp else 33.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (showHeroOverview && !compactMetadata && item.overview.isNotBlank()) {
                        Text(
                            text = item.overview,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    // Hero CTAs: White stadium pill "View details" + expandable "..." quick action (Reikai style)
                    var heroActionsExpanded by remember(item.id) { mutableStateOf(false) }
                    val expandFrac by animateFloatAsState(
                        targetValue = if (heroActionsExpanded) 1f else 0f,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "heroExpand"
                    )
                    if (showDetailsButton) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val ctaInteraction = remember { MutableInteractionSource() }
                        val ctaPressed by ctaInteraction.collectIsPressedAsState()
                        val ctaScale by animateFloatAsState(
                            targetValue = if (ctaPressed) 0.94f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "heroCtaScale"
                        )
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(46.dp)
                                .graphicsLayer { scaleX = ctaScale; scaleY = ctaScale }
                                .clip(CircleShape)
                                .clickable(interactionSource = ctaInteraction, indication = null) {
                                    ZuuvioHaptics.perform(view, Haptic.CLICK)
                                    onInfo(item)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "View details",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (expandFrac > 0.02f) {
                            Box(
                                modifier = Modifier
                                    .width(46.dp * expandFrac)
                                    .height(46.dp)
                                    .graphicsLayer { alpha = expandFrac; clip = true },
                                contentAlignment = Alignment.Center
                            ) {
                                ReikaiGlassCircleIconButton(
                                    size = 46.dp,
                                    onClick = {
                                        ZuuvioHaptics.perform(view, Haptic.TICK)
                                        onWatchlist(item)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = if (saved) "Saved" else "Save",
                                        tint = if (saved) accent else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        ReikaiGlassCircleIconButton(
                            size = 46.dp,
                            onClick = {
                                ZuuvioHaptics.perform(view, Haptic.TICK)
                                heroActionsExpanded = !heroActionsExpanded
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More actions",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = 90f * expandFrac }
                            )
                        }
                    }
                    }
                }
            }
        }

        // Reikai HeroDots capsule at bottom center
        if (items.size > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(items.size.coerceAtMost(8)) { index ->
                        val selected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 24.dp else 6.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "heroDotW"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color.White
                                    else Color.White.copy(alpha = 0.34f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaPosterRow(
    title: String,
    subtitle: String? = null,
    items: List<MediaItem>,
    watchedIds: Set<String> = emptySet(),
    showTitleUnderPoster: Boolean = true,
    showNewSoonTags: Boolean = true,
    showRatingBadges: Boolean = true,
    showCatalogAccent: Boolean = true,
    posterWidthDp: Int = 122,
    posterCornerRadiusDp: Int = 18,
    isLandscape: Boolean = false,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: ((MediaItem) -> Unit)? = null,
    onSeeAll: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReikaiSectionHeader(
            title = title,
            subtitle = if (onSeeAll != null) (subtitle ?: "See all") else null,
            showAccentBar = showCatalogAccent,
            onActionClick = onSeeAll
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${it.type}_${it.id}" }) { item ->
                MediaPosterCard(
                    item = item,
                    isWatched = item.id in watchedIds,
                    width = if (isLandscape) (posterWidthDp * 1.6f).dp else posterWidthDp.dp,
                    aspectRatio = if (isLandscape) 16f / 9f else 2f / 3f,
                    cornerRadius = posterCornerRadiusDp.dp,
                    showTitleUnderPoster = showTitleUnderPoster,
                    showNewSoonTag = showNewSoonTags,
                    showRatingBadge = showRatingBadges,
                    onClick = { onItemClick(item) },
                    onLongClick = { onItemLongClick?.invoke(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaPosterCard(
    item: MediaItem,
    isWatched: Boolean = false,
    width: Dp = 122.dp,
    aspectRatio: Float = 2f / 3f,
    cornerRadius: Dp = 18.dp,
    showTitleUnderPoster: Boolean = true,
    showNewSoonTag: Boolean = true,
    showRatingBadge: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val accent = MaterialTheme.colorScheme.primary
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "posterScale"
    )
    val releaseTag = if (showNewSoonTag) resolveReleaseTag(item.year) else null

    Column(
        modifier = Modifier
            .width(width)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    ZuuvioHaptics.perform(view, Haptic.TICK)
                    onClick()
                },
                onLongClick = {
                    ZuuvioHaptics.perform(view, Haptic.HEAVY)
                    onLongClick?.invoke()
                }
            ),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(cornerRadius))
                .background(NuvioSurfaceElevated)
                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(cornerRadius))
        ) {
            ZuuvioAsyncImage(
                url = if (aspectRatio > 1f) (item.backdropUrl ?: item.posterUrl) else item.posterUrl,
                contentDescription = item.title,
                fallbackTitle = item.title,
                modifier = Modifier.fillMaxSize()
            )

            // Top-left NEW / SOON pill
            if (releaseTag != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (releaseTag == "NEW") accent else Color(0xFF3F51B5))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = releaseTag,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Top-right IMDb Rating Pill (Reikai style)
            if (showRatingBadge) {
                item.rating?.takeIf { it > 0.0 }?.let { r ->
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 5.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.rating_imdb),
                            contentDescription = null,
                            modifier = Modifier.height(10.dp),
                            contentScale = ContentScale.Fit
                        )
                        Text(
                            text = "%.1f".format(r),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isWatched) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Watched",
                    tint = Color(0xFF38D399),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f))
                )
            }
        }

        if (showTitleUnderPoster) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = NuvioTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.year?.takeIf { it.isNotBlank() }?.let { y ->
                    Text(
                        text = y,
                        style = MaterialTheme.typography.labelSmall,
                        color = NuvioTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContinueWatchingRow(
    items: List<WatchProgress>,
    showReadyBadge: Boolean = true,
    showAccentBar: Boolean = true,
    onResume: (WatchProgress) -> Unit,
    onRemove: (WatchProgress) -> Unit
) {
    if (items.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    val view = LocalView.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReikaiSectionHeader(title = "Continue watching", showAccentBar = showAccentBar)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.mediaId }) { prog ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.95f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "cwScale"
                )
                val fraction = if (prog.durationMs > 0L) {
                    (prog.positionMs.toFloat() / prog.durationMs.toFloat()).coerceIn(0.03f, 1f)
                } else 0.1f
                val percentText = "${(fraction * 100).toInt()}% watched"

                Column(
                    modifier = Modifier
                        .width(226.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                onResume(prog)
                            },
                            onLongClick = {
                                ZuuvioHaptics.perform(view, Haptic.HEAVY)
                                onRemove(prog)
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(NuvioSurfaceElevated)
                            .border(0.75.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                    ) {
                        ZuuvioAsyncImage(
                            url = prog.backdropUrl ?: prog.posterUrl,
                            contentDescription = prog.title,
                            fallbackTitle = prog.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )
                        // Center Reikai circular play overlay
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Resume",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        if (showReadyBadge && !prog.streamUrl.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(7.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF10B981))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "READY",
                                    color = Color.Black,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.5.dp),
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.24f)
                        )
                    }
                    Text(
                        text = prog.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = NuvioTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val epInfo = if (prog.season != null && prog.episode != null) {
                        "S${prog.season}:E${prog.episode} • $percentText"
                    } else {
                        percentText
                    }
                    Text(
                        text = epInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = NuvioTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun TagBadge(text: String) {
    Surface(
        color = NuvioSurfaceElevated,
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.border(0.75.dp, NuvioBorder, RoundedCornerShape(9.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = NuvioTextSecondary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

private fun resolveReleaseTag(year: String?): String? {
    val parsed = year?.trim()?.take(4)?.toIntOrNull() ?: return null
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    return when {
        parsed > currentYear -> "SOON"
        parsed == currentYear -> "NEW"
        else -> null
    }
}
