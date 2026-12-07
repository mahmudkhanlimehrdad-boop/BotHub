package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.BotFormContent
import com.example.model.PortfolioCategory
import com.example.model.PortfolioItem
import com.example.ui.theme.AnybodyFontFamily
import com.example.ui.theme.BorderWhite
import com.example.ui.theme.DividerWhite
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.FaintWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOverlay
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun PortfolioOverlay(
    isOpen: Boolean,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    BackHandler(enabled = isOpen) {
        onDismiss()
    }

    val isFa = language == AppLanguage.FA
    val strings = if (isFa) BotFormContent.fa else BotFormContent.en
    val primaryFont = if (isFa) VazirmatnFontFamily else AnybodyFontFamily
    val labelFont = if (isFa) VazirmatnFontFamily else JetBrainsMonoFontFamily
    val closeDesc = stringResource(R.string.cd_close_portfolio)

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianOverlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isFa) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.portfolioTitle,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 36.sp,
                            lineHeight = 42.sp,
                            letterSpacing = if (isFa) 0.sp else (-1.08).sp,
                            color = PureWhite,
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 4.dp)
                                .align(Alignment.CenterStart)
                        )

                        // Close button: top-right in LTR, top-left in RTL
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, color = NeonCyan),
                                    onClick = onDismiss
                                )
                                .semantics { contentDescription = closeDesc }
                                .testTag("close_portfolio_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .border(1.dp, BorderWhite, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✕",
                                    fontFamily = primaryFont,
                                    fontSize = 14.sp,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = strings.portfolioBotsLabel,
                        fontFamily = labelFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = if (isFa) 0.sp else 3.6.sp,
                        color = ElectricLavender
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val bots = remember {
                        BotFormContent.portfolioItems.filter { it.category == PortfolioCategory.TELEGRAM_BOTS }
                    }
                    bots.forEach { item ->
                        PortfolioItemRow(
                            item = item,
                            isFa = isFa,
                            fontFamily = primaryFont,
                            onClick = { onOpenUrl(item.url) }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = strings.portfolioWebsitesLabel,
                        fontFamily = labelFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = if (isFa) 0.sp else 3.6.sp,
                        color = ElectricLavender
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val websites = remember {
                        BotFormContent.portfolioItems.filter { it.category == PortfolioCategory.WEBSITES }
                    }
                    websites.forEach { item ->
                        PortfolioItemRow(
                            item = item,
                            isFa = isFa,
                            fontFamily = primaryFont,
                            onClick = { onOpenUrl(item.url) }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = strings.portfolioNote,
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Light,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = MutedWhite
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(
                        onClick = { onOpenUrl(BotFormContent.ORDER_URL) },
                        shape = RoundedCornerShape(999.dp),
                        color = NeonCyan,
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(999.dp),
                                ambientColor = NeonCyan,
                                spotColor = NeonCyan
                            )
                            .testTag("portfolio_order_cta")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = strings.portfolioCta,
                                fontFamily = primaryFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = ObsidianBlack
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun PortfolioItemRow(
    item: PortfolioItem,
    isFa: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = NeonCyan),
                onClick = onClick
            )
            .padding(vertical = 14.dp)
            .testTag("portfolio_item_${item.title}")
    ) {
        Text(
            text = item.title,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            color = PureWhite
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (isFa) item.subtitleFa else item.subtitleEn,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 13.sp,
            color = FaintWhite
        )
    }
    HorizontalDivider(thickness = 1.dp, color = DividerWhite)
}
