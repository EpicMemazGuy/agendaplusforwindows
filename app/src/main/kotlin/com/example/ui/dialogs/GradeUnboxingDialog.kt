package com.example.ui.dialogs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import com.example.desktop.DesktopApp
import com.example.desktop.DesktopSnackbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppThemeStyle
import com.example.model.GradeItem
import com.example.model.GradeUnboxingMode
import com.example.model.capitalizeSubjectName
import com.example.ui.components.isNothingOs
import com.example.ui.components.nothingCardBorder
import com.example.ui.components.LocalSubjectCustomizationState
import com.example.ui.components.rememberAgendaHaptics
import com.example.ui.theme.LocalAxolaCustomTheme
import com.example.ui.theme.LocalDarkThemeActive
import com.example.ui.theme.LocalMetroAccent
import com.example.util.GradeExporter
import com.example.util.StoryAndScheduleExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GradeUnboxingDialog(
    grade: GradeItem,
    initialMode: GradeUnboxingMode,
    appThemeStyle: AppThemeStyle = AppThemeStyle.STANDARD,
    studentName: String = "",
    onChangeMode: (GradeUnboxingMode) -> Unit,
    onRevealComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberAgendaHaptics()
    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var isRevealed by remember(grade.id, activeMode) { mutableStateOf(false) }

    LaunchedEffect(isRevealed, grade.id) {
        if (isRevealed) {
            if (grade.score >= 8.0) {
                haptics.celebrationOrAlert()
            } else {
                haptics.confirm()
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (isRevealed) onRevealComplete()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = nothingCardBorder(isAlert = isRevealed),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("grade_unboxing_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cijfer Unboxing",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${grade.subjectName.capitalizeSubjectName()} • Weging ${grade.weight}x",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isRevealed) onRevealComplete()
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Sluiten")
                    }
                }

                // Mode selector chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(GradeUnboxingMode.entries) { mode ->
                        FilterChip(
                            selected = activeMode == mode,
                            onClick = {
                                haptics.tick()
                                activeMode = mode
                                onChangeMode(mode)
                                isRevealed = false
                            },
                            label = { Text(mode.labelDutch) },
                            modifier = Modifier.testTag("unboxing_mode_chip_${mode.name}")
                        )
                    }
                }

                // Minigame Canvas / Reveal Card
                AnimatedContent(
                    targetState = isRevealed,
                    label = "unboxing_reveal_state"
                ) { revealed ->
                    if (revealed) {
                        GradeRevealedCelebrationCard(
                            grade = grade,
                            appThemeStyle = appThemeStyle,
                            studentName = studentName,
                            onReplay = { isRevealed = false },
                            onDone = {
                                onRevealComplete()
                                onDismiss()
                            }
                        )
                    } else {
                        when (activeMode) {
                            GradeUnboxingMode.CASE_OPENING -> {
                                CaseOpeningMinigame(
                                    grade = grade,
                                    onRevealed = { isRevealed = true }
                                )
                            }
                            GradeUnboxingMode.TAP_IT_UP -> {
                                TapItUpMinigame(
                                    grade = grade,
                                    onRevealed = { isRevealed = true }
                                )
                            }
                            GradeUnboxingMode.PENALTIES -> {
                                PenaltiesMinigame(
                                    grade = grade,
                                    onRevealed = { isRevealed = true }
                                )
                            }
                            GradeUnboxingMode.ULTIMATE_GRADE -> {
                                UltimateGradeMinigame(
                                    grade = grade,
                                    onRevealed = { isRevealed = true }
                                )
                            }
                            GradeUnboxingMode.PLINKO_DROP -> {
                                PlinkoDropMinigame(
                                    grade = grade,
                                    onRevealed = { isRevealed = true }
                                )
                            }
                        }
                    }
                }

                if (!isRevealed) {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            isRevealed = true
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("unboxing_skip_button")
                    ) {
                        Text("Toon cijfer direct")
                    }
                }
            }
        }
    }
}

private fun gradeRarityColor(score: Double): Color = when {
    score >= 8.0 -> Color(0xFFFFB300) // Gold/Red tier
    score >= 5.5 -> Color(0xFF7C3AED) // Purple/Blue tier
    else -> Color(0xFF6B7280) // Grey tier
}

private fun gradeRaritySecondaryColor(score: Double): Color = when {
    score >= 8.0 -> Color(0xFFD71920)
    score >= 5.5 -> Color(0xFF2563EB)
    else -> Color(0xFF4B5563)
}

private fun gradeRarityLabel(score: Double): String = when {
    score >= 8.5 -> "LEGENDARISCH"
    score >= 8.0 -> "GOUD"
    score >= 6.8 -> "ZELDZAAM"
    score >= 5.5 -> "VOLDOENDE"
    else -> "ONVOLDOENDE"
}

@Composable
private fun GradeRevealedCelebrationCard(
    grade: GradeItem,
    appThemeStyle: AppThemeStyle,
    studentName: String,
    onReplay: () -> Unit,
    onDone: () -> Unit
) {
    val context = DesktopApp.context
    val haptics = rememberAgendaHaptics()
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    val isDarkMode = LocalDarkThemeActive.current
    val dynamicPrimary = MaterialTheme.colorScheme.primary
    val primaryRarity = gradeRarityColor(grade.score)
    val secondaryRarity = gradeRaritySecondaryColor(grade.score)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = nothingCardBorder(isAlert = grade.score >= 8.0),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unboxing_revealed_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            primaryRarity.copy(alpha = 0.22f),
                            secondaryRarity.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = primaryRarity
            ) {
                Text(
                    text = gradeRarityLabel(grade.score),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Text(
                text = String.format(Locale.US, "%.1f", grade.score),
                fontSize = 64.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (grade.isPassing) primaryRarity else MaterialTheme.colorScheme.error
            )

            Text(
                text = grade.subjectName.capitalizeSubjectName(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "${grade.description} • Weging ${grade.weight}x • ${grade.date}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            val customizationState = LocalSubjectCustomizationState.current
            val metroAccent = LocalMetroAccent.current
            val axolaCustomTheme = LocalAxolaCustomTheme.current

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val primaryArgb = com.example.desktop.graphics.Color.argb(
                            (dynamicPrimary.alpha * 255).toInt(),
                            (dynamicPrimary.red * 255).toInt(),
                            (dynamicPrimary.green * 255).toInt(),
                            (dynamicPrimary.blue * 255).toInt()
                        )
                        scope.launch {
                            isSaving = true
                            val result = withContext(Dispatchers.IO) {
                                val file = StoryAndScheduleExporter.renderGradeStoryPng(
                                    context = context,
                                    grade = grade,
                                    subjectAverage = null,
                                    overallAverage = null,
                                    studentName = studentName,
                                    customizationState = customizationState,
                                    themeStyle = appThemeStyle,
                                    axolaTheme = axolaCustomTheme,
                                    metroAccent = metroAccent,
                                    isDarkMode = isDarkMode,
                                    dynamicPrimaryArgb = primaryArgb
                                )
                                GradeExporter.saveFileWithDialog(
                                    file = file,
                                    dialogTitle = "Story downloaden",
                                    defaultName = "AgendaPlus_Cijfer_Story.png"
                                )
                            }
                            isSaving = false
                            when (result) {
                                true -> DesktopSnackbar.show("Story opgeslagen")
                                false -> DesktopSnackbar.show("Opslaan van story mislukt")
                                null -> Unit
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("unboxing_download_story_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Story downloaden", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = {
                        val primaryArgb = com.example.desktop.graphics.Color.argb(
                            (dynamicPrimary.alpha * 255).toInt(),
                            (dynamicPrimary.red * 255).toInt(),
                            (dynamicPrimary.green * 255).toInt(),
                            (dynamicPrimary.blue * 255).toInt()
                        )
                        scope.launch {
                            isSaving = true
                            val result = withContext(Dispatchers.IO) {
                                val file = GradeExporter.renderSingleGradeUnboxingCardPng(
                                    context = context,
                                    grade = grade,
                                    studentName = studentName,
                                    appThemeStyle = appThemeStyle,
                                    isDarkMode = isDarkMode,
                                    dynamicPrimaryArgb = primaryArgb
                                )
                                GradeExporter.saveFileWithDialog(
                                    file = file,
                                    dialogTitle = "Cijferkaart downloaden",
                                    defaultName = "AgendaPlus_Cijferkaart.png"
                                )
                            }
                            isSaving = false
                            when (result) {
                                true -> DesktopSnackbar.show("Cijferkaart opgeslagen")
                                false -> DesktopSnackbar.show("Opslaan van cijferkaart mislukt")
                                null -> Unit
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("unboxing_download_card_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kaart downloaden", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReplay,
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Opnieuw")
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        onDone()
                    },
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("unboxing_done_button")
                ) {
                    Text("Opslaan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CaseOpeningMinigame(
    grade: GradeItem,
    onRevealed: () -> Unit
) {
    val winnerIndex = 28
    val tiles = remember(grade.id) {
        val decoys = listOf(4.2, 5.1, 5.8, 6.4, 7.1, 7.6, 8.3, 9.2, 4.8, 6.9, 8.7, 5.5)
        List(36) { idx ->
            if (idx == winnerIndex) grade.score else decoys[(idx * 7 + grade.id.hashCode().let { abs(it) }) % decoys.size]
        }
    }

    val scrollIndex = remember(grade.id) { Animatable(0f) }
    var isSpinning by remember(grade.id) { mutableStateOf(true) }

    LaunchedEffect(grade.id) {
        isSpinning = true
        scrollIndex.snapTo(0f)
        scrollIndex.animateTo(
            targetValue = winnerIndex.toFloat(),
            animationSpec = tween(
                durationMillis = 3600,
                easing = CubicBezierEasing(0.10f, 0.88f, 0.18f, 1.0f)
            )
        )
        isSpinning = false
        delay(450)
        onRevealed()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minigame_case_opening"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isSpinning) "Case wordt geopend..." else "Geland op jouw cijfer!",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0E0E12))
        ) {
            val currentOffset = scrollIndex.value
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val cardW = 112.dp.toPx()
                val gap = 10.dp.toPx()
                val step = cardW + gap
                val cardH = 98.dp.toPx()
                val topY = (size.height - cardH) / 2f

                tiles.forEachIndexed { idx, value ->
                    val x = centerX + (idx - currentOffset) * step - cardW / 2f
                    if (x + cardW >= -20f && x <= size.width + 20f) {
                        val rarity = gradeRarityColor(value)
                        val rarityBottom = gradeRaritySecondaryColor(value)
                        drawRoundRect(
                            color = Color(0xFF1D1D24),
                            topLeft = Offset(x, topY),
                            size = Size(cardW, cardH),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(rarity, rarityBottom)),
                            topLeft = Offset(x, topY + cardH - 12.dp.toPx()),
                            size = Size(cardW, 12.dp.toPx()),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        drawRoundRect(
                            color = rarity.copy(alpha = 0.6f),
                            topLeft = Offset(x, topY),
                            size = Size(cardW, cardH),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Center selector needle
                drawLine(
                    color = Color(0xFFD71920),
                    start = Offset(centerX, 6.dp.toPx()),
                    end = Offset(centerX, size.height - 6.dp.toPx()),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Overlay floating text for visible cards around center
            val centerCard = currentOffset.toInt().coerceIn(0, tiles.lastIndex)
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(centerCard - 1, centerCard, centerCard + 1).forEach { idx ->
                    val score = tiles.getOrNull(idx)
                    Text(
                        text = score?.let { String.format(Locale.US, "%.1f", it) } ?: "",
                        fontSize = if (idx == centerCard) 26.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (idx == centerCard) Color.White else Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TapItUpMinigame(
    grade: GradeItem,
    onRevealed: () -> Unit
) {
    var taps by remember(grade.id) { mutableIntStateOf(0) }
    val haptics = rememberAgendaHaptics()
    val targetTaps = 10
    val progress = (taps.toFloat() / targetTaps).coerceIn(0f, 1f)
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(taps) {
        if (taps >= targetTaps) {
            delay(250)
            onRevealed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minigame_tap_it_up"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Tik zo snel mogelijk om het cijfer open te breken!",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size((158 * scale.value).dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(enabled = taps < targetTaps) {
                    haptics.tick()
                    taps++
                    scope.launch {
                        scale.snapTo(1.12f)
                        scale.animateTo(1f, tween(140))
                    }
                }
                .testTag("tap_it_up_target")
        ) {
            CircularProgressIndicator(
                progress = { progress },
                strokeWidth = 10.dp,
                color = if (progress > 0.7f) Color(0xFFD71920) else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxSize()
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (taps >= targetTaps) Icons.Default.LockOpen else Icons.Default.TouchApp,
                    contentDescription = "Tik om te openen",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Text(
            text = "$taps / $targetTaps tikken",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PenaltiesMinigame(
    grade: GradeItem,
    onRevealed: () -> Unit
) {
    var chosenCorner by remember(grade.id) { mutableStateOf<Int?>(null) } // 0=Links, 1=Midden, 2=Rechts
    var keeperCorner by remember(grade.id) { mutableIntStateOf(1) }
    var attemptCount by remember(grade.id) { mutableIntStateOf(0) }
    var statusText by remember(grade.id) { mutableStateOf("Kies een hoek en schiet!") }
    val haptics = rememberAgendaHaptics()
    val ballProgress = remember(grade.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun takeShot(corner: Int) {
        if (ballProgress.isRunning) return
        haptics.tick()
        attemptCount++
        chosenCorner = corner
        // Keeper can save shot 1 occasionally for suspense, never blocks shot 2+
        keeperCorner = if (attemptCount == 1 && Random.nextBoolean()) {
            corner
        } else {
            listOf(0, 1, 2).first { it != corner }
        }
        scope.launch {
            ballProgress.snapTo(0f)
            ballProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            if (chosenCorner != keeperCorner) {
                statusText = "GOAL! Scoren = Cijfer onthuld!"
                delay(450)
                onRevealed()
            } else {
                statusText = "Keeper redt 'm! Schiet nog een keer!"
                delay(450)
                ballProgress.snapTo(0f)
                chosenCorner = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minigame_penalties"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF14532D))
        ) {
            val t = ballProgress.value
            val targetCorner = chosenCorner ?: 1
            Canvas(modifier = Modifier.fillMaxSize()) {
                val goalLeft = size.width * 0.14f
                val goalRight = size.width * 0.86f
                val goalTop = size.height * 0.14f
                val goalBottom = size.height * 0.54f

                // Goal frame
                drawRect(
                    color = Color.White.copy(alpha = 0.15f),
                    topLeft = Offset(goalLeft, goalTop),
                    size = Size(goalRight - goalLeft, goalBottom - goalTop)
                )
                drawLine(Color.White, Offset(goalLeft, goalBottom), Offset(goalLeft, goalTop), strokeWidth = 6f)
                drawLine(Color.White, Offset(goalLeft, goalTop), Offset(goalRight, goalTop), strokeWidth = 6f)
                drawLine(Color.White, Offset(goalRight, goalTop), Offset(goalRight, goalBottom), strokeWidth = 6f)

                // Scoreboard in goal
                val targetPositions = listOf(
                    size.width * 0.25f,
                    size.width * 0.50f,
                    size.width * 0.75f
                )

                // Keeper
                val keeperBaseX = size.width * 0.5f
                val keeperTargetX = targetPositions[keeperCorner]
                val keeperX = keeperBaseX + (keeperTargetX - keeperBaseX) * t
                val keeperY = goalBottom - 16.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(keeperX - 18.dp.toPx(), keeperY - 26.dp.toPx()),
                    size = Size(36.dp.toPx(), 42.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )

                // Ball
                val ballStartX = size.width * 0.5f
                val ballStartY = size.height * 0.84f
                val ballEndX = targetPositions[targetCorner]
                val ballEndY = goalTop + (goalBottom - goalTop) * 0.55f
                val bx = ballStartX + (ballEndX - ballStartX) * t
                val by = ballStartY + (ballEndY - ballStartY) * t
                val radius = (13f - 4f * t).dp.toPx()

                drawCircle(color = Color.White, radius = radius, center = Offset(bx, by))
                drawCircle(
                    color = Color.Black,
                    radius = radius,
                    center = Offset(bx, by),
                    style = Stroke(width = 2f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Links", 1 to "Midden", 2 to "Rechts").forEach { (corner, label) ->
                Button(
                    onClick = { takeShot(corner) },
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("penalty_shoot_$corner")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }
    }
}

private enum class UltimateGradeStage { PACK, FLASH, TUNNEL, REVEAL }

@Composable
private fun UltimateGradeMinigame(
    grade: GradeItem,
    onRevealed: () -> Unit
) {
    var stage by remember(grade.id) { mutableStateOf(UltimateGradeStage.PACK) }
    val flashProgress = remember(grade.id) { Animatable(0f) }
    val tunnelProgress = remember(grade.id) { Animatable(0f) }
    val revealNumber = remember(grade.id) { Animatable(0f) }
    val revealScale = remember(grade.id) { Animatable(0.78f) }
    val revealAppear = remember(grade.id) { Animatable(0f) }
    val haptics = rememberAgendaHaptics()

    val rarity = gradeRarityColor(grade.score)
    val secondary = gradeRaritySecondaryColor(grade.score)
    val subjectUpper = grade.subjectName.uppercase()
    val weightText = if (abs(grade.weight - grade.weight.toInt()) < 0.001) {
        grade.weight.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", grade.weight)
    }
    val descUpper = grade.description.trim().uppercase()
    val rarityLabel = gradeRarityLabel(grade.score)

    val infinite = rememberInfiniteTransition(label = "ultimate_pack_idle")
    val packBob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ultimate_pack_bob"
    )
    val packShine by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "ultimate_pack_shine"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ultimate_pack_glow"
    )

    LaunchedEffect(stage) {
        when (stage) {
            UltimateGradeStage.PACK -> Unit
            UltimateGradeStage.FLASH -> {
                haptics.tick()
                flashProgress.snapTo(0f)
                flashProgress.animateTo(1f, tween(760, easing = CubicBezierEasing(0.25f, 0.75f, 0.35f, 1f)))
                stage = UltimateGradeStage.TUNNEL
            }
            UltimateGradeStage.TUNNEL -> {
                haptics.celebrationOrAlert()
                tunnelProgress.snapTo(0f)
                tunnelProgress.animateTo(1f, tween(3600, easing = CubicBezierEasing(0.28f, 0.10f, 0.24f, 1f)))
                stage = UltimateGradeStage.REVEAL
            }
            UltimateGradeStage.REVEAL -> {
                haptics.confirm()
                val startScore = (grade.score - 2.2).coerceAtLeast(1.0).toFloat()
                revealNumber.snapTo(startScore)
                revealScale.snapTo(0.78f)
                revealAppear.snapTo(0f)
                val popJob = launch {
                    revealScale.animateTo(1.05f, tween(280, easing = FastOutSlowInEasing))
                    revealScale.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 280f))
                }
                val appearJob = launch {
                    revealAppear.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                }
                revealNumber.animateTo(
                    targetValue = grade.score.toFloat(),
                    animationSpec = tween(1550, easing = CubicBezierEasing(0.12f, 0.72f, 0.22f, 1f))
                )
                popJob.join()
                appearJob.join()
                delay(1000)
                onRevealed()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF050912))
            .testTag("minigame_ultimate_grade")
    ) {
        when (stage) {
            UltimateGradeStage.PACK -> {
                UltimatePackStage(
                    subjectUpper = subjectUpper,
                    weightText = weightText,
                    rarity = rarity,
                    packBob = packBob,
                    packShine = packShine,
                    glowPulse = glowPulse,
                    onOpen = {
                        haptics.tick()
                        stage = UltimateGradeStage.FLASH
                    }
                )
            }
            UltimateGradeStage.FLASH -> {
                UltimateFlashStage(
                    rarity = rarity,
                    progress = flashProgress.value,
                    packShine = packShine,
                    glowPulse = glowPulse
                )
            }
            UltimateGradeStage.TUNNEL -> {
                UltimateTunnelStage(
                    subjectUpper = subjectUpper,
                    weightText = weightText,
                    descUpper = descUpper,
                    rarityLabel = rarityLabel,
                    rarity = rarity,
                    secondary = secondary,
                    progress = tunnelProgress.value
                )
            }
            UltimateGradeStage.REVEAL -> {
                UltimateRevealStage(
                    subjectUpper = subjectUpper,
                    weightText = weightText,
                    descUpper = descUpper,
                    rarityLabel = rarityLabel,
                    rarity = rarity,
                    secondary = secondary,
                    number = revealNumber.value,
                    scale = revealScale.value,
                    appear = revealAppear.value
                )
            }
        }
    }
}

@Composable
private fun UltimatePackStage(
    subjectUpper: String,
    weightText: String,
    rarity: Color,
    packBob: Float,
    packShine: Float,
    glowPulse: Float,
    onOpen: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onOpen)
            .testTag("ultimate_open_pack"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawUltimatePackBackdrop(rarity, glowPulse)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "AGENDA+ ULTIMATE GRADE",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.62f)
            )
            Box(
                modifier = Modifier.graphicsLayer {
                    translationY = packBob
                    val s = 0.96f + 0.04f * glowPulse
                    scaleX = s
                    scaleY = s
                },
                contentAlignment = Alignment.Center
            ) {
                UltimatePackArt(
                    packShine = packShine,
                    modifier = Modifier.size(width = 176.dp, height = 250.dp)
                )
                Column(
                    modifier = Modifier.width(128.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CIJFERPAK",
                        fontSize = 9.sp,
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB9DCFF)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "A+",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        style = TextStyle(shadow = Shadow(color = Color(0xFF06275C).copy(alpha = 0.5f), blurRadius = 12f))
                    )
                    Text(
                        text = "LEERLING",
                        fontSize = 13.sp,
                        letterSpacing = 2.6.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "ULTIMATE GRADE",
                        fontSize = 8.sp,
                        letterSpacing = 1.7.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB9DCFF).copy(alpha = 0.85f)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "KLIK OM HET PAK TE OPENEN",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$subjectUpper • Weging ${weightText}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UltimatePackArt(
    packShine: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawUltimatePack(packShine)
    }
}

@Composable
private fun UltimateFlashStage(
    rarity: Color,
    progress: Float,
    packShine: Float,
    glowPulse: Float
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawUltimatePackBackdrop(rarity, glowPulse)
            val c = Offset(size.width / 2f, size.height * 0.5f)
            val maxLen = size.maxDimension * (0.2f + 0.75f * progress)
            for (i in 0 until 12) {
                val angle = (i / 12f) * (2f * PI.toFloat())
                val end = c + Offset(cos(angle) * maxLen, sin(angle) * maxLen)
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF9FD4FF).copy(alpha = 0.55f * progress),
                            Color.Transparent
                        ),
                        start = c,
                        end = end
                    ),
                    start = c,
                    end = end,
                    strokeWidth = 5.dp.toPx() * (1f + progress)
                )
            }
            val flareRadius = size.maxDimension * (0.16f + 0.55f * progress)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.8f * progress),
                        Color(0xFF62B8FF).copy(alpha = 0.35f * progress),
                        Color.Transparent
                    ),
                    center = c,
                    radius = flareRadius
                ),
                radius = flareRadius,
                center = c
            )
        }
        Box(
            modifier = Modifier.graphicsLayer {
                val s = 1f + 2.5f * progress * progress
                scaleX = s
                scaleY = s
                alpha = 1f - 0.25f * progress
                translationY = -progress * 14f
            },
            contentAlignment = Alignment.Center
        ) {
            UltimatePackArt(
                packShine = packShine,
                modifier = Modifier.size(width = 176.dp, height = 250.dp)
            )
            Column(
                modifier = Modifier.width(128.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("CIJFERPAK", fontSize = 9.sp, letterSpacing = 2.4.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB9DCFF))
                Spacer(modifier = Modifier.height(10.dp))
                Text("A+", fontSize = 48.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("LEERLING", fontSize = 13.sp, letterSpacing = 2.6.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(30.dp))
                Text("ULTIMATE GRADE", fontSize = 8.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF7FAFF).copy(alpha = 0.85f))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = (progress * progress).coerceIn(0f, 1f)))
        )
    }
}

@Composable
private fun UltimateTunnelStage(
    subjectUpper: String,
    weightText: String,
    descUpper: String,
    rarityLabel: String,
    rarity: Color,
    secondary: Color,
    progress: Float
) {
    val subjectFontSize = when {
        subjectUpper.length <= 9 -> 100.sp
        subjectUpper.length <= 16 -> 86.sp
        subjectUpper.length <= 24 -> 58.sp
        else -> 42.sp
    }
    val outlineWidth = with(androidx.compose.ui.platform.LocalDensity.current) { 2.2.dp.toPx() }
    val lineHeight = subjectFontSize * 0.9f
    val fillStyle = TextStyle(
        fontSize = subjectFontSize,
        fontWeight = FontWeight.Black,
        letterSpacing = 2.sp,
        lineHeight = lineHeight,
        color = Color.White.copy(alpha = 0.10f)
    )
    val outlineStyle = TextStyle(
        fontSize = subjectFontSize,
        fontWeight = FontWeight.Black,
        letterSpacing = 2.sp,
        lineHeight = lineHeight,
        drawStyle = Stroke(width = outlineWidth)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        val p = progress
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawUltimateTunnel(p, rarity, secondary)
        }
        val textAlpha = ((p - 0.05f) / 0.10f).coerceIn(0f, 1f)
        val zoom = 0.88f + 0.16f * p
        val glitch = (((p - 0.54f) / 0.07f).coerceIn(0f, 1f) * (1f - ((p - 0.72f) / 0.08f).coerceIn(0f, 1f)))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp, horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = rarity.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, rarity.copy(alpha = 0.55f))
            ) {
                Text(
                    text = rarityLabel,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = rarity,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    alpha = textAlpha
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "WEGING ${weightText}X",
                    fontSize = 22.sp,
                    letterSpacing = 3.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFEAF3FF).copy(alpha = 0.94f),
                    style = TextStyle(shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 12f))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = subjectUpper,
                        style = fillStyle,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    if (glitch > 0.01f) {
                        Text(
                            text = subjectUpper,
                            style = outlineStyle,
                            color = Color(0xFF45D7FF).copy(alpha = 0.38f * glitch),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.graphicsLayer { translationX = -4.dp.toPx() * glitch }
                        )
                        Text(
                            text = subjectUpper,
                            style = outlineStyle,
                            color = Color(0xFFFF5577).copy(alpha = 0.32f * glitch),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.graphicsLayer { translationX = 4.dp.toPx() * glitch }
                        )
                    }
                    Text(
                        text = subjectUpper,
                        style = outlineStyle,
                        color = Color.White.copy(alpha = 0.94f),
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (descUpper.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFC107).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFFFC107).copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = descUpper,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.8.sp,
                            color = Color(0xFFFFD54F),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UltimateRevealStage(
    subjectUpper: String,
    weightText: String,
    descUpper: String,
    rarityLabel: String,
    rarity: Color,
    secondary: Color,
    number: Float,
    scale: Float,
    appear: Float
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.47f)
            drawRect(Color(0xFF050608))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        rarity.copy(alpha = 0.22f * appear),
                        secondary.copy(alpha = 0.09f * appear),
                        Color.Transparent
                    ),
                    center = c,
                    radius = size.minDimension * 0.66f
                ),
                radius = size.minDimension * 0.66f,
                center = c
            )
            for (i in 0 until 3) {
                val ringP = ((appear * 1.3f + i * 0.27f) % 1f)
                drawCircle(
                    color = rarity.copy(alpha = (0.18f * (1f - ringP)).coerceIn(0f, 1f)),
                    radius = size.minDimension * (0.12f + ringP * 0.45f),
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            val rnd = Random(9001)
            for (i in 0 until 56) {
                val angle = rnd.nextFloat() * 2f * PI.toFloat()
                val radius = (0.18f + rnd.nextFloat() * 0.5f) * size.minDimension * (0.86f + 0.14f * appear)
                val alpha = ((0.25f + 0.55f * appear) * (0.35f + rnd.nextFloat() * 0.65f)).coerceIn(0f, 0.88f)
                val col = if (i % 5 == 0) rarity else Color.White
                drawCircle(
                    color = col.copy(alpha = alpha),
                    radius = (0.7f + rnd.nextFloat() * 1.7f).dp.toPx(),
                    center = c + Offset(cos(angle) * radius, sin(angle) * radius * 0.7f)
                )
            }
            val lineStart = Offset(size.width * 0.14f, c.y)
            val lineEnd = Offset(size.width * 0.86f, c.y)
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.32f * appear),
                        rarity.copy(alpha = 0.26f * appear),
                        Color.Transparent
                    ),
                    startX = lineStart.x,
                    endX = lineEnd.x
                ),
                start = lineStart,
                end = lineEnd,
                strokeWidth = 1.5.dp.toPx()
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "JOUW CIJFER",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 4.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.58f * appear)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = appear
                }
            ) {
                val numberText = String.format(Locale.US, "%.1f", number)
                Text(
                    text = numberText,
                    fontSize = 118.sp,
                    fontWeight = FontWeight.Black,
                    color = rarity.copy(alpha = 0.28f),
                    style = TextStyle(shadow = Shadow(color = rarity.copy(alpha = 0.9f), blurRadius = 46f))
                )
                Text(
                    text = numberText,
                    fontSize = 118.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFF7FAFF),
                    style = TextStyle(shadow = Shadow(color = rarity.copy(alpha = 0.85f), blurRadius = 30f))
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subjectUpper,
                fontSize = 23.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.86f * appear),
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 27.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = rarity.copy(alpha = 0.14f * appear),
                border = BorderStroke(1.dp, rarity.copy(alpha = 0.5f * appear))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = rarityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = rarity.copy(alpha = appear)
                    )
                    Text("•", color = Color.White.copy(alpha = 0.35f * appear))
                    Text(
                        text = "WEGING ${weightText}X",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        color = Color.White.copy(alpha = 0.82f * appear)
                    )
                    if (descUpper.isNotBlank()) {
                        Text("•", color = Color.White.copy(alpha = 0.35f * appear))
                        Text(
                            text = descUpper,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            color = Color(0xFFFFD54F).copy(alpha = appear),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (appear < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = ((1f - appear).coerceIn(0f, 1f)) * 0.95f))
            )
        }
    }
}

private fun DrawScope.drawUltimatePackBackdrop(rarity: Color, pulse: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF061021), Color(0xFF081A36), Color(0xFF030811))
        )
    )
    val c = Offset(size.width * 0.5f, size.height * 0.48f)
    drawRect(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFF1C5AA6).copy(alpha = 0.55f * pulse),
                Color(0xFF0B2447).copy(alpha = 0.30f),
                Color.Transparent
            ),
            center = c,
            radius = size.maxDimension * 0.55f
        )
    )
    val arc = Path().apply {
        moveTo(0f, size.height * 0.94f)
        quadraticBezierTo(size.width * 0.5f, size.height * 1.04f, size.width, size.height * 0.92f)
    }
    drawPath(arc, color = Color(0xFF46AAFF).copy(alpha = 0.36f), style = Stroke(width = 2.dp.toPx()))
    val arc2 = Path().apply {
        moveTo(0f, size.height * 0.975f)
        quadraticBezierTo(size.width * 0.5f, size.height * 1.07f, size.width, size.height * 0.955f)
    }
    drawPath(arc2, color = Color(0xFF2D7BD6).copy(alpha = 0.25f), style = Stroke(width = 1.5.dp.toPx()))
    val rnd = Random(77)
    for (i in 0 until 36) {
        val x = rnd.nextFloat() * size.width
        val y = rnd.nextFloat() * size.height * 0.9f
        val alpha = (0.12f + rnd.nextFloat() * 0.35f) * pulse
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = (0.6f + rnd.nextFloat() * 1.7f).dp.toPx(),
            center = Offset(x, y)
        )
    }
    drawOval(
        brush = Brush.radialGradient(
            listOf(rarity.copy(alpha = 0.20f * pulse), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.88f),
            radius = size.width * 0.35f
        ),
        topLeft = Offset(size.width * 0.25f, size.height * 0.80f),
        size = Size(size.width * 0.5f, size.height * 0.18f)
    )
}

private fun DrawScope.drawUltimatePack(packShine: Float) {
    val w = size.width
    val h = size.height
    val left = w * 0.10f
    val right = w * 0.90f
    val top = h * 0.055f
    val bottom = h * 0.945f
    val sealH = h * 0.062f
    val corner = CornerRadius(12.dp.toPx(), 12.dp.toPx())

    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFF4AAEFF).copy(alpha = 0.38f),
                Color(0xFF1466D8).copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = w * 0.78f
        ),
        radius = w * 0.78f,
        center = center
    )

    val bodyPath = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(left, top, right, bottom), corner))
    }
    drawPath(
        path = bodyPath,
        brush = Brush.linearGradient(
            listOf(Color(0xFF5CC0FF), Color(0xFF1374E8), Color(0xFF0A4DB3), Color(0xFF07358A)),
            start = Offset(left, top),
            end = Offset(right, bottom)
        )
    )

    drawRect(color = Color(0xFF032B66).copy(alpha = 0.34f), topLeft = Offset(left, top), size = Size(w * 0.055f, bottom - top))
    drawRect(color = Color(0xFF032B66).copy(alpha = 0.28f), topLeft = Offset(right - w * 0.055f, top), size = Size(w * 0.055f, bottom - top))

    val leftPanel = Path().apply {
        moveTo(left + w * 0.055f, top)
        lineTo(left + w * 0.20f, top)
        lineTo(left + w * 0.11f, bottom)
        lineTo(left + w * 0.055f, bottom)
        close()
    }
    drawPath(leftPanel, color = Color.White.copy(alpha = 0.10f))
    val rightPanel = Path().apply {
        moveTo(right - w * 0.055f, top)
        lineTo(right - w * 0.18f, top)
        lineTo(right - w * 0.10f, bottom)
        lineTo(right - w * 0.055f, bottom)
        close()
    }
    drawPath(rightPanel, color = Color(0xFF001E4D).copy(alpha = 0.22f))

    val sealBrush = Brush.verticalGradient(listOf(Color(0xFF8ED5FF), Color(0xFF1D7DE8), Color(0xFF0A52BE)))
    drawRoundRect(brush = sealBrush, topLeft = Offset(left - w * 0.015f, top), size = Size(right - left + w * 0.03f, sealH), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
    drawRoundRect(brush = sealBrush, topLeft = Offset(left - w * 0.015f, bottom - sealH), size = Size(right - left + w * 0.03f, sealH), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
    val crimpCount = 18
    for (i in 0..crimpCount) {
        val x = left - w * 0.01f + (right - left + w * 0.02f) * (i / crimpCount.toFloat())
        drawLine(Color(0xFF06367F).copy(alpha = 0.42f), Offset(x, top + 2.dp.toPx()), Offset(x, top + sealH - 2.dp.toPx()), strokeWidth = 1.dp.toPx())
        drawLine(Color(0xFF06367F).copy(alpha = 0.42f), Offset(x, bottom - sealH + 2.dp.toPx()), Offset(x, bottom - 2.dp.toPx()), strokeWidth = 1.dp.toPx())
    }

    drawRoundRect(
        color = Color.White.copy(alpha = 0.20f),
        topLeft = Offset(left + w * 0.10f, top + sealH + h * 0.035f),
        size = Size((right - left) - w * 0.20f, (bottom - top) - sealH * 2f - h * 0.07f),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx())
    )
    val ringCenter = Offset(center.x, top + h * 0.70f)
    drawCircle(Color.White.copy(alpha = 0.22f), radius = w * 0.16f, center = ringCenter, style = Stroke(width = 1.4.dp.toPx()))
    drawCircle(Color.White.copy(alpha = 0.20f), radius = w * 0.025f, center = ringCenter)

    clipPath(bodyPath) {
        val bandWidth = w * 0.24f
        val bandX = left - w * 0.45f + (w * 1.9f) * packShine
        val band = Path().apply {
            moveTo(bandX, top)
            lineTo(bandX + bandWidth, top)
            lineTo(bandX + bandWidth - h * 0.20f, bottom)
            lineTo(bandX - h * 0.20f, bottom)
            close()
        }
        drawPath(
            path = band,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent),
                startX = bandX - h * 0.2f,
                endX = bandX + bandWidth
            )
        )
    }

    drawPath(bodyPath, color = Color.White.copy(alpha = 0.38f), style = Stroke(width = 1.5.dp.toPx()))
}

private fun DrawScope.drawUltimateTunnel(p: Float, rarity: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h * 0.5f)
    val maxR = hypot(w, h) * 0.55f

    drawRect(
        brush = Brush.radialGradient(
            listOf(Color(0xFF343842).copy(alpha = 0.95f), Color(0xFF16181E), Color(0xFF06070A)),
            center = c,
            radius = size.maxDimension * 0.85f
        )
    )

    val corners = listOf(Offset(0f, 0f), Offset(w, 0f), Offset(0f, h), Offset(w, h))
    for ((idx, corner) in corners.withIndex()) {
        val dir = corner - c
        val start = c + dir * 0.02f
        val end = c + dir * (0.85f + 0.3f * p)
        val beamColor = if (idx >= 2) Color.White else Color(0xFFE6EEF8)
        drawLine(
            brush = Brush.linearGradient(
                listOf(
                    beamColor.copy(alpha = 0.0f),
                    beamColor.copy(alpha = 0.14f + 0.26f * p),
                    beamColor.copy(alpha = 0.42f)
                ),
                start = c,
                end = end
            ),
            start = start,
            end = end,
            strokeWidth = (w * 0.045f) * (0.55f + p * 0.9f),
            cap = StrokeCap.Butt
        )
    }

    val ringCount = 7
    for (i in 0 until ringCount) {
        val phase = ((i + p * 2.4f) % ringCount) / ringCount
        val radius = maxR * (0.08f + phase * 0.92f) * (0.9f + p * 0.15f)
        val alpha = (0.32f * (1f - phase)).coerceIn(0f, 0.4f) * (0.7f + 0.3f * p)
        val path = Path()
        for (k in 0 until 4) {
            val angle = PI.toFloat() / 4f + k * PI.toFloat() / 2f
            val pt = Offset(c.x + cos(angle) * radius, c.y + sin(angle) * radius)
            if (k == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(
            path = path,
            color = Color.White.copy(alpha = alpha),
            style = Stroke(width = (1.2f + 3.2f * phase).dp.toPx())
        )
    }

    drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, c.y), Offset(w, c.y), strokeWidth = 1.dp.toPx())
    drawLine(Color.White.copy(alpha = 0.18f), Offset(c.x, 0f), Offset(c.x, h), strokeWidth = 1.dp.toPx())

    val flare = (0.55f + 0.45f * p) * (0.85f + 0.15f * sin(p * 46f))
    val flareRadius = size.minDimension * (0.24f + 0.3f * p)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                rarity.copy(alpha = 0.55f),
                secondary.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = c,
            radius = flareRadius
        ),
        radius = flareRadius,
        center = c
    )
    drawCircle(Color.White.copy(alpha = 0.9f), radius = 6.dp.toPx() + 8.dp.toPx() * p, center = c)

    for (i in 0 until 16) {
        val angle = (i / 16f) * (2f * PI.toFloat()) + p * 0.35f
        val len = size.maxDimension * (0.18f + 0.55f * p) * (if (i % 2 == 0) 1f else 0.62f)
        val end = c + Offset(cos(angle) * len, sin(angle) * len)
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.45f * flare), Color.Transparent),
                start = c,
                end = end
            ),
            start = c,
            end = end,
            strokeWidth = 2.dp.toPx()
        )
    }

    val rnd = Random(4242)
    for (i in 0 until 90) {
        val a0 = rnd.nextFloat() * 2f * PI.toFloat()
        val speed = 0.25f + rnd.nextFloat() * 0.85f
        val offset = rnd.nextFloat()
        val frac = ((offset + p * (1.2f + speed * 1.8f)) % 1f)
        val dist = frac * frac * size.maxDimension * 0.7f
        val px = c.x + cos(a0) * dist
        val py = c.y + sin(a0) * dist * 0.85f
        if (px in 0f..w && py in 0f..h) {
            val sizeBase = 1.2f + rnd.nextFloat() * 3.2f
            val alpha = (0.85f * (1f - frac) * (0.35f + 0.65f * p)).coerceIn(0f, 0.9f)
            val col = when (i % 4) {
                0 -> Color.White
                1 -> Color(0xFFFFD54F)
                2 -> rarity
                else -> Color(0xFFBFE4FF)
            }
            drawCircle(
                color = col.copy(alpha = alpha),
                radius = sizeBase.dp.toPx() * (0.5f + p * 0.6f),
                center = Offset(px, py)
            )
        }
    }

    drawRect(
        brush = Brush.radialGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
            center = c,
            radius = size.maxDimension * 0.68f
        )
    )

    val intro = (1f - (p / 0.07f)).coerceIn(0f, 1f)
    val outro = ((p - 0.90f) / 0.10f).coerceIn(0f, 1f)
    val flash = maxOf(intro, outro * outro)
    if (flash > 0f) {
        drawRect(Color.White.copy(alpha = flash.coerceIn(0f, 1f)))
    }
}

@Composable
private fun PlinkoDropMinigame(
    grade: GradeItem,
    onRevealed: () -> Unit
) {
    var dropStarted by remember(grade.id) { mutableStateOf(false) }
    val haptics = rememberAgendaHaptics()
    var ballX by remember(grade.id) { mutableFloatStateOf(0.5f) }
    var ballY by remember(grade.id) { mutableFloatStateOf(0.08f) }
    var finishedSlot by remember(grade.id) { mutableStateOf<Int?>(null) }

    val slotScores = remember(grade.id) {
        listOf(5.2, 6.5, grade.score, 7.4, 8.1)
    }

    LaunchedEffect(dropStarted) {
        if (!dropStarted) return@LaunchedEffect
        var x = 0.49f + (Random.nextFloat() - 0.5f) * 0.04f
        var y = 0.08f
        var vx = (Random.nextFloat() - 0.5f) * 0.008f
        var vy = 0.002f
        val rows = 6

        val pegs = buildList {
            for (r in 0 until rows) {
                val count = r + 3
                val py = 0.20f + r * 0.105f
                for (c in 0 until count) {
                    val span = 0.72f
                    val px = 0.5f - (span / 2f) * (count - 1).toFloat() / (rows + 1) +
                        c * (span / (rows + 1))
                    add(Offset(px, py))
                }
            }
        }

        while (y < 0.85f) {
            vy += 0.0011f
            x += vx
            y += vy

            // Gentle guidance toward center winning slot (slot 2)
            if (y > 0.60f) {
                vx += (0.5f - x) * 0.004f
            }

            if (x < 0.12f) {
                x = 0.12f
                vx = abs(vx) * 0.7f
            } else if (x > 0.88f) {
                x = 0.88f
                vx = -abs(vx) * 0.7f
            }

            for (peg in pegs) {
                val dx = x - peg.x
                val dy = y - peg.y
                val dist = hypot(dx, dy)
                val minDist = 0.036f
                if (dist < minDist && dist > 0.0001f) {
                    val nx = dx / dist
                    val ny = dy / dist
                    x = peg.x + nx * minDist
                    y = peg.y + ny * minDist
                    val dot = vx * nx + vy * ny
                    vx = (vx - 1.5f * dot * nx) + (Random.nextFloat() - 0.5f) * 0.003f
                    vy = (vy - 1.5f * dot * ny).coerceAtLeast(0.004f)
                }
            }

            ballX = x
            ballY = y
            delay(16)
        }

        ballX = 0.5f
        ballY = 0.86f
        finishedSlot = 2
        delay(500)
        onRevealed()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minigame_plinko"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (!dropStarted) "Laat de bal vallen naar jouw cijfervak!" else "Bal onderweg...",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0F172A))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rows = 6
                for (r in 0 until rows) {
                    val count = r + 3
                    val py = (0.20f + r * 0.105f) * size.height
                    for (c in 0 until count) {
                        val span = 0.72f
                        val px = (0.5f - (span / 2f) * (count - 1).toFloat() / (rows + 1) +
                            c * (span / (rows + 1))) * size.width
                        drawCircle(
                            color = Color.White.copy(alpha = 0.75f),
                            radius = 4.5.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

                // Bottom 5 multiplier/grade slots
                val slotCount = slotScores.size
                val slotW = (size.width * 0.84f) / slotCount
                val startX = size.width * 0.08f
                val slotTop = size.height * 0.83f
                val slotH = size.height * 0.13f

                for (s in 0 until slotCount) {
                    val sx = startX + s * slotW + 3.dp.toPx()
                    val isWinner = s == 2
                    val color = if (isWinner) Color(0xFFD71920) else Color(0xFF334155)
                    drawRoundRect(
                        color = if (finishedSlot == s) Color(0xFFFFB300) else color,
                        topLeft = Offset(sx, slotTop),
                        size = Size(slotW - 6.dp.toPx(), slotH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }

                // Plinko ball
                drawCircle(
                    color = Color(0xFFFFB300),
                    radius = 9.dp.toPx(),
                    center = Offset(ballX * size.width, ballY * size.height)
                )
            }
        }

        if (!dropStarted) {
            Button(
                onClick = {
                    haptics.tick()
                    dropStarted = true
                },
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plinko_drop_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Laat bal vallen", fontWeight = FontWeight.Bold)
            }
        }
    }
}
