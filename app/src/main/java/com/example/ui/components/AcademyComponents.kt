package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.wolfColors
import com.example.ui.theme.WolfAmber
import com.example.ui.theme.WolfAmberBg
import com.example.ui.theme.WolfCobalt
import com.example.ui.theme.WolfCobaltBg
import com.example.ui.theme.WolfCrimson
import com.example.ui.theme.WolfCrimsonBg
import com.example.ui.theme.WolfEmerald
import com.example.ui.theme.WolfEmeraldBg

@Composable
fun WolfCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val palette = wolfColors()
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = if (highlighted) palette.cardElevated else palette.cardSurface
      ),
    border =
      BorderStroke(
        width = if (highlighted) 1.25.dp else 1.dp,
        color = if (highlighted) palette.accent.copy(alpha = 0.65f) else palette.border,
      ),
  ) {
    Column(modifier = Modifier.padding(16.dp), content = content)
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  icon: ImageVector? = null,
  trailing: (@Composable () -> Unit)? = null,
) {
  val palette = wolfColors()
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      if (icon != null) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(palette.accentContainer)
              .border(1.dp, palette.accentMuted.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = palette.accentBright,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(10.dp))
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = palette.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    if (trailing != null) {
      Spacer(Modifier.width(8.dp))
      trailing()
    }
  }
}

enum class BadgeTone {
  GOLD,
  SUCCESS,
  WARNING,
  DANGER,
  INFO,
  NEUTRAL,
}

@Composable
fun StatusBadge(text: String, tone: BadgeTone = BadgeTone.GOLD, modifier: Modifier = Modifier) {
  val palette = wolfColors()
  val (bg, fg) =
    when (tone) {
      BadgeTone.GOLD -> palette.accentContainer to palette.accentBright
      BadgeTone.SUCCESS ->
        if (palette.isLightTheme) Color(0xFFE6F9F0) to Color(0xFF0E8F5B) else WolfEmeraldBg to WolfEmerald
      BadgeTone.WARNING ->
        if (palette.isLightTheme) Color(0xFFFFF5E0) to Color(0xFFB36B00) else WolfAmberBg to WolfAmber
      BadgeTone.DANGER ->
        if (palette.isLightTheme) Color(0xFFFDE8EA) to Color(0xFFC62828) else WolfCrimsonBg to WolfCrimson
      BadgeTone.INFO ->
        if (palette.isLightTheme) Color(0xFFE8F1FF) to Color(0xFF1D64D8) else WolfCobaltBg to WolfCobalt
      BadgeTone.NEUTRAL -> palette.cardElevated to palette.secondaryText
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun KpiTile(
  label: String,
  value: String,
  icon: ImageVector,
  tone: BadgeTone = BadgeTone.GOLD,
  modifier: Modifier = Modifier,
) {
  val palette = wolfColors()
  val accent =
    when (tone) {
      BadgeTone.GOLD -> palette.accentBright
      BadgeTone.SUCCESS -> if (palette.isLightTheme) Color(0xFF0E8F5B) else WolfEmerald
      BadgeTone.WARNING -> if (palette.isLightTheme) Color(0xFFB36B00) else WolfAmber
      BadgeTone.DANGER -> if (palette.isLightTheme) Color(0xFFC62828) else WolfCrimson
      BadgeTone.INFO -> if (palette.isLightTheme) Color(0xFF1D64D8) else WolfCobalt
      BadgeTone.NEUTRAL -> palette.secondaryText
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = palette.cardSurface,
    border = BorderStroke(1.dp, palette.border),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = palette.secondaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun LanguageToggleChip(
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val palette = wolfColors()
  Surface(
    onClick = onToggle,
    modifier = modifier.minimumInteractiveComponentSize(),
    shape = RoundedCornerShape(50),
    color = palette.cardElevated,
    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Translate,
        contentDescription = "Switch Language",
        tint = palette.accentBright,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = if (lang == AppLanguage.AR) "EN" else "العربية",
        style = MaterialTheme.typography.labelLarge,
        color = palette.accentBright,
      )
    }
  }
}

@Composable
fun EmptyAcademyState(
  icon: ImageVector,
  title: String,
  message: String,
) {
  val palette = wolfColors()
  WolfCard {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(listOf(palette.accentContainer, palette.secondarySurface))
            )
            .border(1.dp, palette.accentMuted, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = palette.accent, modifier = Modifier.size(28.dp))
      }
      Spacer(Modifier.height(12.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
      Spacer(Modifier.height(4.dp))
      Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
    }
  }
}

@Composable
fun goldGradientBrush(): Brush {
  val palette = wolfColors()
  return Brush.linearGradient(listOf(palette.accentMuted, palette.accent, palette.accentBright))
}

@Composable
fun navyHeroBrush(): Brush {
  val palette = wolfColors()
  return Brush.verticalGradient(listOf(palette.cardElevated, palette.secondarySurface, palette.mainBg))
}
