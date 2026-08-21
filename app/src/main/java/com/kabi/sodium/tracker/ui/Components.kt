package com.kabi.sodium.tracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.kabi.sodium.tracker.ui.LocalizedText as Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.data.FoodCategory
import com.kabi.sodium.tracker.data.Mood
import com.kabi.sodium.tracker.data.PinchTab
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun SectionKicker(text: String, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    Text(
        text = text,
        color = p.ink3,
        fontFamily = PinchBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.5.sp,
        modifier = modifier,
    )
}

@Composable
fun PinchCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPinchPalette.current
    Card(
        modifier = modifier
            .shadow(
                elevation = if (p.isDark) 5.dp else 3.dp,
                shape = RoundedCornerShape(18.dp),
                clip = false,
                ambientColor = p.ink.copy(alpha = if (p.isDark) .10f else .05f),
                spotColor = p.ink.copy(alpha = if (p.isDark) .12f else .07f),
            )
            .animateContentSize(animationSpec = spring(stiffness = 420f, dampingRatio = .88f)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = p.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, p.line),
    ) { Column(Modifier.padding(padding), content = content) }
}

@Composable
fun RowScope.StatCard(value: String, caption: String, valueColor: Color? = null) {
    val p = LocalPinchPalette.current
    PinchCard(Modifier.weight(1f), PaddingValues(14.dp)) {
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 4 }) togetherWith
                    (fadeOut(tween(140)) + slideOutVertically(tween(180)) { -it / 4 })
            },
            label = "stat value",
        ) { animatedValue ->
            Text(animatedValue, color = valueColor ?: p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        }
        Text(caption, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun PinchPrimaryButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
) {
    val p = LocalPinchPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .975f else 1f, spring(stiffness = 650f, dampingRatio = .72f), label = "button press")
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(height).graphicsLayer { scaleX = scale; scaleY = scale },
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = p.brand,
            contentColor = p.onBrand,
            disabledContainerColor = p.sunk,
            disabledContentColor = p.ink3,
        ),
    ) { Text(title, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
}

@Composable
fun <T> PinchSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPinchPalette.current
    Row(
        modifier = modifier.fillMaxWidth().background(p.sunk, RoundedCornerShape(14.dp)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            // Snapped, not animated. Cross-fading the fill meant the outgoing
            // option still read as selected — and because picking a palette
            // also changes p.brand, it did so in the *old* accent colour.
            val bg = if (active) p.card else Color.Transparent
            val border = if (active) p.brand.copy(alpha = .55f) else Color.Transparent
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(bg)
                    // No ripple: the Material default lingers on the previously
                    // tapped segment, making two options look selected at once.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) { onSelect(value) }
                    .border(1.dp, border, RoundedCornerShape(11.dp))
                    .padding(horizontal = 5.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) p.brand else p.ink3,
                    fontFamily = PinchBodyFont,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun PinchSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val p = LocalPinchPalette.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = p.knob,
            checkedTrackColor = p.brand,
            uncheckedThumbColor = p.knob,
            uncheckedTrackColor = p.sunk,
            uncheckedBorderColor = p.line,
        ),
    )
}

@Composable
fun PinchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    decimal: Boolean = false,
    highlighted: Boolean = false,
    singleLine: Boolean = true,
    onFocus: (() -> Unit)? = null,
) {
    val p = LocalPinchPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { state ->
            if (state.isFocused) onFocus?.invoke()
        },
        label = { Text(label, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) },
        placeholder = { Text(placeholder, color = p.ink3, fontFamily = PinchBodyFont) },
        singleLine = singleLine,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) if (decimal) KeyboardType.Decimal else KeyboardType.Number else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.sunk,
            unfocusedContainerColor = p.sunk,
            focusedTextColor = p.ink,
            unfocusedTextColor = p.ink,
            focusedBorderColor = if (highlighted) p.brand else p.line,
            unfocusedBorderColor = if (highlighted) p.brand.copy(alpha = .65f) else p.line,
            focusedLabelColor = if (highlighted) p.brand else p.ink3,
            unfocusedLabelColor = if (highlighted) p.brand else p.ink3,
            cursorColor = p.brand,
        ),
    )
}

@Composable
fun FoodIconTile(category: FoodCategory, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    val icon = when (category) {
        FoodCategory.BREAKFAST -> Icons.Rounded.BakeryDining
        FoodCategory.MEAL -> Icons.Rounded.Restaurant
        FoodCategory.SNACK -> Icons.Rounded.Fastfood
        FoodCategory.PANTRY -> Icons.Rounded.LocalDining
        FoodCategory.DRINK -> Icons.Rounded.LocalCafe
        FoodCategory.FRESH -> Icons.Rounded.Spa
        FoodCategory.CUSTOM -> Icons.Rounded.StarOutline
    }
    Icon(icon, contentDescription = null, tint = p.brand, modifier = modifier.size(34.dp).background(p.brandSoft, RoundedCornerShape(10.dp)).padding(7.dp))
}

@Composable
fun ProgressRing(consumed: Int, goal: Int, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    val percent = if (goal > 0) consumed.toDouble() / goal * 100 else 0.0
    val sweep by animateFloatAsState(
        (min(percent, 100.0) / 100.0 * 360).toFloat(),
        animationSpec = tween(760, easing = FastOutSlowInEasing),
        label = "ring",
    )
    Canvas(modifier) {
        val stroke = size.minDimension * .042f
        val radius = size.minDimension / 2 - stroke
        val center = Offset(size.width / 2, size.height / 2)
        repeat(64) { index ->
            val angle = index / 64f * 2f * PI.toFloat() - PI.toFloat() / 2
            drawCircle(p.grain, radius = stroke * .12f, center = Offset(center.x + cos(angle) * radius, center.y + sin(angle) * radius))
        }
        drawArc(
            color = p.ring(percent),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(stroke, stroke),
            size = Size(size.width - stroke * 2, size.height - stroke * 2),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun PinchMascot(mood: Mood, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    val idle = rememberInfiniteTransition(label = "Pinch idle")
    val bob by idle.animateFloat(
        initialValue = 0f,
        targetValue = -3.8f,
        animationSpec = infiniteRepeatable(tween(1850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Pinch bob",
    )
    val tilt by idle.animateFloat(
        initialValue = -1.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Pinch tilt",
    )
    val breath by idle.animateFloat(
        initialValue = .988f,
        targetValue = 1.012f,
        animationSpec = infiniteRepeatable(tween(1550, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Pinch breath",
    )
    val wave by idle.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Pinch wave",
    )
    val sparkle by idle.animateFloat(
        initialValue = .35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(820, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Pinch sparkle",
    )
    val lidShine by idle.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "Pinch lid shine",
    )
    var leftClosed by remember { mutableStateOf(false) }
    var rightClosed by remember { mutableStateOf(false) }
    val leftEyeOpen by animateFloatAsState(if (leftClosed) .06f else 1f, tween(if (leftClosed) 70 else 120), label = "Pinch left eye")
    val rightEyeOpen by animateFloatAsState(if (rightClosed) .06f else 1f, tween(if (rightClosed) 70 else 120), label = "Pinch right eye")
    LaunchedEffect(mood) {
        while (true) {
            delay(if (mood == Mood.FRESH) 2300 else 2850)
            leftClosed = true
            rightClosed = true
            delay(90)
            leftClosed = false
            rightClosed = false
            if (mood == Mood.FRESH) {
                delay(760)
                rightClosed = true
                delay(145)
                rightClosed = false
                delay(1450)
            } else {
                delay(1050)
            }
        }
    }
    Canvas(modifier.graphicsLayer {
        translationY = bob.dp.toPx()
        rotationZ = tilt
        scaleX = breath
        scaleY = 2f - breath
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, .86f)
    }) {
        val scale = size.minDimension / 128f
        val origin = Offset((size.width - 128f * scale) / 2f, (size.height - 128f * scale) / 2f)
        fun point(x: Float, y: Float) = Offset(origin.x + x * scale, origin.y + y * scale)
        fun segment(color: Color, startX: Float, startY: Float, endX: Float, endY: Float, width: Float = 2.35f) {
            drawLine(color, point(startX, startY), point(endX, endY), width * scale, StrokeCap.Round)
        }

        // Pinch has a faint grounded shadow and tiny feet, which make the floating motion feel intentional.
        drawOval(
            p.pinchInk.copy(alpha = .075f),
            topLeft = point(37f, 119f),
            size = Size(54f * scale, 5f * scale),
        )
        segment(p.brandDeep, 49f, 108f, 47f, 116f, 2.8f)
        segment(p.brandDeep, 79f, 108f, 81f, 116f, 2.8f)
        drawRoundRect(p.brandDeep, topLeft = point(41f, 114f), size = Size(13f * scale, 5f * scale), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * scale))
        drawRoundRect(p.brandDeep, topLeft = point(74f, 114f), size = Size(13f * scale, 5f * scale), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * scale))

        val body = Path().apply {
            moveTo(point(32f, 39f).x, point(32f, 39f).y)
            cubicTo(point(26f, 57f).x, point(26f, 57f).y, point(25f, 91f).x, point(25f, 91f).y, point(33f, 106f).x, point(33f, 106f).y)
            cubicTo(point(43f, 117f).x, point(43f, 117f).y, point(85f, 117f).x, point(85f, 117f).y, point(95f, 106f).x, point(95f, 106f).y)
            cubicTo(point(103f, 91f).x, point(103f, 91f).y, point(102f, 57f).x, point(102f, 57f).y, point(96f, 39f).x, point(96f, 39f).y)
            close()
        }
        drawPath(body, p.shaker)
        drawPath(
            body,
            Brush.verticalGradient(
                colors = listOf(p.brandSoft.copy(alpha = .32f), Color.Transparent, p.brandSoft.copy(alpha = .28f)),
                startY = point(64f, 50f).y,
                endY = point(64f, 114f).y,
            ),
        )
        // A soft white wave through the middle gives Pinch the translucent, icon-like body from the reference.
        val innerPanel = Path().apply {
            moveTo(point(42f, 55f).x, point(42f, 55f).y)
            cubicTo(point(49f, 52f).x, point(49f, 52f).y, point(56f, 61f).x, point(56f, 61f).y, point(64f, 60f).x, point(64f, 60f).y)
            cubicTo(point(72f, 59f).x, point(72f, 59f).y, point(79f, 64f).x, point(79f, 64f).y, point(86f, 59f).x, point(86f, 59f).y)
            lineTo(point(91f, 108f).x, point(91f, 108f).y)
            cubicTo(point(82f, 114f).x, point(82f, 114f).y, point(46f, 114f).x, point(46f, 114f).y, point(37f, 108f).x, point(37f, 108f).y)
            close()
        }
        drawPath(innerPanel, p.shaker.copy(alpha = .74f))
        segment(Color.White.copy(alpha = if (p.isDark) .12f else .58f), 43f, 57f, 43f, 97f, 4.2f)
        drawPath(body, p.shakerLine, style = Stroke(2.35f * scale))
        val bodyHighlight = Path().apply {
            moveTo(point(35f, 51f).x, point(35f, 51f).y)
            cubicTo(point(31f, 67f).x, point(31f, 67f).y, point(31f, 88f).x, point(31f, 88f).y, point(36f, 99f).x, point(36f, 99f).y)
        }
        drawPath(bodyHighlight, Color.White.copy(alpha = if (p.isDark) .12f else .65f), style = Stroke(2.2f * scale, cap = StrokeCap.Round))

        // A layered lid reads as a real shaker while retaining the original simple silhouette.
        drawRoundRect(p.brandDeep.copy(alpha = .16f), topLeft = point(31f, 26f), size = Size(66f * scale, 25f * scale), cornerRadius = androidx.compose.ui.geometry.CornerRadius(9f * scale))
        drawRoundRect(
            Brush.verticalGradient(listOf(p.brand, p.brandDeep), startY = point(64f, 23f).y, endY = point(64f, 49f).y),
            topLeft = point(31f, 23f),
            size = Size(66f * scale, 24f * scale),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(9f * scale),
        )
        drawOval(
            Brush.verticalGradient(listOf(p.brand.copy(alpha = .98f), p.brandDeep.copy(alpha = .98f))),
            topLeft = point(34f, 20f),
            size = Size(60f * scale, 27f * scale),
        )
        segment(p.onBrand.copy(alpha = .22f), 38f, 27f, 90f, 27f, 1.25f)
        drawRoundRect(p.brandDeep, topLeft = point(30f, 37f), size = Size(68f * scale, 12f * scale), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * scale))
        segment(p.brand.copy(alpha = .65f), 34f, 39f, 94f, 39f, 1.1f)
        listOf(43f, 53.5f, 64f, 74.5f, 85f).forEach { x ->
            drawCircle(p.capHole, 2.25f * scale, point(x, 31.5f))
            drawCircle(p.onBrand.copy(alpha = .16f), .65f * scale, point(x - .5f, 31f))
        }
        val glintX = 35f + lidShine * 53f
        segment(p.onBrand.copy(alpha = .15f), glintX, 26f, glintX + 4f, 42f, 1.65f)

        // Eyebrows, highlights, and blush make expressions legible even at the small Today-screen size.
        when (mood) {
            Mood.OVER -> {
                segment(p.pinchInk, 46f, 66f, 52f, 63.5f, 1.55f)
                segment(p.pinchInk, 76f, 63.5f, 82f, 66f, 1.55f)
            }
            Mood.WARY -> {
                segment(p.pinchInk, 46f, 65f, 52f, 64f, 1.45f)
                segment(p.pinchInk, 76f, 63f, 82f, 65f, 1.45f)
            }
            else -> {
                segment(p.pinchInk.copy(alpha = .72f), 46f, 64.5f, 52f, 63.5f, 1.25f)
                segment(p.pinchInk.copy(alpha = .72f), 76f, 63.5f, 82f, 64.5f, 1.25f)
            }
        }
        fun eye(centerX: Float, openness: Float) {
            if (mood == Mood.FRESH || mood == Mood.OK) {
                val eye = Path().apply {
                    moveTo(point(centerX - 4f, 74f).x, point(centerX - 4f, 74f).y)
                    quadraticTo(point(centerX, 68f + (1f - openness) * 4f).x, point(centerX, 68f + (1f - openness) * 4f).y, point(centerX + 4f, 74f).x, point(centerX + 4f, 74f).y)
                }
                drawPath(eye, p.pinchInk, style = Stroke(2.8f * scale, cap = StrokeCap.Round))
            } else {
                val eyeHeight = (6.1f * openness).coerceAtLeast(.5f) * scale
                drawOval(
                    p.pinchInk,
                    topLeft = Offset(point(centerX - 2.65f, 73f).x, point(centerX, 73f).y - eyeHeight / 2f),
                    size = Size(5.3f * scale, eyeHeight),
                )
                if (openness > .55f) drawCircle(p.onBrand.copy(alpha = .92f), .8f * scale, point(centerX - .75f, 71.7f))
            }
        }
        eye(50f, leftEyeOpen)
        eye(78f, rightEyeOpen)
        drawOval(p.coral.copy(alpha = .18f), topLeft = point(38.5f, 78.5f), size = Size(10f * scale, 5f * scale))
        drawOval(p.coral.copy(alpha = .18f), topLeft = point(79.5f, 78.5f), size = Size(10f * scale, 5f * scale))

        when (mood) {
            Mood.FRESH -> {
                val smile = Path().apply {
                    moveTo(point(53f, 86f).x, point(53f, 86f).y)
                    quadraticTo(point(64f, 92f).x, point(64f, 92f).y, point(75f, 86f).x, point(75f, 86f).y)
                    quadraticTo(point(64f, 101f).x, point(64f, 101f).y, point(53f, 86f).x, point(53f, 86f).y)
                    close()
                }
                drawPath(smile, p.pinchInk)
                drawOval(p.coral, topLeft = point(59f, 93f), size = Size(10f * scale, 4.5f * scale))
            }
            Mood.OK -> {
                val smile = Path().apply {
                    moveTo(point(54f, 87f).x, point(54f, 87f).y)
                    quadraticTo(point(64f, 96f).x, point(64f, 96f).y, point(74f, 87f).x, point(74f, 87f).y)
                }
                drawPath(smile, p.pinchInk, style = Stroke(2.5f * scale, cap = StrokeCap.Round))
            }
            Mood.WARY -> drawOval(p.pinchInk, topLeft = point(60.5f, 87f), size = Size(7f * scale, 8.5f * scale))
            Mood.OVER -> {
                val frown = Path().apply {
                    moveTo(point(54f, 94f).x, point(54f, 94f).y)
                    quadraticTo(point(64f, 85f).x, point(64f, 85f).y, point(74f, 94f).x, point(74f, 94f).y)
                }
                drawPath(frown, p.pinchInk, style = Stroke(2.5f * scale, cap = StrokeCap.Round))
            }
        }

        // The arms carry the mood: wave, relaxed, self-soothing, or drooped.
        when (mood) {
            Mood.FRESH -> {
                segment(p.shakerLine, 31f, 82f, 19f, 88f)
                drawCircle(p.shaker, 2.4f * scale, point(18f, 88.5f))
                segment(p.shakerLine, 97f, 81f, 105f + wave * 1.5f, 70f + wave * 2.5f)
                segment(p.shakerLine, 105f + wave * 1.5f, 70f + wave * 2.5f, 108f + wave * 3f, 61f + wave * 1.7f)
                drawCircle(p.shaker, 2.4f * scale, point(108f + wave * 3f, 60f + wave * 1.7f))
                segment(p.shakerLine, 106f + wave * 3f, 61f + wave * 1.7f, 103f + wave * 3f, 57f + wave * 1.7f, 1.25f)
                segment(p.shakerLine, 109f + wave * 3f, 60f + wave * 1.7f, 109f + wave * 3f, 55.5f + wave * 1.7f, 1.25f)
                segment(p.shakerLine, 111f + wave * 3f, 61f + wave * 1.7f, 114f + wave * 3f, 57.5f + wave * 1.7f, 1.25f)
            }
            Mood.WARY -> {
                segment(p.shakerLine, 31f, 82f, 19f, 91f)
                segment(p.shakerLine, 97f, 82f, 89f, 73f)
                drawCircle(p.shaker, 2.5f * scale, point(88.5f, 72.5f))
            }
            Mood.OVER -> {
                segment(p.shakerLine, 31f, 82f, 19f, 96f)
                segment(p.shakerLine, 97f, 82f, 109f, 96f)
            }
            Mood.OK -> {
                segment(p.shakerLine, 31f, 82f, 18f, 88f)
                segment(p.shakerLine, 97f, 82f, 110f, 88f)
            }
        }

        if (mood == Mood.WARY || mood == Mood.OVER) {
            val drop = Path().apply {
                moveTo(point(91f, 62f).x, point(91f, 62f).y)
                cubicTo(point(87f, 67f).x, point(87f, 67f).y, point(88f, 72f).x, point(88f, 72f).y, point(91f, 72f).x, point(91f, 72f).y)
                cubicTo(point(95f, 72f).x, point(95f, 72f).y, point(95f, 67f).x, point(95f, 67f).y, point(91f, 62f).x, point(91f, 62f).y)
                close()
            }
            drawPath(drop, p.brand.copy(alpha = .76f))
        }

        // Salt-crystal twinkles give Pinch a recognizable little bit of magic.
        if (mood == Mood.FRESH) {
            fun crystal(cx: Float, cy: Float, radius: Float, color: Color) {
                val star = Path().apply {
                    moveTo(point(cx, cy - radius).x, point(cx, cy - radius).y)
                    lineTo(point(cx + radius * .34f, cy - radius * .34f).x, point(cx + radius * .34f, cy - radius * .34f).y)
                    lineTo(point(cx + radius, cy).x, point(cx + radius, cy).y)
                    lineTo(point(cx + radius * .34f, cy + radius * .34f).x, point(cx + radius * .34f, cy + radius * .34f).y)
                    lineTo(point(cx, cy + radius).x, point(cx, cy + radius).y)
                    lineTo(point(cx - radius * .34f, cy + radius * .34f).x, point(cx - radius * .34f, cy + radius * .34f).y)
                    lineTo(point(cx - radius, cy).x, point(cx - radius, cy).y)
                    lineTo(point(cx - radius * .34f, cy - radius * .34f).x, point(cx - radius * .34f, cy - radius * .34f).y)
                    close()
                }
                drawPath(star, color)
            }
            crystal(64f, 13f, 3.8f, p.onBrand.copy(alpha = .88f * sparkle))
            crystal(78f, 21f, 4.4f, p.brand.copy(alpha = .72f * sparkle))
            crystal(50f, 20f, 2.8f, p.brand.copy(alpha = .54f * sparkle))
            drawCircle(p.onBrand.copy(alpha = .80f * sparkle), 1.3f * scale, point(57f, 27f))
            drawCircle(p.onBrand.copy(alpha = .68f * sparkle), 1.05f * scale, point(73f, 17f))
            segment(p.amber.copy(alpha = .82f * sparkle), 15f, 43f, 15f, 55f, 1.8f)
            segment(p.amber.copy(alpha = .82f * sparkle), 9f, 49f, 21f, 49f, 1.8f)
        }

        // A tiny belly crystal works as a mark without adding text inside the character.
        val crystal = Path().apply {
            moveTo(point(64f, 103f).x, point(64f, 103f).y)
            lineTo(point(66.5f, 106f).x, point(66.5f, 106f).y)
            lineTo(point(64f, 109f).x, point(64f, 109f).y)
            lineTo(point(61.5f, 106f).x, point(61.5f, 106f).y)
            close()
        }
        drawPath(crystal, p.brand.copy(alpha = .34f))
    }
}

@Composable
fun DockBar(tab: PinchTab, onTab: (PinchTab) -> Unit, onLog: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPinchPalette.current
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp).shadow(
            elevation = 5.dp,
            shape = RoundedCornerShape(24.dp),
            clip = false,
            ambientColor = p.ink.copy(alpha = .05f),
            spotColor = p.ink.copy(alpha = .09f),
        ),
        color = p.dock,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.line),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            DockItem(Icons.Rounded.Home, "Today", tab == PinchTab.TODAY) { onTab(PinchTab.TODAY) }
            DockItem(Icons.Rounded.AutoGraph, "Trends", tab == PinchTab.TRENDS) { onTab(PinchTab.TRENDS) }
            val addInteraction = remember { MutableInteractionSource() }
            val addPressed by addInteraction.collectIsPressedAsState()
            val addScale by animateFloatAsState(if (addPressed) .90f else 1f, spring(stiffness = 700f, dampingRatio = .66f), label = "add press")
            IconButton(
                onClick = onLog,
                interactionSource = addInteraction,
                modifier = Modifier.size(54.dp).graphicsLayer { scaleX = addScale; scaleY = addScale }
                    .shadow(3.dp, CircleShape, ambientColor = p.brand.copy(alpha = .16f), spotColor = p.brand.copy(alpha = .18f))
                    .background(p.brand, CircleShape),
            ) { Icon(Icons.Rounded.Add, "Log a food", tint = p.onBrand, modifier = Modifier.size(28.dp)) }
            DockItem(Icons.Rounded.EmojiEvents, "Awards", tab == PinchTab.AWARDS) { onTab(PinchTab.AWARDS) }
            DockItem(Icons.Rounded.Settings, "Settings", tab == PinchTab.SETTINGS) { onTab(PinchTab.SETTINGS) }
        }
    }
}

@Composable
private fun RowScope.DockItem(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    val tint by animateColorAsState(if (active) p.brand else p.ink3, tween(220), label = "dock tint")
    val background by animateColorAsState(if (active) p.brandSoft else Color.Transparent, tween(240), label = "dock background")
    val scale by animateFloatAsState(if (active) 1f else .94f, spring(stiffness = 520f, dampingRatio = .78f), label = "dock item")
    Column(
        Modifier.weight(1f).graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(14.dp))
            .background(background).clickable(onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, color = tint, fontFamily = PinchBodyFont, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, fontSize = 9.5.sp)
    }
}

@Composable
fun SheetHeader(title: String, onClose: () -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 23.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose, modifier = Modifier.size(34.dp).background(p.chip, CircleShape)) {
            Icon(Icons.Rounded.Close, PinchLocalization.resolve("Close"), tint = p.ink2, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
fun ChoiceCard(selected: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val p = LocalPinchPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .985f else 1f, spring(stiffness = 650f, dampingRatio = .78f), label = "choice press")
    val background by animateColorAsState(if (selected) p.brandSoft else p.card, tween(220), label = "choice background")
    val border by animateColorAsState(if (selected) p.brand else p.line, tween(220), label = "choice border")
    Row(
        Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(16.dp)).background(background)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).border(1.5.dp, if (selected) p.brand else p.ink3, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(selected, enter = scaleIn(spring(stiffness = 520f, dampingRatio = .66f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
                Icon(Icons.Rounded.Check, null, tint = p.brand, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        content()
    }
}

@Composable
fun HorizontalChips(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
