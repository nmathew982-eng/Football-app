package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.abs

fun parseHexColor(hex: String, fallback: Color = VioletPrimary): Color =
  try {
    Color(android.graphics.Color.parseColor(hex))
  } catch (_: Exception) {
    fallback
  }

/**
 * Circular hairline-bordered icon button matching top bar affordances from design reference.
 * Preserves 48.dp minimum touch target while drawing a crisp 42.dp circle.
 */
@Composable
fun CircleIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeCount: Int = 0,
  testTag: String? = null,
) {
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(48.dp)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .clip(CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier.size(42.dp),
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    if (badgeCount > 0) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = (-4).dp, y = 4.dp)
          .size(18.dp)
          .background(PitchBlack, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = badgeCount.coerceAtMost(9).toString(),
          color = PureWhite,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

/**
 * Quick action circular pill directly beneath hero balance/metric (Add / Check-in / Share / More).
 */
@Composable
fun QuickActionPill(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  Column(
    modifier = modifier
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .height(48.dp)
        .fillMaxWidth()
        .background(SurfacePill, RoundedCornerShape(24.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = PitchBlack,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = PitchBlack,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Signature 2x2 Folder/Pass Card directly inspired by the attached design reference:
 * Outer tinted rim with crisp white cutout handle slot at top, vibrant rounded card body inside,
 * white circular icon pill, concise label, and bold tabular figure.
 */
@Composable
fun FolderActionCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  primaryColor: Color,
  deepColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.96f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
    label = "folder_scale",
  )
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .scale(scale)
      .heightIn(min = 124.dp, max = 152.dp)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .clip(RoundedCornerShape(22.dp))
      .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = deepColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(start = 6.dp, end = 6.dp, top = 7.dp, bottom = 0.dp),
    ) {
      // Top folder slot strip matching reference aesthetic
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .padding(horizontal = 10.dp)
          .background(PureWhite.copy(alpha = 0.92f), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            brush = Brush.verticalGradient(listOf(primaryColor, deepColor.copy(alpha = 0.95f))),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
          )
          .padding(14.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .background(PureWhite, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = deepColor,
              modifier = Modifier.size(18.dp),
            )
          }
          Column {
            Text(
              text = title,
              color = PureWhite.copy(alpha = 0.92f),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = value,
              color = PureWhite,
              style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = subtitle,
              color = PureWhite.copy(alpha = 0.8f),
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

/**
 * Floating black pill bottom dock matching the reference image, with proper navigation bar insets.
 */
enum class MatchroomTab(val label: String) {
  HOME("Home"),
  DISCOVER("Events"),
  ACTION("Create"),
  PASSES("Passes"),
  HUB("Hub"),
}

@Composable
fun FloatingBottomDock(
  selectedTab: MatchroomTab,
  onSelectTab: (MatchroomTab) -> Unit,
  onCenterAction: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 20.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .height(64.dp)
        .shadow(16.dp, RoundedCornerShape(32.dp), ambientColor = PitchBlack.copy(alpha = 0.25f)),
      shape = RoundedCornerShape(32.dp),
      color = PitchBlack,
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        DockIconSlot(
          icon = Icons.Outlined.Home,
          contentDescription = "Home",
          selected = selectedTab == MatchroomTab.HOME,
          testTag = "nav_home",
          onClick = { onSelectTab(MatchroomTab.HOME) },
        )
        DockIconSlot(
          icon = Icons.Outlined.Stadium,
          contentDescription = "Screenings",
          selected = selectedTab == MatchroomTab.DISCOVER,
          testTag = "nav_discover",
          onClick = { onSelectTab(MatchroomTab.DISCOVER) },
        )
        // Prominent white central pill button (+)
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(68.dp)
            .height(48.dp)
            .testTag("nav_center_action")
            .clip(RoundedCornerShape(24.dp))
            .background(PureWhite)
            .clickable(onClick = onCenterAction),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Quick action",
            tint = PitchBlack,
            modifier = Modifier.size(26.dp),
          )
        }
        DockIconSlot(
          icon = Icons.Outlined.QrCode2,
          contentDescription = "Passes & Check-in",
          selected = selectedTab == MatchroomTab.PASSES,
          testTag = "nav_passes",
          onClick = { onSelectTab(MatchroomTab.PASSES) },
        )
        DockIconSlot(
          icon = Icons.Outlined.Analytics,
          contentDescription = "Dashboard & Hub",
          selected = selectedTab == MatchroomTab.HUB,
          testTag = "nav_hub",
          onClick = { onSelectTab(MatchroomTab.HUB) },
        )
      }
    }
  }
}

@Composable
private fun DockIconSlot(
  icon: ImageVector,
  contentDescription: String,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bgColor by animateColorAsState(
    targetValue = if (selected) PureWhite.copy(alpha = 0.18f) else Color.Transparent,
    animationSpec = spring(stiffness = 500f),
    label = "dock_bg",
  )
  val tint by animateColorAsState(
    targetValue = if (selected) PureWhite else PureWhite.copy(alpha = 0.56f),
    animationSpec = spring(stiffness = 500f),
    label = "dock_tint",
  )
  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .size(48.dp)
      .testTag(testTag)
      .clip(CircleShape)
      .background(bgColor)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(22.dp),
    )
  }
}

/**
 * Horizontal segmented multi-color stacked progress bar matching Spend Analysis reference screen.
 */
@Composable
fun SegmentedAllocationBar(
  segments: List<Pair<Float, Color>>,
  modifier: Modifier = Modifier,
  height: Dp = 14.dp,
) {
  val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.001f)
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(height),
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    segments.forEach { (value, color) ->
      val weight = (value / total).coerceAtLeast(0.05f)
      Box(
        modifier = Modifier
          .weight(weight)
          .fillMaxHeight()
          .background(color, RoundedCornerShape(7.dp)),
      )
    }
  }
}

/**
 * Crisp sparkline trend chart with vertical highlight band & black tooltip pill from reference screen.
 */
@Composable
fun AttendanceSparklineChart(
  values: List<Float>,
  labels: List<String>,
  highlightIndex: Int,
  tooltipTitle: String,
  tooltipSubtitle: String,
  modifier: Modifier = Modifier,
  accentColor: Color = VioletPrimary,
) {
  val safeValues = if (values.size >= 2) values else listOf(0.2f, 0.5f, 0.4f, 0.8f)
  var selectedIdx by remember(safeValues, highlightIndex) {
    mutableIntStateOf(highlightIndex.coerceIn(0, safeValues.lastIndex))
  }
  val animIdx by animateFloatAsState(
    targetValue = selectedIdx.toFloat(),
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
    label = "spark_idx",
  )
  Box(modifier = modifier.fillMaxWidth().height(156.dp)) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = 42.dp, bottom = 24.dp, start = 4.dp, end = 4.dp)
        .pointerInput(safeValues.size) {
          detectTapGestures { offset ->
            val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
            selectedIdx = (fraction * safeValues.lastIndex).toInt().coerceIn(0, safeValues.lastIndex)
          }
        },
    ) {
      val maxV = (safeValues.maxOrNull() ?: 1f).coerceAtLeast(1f)
      val stepX = size.width / (safeValues.size - 1).coerceAtLeast(1)
      val points = safeValues.mapIndexed { idx, v ->
        val y = size.height - ((v / maxV) * size.height * 0.86f) - (size.height * 0.05f)
        Offset(idx * stepX, y)
      }
      val hlX = animIdx * stepX
      val hl = points[selectedIdx]

      // Vertical violet highlight band behind active point
      drawRect(
        color = accentColor.copy(alpha = 0.12f),
        topLeft = Offset((hlX - 16.dp.toPx()).coerceAtLeast(0f), 0f),
        size = Size(32.dp.toPx(), size.height),
      )

      // Dashed vertical guide line
      drawLine(
        color = accentColor.copy(alpha = 0.7f),
        start = Offset(hlX, 0f),
        end = Offset(hlX, size.height),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
      )

      // Line stroke
      val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
          lineTo(points[i].x, points[i].y)
        }
      }
      drawPath(
        path = path,
        color = accentColor,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      // Active dot
      drawCircle(color = PureWhite, radius = 6.dp.toPx(), center = hl)
      drawCircle(color = accentColor, radius = 4.dp.toPx(), center = hl)
    }

    // Black tooltip pill floating near top
    Surface(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 2.dp),
      shape = RoundedCornerShape(10.dp),
      color = PitchBlack,
      shadowElevation = 4.dp,
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(
          text = tooltipTitle,
          color = PureWhite,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
        )
        Text(
          text = tooltipSubtitle,
          color = PureWhite.copy(alpha = 0.72f),
          style = MaterialTheme.typography.labelSmall,
        )
      }
    }

    // X-axis labels
    if (labels.isNotEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomCenter)
          .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        labels.forEachIndexed { i, label ->
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (i == labels.size / 2) PitchBlack else TextMuted,
            fontWeight = if (i == labels.size / 2) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }
  }
}

/**
 * Live fill meter showing seats taken vs minimum headcount marker vs capacity.
 */
@Composable
fun FillMeter(
  seatsTaken: Int,
  minHeadcount: Int,
  capacity: Int,
  modifier: Modifier = Modifier,
  barColor: Color = EmeraldPrimary,
) {
  val safeCap = capacity.coerceAtLeast(1)
  val progress by animateFloatAsState(
    targetValue = (seatsTaken.toFloat() / safeCap).coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.85f),
    label = "fill_meter",
  )
  val minMark = (minHeadcount.toFloat() / safeCap).coerceIn(0.05f, 0.98f)
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "$seatsTaken / $safeCap seats filled",
        style = MaterialTheme.typography.labelMedium,
        color = PitchBlack,
        fontWeight = FontWeight.SemiBold,
      )
      val needed = (minHeadcount - seatsTaken).coerceAtLeast(0)
      Text(
        text = if (needed == 0) "Min confirmed ($minHeadcount)" else "$needed more needed",
        style = MaterialTheme.typography.labelSmall,
        color = if (needed == 0) EmeraldDeep else AmberAccent,
        fontWeight = FontWeight.SemiBold,
      )
    }
    Spacer(Modifier.height(6.dp))
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(SurfacePill),
    ) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .fillMaxWidth(progress)
          .background(barColor, RoundedCornerShape(5.dp)),
      )
      Box(
        modifier = Modifier
          .offset(x = maxWidth * minMark)
          .width(2.5.dp)
          .fillMaxHeight()
          .background(PitchBlack),
      )
    }
  }
}

/**
 * Deterministic crisp 2D QR pass graphic drawn on Canvas with finder patterns & quiet zone.
 */
@Composable
fun QrPassCanvas(
  passCode: String,
  modifier: Modifier = Modifier,
  size: Dp = 156.dp,
) {
  val grid = 21
  val matrix = remember(passCode) {
    Array(grid) { r ->
      BooleanArray(grid) { c ->
        val inTopLeft = r < 7 && c < 7
        val inTopRight = r < 7 && c >= grid - 7
        val inBottomLeft = r >= grid - 7 && c < 7
        if (inTopLeft || inTopRight || inBottomLeft) {
          val lr = if (r >= grid - 7) r - (grid - 7) else r
          val lc = if (c >= grid - 7) c - (grid - 7) else c
          lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
        } else if (r == 6 || c == 6) {
          (r + c) % 2 == 0
        } else {
          val seed = passCode.hashCode() xor (r * 73856093) xor (c * 19349663)
          abs(seed) % 10 < 5
        }
      }
    }
  }
  Surface(
    modifier = modifier.size(size),
    shape = RoundedCornerShape(16.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
      val cellW = this.size.width / grid
      val cellH = this.size.height / grid
      for (r in 0 until grid) {
        for (c in 0 until grid) {
          if (matrix[r][c]) {
            drawRoundRect(
              color = PitchBlack,
              topLeft = Offset(c * cellW, r * cellH),
              size = Size(cellW * 0.92f, cellH * 0.92f),
              cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            )
          }
        }
      }
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  backgroundColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = backgroundColor,
  ) {
    Text(
      text = text,
      color = contentColor,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun InsightBanner(
  title: String,
  body: String,
  icon: ImageVector = Icons.Outlined.AutoAwesome,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(18.dp),
    color = CreamHighlight,
    border = BorderStroke(1.dp, CreamBorder),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .background(PureWhite, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = AmberAccent,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = PitchBlack,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = PitchCharcoal.copy(alpha = 0.85f),
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = SurfaceSubtle,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .background(PureWhite, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = TextSecondary,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(title, style = MaterialTheme.typography.titleSmall, color = PitchBlack)
      Spacer(Modifier.height(4.dp))
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = onAction,
          colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
          shape = RoundedCornerShape(24.dp),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}
