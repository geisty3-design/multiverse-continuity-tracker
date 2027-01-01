package com.multiverse.continuity.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.remote.gemini.GeminiInteractionsApiService
import com.multiverse.continuity.domain.continuity.MultiverseVisionScannerEngine
import com.multiverse.continuity.domain.continuity.TicketStubMemory
import com.multiverse.continuity.domain.continuity.VisionScanResolution
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisionScannerSheet(
    activeEntries: List<TimelineEntryRelation>,
    activeProfileId: String,
    geminiApiKey: String,
    geminiApiService: GeminiInteractionsApiService,
    onDismiss: () -> Unit,
    onOpenContinuityCard: (TimelineEntryRelation) -> Unit,
    onLogPhysicalDiscFormat: (TimelineEntryRelation, String) -> Unit,
    onSaveScannedTicketStub: (TicketStubMemory) -> Unit,
    onPlaySixtySecondPrimer: (TimelineEntryRelation, (String, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val narrator = rememberWatcherSpeechNarrator()

    var manualInput by remember { mutableStateOf("") }
    var isScanningVision by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var resolution by remember { mutableStateOf<VisionScanResolution?>(null) }

    fun processBitmap(bmp: Bitmap) {
        scope.launch {
            isScanningVision = true
            statusBanner = null
            val res = withContext(Dispatchers.IO) {
                MultiverseVisionScannerEngine.analyzeCapturedImageWithGemini(
                    bitmap = bmp,
                    activeEntries = activeEntries,
                    geminiApi = geminiApiService,
                    apiKey = geminiApiKey
                )
            }
            res.fold(
                onSuccess = { hit ->
                    resolution = hit
                    statusBanner = null
                },
                onFailure = { err ->
                    statusBanner = err.localizedMessage ?: "Vision scan unavailable."
                }
            )
            isScanningVision = false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) processBitmap(bmp)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }
                if (bmp != null) processBitmap(bmp)
                else statusBanner = "Unable to decode selected image."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            narrator.stop()
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Multiverse Vision & UPC Barcode Scanner",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Snap any 4K/Blu-ray case, UPC barcode, movie poster, or theater ticket stub — or enter a 12-digit UPC offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    enabled = !isScanningVision,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Snap Camera")
                }
                FilledTonalButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    enabled = !isScanningVision,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Photo")
                }
            }

            OutlinedTextField(
                value = manualInput,
                onValueChange = { text ->
                    manualInput = text
                    if (text.trim().length >= 4) {
                        resolution = MultiverseVisionScannerEngine.resolveOfflineBarcodeOrStubText(
                            rawInput = text,
                            activeEntries = activeEntries
                        )
                    }
                },
                label = { Text("Offline 12-Digit UPC Barcode, Title, or Stub Text") },
                placeholder = { Text("e.g. 043396638907 or IMAX Seat G12...") },
                leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "786936863727" to "UPC: Iron Man 4K",
                    "043396638921" to "UPC: DP&W Steelbook",
                    "786936900163" to "UPC: Loki S1 Steelbook",
                    "Avengers Doomsday IMAX 2026-12-18 Seat H10" to "Sample IMAX Stub"
                ).forEach { (sample, chipLabel) ->
                    AssistChip(
                        onClick = {
                            manualInput = sample
                            resolution = MultiverseVisionScannerEngine.resolveOfflineBarcodeOrStubText(
                                rawInput = sample,
                                activeEntries = activeEntries
                            )
                        },
                        label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (isScanningVision) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Analyzing frame with Gemini Helium Multimodal Vision...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            statusBanner?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            resolution?.let { hit ->
                HorizontalDivider()
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${hit.scanType.badgeLabel} • ${hit.detectedTitle}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        hit.matchedEntry?.let { entry ->
                            Text(
                                text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.sagaName} • Year ${entry.catalog.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelMedium,
                                color = entry.catalog.earthId.badgeColor()
                            )
                        }
                        Text(
                            text = hit.recognitionSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        hit.matchedEntry?.let { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onLogPhysicalDiscFormat(entry, hit.suggestedOwnedFormat)
                                        statusBanner = "Logged ${hit.suggestedOwnedFormat} ownership for ${entry.catalog.title}!"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ Log ${hit.suggestedOwnedFormat}")
                                }
                                OutlinedButton(
                                    onClick = {
                                        narrator.stop()
                                        onOpenContinuityCard(entry)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Continuity Card")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val stub = TicketStubMemory(
                                            profileId = activeProfileId,
                                            tmdbId = entry.catalog.tmdbId,
                                            titleSnapshot = entry.catalog.title,
                                            earthCanonicalName = entry.catalog.earthId.canonicalName,
                                            formatName = hit.detectedScreeningFormatCode.ifBlank { "IMAX_LASER" },
                                            venueOrTheater = hit.detectedTheaterVenue,
                                            auditoriumOrSeat = hit.detectedSeatInfo,
                                            screeningDateIso = hit.detectedScreeningDateIso,
                                            memoryQuoteOrNote = hit.recognitionSummary,
                                            starRatingSnapshot = entry.watchState?.personalRating,
                                            updatedAtEpochMs = System.currentTimeMillis()
                                        )
                                        onSaveScannedTicketStub(stub)
                                        statusBanner = "Saved collectible ticket stub for ${entry.catalog.title}!"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Stub")
                                }

                                FilledTonalButton(
                                    onClick = {
                                        onPlaySixtySecondPrimer(entry) { headline, body ->
                                            narrator.toggleSpeak(
                                                key = "scanner_primer_${entry.catalog.tmdbId}",
                                                title = headline,
                                                markdownBody = body
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("60s Primer")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
