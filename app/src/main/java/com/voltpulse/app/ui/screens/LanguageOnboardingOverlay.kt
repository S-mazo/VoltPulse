package com.voltpulse.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltpulse.app.model.AppLanguage
import com.voltpulse.app.ui.theme.LocalVoltStyle
import com.voltpulse.app.ui.theme.VoltIcons
import com.voltpulse.app.ui.theme.stringsFor

@Composable
fun LanguageOnboardingOverlay(
    initialLanguage: AppLanguage,
    onConfirmLanguage: (AppLanguage) -> Unit,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val haptics = LocalHapticFeedback.current
    var selectedLanguage by rememberSaveable { mutableStateOf(initialLanguage) }
    val previewStrings = remember(selectedLanguage) { stringsFor(selectedLanguage) }
    val animDuration = if (style.reducedAnimations) 0 else 180

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Brand badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = "VoltPulse",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                            color = colors.textPrimary,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Globe icon container
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VoltIcons.Globe,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Bilingual heading
                Text(
                    text = previewStrings.onboardingTitleEn,
                    style = TextStyle(
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = colors.textPrimary,
                    ),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = previewStrings.onboardingTitleEs,
                    style = TextStyle(
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.2).sp,
                        color = colors.textSecondary,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Crossfade(
                    targetState = previewStrings.onboardingSubtitle,
                    animationSpec = tween(animDuration),
                    label = "onboarding_subtitle",
                ) { subtitle ->
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textTertiary,
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Selectable language cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LanguageOptionCard(
                        language = AppLanguage.ENGLISH,
                        description = previewStrings.onboardingEnglishDesc,
                        selected = selectedLanguage == AppLanguage.ENGLISH,
                        animDuration = animDuration,
                        onClick = {
                            if (selectedLanguage != AppLanguage.ENGLISH) {
                                if (style.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                selectedLanguage = AppLanguage.ENGLISH
                            }
                        },
                    )
                    LanguageOptionCard(
                        language = AppLanguage.SPANISH,
                        description = previewStrings.onboardingSpanishDesc,
                        selected = selectedLanguage == AppLanguage.SPANISH,
                        animDuration = animDuration,
                        onClick = {
                            if (selectedLanguage != AppLanguage.SPANISH) {
                                if (style.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                selectedLanguage = AppLanguage.SPANISH
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Primary CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accent)
                        .clickable {
                            if (style.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onConfirmLanguage(selectedLanguage)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(
                        targetState = previewStrings.onboardingContinue,
                        animationSpec = tween(animDuration),
                        label = "onboarding_cta",
                    ) { ctaLabel ->
                        Text(
                            text = ctaLabel,
                            style = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp,
                                color = colors.onAccent,
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionCard(
    language: AppLanguage,
    description: String,
    selected: Boolean,
    animDuration: Int,
    onClick: () -> Unit,
) {
    val style = LocalVoltStyle.current
    val colors = style.colors
    val cardShape = RoundedCornerShape(style.cornerRadius)

    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.border,
        animationSpec = tween(animDuration),
        label = "lang_border_${language.code}",
    )
    val overlayColor by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else Color.Transparent,
        animationSpec = tween(animDuration),
        label = "lang_tint_${language.code}",
    )
    val badgeBg by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surfaceAlt,
        animationSpec = tween(animDuration),
        label = "lang_badge_bg_${language.code}",
    )
    val badgeText by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textSecondary,
        animationSpec = tween(animDuration),
        label = "lang_badge_fg_${language.code}",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface)
            .background(overlayColor)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = cardShape,
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Monospace code badge pill
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeBg)
                    .border(
                        width = if (selected) 0.dp else 1.dp,
                        color = if (selected) Color.Transparent else colors.border,
                        shape = RoundedCornerShape(13.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = language.code.uppercase(),
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = badgeText,
                    ),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = language.nativeName,
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        color = colors.textPrimary,
                    ),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (selected) colors.textSecondary else colors.textTertiary,
                    ),
                )
            }

            // Selection checkmark indicator
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.5.dp,
                        color = if (selected) Color.Transparent else colors.border,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = VoltIcons.Check,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
