package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.localization.AppStrings
import com.example.domain.model.AmalDefinition
import com.example.domain.model.AppLanguage
import com.example.ui.theme.AdaptiveSwitch
import com.example.ui.theme.LocalAppLanguage

/**
 * Dialog to create a new custom Amal or edit/delete an existing Amal (both built-in and custom).
 */
@Composable
fun AmalEditorDialog(
    initialItem: AmalDefinition?,
    canDelete: Boolean,
    onSave: (AmalDefinition) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEditing = initialItem != null

    var titleText by remember(initialItem?.id) {
        mutableStateOf(initialItem?.title(lang).orEmpty())
    }
    var subtitleText by remember(initialItem?.id) {
        mutableStateOf(initialItem?.subtitle(lang).orEmpty())
    }
    var excusedDuringPeriod by remember(initialItem?.id) {
        mutableStateOf(initialItem?.excusedDuringPeriod ?: false)
    }

    val trimmedTitle = titleText.trim()
    val trimmedSubtitle = subtitleText.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("amal_editor_dialog"),
        title = {
            Text(
                text = if (isEditing) {
                    AppStrings.tr(lang, "আমল সম্পাদনা করুন", "Edit Daily Amal")
                } else {
                    AppStrings.tr(lang, "নতুন আমল যোগ করুন", "Add New Daily Amal")
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { if (it.length <= 64) titleText = it },
                    label = {
                        Text(AppStrings.tr(lang, "আমলের নাম", "Amal Title"))
                    },
                    placeholder = {
                        Text(
                            AppStrings.tr(
                                lang,
                                "যেমন: সূরা মূলক তিলাওয়াত / সদকা",
                                "e.g., Recite Surah Mulk / Daily Charity"
                            )
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("amal_editor_title_input")
                )

                OutlinedTextField(
                    value = subtitleText,
                    onValueChange = { if (it.length <= 120) subtitleText = it },
                    label = {
                        Text(AppStrings.tr(lang, "সংক্ষিপ্ত নোট / লক্ষ্য (ঐচ্ছিক)", "Short Note / Goal (Optional)"))
                    },
                    placeholder = {
                        Text(
                            AppStrings.tr(
                                lang,
                                "যেমন: প্রতি রাতে ঘুমানোর আগে",
                                "e.g., Every night before sleep"
                            )
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("amal_editor_subtitle_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "পিরিয়ড দিনে মাফ হিসেবে গণ্য", "Excused during Period"),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "চালু থাকলে পিরিয়ড/ওজর মোডে এই আমলটি মাফ দেখাবে (যেমন কুরআন স্পর্শ)",
                                    "When enabled, this amal is automatically marked excused during Period Mode"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AdaptiveSwitch(
                            checked = excusedDuringPeriod,
                            onCheckedChange = { excusedDuringPeriod = it },
                            modifier = Modifier.testTag("amal_editor_excused_switch")
                        )
                    }
                }

                if (isEditing && canDelete && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("amal_editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppStrings.tr(lang, "এই আমল মুছে ফেলুন", "Delete This Amal"))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val savedItem = if (initialItem == null) {
                        AmalDefinition(
                            id = AmalDefinition.generateCustomId(),
                            titleBn = trimmedTitle,
                            titleEn = trimmedTitle,
                            subtitleBn = trimmedSubtitle,
                            subtitleEn = trimmedSubtitle,
                            excusedDuringPeriod = excusedDuringPeriod,
                            isBuiltIn = false
                        )
                    } else {
                        val sameTitleAcrossLangs = initialItem.titleBn == initialItem.titleEn
                        val sameSubAcrossLangs = initialItem.subtitleBn == initialItem.subtitleEn
                        initialItem.copy(
                            titleBn = if (lang == AppLanguage.BANGLA || sameTitleAcrossLangs) trimmedTitle else initialItem.titleBn,
                            titleEn = if (lang == AppLanguage.ENGLISH || sameTitleAcrossLangs) trimmedTitle else initialItem.titleEn,
                            subtitleBn = if (lang == AppLanguage.BANGLA || sameSubAcrossLangs) trimmedSubtitle else initialItem.subtitleBn,
                            subtitleEn = if (lang == AppLanguage.ENGLISH || sameSubAcrossLangs) trimmedSubtitle else initialItem.subtitleEn,
                            excusedDuringPeriod = excusedDuringPeriod
                        )
                    }
                    onSave(savedItem)
                },
                enabled = trimmedTitle.isNotEmpty(),
                modifier = Modifier.testTag("amal_editor_save_button")
            ) {
                Text(AppStrings.tr(lang, "সংরক্ষণ", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("amal_editor_cancel_button")
            ) {
                Text(AppStrings.tr(lang, "বাতিল", "Cancel"))
            }
        }
    )
}

/**
 * Reusable Amals management list (Add / Edit / Delete / Reset Defaults) embedded in Settings.
 */
@Composable
fun AmalCatalogManagerSection(
    catalog: List<AmalDefinition>,
    onUpsertAmal: (AmalDefinition) -> Unit,
    onDeleteAmal: (String) -> Unit,
    onResetAmals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var editingItem by remember { mutableStateOf<AmalDefinition?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val canAddMore = catalog.size < AmalDefinition.MAX_CUSTOM_AMALS
    val isCustomized = catalog != AmalDefinition.defaultList

    if (showAddDialog || editingItem != null) {
        AmalEditorDialog(
            initialItem = editingItem,
            canDelete = catalog.size > 1,
            onSave = { item ->
                onUpsertAmal(item)
                showAddDialog = false
                editingItem = null
            },
            onDelete = editingItem?.let { target ->
                {
                    onDeleteAmal(target.id)
                    editingItem = null
                }
            },
            onDismiss = {
                showAddDialog = false
                editingItem = null
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppStrings.tr(lang, "দৈনিক আমলের তালিকা", "Your Daily Amals List"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = AppStrings.tr(
                        lang,
                        "নতুন আমল যোগ করুন বা যেকোনো আমল সম্পাদনা/মুছে ফেলুন",
                        "Add custom amals or edit any existing daily amal"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCustomized) {
                    IconButton(
                        onClick = onResetAmals,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_reset_amals_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = AppStrings.tr(lang, "ডিফল্ট আমল রিসেট", "Reset default amals"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    enabled = canAddMore,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("settings_add_amal_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = AppStrings.tr(lang, "যোগ করুন", "Add"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        catalog.forEachIndexed { idx, amal ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = amal.title(lang),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val note = amal.subtitle(lang)
                    if (note.isNotBlank()) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { editingItem = amal },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_edit_amal_${amal.id.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = AppStrings.tr(lang, "${amal.title(lang)} সম্পাদনা", "Edit ${amal.title(lang)}"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
