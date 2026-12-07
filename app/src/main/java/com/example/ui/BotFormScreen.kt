package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.gl.BotFormGLSurfaceView
import com.example.gl.Math3D.clamp
import com.example.model.AppLanguage
import com.example.model.BotFormContent
import com.example.ui.theme.AnybodyFontFamily
import com.example.ui.theme.BorderWhite
import com.example.ui.theme.CyanBorderSubtle
import com.example.ui.theme.CyanFillSubtle
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.FrostedDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleWhite
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.max
import kotlin.math.min

@Composable
fun BotFormScreen(viewModel: BotFormViewModel) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isPortfolioOpen by viewModel.isPortfolioOpen.collectAsStateWithLifecycle()
    val isMusicPlaying by viewModel.isMusicPlaying.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val openExternalUrl: (String) -> Unit = remember(context) {
        { url ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }

    val isFa = language == AppLanguage.FA
    val strings = if (isFa) BotFormContent.fa else BotFormContent.en
    val primaryFont = if (isFa) VazirmatnFontFamily else AnybodyFontFamily
    val labelFont = if (isFa) VazirmatnFontFamily else JetBrainsMonoFontFamily

    val scrollState = rememberScrollState()
    var smoothedN by remember { mutableFloatStateOf(0f) }

    // 60fps smooth scroll interpolation syncing Compose UI panels with the 3D OpenGL scene
    LaunchedEffect(scrollState) {
        while (true) {
            withFrameNanos {
                val maxScroll = scrollState.maxValue.coerceAtLeast(1)
                val targetP = scrollState.value.toFloat() / maxScroll.toFloat()
                viewModel.renderer.targetScrollProgress = targetP
                smoothedN += (targetP - smoothedN) * 0.08f
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val activeChange = event.changes.firstOrNull { it.pressed }
                        if (activeChange != null && size.width > 0 && size.height > 0) {
                            val mx = (activeChange.position.x / size.width.toFloat()) * 2f - 1f
                            val my = -(activeChange.position.y / size.height.toFloat()) * 2f + 1f
                            viewModel.renderer.pointerNx = mx.coerceIn(-1f, 1f)
                            viewModel.renderer.pointerNy = my.coerceIn(-1f, 1f)
                            viewModel.renderer.pointerActive = true
                        } else {
                            viewModel.renderer.pointerActive = false
                        }
                    }
                }
            }
    ) {
        val viewportHeight = maxHeight
        val isTabletOrWide = maxWidth >= 600.dp
        val isDesktopWide = maxWidth >= 768.dp

        val screenPadding: Dp = when {
            isDesktopWide -> 48.dp
            isTabletOrWide -> 36.dp
            else -> 24.dp
        }

        // 1. Live 3D Particle OpenGL ES Canvas
        BotFormGLSurfaceView(
            renderer = viewModel.renderer,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 750vh Invisible Scroll Track (matches #root { height: 750vh })
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .testTag("main_scroll_container")
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(viewportHeight * 7.5f)
            )
        }

        // 3. Fixed Cinematic HUD Overlay (#ui)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = screenPadding, vertical = screenPadding)
        ) {
            // Top Bar (.top): Logo + [EN|فا] on Start, Vertical Nav on End
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isTabletOrWide) 0.dp else 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.botform_logo),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, CyanBorderSubtle, RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "BotForm",
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 30.sp,
                            lineHeight = 30.sp,
                            letterSpacing = if (isFa) 0.sp else (-0.75).sp,
                            color = PureWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LanguagePillToggle(
                        language = language,
                        onSelect = viewModel::setLanguage
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(if (isTabletOrWide) 12.dp else 6.dp)
                ) {
                    NavBulletItem(
                        label = strings.navPortfolio,
                        fontFamily = primaryFont,
                        fontSize = if (isDesktopWide) 20.sp else if (isTabletOrWide) 18.sp else 14.sp,
                        testTag = "nav_portfolio",
                        onClick = viewModel::openPortfolio
                    )
                    NavBulletItem(
                        label = strings.navResume,
                        fontFamily = primaryFont,
                        fontSize = if (isDesktopWide) 20.sp else if (isTabletOrWide) 18.sp else 14.sp,
                        testTag = "nav_resume",
                        onClick = { openExternalUrl(BotFormContent.RESUME_URL) }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    NavOrderButton(
                        label = strings.navOrder,
                        isFa = isFa,
                        fontFamily = primaryFont,
                        fontSize = if (isDesktopWide) 16.sp else if (isTabletOrWide) 15.sp else 13.sp,
                        testTag = "nav_order",
                        onClick = { openExternalUrl(BotFormContent.ORDER_URL) }
                    )
                }
            }

            // Compute exact panel opacities and translations from smoothedN
            val n = smoothedN
            val density = LocalDensity.current

            // Panel A
            val (opA, tyA) = remember(n) {
                if (n >= 0.1f) {
                    val s = min(1f, (n - 0.1f) / 0.14f)
                    max(0f, 1f - 1.5f * s) to (-600f * s)
                } else {
                    1f to 0f
                }
            }

            // Panel B
            val (opB, tyB) = remember(n) {
                if (n < 0.52f) {
                    val o = clamp((n - 0.26f) / 0.18f)
                    o to (40f * (1f - o))
                } else {
                    val s = (n - 0.52f) / 0.12f
                    clamp(1f - 1.5f * s) to (-600f * clamp(s))
                }
            }

            // Panel C
            val (opC, tyC) = remember(n) {
                if (n < 0.84f) {
                    val o = clamp((n - 0.62f) / 0.16f)
                    o to (40f * (1f - o))
                } else {
                    val s = (n - 0.84f) / 0.08f
                    clamp(1f - 1.5f * s) to (-600f * clamp(s))
                }
            }

            // Panel D
            val (opD, tyD) = remember(n) {
                val o = clamp((n - 0.90f) / 0.08f)
                o to (40f * (1f - o))
            }

            val heroHeadlineSize = when {
                isDesktopWide -> 92.sp
                isTabletOrWide -> 76.sp
                else -> 50.sp
            }
            val heroLineHeight = when {
                isDesktopWide -> 88.sp
                isTabletOrWide -> 74.sp
                else -> if (isFa) 64.sp else 49.sp
            }
            val sectionHeadlineSize = when {
                isDesktopWide -> 78.sp
                isTabletOrWide -> 64.sp
                else -> 40.sp
            }
            val sectionLineHeight = when {
                isDesktopWide -> 76.sp
                isTabletOrWide -> 64.sp
                else -> if (isFa) 52.sp else 42.sp
            }
            val bodySize = if (isDesktopWide) 18.sp else if (isTabletOrWide) 16.sp else 14.sp
            val bodyLineHeight = if (isDesktopWide) 30.sp else if (isTabletOrWide) 26.sp else 22.sp

            CompositionLocalProvider(
                LocalLayoutDirection provides if (isFa) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                // Panel A: Websites That Wow
                if (opA > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .graphicsLayer {
                                alpha = opA
                                translationY = with(density) { tyA.dp.toPx() }
                            }
                            .testTag("panel_a")
                    ) {
                        TwoColumnOrStackedPanel(
                            isTwoColumn = isDesktopWide,
                            leading = {
                                Text(
                                    text = strings.panelATitle,
                                    fontFamily = primaryFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = heroHeadlineSize,
                                    lineHeight = heroLineHeight,
                                    letterSpacing = if (isFa) 0.sp else (-1.2).sp,
                                    color = PureWhite
                                )
                            },
                            trailing = {
                                Text(
                                    text = strings.panelABody,
                                    fontFamily = primaryFont,
                                    fontWeight = FontWeight.Light,
                                    fontSize = bodySize,
                                    lineHeight = bodyLineHeight,
                                    color = MutedWhite,
                                    modifier = Modifier.widthIn(max = 448.dp)
                                )
                            }
                        )
                    }
                }

                // Panel B: Your Business Never Sleeps
                if (opB > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .graphicsLayer {
                                alpha = opB
                                translationY = with(density) { tyB.dp.toPx() }
                            }
                            .testTag("panel_b")
                    ) {
                        Text(
                            text = strings.panelBTitle,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = sectionHeadlineSize,
                            lineHeight = sectionLineHeight,
                            letterSpacing = if (isFa) 0.sp else (-1.8).sp,
                            color = PureWhite
                        )
                    }
                }

                // Panel C: Telegram Bots Built To Order
                if (opC > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .graphicsLayer {
                                alpha = opC
                                translationY = with(density) { tyC.dp.toPx() }
                            }
                            .testTag("panel_c")
                    ) {
                        TwoColumnOrStackedPanel(
                            isTwoColumn = isDesktopWide,
                            leading = {
                                Text(
                                    text = strings.panelCTitle,
                                    fontFamily = primaryFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = sectionHeadlineSize,
                                    lineHeight = sectionLineHeight,
                                    letterSpacing = if (isFa) 0.sp else (-1.8).sp,
                                    color = PureWhite
                                )
                            },
                            trailing = {
                                Text(
                                    text = strings.panelCBody,
                                    fontFamily = primaryFont,
                                    fontWeight = FontWeight.Light,
                                    fontSize = bodySize,
                                    lineHeight = bodyLineHeight,
                                    color = MutedWhite,
                                    modifier = Modifier.widthIn(max = 448.dp)
                                )
                            }
                        )
                    }
                }

                // Panel D: One Brand One Ecosystem + CTA
                if (opD > 0.01f) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .graphicsLayer {
                                alpha = opD
                                translationY = with(density) { tyD.dp.toPx() }
                            }
                            .testTag("panel_d")
                    ) {
                        TwoColumnOrStackedPanel(
                            isTwoColumn = isDesktopWide,
                            leading = {
                                Column {
                                    Text(
                                        text = strings.panelDTitle,
                                        fontFamily = primaryFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = sectionHeadlineSize,
                                        lineHeight = sectionLineHeight,
                                        letterSpacing = if (isFa) 0.sp else (-1.8).sp,
                                        color = PureWhite
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = strings.panelDLabel1,
                                        fontFamily = labelFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        letterSpacing = if (isFa) 0.sp else 3.6.sp,
                                        color = ElectricLavender
                                    )
                                }
                            },
                            trailing = {
                                Text(
                                    text = strings.panelDBody,
                                    fontFamily = primaryFont,
                                    fontWeight = FontWeight.Light,
                                    fontSize = bodySize,
                                    lineHeight = bodyLineHeight,
                                    color = MutedWhite,
                                    modifier = Modifier.widthIn(max = 448.dp)
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = strings.panelDLabel2,
                            fontFamily = labelFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            letterSpacing = if (isFa) 0.sp else 3.6.sp,
                            color = ElectricLavender
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            onClick = {
                                if (opD > 0.1f) openExternalUrl(BotFormContent.ORDER_URL)
                            },
                            enabled = opD > 0.1f,
                            shape = RoundedCornerShape(999.dp),
                            color = NeonCyan,
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(999.dp),
                                    ambientColor = NeonCyan,
                                    spotColor = NeonCyan
                                )
                                .testTag("panel_d_cta")
                        ) {
                            Text(
                                text = strings.panelDCta,
                                fontFamily = primaryFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = ObsidianBlack,
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 15.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = strings.panelDNote,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = MutedWhite,
                            modifier = Modifier
                                .padding(end = 48.dp)
                                .widthIn(max = 448.dp)
                        )
                    }
                }
            }
        }

        // 4. Fixed Music Toggle Button (#snd) bottom-right
        val toggleMusicCd = stringResource(R.string.cd_toggle_music)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 10.dp, bottom = 6.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, color = NeonCyan),
                    onClick = viewModel::toggleMusic
                )
                .semantics { contentDescription = toggleMusicCd }
                .testTag("music_toggle_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .alpha(if (isMusicPlaying) 1f else 0.45f)
                    .background(Color(0x66010001), CircleShape)
                    .border(1.dp, BorderWhite, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isMusicPlaying) "♫" else "♪",
                    fontSize = 16.sp,
                    color = NeonCyan
                )
            }
        }

        // 5. Fullscreen Portfolio Overlay (#ov)
        PortfolioOverlay(
            isOpen = isPortfolioOpen,
            language = language,
            onDismiss = viewModel::closePortfolio,
            onOpenUrl = openExternalUrl
        )
    }
}

@Composable
private fun LanguagePillToggle(
    language: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    val enCd = stringResource(R.string.cd_language_en)
    val faCd = stringResource(R.string.cd_language_fa)

    Row(
        modifier = Modifier
            .background(FrostedDark, RoundedCornerShape(999.dp))
            .border(1.dp, CyanBorderSubtle, RoundedCornerShape(999.dp))
            .padding(3.dp)
    ) {
        LanguageChip(
            label = "EN",
            selected = language == AppLanguage.EN,
            fontFamily = JetBrainsMonoFontFamily,
            contentDesc = enCd,
            testTag = "lang_en_button",
            onClick = { onSelect(AppLanguage.EN) }
        )
        LanguageChip(
            label = "فا",
            selected = language == AppLanguage.FA,
            fontFamily = VazirmatnFontFamily,
            contentDesc = faCd,
            testTag = "lang_fa_button",
            onClick = { onSelect(AppLanguage.FA) }
        )
    }
}

@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) NeonCyan else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = NeonCyan),
                onClick = onClick
            )
            .semantics { contentDescription = contentDesc }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
            color = if (selected) ObsidianBlack else SubtleWhite
        )
    }
}

@Composable
private fun NavBulletItem(
    label: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = NeonCyan),
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = buildAnnotatedString {
                append(label)
                append(" ")
                withStyle(SpanStyle(color = NeonCyan, fontWeight = FontWeight.Bold)) {
                    append("•")
                }
            },
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = fontSize,
            color = PureWhite
        )
    }
}

@Composable
private fun NavOrderButton(
    label: String,
    isFa: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = NeonCyan,
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.5f)),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = NeonCyan,
                spotColor = NeonCyan
            )
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isFa) "$label ←" else "$label →",
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                letterSpacing = if (isFa) 0.sp else 0.6.sp,
                color = ObsidianBlack
            )
        }
    }
}

@Composable
private fun TwoColumnOrStackedPanel(
    isTwoColumn: Boolean,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit
) {
    if (isTwoColumn) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(modifier = Modifier.weight(1f)) { leading() }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.BottomEnd
            ) { trailing() }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            leading()
            trailing()
        }
    }
}
