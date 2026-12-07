package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.localization.AppStrings
import com.example.domain.model.DesignStyle
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicFontSizeSp
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.tabular

/**
 * Architectural 8-pointed Islamic geometric star (Rub el Hizb) badge for Surah and Ayah numbers.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EightPointedStarBadge(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    accent: Color = MaterialTheme.colorScheme.secondary
) {
    val useBnDigits = LocalUseBanglaDigits.current
    val style = LocalDesignStyle.current

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (style == DesignStyle.M3_EXPRESSIVE) {
            val cookieShape = MaterialShapes.Cookie9Sided.toShape()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(cookieShape)
                    .background(tint.copy(alpha = 0.14f))
                    .border(
                        width = 1.25.dp,
                        color = tint.copy(alpha = 0.55f),
                        shape = cookieShape
                    )
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val side = this.size.minDimension * 0.64f
                val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
                val strokeWidth = 1.35.dp.toPx()

                drawRect(
                    color = tint.copy(alpha = 0.16f),
                    topLeft = topLeft,
                    size = Size(side, side)
                )
                drawRect(
                    color = tint.copy(alpha = 0.78f),
                    topLeft = topLeft,
                    size = Size(side, side),
                    style = Stroke(width = strokeWidth)
                )
                rotate(degrees = 45f) {
                    drawRect(
                        color = accent.copy(alpha = 0.85f),
                        topLeft = topLeft,
                        size = Size(side, side),
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
        }
        Text(
            text = AppStrings.number(number, useBnDigits),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).tabular(),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun BismillahBannerCard(modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current

    AdaptiveDesignSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tone = SurfaceTone.PRIMARY_CONTAINER
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val arabicSp = LocalArabicFontSizeSp.current.coerceIn(22f, 36f)
            Text(
                text = stringResource(R.string.bismillah_arabic),
                fontFamily = AmiriFontFamily,
                fontSize = arabicSp.sp,
                lineHeight = (arabicSp * 1.57f).sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AppStrings.tr(
                    lang,
                    "পরম করুণাময় অসীম দয়ালু আল্লাহর নামে শুরু করছি",
                    "In the name of Allah, the Entirely Merciful, the Especially Merciful"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PrivacySanctuaryPill(modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current

    AdaptiveDesignSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        tone = SurfaceTone.SECONDARY_CONTAINER
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = AppStrings.tr(lang, "বিজ্ঞাপনমুক্ত ও নিরাপদ", "Ad-Free & Private"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
