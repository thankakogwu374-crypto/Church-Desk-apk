package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.core.util.Formatters
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MonoFontFamily
import java.io.File

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction) {
        Text(actionLabel, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
fun KpiCard(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  subtitle: String? = null,
  isMonospace: Boolean = false,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accentColor.copy(alpha = 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = value,
        style = if (isMonospace) {
          MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
        } else {
          MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        },
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = contentColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  message: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = GoldAccent,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAction) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun PermissionLockedCard(
  title: String,
  description: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Lock, contentDescription = "Restricted", tint = MaterialTheme.colorScheme.primary)
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(2.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun AvatarBadge(
  name: String,
  photoPath: String?,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val file = remember(photoPath) { photoPath?.let { File(it) }?.takeIf { it.exists() } }
  if (file != null) {
    Image(
      painter = rememberAsyncImagePainter(model = file),
      contentDescription = "$name photo",
      modifier = modifier
        .size(size)
        .clip(CircleShape),
      contentScale = ContentScale.Crop,
    )
  } else {
    val initials = name.trim().split(Regex("\\s+")).take(2)
      .mapNotNull { it.firstOrNull()?.uppercaseChar() }
      .joinToString("")
      .ifBlank { "CD" }
    Box(
      modifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
fun SearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  testTag: String = "search_input",
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    placeholder = { Text(placeholder) },
    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
    singleLine = true,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag(testTag),
  )
}

@Composable
fun ConfirmActionDialog(
  title: String,
  message: String,
  confirmLabel: String = "Confirm",
  isDestructive: Boolean = true,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(message) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = if (isDestructive) {
          ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        } else {
          ButtonDefaults.buttonColors()
        },
        modifier = Modifier.testTag("confirm_dialog_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
  label: String,
  selectedMillis: Long?,
  datePattern: String = "dd MMM yyyy",
  onDateSelected: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDialog by remember { mutableStateOf(false) }

  OutlinedTextField(
    value = selectedMillis?.let { Formatters.formatDate(it, datePattern) } ?: "",
    onValueChange = {},
    readOnly = true,
    label = { Text(label) },
    trailingIcon = {
      Icon(
        imageVector = Icons.Rounded.CalendarMonth,
        contentDescription = "Select $label",
        modifier = Modifier.clickable { showDialog = true },
      )
    },
    modifier = modifier
      .fillMaxWidth()
      .clickable { showDialog = true },
  )

  if (showDialog) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedMillis ?: System.currentTimeMillis())
    DatePickerDialog(
      onDismissRequest = { showDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let(onDateSelected)
            showDialog = false
          },
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDialog = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

data class ChartBarItem(
  val label: String,
  val primaryValue: Float,
  val secondaryValue: Float = 0f,
)

@Composable
fun DualBarChart(
  items: List<ChartBarItem>,
  primaryColor: Color,
  secondaryColor: Color,
  modifier: Modifier = Modifier,
) {
  val maxVal = remember(items) {
    items.maxOfOrNull { maxOf(it.primaryValue, it.secondaryValue) }?.takeIf { it > 0f } ?: 1f
  }
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp),
    ) {
      val barGroupCount = items.size.coerceAtLeast(1)
      val groupWidth = size.width / barGroupCount
      val singleBarWidth = (groupWidth * 0.28f).coerceIn(10f, 36f)
      val bottomPad = 12f
      val usableHeight = size.height - bottomPad

      // Subtle baseline and midpoint lines
      drawLine(gridColor, Offset(0f, usableHeight), Offset(size.width, usableHeight), strokeWidth = 1.5f)
      drawLine(gridColor, Offset(0f, usableHeight * 0.5f), Offset(size.width, usableHeight * 0.5f), strokeWidth = 1f)

      items.forEachIndexed { idx, item ->
        val centerX = idx * groupWidth + groupWidth / 2f
        val hasSecondary = items.any { it.secondaryValue > 0f }
        if (hasSecondary) {
          val h1 = (item.primaryValue / maxVal) * (usableHeight - 8f)
          val h2 = (item.secondaryValue / maxVal) * (usableHeight - 8f)
          drawRoundRect(
            color = primaryColor,
            topLeft = Offset(centerX - singleBarWidth - 3f, usableHeight - h1),
            size = Size(singleBarWidth, h1.coerceAtLeast(4f)),
            cornerRadius = CornerRadius(6f, 6f),
          )
          drawRoundRect(
            color = secondaryColor,
            topLeft = Offset(centerX + 3f, usableHeight - h2),
            size = Size(singleBarWidth, h2.coerceAtLeast(4f)),
            cornerRadius = CornerRadius(6f, 6f),
          )
        } else {
          val h1 = (item.primaryValue / maxVal) * (usableHeight - 8f)
          drawRoundRect(
            color = primaryColor,
            topLeft = Offset(centerX - singleBarWidth * 0.7f, usableHeight - h1),
            size = Size(singleBarWidth * 1.4f, h1.coerceAtLeast(4f)),
            cornerRadius = CornerRadius(8f, 8f),
          )
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      items.forEach { item ->
        Text(
          text = item.label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
