package com.edsonivo.m633.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edsonivo.m633.R
import com.edsonivo.m633.core.DayRules
import com.edsonivo.m633.core.DayStatus
import com.edsonivo.m633.core.Message
import com.edsonivo.m633.core.SilenceChoice
import com.edsonivo.m633.core.Tree
import com.edsonivo.m633.ui.theme.LocalExtra
import kotlin.math.roundToInt
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val HOUR = DateTimeFormatter.ofPattern("HH:mm")

fun hourOf(ms: Long): String = HOUR.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

@Composable
fun Primary(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.widthIn(min = 240.dp).height(54.dp),
        shape = RoundedCornerShape(28.dp),
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun Secondary(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Spacer(Modifier.height(12.dp))
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.widthIn(min = 240.dp).height(54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
    ) { Text(text, fontSize = 17.sp) }
}

/** Lista de durações do Silenciar. Nenhuma opção passa da meia-noite local. */
@Composable
fun SilencePicker(
    lastCustom: Int?,
    maxMinutes: () -> Int,
    onPick: (minutes: Int, custom: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    val max = remember { maxMinutes() }
    val now = remember { System.currentTimeMillis() }
    var custom by remember { mutableStateOf(false) }
    val muted = LocalExtra.current.muted
    val ink = MaterialTheme.colorScheme.onBackground
    fun endsAt(m: Int) = hourOf(minOf(now + m * 60_000L, now + max * 60_000L))

    Text("Silenciar por", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = ink)
    Text("Até a meia-noite cabem ${DayRules.formatMinutes(max)}.", color = muted, fontSize = 14.sp)
    Spacer(Modifier.height(20.dp))
    if (!custom) {
        DayRules.silenceChoices(lastCustom, max).forEach { choice ->
            val label = when (choice.kind) {
                SilenceChoice.Kind.CUSTOM -> "Valor customizado"
                else -> "${DayRules.formatMinutes(choice.minutes!!)}, até ${endsAt(choice.minutes)}"
            }
            OutlinedButton(
                onClick = {
                    if (choice.kind == SilenceChoice.Kind.CUSTOM) custom = true
                    else onPick(choice.minutes!!, false)
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(50.dp),
                shape = RoundedCornerShape(25.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ink),
            ) { Text(label, fontSize = 16.sp, color = ink) }
        }
        TextButton(
            onClick = onCancel,
            modifier = Modifier.padding(top = 8.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = ink),
        ) { Text("Cancelar", color = ink) }
    } else {
        var hours by remember { mutableIntStateOf(0) }
        var minutes by remember { mutableIntStateOf(minOf(15, max)) }
        val total = hours * 60 + minutes
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Stepper("horas", hours, onMinus = { if (hours > 0) hours-- }, onPlus = { if ((hours + 1) * 60 <= max) { hours++; if (hours * 60 + minutes > max) minutes = max - hours * 60 } })
            Spacer(Modifier.width(24.dp))
            Stepper("min", minutes, onMinus = { if (minutes > 0) minutes-- }, onPlus = { if (minutes < 59 && total + 1 <= max) minutes++ })
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (total in 1..max) "Até ${endsAt(total)}" else "Escolha pelo menos 1 minuto",
            color = muted,
        )
        Spacer(Modifier.height(20.dp))
        Primary("Silenciar", enabled = total in 1..max) { onPick(total, true) }
        TextButton(
            onClick = { custom = false },
            modifier = Modifier.padding(top = 8.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = ink),
        ) { Text("Voltar", color = ink) }
    }
}

@Composable
private fun Stepper(label: String, value: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onPlus) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Mais $label", tint = ink)
        }
        Text("$value", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = ink)
        Text(label, color = LocalExtra.current.muted, fontSize = 13.sp)
        IconButton(onClick = onMinus) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Menos $label", tint = ink)
        }
    }
}

/** A árvore atual. Balança sempre, e o balanço não recomeça com toques. */
@Composable
fun TreeImage(streak: Int, shownStage: Int, size: Dp, modifier: Modifier = Modifier) {
    val growth = Tree.growthFor(streak)
    val sway = rememberInfiniteTransition(label = "sway")
    val angle by sway.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "angle",
    )
    AnimatedContent(
        targetState = shownStage,
        transitionSpec = {
            (fadeIn(tween(900, delayMillis = 500)) + scaleIn(tween(900, delayMillis = 500), initialScale = 0.15f))
                .togetherWith(fadeOut(tween(600)) + scaleOut(tween(600), targetScale = 0.1f))
        },
        label = "stage",
        modifier = modifier,
    ) { index ->
        val stage = Tree.STAGES[index]
        val grow = if (index == growth.stage.index) 0.8f + 0.2f * growth.amount else 1f
        Image(
            painter = painterResource(stage.image),
            contentDescription = stage.name,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = grow
                    scaleY = grow
                    rotationZ = angle
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                },
        )
    }
}

/** Prévia preta e parada da próxima fase. Só aparece no Progresso. */
@Composable
fun NextSilhouette(stageIndex: Int, size: Dp) {
    val stage = Tree.STAGES[stageIndex]
    val plate = if (LocalExtra.current.dark) Color(0xFFE7E1D6) else MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(plate),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(stage.image),
            contentDescription = "Próxima fase: ${stage.name}",
            colorFilter = ColorFilter.tint(Color.Black),
            modifier = Modifier.size(size * 0.82f),
        )
    }
}

private val SHEEP = 72.dp

/**
 * A ovelha solta na área do Início. `x` e `y` vão de 0 a 1:
 * 0 e 1 é o canto de baixo à esquerda. Um toque curto abre a mensagem; um arrasto muda o lugar.
 * O lugar muda na hora de desenhar, sem recompor, para o dedo não perder a ovelha.
 */
@Composable
fun SheepSpot(
    status: DayStatus,
    message: Message?,
    themeLabel: String,
    open: Boolean,
    x: Float,
    y: Float,
    onPlace: (Float, Float) -> Unit,
    onTap: () -> Unit,
    onCloseBubble: () -> Unit,
) {
    val px = remember { mutableFloatStateOf(x.coerceIn(0f, 1f)) }
    val py = remember { mutableFloatStateOf(y.coerceIn(0f, 1f)) }
    val dragging = remember { mutableStateOf(false) }
    val spanXState = remember { mutableFloatStateOf(1f) }
    val spanYState = remember { mutableFloatStateOf(1f) }
    val place = rememberUpdatedState(onPlace)
    val tap = rememberUpdatedState(onTap)
    LaunchedEffect(x, y) {
        if (!dragging.value) {
            px.floatValue = x.coerceIn(0f, 1f)
            py.floatValue = y.coerceIn(0f, 1f)
        }
    }
    val image = when (status) {
        DayStatus.DONE -> R.drawable.personagem_feliz
        DayStatus.SILENT -> R.drawable.personagem_desconfiado
        DayStatus.OPEN -> R.drawable.personagem_normal
    }
    var heldMessage by remember { mutableStateOf(message) }
    var heldLabel by remember { mutableStateOf(themeLabel) }
    if (open && message != null && (heldMessage != message || heldLabel != themeLabel)) {
        heldMessage = message
        heldLabel = themeLabel
    }
    var tailAtEnd by remember { mutableStateOf(x > 0.55f) }
    val float = rememberInfiniteTransition(label = "float")
    val dy by float.animateFloat(
        initialValue = 0f, targetValue = -7f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val localDensity = LocalDensity.current
        val insetX = with(localDensity) { 12.dp.toPx() }
        val insetY = with(localDensity) { 8.dp.toPx() }
        val sheepPx = with(localDensity) { SHEEP.toPx() }
        spanXState.floatValue = (with(localDensity) { maxWidth.toPx() } - sheepPx - insetX * 2).coerceAtLeast(1f)
        spanYState.floatValue = (with(localDensity) { maxHeight.toPx() } - sheepPx - insetY * 2).coerceAtLeast(1f)
        var bubbleW by remember { mutableIntStateOf(0) }
        var bubbleH by remember { mutableIntStateOf(0) }
        val vanish = TransformOrigin(if (tailAtEnd) 0.78f else 0.22f, 1f)
        Box(
            Modifier
                .offset {
                    val left = insetX + px.floatValue * spanXState.floatValue
                    val top = insetY + py.floatValue * spanYState.floatValue
                    val xOff = if (px.floatValue > 0.55f) left + sheepPx - bubbleW else left
                    IntOffset(xOff.roundToInt(), (top - bubbleH).roundToInt())
                }
                .onSizeChanged {
                    bubbleW = it.width
                    bubbleH = it.height
                },
        ) {
            AnimatedVisibility(
                visible = open && heldMessage != null,
                enter = fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                    scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.72f, transformOrigin = vanish),
                exit = fadeOut(tween(480, easing = FastOutSlowInEasing)) +
                    scaleOut(tween(480, easing = FastOutSlowInEasing), targetScale = 0.12f, transformOrigin = vanish),
            ) {
                heldMessage?.let { Bubble(it, heldLabel, tailAtEnd, onCloseBubble) }
            }
        }
        Box(
            Modifier
                .offset {
                    IntOffset(
                        (insetX + px.floatValue * spanXState.floatValue).roundToInt(),
                        (insetY + py.floatValue * spanYState.floatValue).roundToInt(),
                    )
                }
                .size(SHEEP)
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    fun moveBy(delta: Offset) {
                        px.floatValue = (px.floatValue + delta.x / spanXState.floatValue).coerceIn(0f, 1f)
                        py.floatValue = (py.floatValue + delta.y / spanYState.floatValue).coerceIn(0f, 1f)
                        val nextTail = px.floatValue > 0.55f
                        if (nextTail != tailAtEnd) tailAtEnd = nextTail
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var moved = false
                        var total = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                if (moved) {
                                    dragging.value = false
                                    place.value(px.floatValue, py.floatValue)
                                }
                                break
                            }
                            val delta = change.positionChange()
                            if (!change.pressed) {
                                if (moved) {
                                    if (delta != Offset.Zero) moveBy(delta)
                                    dragging.value = false
                                    place.value(px.floatValue, py.floatValue)
                                } else {
                                    tap.value()
                                }
                                break
                            }
                            if (delta == Offset.Zero) continue
                            total += delta.getDistance()
                            if (!moved && total > slop) {
                                moved = true
                                dragging.value = true
                            }
                            if (moved) {
                                change.consume()
                                moveBy(delta)
                            }
                        }
                    }
                },
        ) {
            Image(
                painter = painterResource(image),
                contentDescription = "Ovelha. Toque para ouvir uma mensagem. Arraste para mover.",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = if (dragging.value) 0f else dy * density },
            )
        }
    }
}

@Composable
private fun Bubble(message: Message, themeLabel: String, tailAtEnd: Boolean, onClose: () -> Unit) {
    val muted = LocalExtra.current.muted
    val plate = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        ),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(plate),
        ) {
            Column(Modifier.padding(start = 16.dp, end = 40.dp, top = 12.dp, bottom = 14.dp)) {
                Text(themeLabel.uppercase(), color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(6.dp))
                Text(message.text, fontSize = 15.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurface)
                message.verses.forEach { v ->
                    Spacer(Modifier.height(8.dp))
                    Text("“${v.text}”", fontSize = 13.sp, lineHeight = 18.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(v.ref, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = muted)
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).size(40.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            }
        }
        Box(
            Modifier
                .padding(start = if (tailAtEnd) 0.dp else 30.dp, end = if (tailAtEnd) 30.dp else 0.dp)
                .size(width = 16.dp, height = 10.dp)
                .graphicsLayer { rotationZ = 45f; translationY = -6.dp.toPx() }
                .background(plate),
        )
    }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, size: Int = 14, align: TextAlign = TextAlign.Center) {
    Text(text, modifier = modifier, color = LocalExtra.current.muted, fontSize = size.sp, textAlign = align, lineHeight = (size + 5).sp)
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, letterSpacing = 0.6.sp, modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp))
}
