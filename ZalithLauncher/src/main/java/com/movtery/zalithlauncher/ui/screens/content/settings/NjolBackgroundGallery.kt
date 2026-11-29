/*
 * Zalith Launcher 2
 * Copyright (C) 2025 MovTery and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.movtery.zalithlauncher.ui.screens.content.settings

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.screens.content.settings.layouts.CardPosition
import com.movtery.zalithlauncher.ui.screens.content.settings.layouts.SettingsCard
import com.movtery.zalithlauncher.utils.string.getMessageOrToString
import com.movtery.zalithlauncher.viewmodel.BackgroundViewModel
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private data class NjolBackgroundPreset(
    val name: String,
    val resource: Int
)

private val njolBackgroundPresets = listOf(
    NjolBackgroundPreset("NJOL Hero", R.drawable.njol_hero),
    NjolBackgroundPreset("Neon Horizon", R.drawable.njol_neon_horizon),
    NjolBackgroundPreset("Void Grid", R.drawable.njol_void_grid),
    NjolBackgroundPreset("Dawn Station", R.drawable.njol_dawn_station),
)

@Composable
internal fun NjolBackgroundGalleryCard(
    backgroundViewModel: BackgroundViewModel,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var visible by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    val selectedPreset = njolBackgroundPresets[selectedIndex]
    val applyError = stringResource(R.string.njol_background_gallery_apply_error)
    val saveError = stringResource(R.string.njol_background_gallery_save_error)

    fun reportError(title: String, error: Throwable) {
        submitError(
            ErrorViewModel.ThrowableMessage(
                title = androidText(title),
                message = androidText(error.getMessageOrToString())
            )
        )
    }

    val savePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/webp")
    ) { uri ->
        if (uri != null && !busy) {
            busy = true
            scope.launch {
                try {
                    saveNjolImage(context, uri, selectedPreset.resource)
                    Toast.makeText(context, R.string.njol_background_gallery_saved, Toast.LENGTH_SHORT).show()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    reportError(saveError, error)
                } finally {
                    busy = false
                }
            }
        }
    }

    SettingsCard(
        modifier = Modifier.fillMaxWidth(),
        position = CardPosition.Middle,
        title = stringResource(R.string.njol_background_gallery_title),
        summary = stringResource(R.string.njol_background_gallery_summary),
        onClick = { visible = true }
    )

    if (visible) {
        AlertDialog(
            onDismissRequest = { if (!busy) visible = false },
            title = { Text(stringResource(R.string.njol_background_gallery_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = selectedPreset.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    AsyncImage(
                        model = selectedPreset.resource,
                        contentDescription = stringResource(R.string.njol_background_gallery_image),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(njolBackgroundPresets) { preset ->
                            val selected = preset == selectedPreset
                            Surface(
                                modifier = Modifier
                                    .size(width = 112.dp, height = 70.dp)
                                    .clickable { selectedIndex = njolBackgroundPresets.indexOf(preset) },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                AsyncImage(
                                    model = preset.resource,
                                    contentDescription = preset.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    Text(stringResource(R.string.njol_background_gallery_description))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                try {
                                    savePicker.launch("${selectedPreset.name.replace(' ', '-')}.webp")
                                } catch (error: Exception) {
                                    reportError(saveError, error)
                                }
                            }
                        ) {
                            Text(stringResource(R.string.njol_background_gallery_save))
                        }
                        if (busy) {
                            LinearProgressIndicator(modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val source = Uri.Builder()
                                    .scheme("android.resource")
                                    .authority(context.packageName)
                                    .appendPath(selectedPreset.resource.toString())
                                    .build()
                                NjolBackgroundTransactions.import(context, source, backgroundViewModel)
                                Toast.makeText(context, R.string.njol_background_gallery_applied, Toast.LENGTH_SHORT).show()
                                visible = false
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                reportError(applyError, error)
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.njol_background_gallery_apply))
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { visible = false }) {
                    Text(stringResource(R.string.generic_close))
                }
            }
        )
    }
}

/** Write the original packaged image bytes to the document selected by the user. */
private suspend fun saveNjolImage(context: Context, destination: Uri, resource: Int) {
    withContext(Dispatchers.IO + NonCancellable) {
        context.applicationContext.resources.openRawResource(resource).use { input ->
            val output = context.applicationContext.contentResolver.openOutputStream(destination)
                ?: throw IOException("Cannot open the selected document for writing")
            output.use { input.copyTo(it) }
        }
    }
}
