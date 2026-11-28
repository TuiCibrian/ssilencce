@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ssilencce.ui.screen.equalizer

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ShareCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ssilencce.R
import com.ssilencce.core.model.LibraryMargin
import com.ssilencce.core.model.audiodevice.AudioDevice
import com.ssilencce.core.model.audiodevice.AudioDeviceType
import com.ssilencce.core.model.equalizer.EqBand
import com.ssilencce.core.model.equalizer.EqEngineMode
import com.ssilencce.core.model.equalizer.EqProfile
import com.ssilencce.core.model.equalizer.ReplayGainState
import com.ssilencce.core.model.equalizer.ReverbPreset
import com.ssilencce.core.model.equalizer.autoeq.AutoEqProfile
import com.ssilencce.core.screencast.ActiveScreencastDisplay
import com.ssilencce.data.model.replaygain.ReplayGainMode
import com.ssilencce.extensions.MIME_TYPE_APPLICATION
import com.ssilencce.extensions.MIME_TYPE_PLAIN_TEXT
import com.ssilencce.extensions.hasR
import com.ssilencce.extensions.isLandscape
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.BalanceWarningCard
import com.ssilencce.ui.component.compose.ButtonGroup
import com.ssilencce.ui.component.compose.CollapsibleAppBarScaffold
import com.ssilencce.ui.component.compose.ConfirmDialog
import com.ssilencce.ui.component.compose.DialogCheckBox
import com.ssilencce.ui.component.compose.DialogListItemWithCheckBox
import com.ssilencce.ui.component.compose.DialogListItemWithRadio
import com.ssilencce.ui.component.compose.EmptyView
import com.ssilencce.ui.component.compose.EqualizerWaveform
import com.ssilencce.ui.component.compose.InputDialog
import com.ssilencce.ui.component.compose.MaterialSwitch
import com.ssilencce.ui.component.compose.ShapedText
import com.ssilencce.ui.component.compose.SwitchCard
import com.ssilencce.ui.component.compose.TipView
import com.ssilencce.ui.component.compose.TitledCard
import com.ssilencce.ui.component.compose.menu.MenuItem
import com.ssilencce.ui.component.compose.menu.TopAppBarMenu
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.theme.AuroraDesign
import com.ssilencce.util.Preferences
import java.util.Locale

private const val PRESET_NAME_MAX_LENGTH = 48

private enum class ProfilesMode(
    @StringRes val nameRes: Int,
) {
    EQ(R.string.eq_profiles_title),
    AutoEq(R.string.autoeq_profiles_title),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EqualizerScreen(
    libraryViewModel: LibraryViewModel,
    eqViewModel: EqualizerViewModel,
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val aurora = Preferences.isAuroraAppearance
    var auroraSoundPage by rememberSaveable { mutableStateOf(false) }
    var skipExistingReplayGainTags by rememberSaveable {
        mutableStateOf(Preferences.replayGainSkipExistingTags)
    }
    val outputDevice by eqViewModel.audioDevice.collectAsStateWithLifecycle()
    val screencastDisplay by eqViewModel.screencastDisplay.collectAsStateWithLifecycle()
    val balance by eqViewModel.balanceState.collectAsStateWithLifecycle()
    var balanceWarningDismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(balance.isCentered) {
        if (balance.isCentered) balanceWarningDismissed = false
    }

    val hasSystemEqualizer = remember { eqViewModel.hasSystemEqualizer(context) }

    val importProfileLauncher =
        rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
            eqViewModel.requestImport(data)
        }

    val importAutoEqProfileLauncher =
        rememberLauncherForActivityResult(OpenDocument()) { data: Uri? ->
            eqViewModel.requestAutoEqImport(context, data)
        }

    var exportableContent by remember { mutableStateOf<String?>(null) }
    val exportProfileLauncher =
        rememberLauncherForActivityResult(CreateDocument(MIME_TYPE_APPLICATION)) { data: Uri? ->
            eqViewModel.exportConfiguration(data, exportableContent)
        }

    fun importProfiles(autoEq: Boolean) {
        try {
            if (autoEq) {
                importAutoEqProfileLauncher.launch(arrayOf(MIME_TYPE_PLAIN_TEXT))
                context.showToast(R.string.select_a_file_containing_autoeq_params)
            } else {
                importProfileLauncher.launch(arrayOf(MIME_TYPE_APPLICATION))
                context.showToast(R.string.select_a_file_containing_ssilencce_eq_profiles)
            }
        } catch (_: ActivityNotFoundException) {
            context.showToast("File picker not found")
        }
    }

    fun shareConfiguration(
        data: Uri,
        mimeType: String,
    ) {
        val builder =
            ShareCompat
                .IntentBuilder(context)
                .setChooserTitle(R.string.share_eq_profiles)
                .setStream(data)
                .setType(mimeType)
        try {
            builder.startChooser()
        } catch (_: ActivityNotFoundException) {
        }
    }

    val miniPlayerMargin by libraryViewModel.getMiniPlayerMargin().observeAsState(LibraryMargin(0))

    val snackbarHostState = remember { SnackbarHostState() }

    val eqState by eqViewModel.eqState.collectAsState()
    val eqCurrentProfile by eqViewModel.currentProfile.collectAsState()
    val eqProfiles by eqViewModel.eqProfiles.collectAsState(emptyList())
    val eqBandCapabilities by eqViewModel.eqBandCapabilities.collectAsState()
    val eqBands by eqViewModel.eqBands.collectAsState(emptyList())
    val autoEqProfiles by eqViewModel.autoEqProfiles.collectAsState()

    val virtualizer by eqViewModel.virtualizerState.collectAsState()
    val bassBoost by eqViewModel.bassBoostState.collectAsState()
    val loudnessGain by eqViewModel.loudnessGainState.collectAsState()
    val compressor by eqViewModel.compressorState.collectAsState()
    val limiter by eqViewModel.limiterState.collectAsState()
    val replayGain by eqViewModel.replayGainState.collectAsState()
    val reverb by eqViewModel.reverbState.collectAsState()

    val availableBandCounts =
        remember(eqBandCapabilities, eqState.proMode) {
            eqBandCapabilities.getAvailableBandCounts(eqState.proMode)
        }

    val displayedBandCount =
        remember(eqBandCapabilities, eqState.preferredBandCount) {
            eqBandCapabilities.bandConfigurations.singleOrNull()?.bandCount ?: eqState.preferredBandCount
        }

    val bandResponseValues =
        remember(eqBands) {
            mutableStateListOf<Float>().also { values ->
                eqBands.forEach { band ->
                    values.add(band.value)
                }
            }
        }

    var editProfileState by remember { mutableStateOf<Pair<EqProfile, Boolean>?>(null) }
    var deleteProfileState by remember { mutableStateOf<Pair<EqProfile, Boolean>?>(null) }

    var shareProfileState by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    LaunchedEffect(shareProfileState) {
        val currentData = shareProfileState
        if (currentData != null) {
            val (data, mimeType) = currentData
            val result =
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.profiles_exported_successfully),
                    actionLabel = context.getString(R.string.action_share),
                    duration = SnackbarDuration.Long,
                )
            when (result) {
                SnackbarResult.Dismissed -> {
                    shareProfileState = null
                }

                SnackbarResult.ActionPerformed -> {
                    shareConfiguration(data, mimeType)
                    shareProfileState = null
                }
            }
        }
    }

    var showBandCountSelector by remember { mutableStateOf(false) }
    var showShareProfileDialog by remember { mutableStateOf(false) }
    var showProfileSaverDialog by remember { mutableStateOf(false) }
    var showProfileSelectorDialog by remember { mutableStateOf(false) }
    var showSetEngineDialog by remember { mutableStateOf(false) }
    var showResetEqDialog by remember { mutableStateOf(false) }

    var showImportDialog by remember { mutableStateOf(false) }
    var profilesToImport by remember { mutableStateOf<List<EqProfile>>(emptyList()) }
    val importRequestEvent by eqViewModel.importRequestEvent.collectAsState(null)
    LaunchedEffect(importRequestEvent) {
        importRequestEvent?.let {
            if (it.success) {
                profilesToImport = it.profiles
                showImportDialog = true
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    val importResultEvent by eqViewModel.importResultEvent.collectAsState(null)
    LaunchedEffect(importResultEvent) {
        importResultEvent?.let {
            if (it.success && it.imported > 0) {
                context.showToast(context.getString(R.string.imported_x_profiles, it.imported))
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    if (showImportDialog && profilesToImport.isNotEmpty()) {
        ProfileCheckDialog(
            icon = painterResource(R.drawable.ic_file_save_24dp),
            title = stringResource(R.string.import_profiles),
            message = stringResource(R.string.select_profiles_to_import),
            confirmButton = stringResource(R.string.import_action),
            profiles = profilesToImport,
            onDismiss = { showImportDialog = false },
            onConfirm = { selectedProfiles ->
                eqViewModel.importProfiles(selectedProfiles)
                showImportDialog = false
            },
        )
    }

    var importAutoEqProfileState by remember { mutableStateOf<Pair<AutoEqProfile, Boolean>?>(null) }
    val importAutoEqRequestEvent by eqViewModel.autoEqImportRequestEvent.collectAsState(null)
    LaunchedEffect(importAutoEqRequestEvent) {
        importAutoEqRequestEvent?.let {
            if (it.success && it.profile != null) {
                importAutoEqProfileState = Pair(it.profile, true)
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    importAutoEqProfileState?.let { (profile, showDialog) ->
        if (showDialog) {
            InputDialog(
                icon = painterResource(R.drawable.ic_file_save_24dp),
                message = stringResource(R.string.please_enter_a_name_for_this_profile),
                inputHint = stringResource(R.string.profile_name),
                inputPrefill = profile.name,
                inputMaxLength = PRESET_NAME_MAX_LENGTH,
                checkBoxPrompt = stringResource(R.string.replace_profile_with_same_name),
                confirmButton = stringResource(R.string.action_save),
                onConfirm = { name, isChecked ->
                    eqViewModel.importAutoEqProfile(profile, name, isChecked)
                },
                onDismiss = { importAutoEqProfileState = null },
            )
        }
    }

    val autoEqImportResultEvent by eqViewModel.autoEqImportResultEvent.collectAsState(null)
    LaunchedEffect(autoEqImportResultEvent) {
        autoEqImportResultEvent?.let {
            context.showToast(it.messageRes)
            if (it.canDismiss) {
                importAutoEqProfileState = null
            }
        }
    }

    var showExportDialog by remember { mutableStateOf(false) }
    val exportRequestEvent by eqViewModel.exportRequestEvent.collectAsState(null)
    LaunchedEffect(exportRequestEvent) {
        exportRequestEvent?.let {
            if (it.success && it.profileExportData != null) {
                exportableContent = it.profileExportData.second
                try {
                    exportProfileLauncher.launch(it.profileExportData.first)
                    context.showToast(R.string.select_a_file_to_save_the_exported_profiles)
                } catch (_: ActivityNotFoundException) {
                    exportableContent = null
                    context.showToast("File picker not found")
                }
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    val exportResultEvent by eqViewModel.exportResultEvent.collectAsState(null)
    LaunchedEffect(exportResultEvent) {
        exportResultEvent?.let {
            if (it.success && it.data != null && it.mimeType != null) {
                if (it.isShareRequest) {
                    shareConfiguration(it.data, it.mimeType)
                } else {
                    shareProfileState = Pair(it.data, it.mimeType)
                }
            } else {
                context.showToast(it.messageRes)
            }
        }
    }

    if (showExportDialog && eqProfiles.isNotEmpty()) {
        ProfileCheckDialog(
            icon = painterResource(R.drawable.ic_file_export_24dp),
            title = stringResource(R.string.export_profiles),
            message = stringResource(R.string.select_profiles_to_export),
            confirmButton = stringResource(android.R.string.ok),
            profiles = eqProfiles,
            onDismiss = { showExportDialog = false },
            onConfirm = { selectedProfiles ->
                eqViewModel.generateExportData(selectedProfiles)
                showExportDialog = false
            },
        )
    }

    if (showShareProfileDialog && eqProfiles.isNotEmpty()) {
        ProfileCheckDialog(
            icon = painterResource(R.drawable.ic_share_24dp),
            title = stringResource(R.string.share_profiles),
            message = stringResource(R.string.select_profiles_to_share),
            confirmButton = stringResource(R.string.action_share),
            profiles = eqProfiles,
            onDismiss = { showShareProfileDialog = false },
            onConfirm = { selectedProfiles ->
                eqViewModel.shareProfiles(context, selectedProfiles)
                showShareProfileDialog = false
            },
        )
    }

    val saveResultEvent by eqViewModel.saveResultEvent.collectAsState(null)
    LaunchedEffect(saveResultEvent) {
        saveResultEvent?.let {
            context.showToast(it.messageRes)
            if (it.canDismiss) {
                showProfileSaverDialog = false
            }
        }
    }

    if (showProfileSaverDialog) {
        ProfileSaverDialog(
            currentDevice = outputDevice,
            currentScreencastDisplay = screencastDisplay,
            onConfirm = {
                profileName: String,
                allowReplace: Boolean,
                associatedDevices: Set<AudioDeviceType>,
                associatedDeviceKeys: Set<String>,
                associatedDisplayKeys: Set<String>,
                ->
                eqViewModel.saveProfile(
                    profileName,
                    allowReplace,
                    associatedDevices,
                    associatedDeviceKeys,
                    associatedDisplayKeys,
                )
            },
            onDismiss = { showProfileSaverDialog = false },
        )
    }

    val renameResultEvent by eqViewModel.renameResultEvent.collectAsState(null)
    LaunchedEffect(renameResultEvent) {
        renameResultEvent?.let {
            context.showToast(it.messageRes)
            if (it.canDismiss) {
                editProfileState = null
            }
        }
    }

    editProfileState?.let { (targetProfile, showDialog) ->
        if (showDialog) {
            ProfileEditorDialog(
                profile = targetProfile,
                currentDevice = outputDevice,
                currentScreencastDisplay = screencastDisplay,
                onConfirm = { newName, newAssociations, newDeviceKeys, newDisplayKeys ->
                    eqViewModel.editProfile(targetProfile, newName, newAssociations, newDeviceKeys, newDisplayKeys)
                },
                onDismiss = { editProfileState = null },
            )
        }
    }

    val deleteResultEvent by eqViewModel.deleteResultEvent.collectAsState(null)
    LaunchedEffect(deleteResultEvent) {
        deleteResultEvent?.let {
            if (it.success && deleteProfileState != null) {
                if (it.autoEqProfile) {
                    context.showToast(
                        context.getString(R.string.autoeq_profile_x_deleted, it.profileName),
                    )
                } else {
                    context.showToast(
                        context.getString(R.string.profile_x_deleted, it.profileName),
                    )
                }
            }
            if (it.canDismiss) {
                deleteProfileState = null
            }
        }
    }

    deleteProfileState?.let { (targetProfile, showDialog) ->
        if (showDialog) {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_delete_24dp),
                title = stringResource(R.string.delete_profile_label),
                message = stringResource(R.string.delete_profile_x, targetProfile.name),
                confirmButton = stringResource(R.string.action_delete),
                dismissButton = stringResource(R.string.no),
                onConfirm = { eqViewModel.deleteProfile(context, targetProfile) },
                onDismiss = { deleteProfileState = null },
            )
        }
    }

    var changeBandCountState by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    val changeBandCountEvent by eqViewModel.changeBandCountEvent.collectAsState(null)
    LaunchedEffect(changeBandCountEvent) {
        changeBandCountEvent?.let { (success, _) ->
            if (success) {
                context.showToast(R.string.band_configuration_changed_successfully)
            } else {
                context.showToast(R.string.band_configuration_could_not_be_changed)
            }
        }
    }

    changeBandCountState?.let { (bandCount, showDialog) ->
        if (showDialog) {
            ConfirmDialog(
                icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                title = stringResource(R.string.change_band_count_title),
                message = stringResource(R.string.change_band_count_message),
                confirmButton = stringResource(R.string.continue_action),
                dismissButton = stringResource(R.string.no),
                onConfirm = {
                    eqViewModel.setBandCount(bandCount)
                    showBandCountSelector = false
                    changeBandCountState = null
                },
                onDismiss = { changeBandCountState = null },
            )
        }
    }

    if (showProfileSelectorDialog) {
        ProfileSelectorDialog(
            profiles = eqProfiles,
            autoEqProfiles = autoEqProfiles,
            selectedProfile = eqCurrentProfile,
            onSelectEqProfile = { profile ->
                eqViewModel.setEqualizerProfile(profile)
                showProfileSelectorDialog = false
            },
            onSelectAutoEqProfile = { profile ->
                eqViewModel.setAutoEqProfile(profile)
                showProfileSelectorDialog = false
            },
            onEditEqProfile = { profile -> editProfileState = Pair(profile, true) },
            onDeleteEqProfile = { profile -> deleteProfileState = Pair(profile, true) },
            onDeleteAutoEqProfile = { eqViewModel.deleteAutoEqProfile(it) },
            onImportAutoEqProfile = { importProfiles(autoEq = true) },
            onDismiss = { showProfileSelectorDialog = false },
        )
    }

    if (showSetEngineDialog) {
        EngineSelectorDialog(
            currentEngine = eqState.engineMode,
            hasSystemEqualizer = hasSystemEqualizer,
            onConfirm = {
                eqViewModel.setEngineMode(it)
                showSetEngineDialog = false
            },
            onDismiss = {
                showSetEngineDialog = false
            },
        )
    }

    if (showResetEqDialog) {
        ConfirmDialog(
            icon = painterResource(R.drawable.ic_restart_alt_24dp),
            title = stringResource(R.string.reset_equalizer),
            message = stringResource(R.string.are_you_sure_you_want_to_reset_the_equalizer),
            confirmButton = stringResource(R.string.reset_action),
            onConfirm = {
                eqViewModel.resetEqualizer()
                showResetEqDialog = false
            },
            onDismiss = { showResetEqDialog = false },
        )
    }

    CollapsibleAppBarScaffold(
        title = stringResource(R.string.equalizer_label),
        actions = {
            TopAppBarMenu(
                items =
                    listOf(
                        MenuItem.Button.Action(
                            text = stringResource(R.string.action_external_eq),
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            onClick = { eqViewModel.openSystemEqualizer(context) },
                            visible = !eqState.isDisabledByReason && hasSystemEqualizer,
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.share_profiles),
                            icon = painterResource(R.drawable.ic_share_24dp),
                            onClick = { showShareProfileDialog = true },
                            enabled = eqState.isUsable && eqProfiles.isNotEmpty(),
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.export_profiles),
                            icon = painterResource(R.drawable.ic_file_export_24dp),
                            onClick = { showExportDialog = true },
                            enabled = eqState.isUsable && eqProfiles.isNotEmpty(),
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.import_profiles),
                            icon = painterResource(R.drawable.ic_file_open_24dp),
                            onClick = { importProfiles(autoEq = false) },
                            enabled = eqState.isUsable,
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.import_autoeq_profile),
                            icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                            onClick = { importProfiles(autoEq = true) },
                            enabled = eqState.isUsable,
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.set_eq_engine_title),
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            onClick = { showSetEngineDialog = true },
                            enabled = !eqState.isDisabledByReason,
                            visible = EqEngineMode.isSwitchingSupported() || hasSystemEqualizer || eqState.usesSystemEqualizer,
                        ),
                        MenuItem.Button.Checkable(
                            text = stringResource(R.string.eq_pro_mode),
                            icon = painterResource(R.drawable.ic_instant_mix_24dp),
                            onCheckedChange = { eqViewModel.setProMode(it) },
                            isChecked = eqState.proMode,
                            enabled = eqState.isUsable,
                            visible = eqState.engineMode.supportsProMode,
                        ),
                        MenuItem.Button.DropDown(
                            text = stringResource(R.string.reset_equalizer),
                            icon = painterResource(R.drawable.ic_restart_alt_24dp),
                            onClick = { showResetEqDialog = true },
                            dangerous = true,
                            enabled = eqState.isUsable,
                        ),
                    ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        miniPlayerMargin = miniPlayerMargin.totalMarginWithNavigation,
        onBackClick = onBackClick,
    ) { contentPadding ->
        Column(Modifier.fillMaxSize().padding(contentPadding)) {
            LazyColumn(
                contentPadding =
                    PaddingValues(
                        horizontal = if (configuration.isLandscape) 64.dp else 16.dp,
                        vertical = 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            ) {
                if (aurora) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = AuroraDesign.glass)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(enabled = hasR(), onClick = { eqViewModel.showOutputDeviceSelector(context) }), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(painterResource(outputDevice.type.iconRes), null)
                                    Text(outputDevice.getDeviceName(context), Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Icon(painterResource(R.drawable.ic_arrow_drop_down_24dp), null)
                                }
                                if (!eqState.usesSystemEqualizer) {
                                    val enableDescription = stringResource(R.string.enable_equalizer)
                                    Switch(checked = eqState.isUsable, onCheckedChange = { eqViewModel.setEqualizerState(isEnabled = it) }, enabled = eqState.supported && !eqState.isDisabledByReason, modifier = Modifier.semantics { contentDescription = enableDescription })
                                }
                            }
                        }
                    }
                }
                if (aurora && !eqState.supported && !eqState.isDisabledByReason && !eqState.usesSystemEqualizer) {
                    item {
                        EmptyView(
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            title = stringResource(R.string.not_supported),
                            modifier = Modifier.fillParentMaxSize(),
                        )
                    }
                }
                if (!balance.isCentered && !balanceWarningDismissed) {
                    item(key = "balance-warning") {
                        BalanceWarningCard(
                            center = balance.center,
                            onReset = { eqViewModel.setBalance(0f) },
                            onDismiss = { balanceWarningDismissed = true },
                        )
                    }
                }
                if (eqState.isDisabledByReason) {
                    eqState.disableReason?.let {
                        item {
                            EmptyView(
                                icon = painterResource(R.drawable.ic_equalizer_24dp),
                                title = stringResource(it.titleRes),
                                modifier = Modifier.fillParentMaxSize(),
                            )
                        }
                    }
                } else {
                    if (!aurora && !eqState.usesSystemEqualizer) {
                        item {
                            MaterialSwitch(
                                title = stringResource(R.string.enable_equalizer),
                                subtitle = if (!eqState.supported) stringResource(R.string.not_supported) else null,
                                isChecked = eqState.isUsable,
                                enabled = eqState.supported,
                                onClick = {
                                    eqViewModel.setEqualizerState(isEnabled = eqState.enabled.not())
                                },
                            )
                        }
                    }

                    if (eqState.usesSystemEqualizer) {
                        item {
                            SystemEqualizerCard(
                                isAvailable = eqState.supported,
                                onOpenSystemEqualizer = { eqViewModel.openSystemEqualizer(context) },
                            )
                        }
                    }

                    if (eqState.supported && !eqState.usesSystemEqualizer) {
                        if (aurora) {
                            item {
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AssistChip(onClick = {
                                        auroraSoundPage = false
                                        showBandCountSelector = !showBandCountSelector
                                    }, enabled = eqState.isUsable && eqBandCapabilities.hasMultipleBandConfigurations, label = { Text(stringResource(R.string.graphic_eq_band_count, displayedBandCount)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_equalizer_24dp), null) }, modifier = Modifier.heightIn(min = 48.dp))
                                    AssistChip(onClick = { showProfileSelectorDialog = true }, enabled = eqState.isUsable, label = { Text(eqCurrentProfile.getName(context)) }, modifier = Modifier.heightIn(min = 48.dp))
                                    IconButton(onClick = { showProfileSaverDialog = true }, enabled = eqState.isUsable && eqCurrentProfile.isCustom) { Icon(painterResource(R.drawable.ic_save_24dp), stringResource(R.string.action_save)) }
                                    IconButton(onClick = { deleteProfileState = Pair(eqCurrentProfile, true) }, enabled = eqState.isUsable && !eqCurrentProfile.isCustom) { Icon(painterResource(R.drawable.ic_delete_24dp), stringResource(R.string.delete_action)) }
                                }
                            }
                        } else {
                            item {
                                TitledCard(
                                    title = stringResource(R.string.eq_profile_title),
                                    icon = painterResource(R.drawable.ic_equalizer_24dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) { cardContentPadding ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(cardContentPadding),
                                    ) {
                                        val containerColor =
                                            if (eqState.isUsable) {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                                            }
                                        val contentColor = contentColorFor(containerColor)

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .background(containerColor)
                                                    .clickable(
                                                        enabled = eqState.isUsable,
                                                        onClick = { showProfileSelectorDialog = true },
                                                    ).padding(horizontal = 16.dp, vertical = 12.dp),
                                        ) {
                                            Text(
                                                text = eqCurrentProfile.getName(context),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = contentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )

                                            Icon(
                                                painter = painterResource(R.drawable.ic_arrow_drop_down_24dp),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            val deleteInteractionSource = remember { MutableInteractionSource() }
                                            val deleteIsPressed by deleteInteractionSource.collectIsPressedAsState()
                                            Button(
                                                onClick = { deleteProfileState = Pair(eqCurrentProfile, true) },
                                                colors =
                                                    ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                    ),
                                                shape =
                                                    if (deleteIsPressed) {
                                                        ButtonGroupDefaults.connectedLeadingButtonPressShape
                                                    } else {
                                                        ButtonGroupDefaults.connectedLeadingButtonShape
                                                    },
                                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                                                enabled = eqState.isUsable && !eqCurrentProfile.isCustom,
                                                interactionSource = deleteInteractionSource,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(painterResource(R.drawable.ic_delete_24dp), null)
                                                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                                Text(stringResource(R.string.delete_action))
                                            }

                                            val saveInteractionSource = remember { MutableInteractionSource() }
                                            val saveIsPressed by saveInteractionSource.collectIsPressedAsState()
                                            Button(
                                                onClick = { showProfileSaverDialog = true },
                                                shape =
                                                    if (saveIsPressed) {
                                                        ButtonGroupDefaults.connectedTrailingButtonPressShape
                                                    } else {
                                                        ButtonGroupDefaults.connectedTrailingButtonShape
                                                    },
                                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                                                enabled = eqState.isUsable && eqCurrentProfile.isCustom,
                                                interactionSource = saveInteractionSource,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(painterResource(R.drawable.ic_save_24dp), null)
                                                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                                Text(stringResource(R.string.action_save))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!aurora || !auroraSoundPage) {
                            item {
                                TitledCard(
                                    title = stringResource(R.string.graphic_eq_label),
                                    icon = painterResource(R.drawable.ic_graphic_eq_24dp),
                                    titleEndContent = {
                                        if (!aurora) {
                                            val hasMultipleBandConfigurations = eqBandCapabilities.hasMultipleBandConfigurations
                                            ShapedText(
                                                text =
                                                    stringResource(
                                                        R.string.graphic_eq_band_count,
                                                        displayedBandCount,
                                                    ),
                                                style = MaterialTheme.typography.bodySmallEmphasized,
                                                containerColor =
                                                    if (hasMultipleBandConfigurations) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                                    },
                                                shape = CircleShape,
                                                enabled = eqState.isUsable && hasMultipleBandConfigurations,
                                                onClick =
                                                    if (hasMultipleBandConfigurations) {
                                                        {
                                                            showBandCountSelector = showBandCountSelector.not()
                                                        }
                                                    } else {
                                                        null
                                                    },
                                            )
                                        }
                                    },
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) { cardContentPadding ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .wrapContentHeight()
                                                .padding(cardContentPadding),
                                    ) {
                                        AnimatedVisibility(
                                            visible = eqState.enabled && showBandCountSelector,
                                        ) {
                                            ButtonGroup(
                                                onSelected = { newBandCount ->
                                                    if (newBandCount != eqState.preferredBandCount) {
                                                        changeBandCountState = Pair(newBandCount, true)
                                                    }
                                                },
                                                buttonItems = availableBandCounts,
                                                buttonStateResolver = { it == eqState.preferredBandCount },
                                                modifier =
                                                    Modifier.padding(
                                                        vertical = 8.dp,
                                                        horizontal = 16.dp,
                                                    ),
                                            )
                                        }

                                        if (!eqBandCapabilities.hasMultipleBandConfigurations) {
                                            Text(
                                                text =
                                                    stringResource(
                                                        R.string.eq_band_count_fixed_by_device,
                                                        displayedBandCount,
                                                    ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        if (aurora && eqBands.isNotEmpty()) {
                                            AuroraEqBands(eqBands, eqState.isUsable, eqViewModel::setCustomProfileBandGain)
                                        } else if (eqBands.isNotEmpty()) {
                                            EqualizerWaveform(
                                                bands = bandResponseValues,
                                                valueRange = eqBandCapabilities.bandRange,
                                                enabled = eqState.isUsable,
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(100.dp)
                                                        .padding(vertical = 8.dp),
                                            )
                                            eqBands.forEachIndexed { index, band ->
                                                EQBandSlider(
                                                    enabled = eqState.isUsable,
                                                    band = band,
                                                    onValueChange = { bandResponseValues[index] = it },
                                                    onValueChangeFinished = { bandGain ->
                                                        eqViewModel.setCustomProfileBandGain(
                                                            band.index,
                                                            bandGain,
                                                        )
                                                    },
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = stringResource(R.string.eq_empty_bands),
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if ((!aurora || auroraSoundPage) && virtualizer.supported) {
                            item {
                                var virtualizerStrength by remember(virtualizer.strength) {
                                    mutableFloatStateOf(virtualizer.strength)
                                }
                                SwitchCard(
                                    onCheckedChange = { eqViewModel.setVirtualizer(enabled = it) },
                                    checked = virtualizer.enabled && eqState.enabled,
                                    title = stringResource(R.string.virtualizer_label),
                                    icon = painterResource(R.drawable.ic_headphones_24dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    enabled = eqState.isUsable,
                                ) { cardContentPadding ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(cardContentPadding),
                                    ) {
                                        Slider(
                                            steps = 10,
                                            value = virtualizerStrength,
                                            onValueChange = { virtualizerStrength = it },
                                            onValueChangeFinished = {
                                                eqViewModel.setVirtualizer(strength = virtualizerStrength)
                                            },
                                            valueRange = virtualizer.strengthRange,
                                            enabled = eqState.isUsable,
                                            modifier = Modifier.weight(1f),
                                        )

                                        EQValueText(
                                            text = "${((virtualizerStrength * 100) / virtualizer.strengthRange.endInclusive).toInt()}%",
                                        )
                                    }
                                }
                            }
                        }

                        if ((!aurora || auroraSoundPage) && bassBoost.supported) {
                            item {
                                var bassBoostStrength by remember(bassBoost.strength) {
                                    mutableFloatStateOf(bassBoost.strength)
                                }
                                SwitchCard(
                                    onCheckedChange = { eqViewModel.setBassBoost(enabled = it) },
                                    checked = bassBoost.enabled && eqState.enabled,
                                    title = stringResource(R.string.bassboost_label),
                                    icon = painterResource(R.drawable.ic_edit_audio_24dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    enabled = eqState.isUsable,
                                ) { cardContentPadding ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(cardContentPadding),
                                    ) {
                                        Slider(
                                            steps = 10,
                                            value = bassBoostStrength,
                                            onValueChange = { bassBoostStrength = it },
                                            onValueChangeFinished = {
                                                eqViewModel.setBassBoost(strength = bassBoostStrength)
                                            },
                                            valueRange = bassBoost.strengthRange,
                                            enabled = eqState.isUsable,
                                            modifier = Modifier.weight(1f),
                                        )

                                        EQValueText(
                                            text = "${((bassBoostStrength * 100) / bassBoost.strengthRange.endInclusive).toInt()}%",
                                        )
                                    }
                                }
                            }
                        }

                        if ((!aurora || auroraSoundPage) && loudnessGain.supported) {
                            item {
                                var loudnessGainValue by remember(loudnessGain.gainInDb) {
                                    mutableFloatStateOf(loudnessGain.gainInDb)
                                }
                                SwitchCard(
                                    onCheckedChange = { eqViewModel.setLoudnessGain(enabled = it) },
                                    checked = loudnessGain.enabled && eqState.enabled,
                                    title = stringResource(R.string.loudness_enhancer),
                                    icon = painterResource(R.drawable.ic_volume_up_24dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    enabled = eqState.isUsable,
                                ) { cardContentPadding ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(cardContentPadding),
                                    ) {
                                        Slider(
                                            value = loudnessGainValue,
                                            onValueChange = {
                                                loudnessGainValue = it
                                            },
                                            onValueChangeFinished = {
                                                eqViewModel.setLoudnessGain(gain = loudnessGainValue)
                                            },
                                            valueRange = loudnessGain.gainRange,
                                            enabled = eqState.isUsable,
                                            modifier = Modifier.weight(1f),
                                        )

                                        EQValueText(
                                            text = "%.1f dB".format(Locale.ROOT, loudnessGainValue),
                                        )
                                    }
                                }
                            }
                        }

                        if ((!aurora || auroraSoundPage) && eqState.proMode) {
                            item {
                                SwitchCard(
                                    onCheckedChange = { eqViewModel.setCompressor(enabled = it) },
                                    checked = compressor.enabled && eqState.enabled,
                                    title = stringResource(R.string.compressor_label),
                                    icon = painterResource(R.drawable.ic_instant_mix_24dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    enabled = eqState.isUsable,
                                ) { cardContentPadding ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(cardContentPadding),
                                    ) {
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_threshold),
                                            value = compressor.threshold,
                                            range = compressor.thresholdRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(threshold = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_ratio),
                                            value = compressor.ratio,
                                            range = compressor.ratioRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(ratio = it) },
                                            format = "%.1f:1",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_attack_time),
                                            value = compressor.attackTimeMs,
                                            range = compressor.attackTimeRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(attackTimeMs = it) },
                                            unit = " ms",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_release_time),
                                            value = compressor.releaseTimeMs,
                                            range = compressor.releaseTimeRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(releaseTimeMs = it) },
                                            unit = " ms",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_knee_width),
                                            value = compressor.kneeWidth,
                                            range = compressor.kneeWidthRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(kneeWidth = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_noise_gate),
                                            value = compressor.noiseGateThreshold,
                                            range = compressor.noiseGateThresholdRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(noiseGateThreshold = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_pre_gain),
                                            value = compressor.preGain,
                                            range = compressor.preGainRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(preGain = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_post_gain),
                                            value = compressor.postGain,
                                            range = compressor.postGainRange,
                                            onValueChangeFinished = { eqViewModel.setCompressor(postGain = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        ResetButton(
                                            onClick = {
                                                eqViewModel.resetCompressor()
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if ((!aurora || auroraSoundPage) && eqState.proMode) {
                            item {
                                SwitchCard(
                                    onCheckedChange = { eqViewModel.setLimiter(enabled = it) },
                                    checked = limiter.enabled && eqState.enabled,
                                    title = stringResource(R.string.limiter_label),
                                    icon = painterResource(R.drawable.ic_instant_mix_24dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    enabled = eqState.isUsable,
                                ) { cardContentPadding ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(cardContentPadding),
                                    ) {
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_threshold),
                                            value = limiter.threshold,
                                            range = limiter.thresholdRange,
                                            onValueChangeFinished = { eqViewModel.setLimiter(threshold = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_ratio),
                                            value = limiter.ratio,
                                            range = limiter.ratioRange,
                                            onValueChangeFinished = { eqViewModel.setLimiter(ratio = it) },
                                            format = "%.1f:1",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_attack_time),
                                            value = limiter.attackTimeMs,
                                            range = limiter.attackTimeRange,
                                            onValueChangeFinished = { eqViewModel.setLimiter(attackTimeMs = it) },
                                            unit = " ms",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_release_time),
                                            value = limiter.releaseTimeMs,
                                            range = limiter.releaseTimeRange,
                                            onValueChangeFinished = { eqViewModel.setLimiter(releaseTimeMs = it) },
                                            unit = " ms",
                                            enabled = eqState.isUsable,
                                        )
                                        ParameterSlider(
                                            label = stringResource(R.string.eq_post_gain),
                                            value = limiter.postGain,
                                            range = limiter.postGainRange,
                                            onValueChangeFinished = { eqViewModel.setLimiter(postGain = it) },
                                            unit = " dB",
                                            enabled = eqState.isUsable,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        ResetButton(
                                            onClick = {
                                                eqViewModel.resetLimiter()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!aurora || auroraSoundPage) {
                        item {
                            TitledCard(
                                title = stringResource(R.string.replay_gain),
                                icon = painterResource(R.drawable.ic_sound_sampler_24dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) { cardContentPadding ->
                                Column(
                                    modifier = Modifier.padding(cardContentPadding),
                                ) {
                                    ReplayGainModeSelector(replayGain) {
                                        eqViewModel.setReplayGain(mode = it)
                                    }

                                    AnimatedVisibility(
                                        visible = replayGain.mode.isOn,
                                        modifier = Modifier.padding(top = 8.dp),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            if (!replayGain.constantVolume) {
                                                ReplayGainSwitchRow(
                                                    title = stringResource(R.string.rg_use_embedded_tags),
                                                    subtitle = stringResource(R.string.rg_use_embedded_tags_description),
                                                    checked = replayGain.useEmbeddedTags,
                                                    onCheckedChange = {
                                                        eqViewModel.setReplayGain(useEmbeddedTags = it)
                                                    },
                                                )
                                            }
                                            ReplayGainSwitchRow(
                                                title = stringResource(R.string.rg_constant_volume),
                                                subtitle = stringResource(R.string.rg_constant_volume_description),
                                                checked = replayGain.constantVolume,
                                                onCheckedChange = {
                                                    eqViewModel.setReplayGain(constantVolume = it)
                                                },
                                            )
                                            if (replayGain.constantVolume) {
                                                ParameterSlider(
                                                    label = stringResource(R.string.rg_constant_gain),
                                                    value = replayGain.preamp,
                                                    range = -15f..15f,
                                                    onValueChangeFinished = {
                                                        eqViewModel.setReplayGain(preamp = it)
                                                    },
                                                    format = "%+.1f",
                                                    unit = " dB",
                                                )
                                            } else {
                                                if (replayGain.useEmbeddedTags) {
                                                    ParameterSlider(
                                                        label = stringResource(R.string.rg_with_tag),
                                                        value = replayGain.preamp,
                                                        range = -15f..15f,
                                                        onValueChangeFinished = {
                                                            eqViewModel.setReplayGain(preamp = it)
                                                        },
                                                        format = "%+.1f",
                                                        unit = " dB",
                                                    )
                                                }
                                                ParameterSlider(
                                                    label = stringResource(R.string.rg_without_tag),
                                                    value = replayGain.preampWithoutGain,
                                                    range = -15f..15f,
                                                    onValueChangeFinished = {
                                                        eqViewModel.setReplayGain(preampWithoutGain = it)
                                                    },
                                                    format = "%+.1f",
                                                    unit = " dB",
                                                )
                                            }
                                            ParameterSlider(
                                                label = stringResource(R.string.rg_headroom),
                                                value = replayGain.headroomDb,
                                                range = 0f..12f,
                                                onValueChangeFinished = {
                                                    eqViewModel.setReplayGain(headroomDb = it)
                                                },
                                                format = "%.1f",
                                                unit = " dB",
                                            )
                                            if (!replayGain.constantVolume) {
                                                ReplayGainSwitchRow(
                                                    title = stringResource(R.string.rg_prevent_clipping),
                                                    subtitle = stringResource(R.string.rg_prevent_clipping_description),
                                                    checked = replayGain.preventClipping,
                                                    onCheckedChange = {
                                                        eqViewModel.setReplayGain(preventClipping = it)
                                                    },
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            ResetButton(
                                                onClick = {
                                                    eqViewModel.setReplayGain(
                                                        preamp = 0f,
                                                        preampWithoutGain = 0f,
                                                        headroomDb = 0f,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                    ReplayGainSwitchRow(
                                        title = stringResource(R.string.rg_skip_existing_tags),
                                        subtitle = stringResource(R.string.rg_skip_existing_tags_description),
                                        checked = skipExistingReplayGainTags,
                                        onCheckedChange = { checked ->
                                            skipExistingReplayGainTags = checked
                                            Preferences.replayGainSkipExistingTags = checked
                                        },
                                    )
                                }
                            }
                        }

                        if ((!aurora || auroraSoundPage) && reverb.supported) {
                            item {
                                ReverbCard(
                                    state = reverb,
                                    effectsAllowed = !eqState.isDisabledByReason,
                                    onEnabledChange = { eqViewModel.setReverb(enabled = it) },
                                    onPresetSelected = { eqViewModel.setReverb(preset = it) },
                                    onSettingsChange = {
                                        eqViewModel.setReverb(
                                            preset = ReverbPreset.Custom,
                                            settings = it,
                                        )
                                    },
                                    onReset = { eqViewModel.setReverb(preset = ReverbPreset.MediumRoom) },
                                )
                            }
                        }
                    }
                }
            }
            if (aurora && !eqState.usesSystemEqualizer) {
                HorizontalDivider(color = AuroraDesign.border)
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterChip(selected = !auroraSoundPage, onClick = { auroraSoundPage = false }, label = { Text(stringResource(R.string.aurora_eq_bands)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_equalizer_24dp), null) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp))
                    FilterChip(selected = auroraSoundPage, onClick = { auroraSoundPage = true }, label = { Text(stringResource(R.string.aurora_eq_sound)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_edit_audio_24dp), null) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AuroraEqBands(
    bands: List<EqBand>,
    enabled: Boolean,
    onGainChanged: (Int, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        bands.forEach { band ->
            key(band.index) {
                val slider = remember(band.index, band.valueRange) { SliderState(value = band.value, valueRange = band.valueRange) }
                val commit by rememberUpdatedState(onGainChanged)
                slider.onValueChangeFinished = { commit(band.index, slider.value) }
                LaunchedEffect(band.value) { slider.value = band.value }
                val frequency = remember(band) { band.readableFrequency }
                val gain = "%+.1f dB".format(Locale.ROOT, slider.value)
                Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(gain, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    VerticalSlider(
                        state = slider,
                        topToBottom = false,
                        enabled = enabled,
                        modifier =
                            Modifier.width(48.dp).height(220.dp).semantics {
                                contentDescription = frequency
                                stateDescription = gain
                            },
                    )
                    Text(frequency, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun EQBandSlider(
    enabled: Boolean,
    band: EqBand,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var bandLevel by remember(band.value) {
        mutableFloatStateOf(band.value)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
    ) {
        Text(
            text = band.readableFrequency,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(48.dp),
        )

        Slider(
            value = bandLevel,
            onValueChange = {
                bandLevel = it
                onValueChange(it)
            },
            onValueChangeFinished = { onValueChangeFinished(bandLevel) },
            valueRange = band.valueRange,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )

        EQValueText(
            text = "%+.1f dB".format(Locale.ROOT, bandLevel),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProfileSelectorDialog(
    profiles: List<EqProfile>,
    autoEqProfiles: List<AutoEqProfile>,
    selectedProfile: EqProfile,
    onSelectEqProfile: (EqProfile) -> Unit,
    onSelectAutoEqProfile: (AutoEqProfile) -> Unit,
    onEditEqProfile: (EqProfile) -> Unit,
    onDeleteEqProfile: (EqProfile) -> Unit,
    onDeleteAutoEqProfile: (AutoEqProfile) -> Unit,
    onImportAutoEqProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    var profilesMode by remember { mutableStateOf(ProfilesMode.EQ) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.select_profile),
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )

            Spacer(Modifier.height(16.dp))

            ButtonGroup(
                onSelected = { profilesMode = it },
                buttonItems = ProfilesMode.entries,
                buttonTextResolver = { stringResource(it.nameRes) },
                buttonStateResolver = { it == profilesMode },
            )

            Spacer(Modifier.height(8.dp))

            when (profilesMode) {
                ProfilesMode.EQ -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    ) {
                        itemsIndexed(profiles, key = { _, profile -> profile.name }) { index, profile ->
                            EqualizerProfileItem(
                                shapes = ListItemDefaults.segmentedShapes(index, profiles.size),
                                profile = profile,
                                isCurrentProfile = profile == selectedProfile,
                                onClick = { onSelectEqProfile(profile) },
                                onEditClick = { onEditEqProfile(profile) },
                                onDeleteClick = { onDeleteEqProfile(profile) },
                            )
                        }
                    }
                }

                ProfilesMode.AutoEq -> {
                    if (autoEqProfiles.isEmpty()) {
                        EmptyView(
                            icon = painterResource(R.drawable.ic_equalizer_24dp),
                            title = stringResource(R.string.no_autoeq_profiles),
                            button = {
                                Button(onClick = onImportAutoEqProfile) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_file_open_24dp),
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                    Text(stringResource(R.string.import_autoeq_profile))
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        ) {
                            itemsIndexed(autoEqProfiles, key = { _, profile -> profile.name }) { index, profile ->
                                AutoEqProfileItem(
                                    shapes = ListItemDefaults.segmentedShapes(index, autoEqProfiles.size),
                                    profile = profile,
                                    onClick = { onSelectAutoEqProfile(profile) },
                                    onDeleteClick = { onDeleteAutoEqProfile(profile) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSaverDialog(
    currentDevice: AudioDevice?,
    currentScreencastDisplay: ActiveScreencastDisplay?,
    onConfirm: (
        profileName: String,
        allowReplace: Boolean,
        associatedDevices: Set<AudioDeviceType>,
        associatedDeviceKeys: Set<String>,
        associatedDisplayKeys: Set<String>,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var allowReplace by remember { mutableStateOf(true) }
    val associatedDevices = remember { mutableStateSetOf<AudioDeviceType>() }
    val associatedDeviceKeys = remember { mutableStateSetOf<String>() }
    val associatedDisplayKeys = remember { mutableStateSetOf<String>() }

    InputDialog(
        icon = painterResource(R.drawable.ic_save_24dp),
        title = stringResource(R.string.save_profile_label),
        message = stringResource(R.string.please_enter_a_name_for_this_profile),
        inputHint = stringResource(R.string.profile_name),
        inputMaxLength = PRESET_NAME_MAX_LENGTH,
        additionalContent = {
            DialogCheckBox(
                text = stringResource(R.string.replace_profile_with_same_name),
                isChecked = allowReplace,
                onValueChange = { allowReplace = it },
            )

            Spacer(Modifier.height(4.dp))

            ProfileAssociationView(
                currentDevice = currentDevice,
                currentScreencastDisplay = currentScreencastDisplay,
                isChecked = { associatedDevices.contains(it) },
                onDeviceStateChange = { device, isChecked ->
                    if (isChecked) {
                        associatedDevices.add(device)
                    } else {
                        associatedDevices.remove(device)
                    }
                },
                isCurrentDeviceChecked = { associatedDeviceKeys.contains(it) },
                onCurrentDeviceChange = { deviceKey, isChecked ->
                    if (isChecked) {
                        associatedDeviceKeys.add(deviceKey)
                    } else {
                        associatedDeviceKeys.remove(deviceKey)
                    }
                },
                isCurrentDisplayChecked = { associatedDisplayKeys.contains(it) },
                onCurrentDisplayChange = { displayKey, isChecked ->
                    if (isChecked) {
                        associatedDisplayKeys.add(displayKey)
                    } else {
                        associatedDisplayKeys.remove(displayKey)
                    }
                },
            )
        },
        confirmButton = stringResource(R.string.action_save),
        onConfirm = { profileName ->
            onConfirm(
                profileName,
                allowReplace,
                associatedDevices,
                associatedDeviceKeys,
                associatedDisplayKeys,
            )
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun ProfileEditorDialog(
    profile: EqProfile,
    currentDevice: AudioDevice?,
    currentScreencastDisplay: ActiveScreencastDisplay?,
    onConfirm: (String, Set<AudioDeviceType>, Set<String>, Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val mutableAssociations = remember { mutableStateSetOf(*profile.associations.toTypedArray()) }
    val mutableDeviceKeys = remember { mutableStateSetOf(*profile.associatedDeviceKeys.toTypedArray()) }
    val mutableDisplayKeys = remember { mutableStateSetOf(*profile.associatedDisplayKeys.toTypedArray()) }

    InputDialog(
        icon = painterResource(R.drawable.ic_edit_24dp),
        title = stringResource(R.string.edit_profile_label),
        message = stringResource(R.string.please_enter_a_name_for_this_profile),
        inputHint = stringResource(R.string.profile_name),
        inputPrefill = profile.name,
        inputMaxLength = PRESET_NAME_MAX_LENGTH,
        additionalContent = {
            ProfileAssociationView(
                currentDevice = currentDevice,
                currentScreencastDisplay = currentScreencastDisplay,
                isChecked = { mutableAssociations.contains(it) },
                onDeviceStateChange = { device, isChecked ->
                    if (isChecked) {
                        mutableAssociations.add(device)
                    } else {
                        mutableAssociations.remove(device)
                    }
                },
                isCurrentDeviceChecked = { mutableDeviceKeys.contains(it) },
                onCurrentDeviceChange = { deviceKey, isChecked ->
                    if (isChecked) {
                        mutableDeviceKeys.add(deviceKey)
                    } else {
                        mutableDeviceKeys.remove(deviceKey)
                    }
                },
                isCurrentDisplayChecked = { mutableDisplayKeys.contains(it) },
                onCurrentDisplayChange = { displayKey, isChecked ->
                    if (isChecked) {
                        mutableDisplayKeys.add(displayKey)
                    } else {
                        mutableDisplayKeys.remove(displayKey)
                    }
                },
            )
        },
        confirmButton = stringResource(R.string.action_save),
        onConfirm = { input -> onConfirm(input, mutableAssociations, mutableDeviceKeys, mutableDisplayKeys) },
        onDismiss = onDismiss,
    )
}

@Composable
private fun ProfileCheckDialog(
    icon: Painter,
    title: String,
    message: String,
    confirmButton: String,
    profiles: List<EqProfile>,
    onDismiss: () -> Unit,
    onConfirm: (List<EqProfile>) -> Unit,
) {
    val selectedProfiles =
        remember {
            mutableStateListOf<EqProfile>()
                .apply { addAll(profiles.filterNot { it.isCustom }) }
        }

    AlertDialog(
        icon = {
            Icon(
                painter = icon,
                contentDescription = null,
            )
        },
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )

                LazyColumn {
                    items(profiles, key = { it.name }) { profile ->
                        if (profile.isCustom.not()) {
                            val isChecked = selectedProfiles.contains(profile)
                            DialogListItemWithCheckBox(
                                title = profile.name,
                                onClick = {
                                    if (isChecked) {
                                        selectedProfiles.remove(profile)
                                    } else {
                                        selectedProfiles.add(profile)
                                    }
                                },
                                isSelected = isChecked,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedProfiles) },
                enabled = selectedProfiles.isNotEmpty(),
            ) {
                Text(confirmButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        onDismissRequest = onDismiss,
    )
}

@Composable
private fun ProfileAssociationView(
    currentDevice: AudioDevice?,
    currentScreencastDisplay: ActiveScreencastDisplay?,
    isChecked: (AudioDeviceType) -> Boolean,
    onDeviceStateChange: (AudioDeviceType, Boolean) -> Unit,
    isCurrentDeviceChecked: (String) -> Boolean,
    onCurrentDeviceChange: (String, Boolean) -> Unit,
    isCurrentDisplayChecked: (String) -> Boolean,
    onCurrentDisplayChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    OutlinedCard(
        shape = RoundedCornerShape(8.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.use_with_devices_title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.secondary,
            modifier =
                Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 12.dp),
        )

        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
        )

        currentDevice
            ?.takeIf { it.deviceKey != null }
            ?.let { device ->
                val deviceKey = device.deviceKey ?: return@let
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = isCurrentDeviceChecked(deviceKey),
                                onValueChange = { checked ->
                                    onCurrentDeviceChange(deviceKey, checked)
                                },
                                role = Role.Checkbox,
                            ).padding(12.dp),
                ) {
                    Icon(
                        painter = painterResource(device.type.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )

                    Text(
                        text =
                            stringResource(
                                R.string.use_with_current_device,
                                device.getDeviceName(context),
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Checkbox(
                        checked = isCurrentDeviceChecked(deviceKey),
                        onCheckedChange = null,
                    )
                }

                HorizontalDivider()
            }

        currentScreencastDisplay?.let { display ->
            val displayKey = display.associationKey
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isCurrentDisplayChecked(displayKey),
                            onValueChange = { checked ->
                                onCurrentDisplayChange(displayKey, checked)
                            },
                            role = Role.Checkbox,
                        ).padding(12.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_screencast_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp),
                )

                Text(
                    text =
                        stringResource(
                            R.string.use_with_current_screencast_display,
                            display.name,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Checkbox(
                    checked = isCurrentDisplayChecked(displayKey),
                    onCheckedChange = null,
                )
            }

            HorizontalDivider()
        }

        AudioDeviceType.entries
            .filterNot { it == AudioDeviceType.Unknown }
            .forEach { device ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = isChecked(device),
                                onValueChange = { isChecked ->
                                    onDeviceStateChange(device, isChecked)
                                },
                                role = Role.Checkbox,
                            ).padding(12.dp),
                ) {
                    Icon(
                        painter = painterResource(device.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(device.nameRes),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                        )
                    }

                    Checkbox(
                        checked = isChecked(device),
                        onCheckedChange = null,
                    )
                }
            }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EqualizerProfileItem(
    profile: EqProfile,
    shapes: ListItemShapes,
    isCurrentProfile: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        selected = isCurrentProfile,
        shapes = shapes,
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                contentDescription = null,
            )
        },
        trailingContent = {
            if (!profile.isCustom) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_24dp),
                            contentDescription = "Edit profile ${profile.getName(LocalContext.current)}",
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_24dp),
                            contentDescription = "Delete profile ${profile.getName(LocalContext.current)}",
                        )
                    }
                }
            }
        },
        supportingContent = {
            Text(
                text = profile.getDescription(LocalContext.current),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier,
    ) {
        Text(
            text = profile.getName(LocalContext.current),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AutoEqProfileItem(
    profile: AutoEqProfile,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                contentDescription = null,
            )
        },
        trailingContent = {
            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_24dp),
                    contentDescription = "Delete profile ${profile.name}",
                )
            }
        },
        modifier = modifier,
    ) {
        Text(
            text = profile.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EngineSelectorDialog(
    currentEngine: EqEngineMode,
    hasSystemEqualizer: Boolean,
    onConfirm: (EqEngineMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMode by remember { mutableStateOf(currentEngine) }
    val selectableEngines =
        remember(currentEngine, hasSystemEqualizer) {
            EqEngineMode.entries.filter { mode ->
                when (mode) {
                    EqEngineMode.Basic -> true
                    EqEngineMode.DynamicsProcessing -> EqEngineMode.isSwitchingSupported() || mode == currentEngine
                    EqEngineMode.System -> hasSystemEqualizer || mode == currentEngine
                }
            }
        }

    AlertDialog(
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_equalizer_24dp),
                contentDescription = null,
            )
        },
        title = { Text(stringResource(R.string.set_eq_engine_title)) },
        text = {
            LazyColumn {
                items(selectableEngines) { mode ->
                    DialogListItemWithRadio(
                        onClick = { selectedMode = mode },
                        isSelected = mode == selectedMode,
                        title = stringResource(mode.titleRes),
                        subtitle = stringResource(mode.descriptionRes),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)),
                    )
                }

                item {
                    Spacer(Modifier.height(16.dp))
                }

                item {
                    TipView(
                        text = stringResource(R.string.set_eq_engine_reset_warning),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedMode) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        onDismissRequest = onDismiss,
    )
}

@Composable
private fun ReplayGainSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun ReplayGainModeSelector(
    replayGain: ReplayGainState,
    onModeSelected: (ReplayGainMode) -> Unit,
) {
    ButtonGroup(
        onSelected = onModeSelected,
        buttonItems = replayGain.availableModes.toList(),
        buttonStateResolver = { mode -> mode == replayGain.mode },
        buttonIconResolver = { mode, isChecked ->
            if (isChecked) {
                when (mode) {
                    ReplayGainMode.Album -> painterResource(R.drawable.ic_album_24dp)
                    ReplayGainMode.Track -> painterResource(R.drawable.ic_music_note_24dp)
                    else -> null
                }
            } else {
                null
            }
        },
        buttonTextResolver = { mode ->
            when (mode) {
                ReplayGainMode.Album -> stringResource(R.string.album)
                ReplayGainMode.Track -> stringResource(R.string.track)
                else -> stringResource(R.string.label_none)
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun ParameterSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: (Float) -> Unit,
    format: String = "%.1f",
    unit: String = "",
    enabled: Boolean = true,
) {
    var paramLevel by remember(value) {
        mutableFloatStateOf(value)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = paramLevel,
                onValueChange = { paramLevel = it },
                onValueChangeFinished = { onValueChangeFinished(paramLevel) },
                valueRange = range,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )

            EQValueText(
                text = (format + unit).format(Locale.ROOT, paramLevel),
            )
        }
    }
}

@Composable
private fun EQValueText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
        maxLines = 1,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier.width(56.dp),
    )
}

@Composable
internal fun ResetButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_restart_alt_24dp),
            contentDescription = null,
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.reset_action))
    }
}
