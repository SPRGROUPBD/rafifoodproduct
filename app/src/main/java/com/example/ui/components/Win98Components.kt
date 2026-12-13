package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.Win98ActiveBlue
import com.example.ui.theme.Win98Black
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98FontFamily
import com.example.ui.theme.Win98Light
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Silver
import com.example.ui.theme.Win98White

const val RAFI_BRAND_LOGO_URL =
  "https://www.appcreator24.com/srv/imgs/gen/4146836_ico.png?ts=1786242930"

fun Modifier.win98Outset(bgColor: Color = Win98Silver): Modifier =
  this.background(bgColor).drawBehind {
    val w = size.width
    val h = size.height
    val s1 = 1.5.dp.toPx()
    val s2 = 3.dp.toPx()
    // Outer highlight (top, left)
    drawLine(Win98White, Offset(0f, 0f), Offset(w, 0f), strokeWidth = s1)
    drawLine(Win98White, Offset(0f, 0f), Offset(0f, h), strokeWidth = s1)
    // Inner highlight
    drawLine(Win98Light, Offset(s1, s1), Offset(w - s1, s1), strokeWidth = s1)
    drawLine(Win98Light, Offset(s1, s1), Offset(s1, h - s1), strokeWidth = s1)
    // Outer shadow (bottom, right)
    drawLine(Win98Black, Offset(0f, h - s1 / 2f), Offset(w, h - s1 / 2f), strokeWidth = s1)
    drawLine(Win98Black, Offset(w - s1 / 2f, 0f), Offset(w - s1 / 2f, h), strokeWidth = s1)
    // Inner shadow
    drawLine(Win98DarkGray, Offset(s1, h - s2 / 2f), Offset(w - s1, h - s2 / 2f), strokeWidth = s1)
    drawLine(Win98DarkGray, Offset(w - s2 / 2f, s1), Offset(w - s2 / 2f, h - s1), strokeWidth = s1)
  }

fun Modifier.win98Inset(bgColor: Color = Win98White): Modifier =
  this.background(bgColor).drawBehind {
    val w = size.width
    val h = size.height
    val s1 = 1.5.dp.toPx()
    val s2 = 3.dp.toPx()
    // Outer shadow (top, left)
    drawLine(Win98DarkGray, Offset(0f, 0f), Offset(w, 0f), strokeWidth = s1)
    drawLine(Win98DarkGray, Offset(0f, 0f), Offset(0f, h), strokeWidth = s1)
    // Inner shadow
    drawLine(Win98Black, Offset(s1, s1), Offset(w - s1, s1), strokeWidth = s1)
    drawLine(Win98Black, Offset(s1, s1), Offset(s1, h - s1), strokeWidth = s1)
    // Outer highlight (bottom, right)
    drawLine(Win98White, Offset(0f, h - s1 / 2f), Offset(w, h - s1 / 2f), strokeWidth = s1)
    drawLine(Win98White, Offset(w - s1 / 2f, 0f), Offset(w - s1 / 2f, h), strokeWidth = s1)
    // Inner highlight
    drawLine(Win98Light, Offset(s1, h - s2 / 2f), Offset(w - s1, h - s2 / 2f), strokeWidth = s1)
    drawLine(Win98Light, Offset(w - s2 / 2f, s1), Offset(w - s2 / 2f, h - s1), strokeWidth = s1)
  }

fun Modifier.win98WindowBorder(): Modifier =
  this.background(Win98Silver).drawBehind {
    val w = size.width
    val h = size.height
    val s1 = 1.5.dp.toPx()
    val s2 = 3.dp.toPx()
    drawLine(Win98Light, Offset(0f, 0f), Offset(w, 0f), strokeWidth = s1)
    drawLine(Win98Light, Offset(0f, 0f), Offset(0f, h), strokeWidth = s1)
    drawLine(Win98White, Offset(s1, s1), Offset(w - s1, s1), strokeWidth = s1)
    drawLine(Win98White, Offset(s1, s1), Offset(s1, h - s1), strokeWidth = s1)
    drawLine(Win98Black, Offset(0f, h - s1 / 2f), Offset(w, h - s1 / 2f), strokeWidth = s1)
    drawLine(Win98Black, Offset(w - s1 / 2f, 0f), Offset(w - s1 / 2f, h), strokeWidth = s1)
    drawLine(Win98DarkGray, Offset(s1, h - s2 / 2f), Offset(w - s1, h - s2 / 2f), strokeWidth = s1)
    drawLine(Win98DarkGray, Offset(w - s2 / 2f, s1), Offset(w - s2 / 2f, h - s1), strokeWidth = s1)
  }

@Composable
fun Win98TitleBar(
  title: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  onClose: (() -> Unit)? = null,
  trailingContent: @Composable RowScope.() -> Unit = {},
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(Brush.horizontalGradient(listOf(Win98Navy, Win98ActiveBlue)))
        .padding(horizontal = 6.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Win98White,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
    }
    Text(
      text = title,
      color = Win98White,
      fontFamily = Win98FontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    trailingContent()
    if (onClose != null) {
      Spacer(Modifier.width(4.dp))
      Box(
        modifier =
          Modifier.size(22.dp)
            .win98Outset(Win98Silver)
            .clickable(onClick = onClose)
            .testTag("window_close_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Close Window",
          tint = Win98Black,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}

@Composable
fun Win98Window(
  title: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  onClose: (() -> Unit)? = null,
  titleTrailing: @Composable RowScope.() -> Unit = {},
  contentPadding: PaddingValues = PaddingValues(10.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(modifier = modifier.win98WindowBorder().padding(3.dp)) {
    Win98TitleBar(
      title = title,
      icon = icon,
      onClose = onClose,
      trailingContent = titleTrailing,
    )
    Column(modifier = Modifier.fillMaxWidth().padding(contentPadding), content = content)
  }
}

@Composable
fun Win98GroupBox(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, Win98DarkGray)
        .padding(1.dp)
        .border(1.dp, Win98White)
        .padding(8.dp)
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      color = Win98Navy,
      modifier = Modifier.padding(bottom = 6.dp),
    )
    content()
  }
}

@Composable
fun Win98Button(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  tint: Color = Win98Black,
  bgColor: Color = Win98Silver,
  compact: Boolean = false,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val bg = if (enabled) bgColor else Win98Light
  val fg = if (enabled) tint else Win98DarkGray

  Box(
    modifier =
      modifier
        .then(if (compact) Modifier.defaultMinSize(minHeight = 36.dp) else Modifier.minimumInteractiveComponentSize().defaultMinSize(minHeight = 40.dp))
        .then(if (isPressed && enabled) Modifier.win98Inset(bg) else Modifier.win98Outset(bg))
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 5.dp else 7.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(if (compact) 14.dp else 16.dp),
        )
        if (text.isNotEmpty()) Spacer(Modifier.width(5.dp))
      }
      if (text.isNotEmpty()) {
        Text(
          text = text,
          color = fg,
          fontFamily = Win98FontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = if (compact) 11.sp else 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun Win98TextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  placeholder: String = "",
  isPassword: Boolean = false,
  enabled: Boolean = true,
  singleLine: Boolean = true,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
  var showPassword by remember { mutableStateOf(false) }

  Column(modifier = modifier) {
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = Win98Black,
        modifier = Modifier.padding(bottom = 3.dp),
      )
    }
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minHeight = if (singleLine) 38.dp else 72.dp)
          .win98Inset(if (enabled) Win98White else Win98Light)
          .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
    ) {
      Box(modifier = Modifier.weight(1f)) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
          Text(
            text = placeholder,
            color = Win98DarkGray,
            fontFamily = Win98FontFamily,
            fontSize = 12.sp,
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          enabled = enabled,
          singleLine = singleLine,
          textStyle =
            TextStyle(
              color = if (enabled) Win98Black else Win98DarkGray,
              fontFamily = Win98FontFamily,
              fontSize = 13.sp,
            ),
          cursorBrush = SolidColor(Win98Black),
          visualTransformation =
            if (isPassword && !showPassword) PasswordVisualTransformation()
            else VisualTransformation.None,
          keyboardOptions = keyboardOptions,
          keyboardActions = keyboardActions,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      if (isPassword) {
        Spacer(Modifier.width(4.dp))
        Icon(
          imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
          contentDescription = if (showPassword) "Hide password" else "Show password",
          tint = Win98DarkGray,
          modifier =
            Modifier.size(18.dp).clickable { showPassword = !showPassword },
        )
      }
    }
  }
}

@Composable
fun <T> Win98Dropdown(
  label: String?,
  selectedText: String,
  items: List<T>,
  itemLabel: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  var expanded by remember { mutableStateOf(false) }

  Column(modifier = modifier) {
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = Win98Black,
        modifier = Modifier.padding(bottom = 3.dp),
      )
    }
    Box {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 38.dp)
            .win98Inset(if (enabled) Win98White else Win98Light)
            .clickable(enabled = enabled) { expanded = true }
            .padding(start = 8.dp, end = 3.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = selectedText.ifBlank { "-- Select --" },
          color = if (selectedText.isBlank()) Win98DarkGray else Win98Black,
          fontFamily = Win98FontFamily,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier.size(28.dp).win98Outset(Win98Silver),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = "Open dropdown",
            tint = Win98Black,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        modifier = Modifier.background(Win98White).border(1.dp, Win98Black).heightIn(max = 320.dp),
      ) {
        items.forEach { item ->
          DropdownMenuItem(
            text = {
              Text(
                text = itemLabel(item),
                fontFamily = Win98FontFamily,
                fontSize = 12.sp,
                color = Win98Black,
              )
            },
            onClick = {
              expanded = false
              onSelect(item)
            },
          )
        }
      }
    }
  }
}

@Composable
fun Win98Modal(
  title: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  maxWidth: Dp = 560.dp,
  footer: @Composable RowScope.() -> Unit = {},
  content: @Composable ColumnScope.() -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Win98Window(
        title = title,
        icon = icon,
        onClose = onDismiss,
        modifier = modifier.fillMaxWidth().widthIn(max = maxWidth).heightIn(max = 680.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          content = content,
        )
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
          content = footer,
        )
      }
    }
  }
}

@Composable
fun Win98StatusBadge(
  text: String,
  textColor: Color,
  bgColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .background(bgColor)
        .border(1.dp, textColor.copy(alpha = 0.6f))
        .padding(horizontal = 6.dp, vertical = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = textColor,
      fontFamily = Win98FontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp,
      maxLines = 1,
    )
  }
}

@Composable
fun Win98BrandLogo(
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
) {
  Box(
    modifier = modifier.size(size).win98Inset(Win98White).padding(2.dp),
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = RAFI_BRAND_LOGO_URL,
      contentDescription = "Rafi Food Product Logo",
      placeholder = painterResource(id = R.drawable.img_rafi_logo_1797141221778),
      error = painterResource(id = R.drawable.img_rafi_logo_1797141221778),
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(size - 4.dp),
    )
  }
}

@Composable
fun Base64OrUrlImage(
  imageData: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  fallbackIcon: ImageVector = Icons.Default.Image,
) {
  val decodedBitmap: ImageBitmap? =
    remember(imageData) {
      if (imageData.isBlank() || imageData.startsWith("http", ignoreCase = true)) {
        null
      } else {
        try {
          val pureBase64 =
            if (imageData.contains("base64,")) imageData.substringAfter("base64,") else imageData
          val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
          null
        }
      }
    }

  Box(
    modifier = modifier.size(size).win98Inset(Win98White).padding(2.dp),
    contentAlignment = Alignment.Center,
  ) {
    when {
      decodedBitmap != null -> {
        Image(
          bitmap = decodedBitmap,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(size - 4.dp),
        )
      }
      imageData.startsWith("http", ignoreCase = true) -> {
        AsyncImage(
          model = imageData,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(size - 4.dp),
        )
      }
      else -> {
        Icon(
          imageVector = fallbackIcon,
          contentDescription = contentDescription,
          tint = Win98DarkGray,
          modifier = Modifier.size(size * 0.55f),
        )
      }
    }
  }
}
