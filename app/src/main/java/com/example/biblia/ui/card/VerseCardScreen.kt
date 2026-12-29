@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.example.biblia.ui.card

import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.biblia.R
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTextSize
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.card.VerseCardArgs
import com.example.biblia.domain.card.VerseCardData
import com.example.biblia.domain.card.VerseCardStyle
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.ReadingFont
import com.example.biblia.ui.settings.SectionTitle
import com.example.biblia.ui.settings.readingFontName
import com.example.biblia.ui.theme.rememberReadingType
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * "Larawan ng Talata": the verse-card maker. The preview draws the card at its
 * full export size (1080px edge) inside a scaled graphics layer, so the PNG
 * captured from [layer] is pixel-identical to what Compose drew — at any phone
 * font size or app UI size. Controls: theme, layout, aspect, font, text size,
 * texture, show-version. Share sends the PNG through FileProvider; Save writes to the
 * gallery on Android 10+ (MediaStore) or through the system save dialog below.
 */
@Composable
fun VerseCardScreen(
    container: AppContainer,
    settings: AppSettings,
    args: VerseCardArgs?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.card_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (args == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.card_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            VerseCardEditor(container = container, settings = settings, args = args, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun VerseCardEditor(
    container: AppContainer,
    settings: AppSettings,
    args: VerseCardArgs,
    modifier: Modifier = Modifier,
) {
    val vm: VerseCardViewModel = viewModel(
        factory = viewModelFactory {
            initializer { VerseCardViewModel(container, settings.versionId, args) }
        },
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val style = settings.cardStyle
    val data = vm.data

    var exporting by remember { mutableStateOf(false) }
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }

    suspend fun capture(): Bitmap? = runCatching {
        // Make sure the card has been recorded into the layer at least once.
        withFrameNanos { }
        layer.toImageBitmap().asAndroidBitmap()
    }.getOrNull()

    // Android 7-9: the user picks where the PNG goes (no storage permission).
    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val bitmap = pendingBitmap
        pendingBitmap = null
        if (uri == null || bitmap == null) {
            exporting = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val ok = CardExport.writeToUri(context, bitmap, uri)
            Toast.makeText(context, if (ok) R.string.card_saved_toast else R.string.card_save_failed, Toast.LENGTH_SHORT).show()
            exporting = false
        }
    }

    val onShare: () -> Unit = share@{
        if (exporting || data == null) return@share
        exporting = true
        scope.launch {
            val bitmap = capture()
            val file = bitmap?.let { CardExport.writeCachePng(context, it) }
            val ok = file != null && CardExport.share(context, file)
            Toast.makeText(
                context,
                if (ok) R.string.card_shared_toast else R.string.card_save_failed,
                Toast.LENGTH_SHORT,
            ).show()
            exporting = false
        }
    }

    val onSave: () -> Unit = save@{
        if (exporting || data == null) return@save
        exporting = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                val bitmap = capture()
                val ok = bitmap != null && CardExport.saveToGallery(context, bitmap)
                Toast.makeText(
                    context,
                    if (ok) R.string.card_saved_toast else R.string.card_save_failed,
                    Toast.LENGTH_SHORT,
                ).show()
                exporting = false
            }
        } else {
            scope.launch {
                pendingBitmap = capture()
                if (pendingBitmap == null) {
                    exporting = false
                    Toast.makeText(context, R.string.card_save_failed, Toast.LENGTH_SHORT).show()
                } else {
                    safLauncher.launch(CardExport.fileName())
                }
            }
        }
    }

    Column(modifier.fillMaxWidth()) {
        CardPreview(
            data = data,
            failed = vm.failed,
            style = style,
            layer = layer,
            modifier = Modifier.weight(1.15f).fillMaxWidth(),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        ) {
            SectionTitle(stringResource(R.string.card_section_theme))
            ThemeTiles(current = style.theme, onSelect = { vm.setTheme(style, it) })
            SectionTitle(stringResource(R.string.card_section_layout))
            ChipRow(CardLayout.entries, style.layout, { stringResource(CardLabels.layout(it)) }) {
                vm.setLayout(style, it)
            }
            SectionTitle(stringResource(R.string.card_section_aspect))
            ChipRow(CardAspect.entries, style.aspect, { stringResource(CardLabels.aspect(it)) }) {
                vm.setAspect(style, it)
            }
            SectionTitle(stringResource(R.string.card_section_font))
            ChipRow(ReadingFont.entries, style.font, { readingFontName(it) }) {
                vm.setFont(style, it)
            }
            SectionTitle(stringResource(R.string.card_section_text_size))
            ChipRow(CardTextSize.entries, style.textSize, { stringResource(CardLabels.textSize(it)) }) {
                vm.setTextSize(style, it)
            }
            SectionTitle(stringResource(R.string.card_section_texture))
            ChipRow(CardTexture.entries, style.texture, { stringResource(CardLabels.texture(it)) }) {
                vm.setTexture(style, it)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.card_show_version),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = style.showVersion, onCheckedChange = { vm.setShowVersion(style, it) })
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Button(
                    onClick = onShare,
                    enabled = data != null && !exporting,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.card_action_share), textAlign = TextAlign.Center)
                }
                OutlinedButton(
                    onClick = onSave,
                    enabled = data != null && !exporting,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.card_action_save), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Scaled-down preview of the full-resolution card; [layer] records the card's own draw. */
@Composable
private fun CardPreview(
    data: VerseCardData?,
    failed: Boolean,
    style: VerseCardStyle,
    layer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    val previewLabel = stringResource(R.string.cd_card_preview)
    BoxWithConstraints(
        modifier = modifier.clipToBounds().padding(12.dp).semantics { contentDescription = previewLabel },
        contentAlignment = Alignment.Center,
    ) {
        if (data == null) {
            if (failed) {
                Text(
                    text = stringResource(R.string.card_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.card_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val density = LocalDensity.current
            val cardW = with(density) { style.aspect.widthPx.toDp() }
            val cardH = with(density) { style.aspect.heightPx.toDp() }
            val scale = min(maxWidth / cardW, maxHeight / cardH)
            Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                VerseCard(
                    data = data,
                    style = style,
                    modifier = Modifier.requiredSize(cardW, cardH),
                    layer = layer,
                )
            }
        }
    }
}

/** Theme tiles: each swatch previews the theme's background and shows its name. */
@Composable
private fun ThemeTiles(current: CardTheme, onSelect: (CardTheme) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        CardTheme.entries.forEach { theme ->
            val selected = theme == current
            val name = stringResource(CardLabels.theme(theme))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(min = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = name) { onSelect(theme) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = name
                        this.selected = selected
                    }
                    .padding(2.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBackground(theme))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(12.dp),
                        ),
                ) {
                    val sampleFamily = rememberReadingType(ReadingFont.DEFAULT).family
                    Text(
                        text = "Aa",
                        color = Color(theme.textColor),
                        fontFamily = sampleFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    if (selected) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        ) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.widthIn(min = 64.dp, max = 72.dp).padding(top = 2.dp),
                )
            }
        }
    }
}

/** One row of single-choice filter chips. */
@Composable
private fun <T> ChipRow(
    options: List<T>,
    current: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == current,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}
