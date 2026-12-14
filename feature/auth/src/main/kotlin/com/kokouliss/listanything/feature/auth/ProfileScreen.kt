package com.kokouliss.listanything.feature.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.text.format.DateFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kokouliss.listanything.core.domain.model.User
import com.kokouliss.listanything.core.ui.component.AnyKindWordmark
import android.app.KeyguardManager
import androidx.navigation3.runtime.NavKey
import com.kokouliss.listanything.core.ui.R as CoreR
import com.kokouliss.listanything.core.ui.TextScales
import com.kokouliss.listanything.core.ui.component.ToggleRow
import com.kokouliss.listanything.core.ui.devicePrefs
import com.kokouliss.listanything.core.ui.component.AppIcon
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.component.ChoiceRow
import com.kokouliss.listanything.core.ui.component.BackButton
import com.kokouliss.listanything.core.ui.component.ConfirmDialog
import com.kokouliss.listanything.core.ui.component.InitialAvatar
import com.kokouliss.listanything.core.ui.component.TextInputDialog
import com.kokouliss.listanything.core.ui.component.pageWidth
import com.kokouliss.listanything.core.ui.theme.ListAnythingTheme
import ds.tokens.DsSpace
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/**
 * Language tag to the language's own name, which is not translated. Keep in step with the
 * values-xx folders and with app/src/main/res/xml/locales_config.xml.
 */
private val Languages = listOf("en" to "English", "el" to "Ελληνικά")

/** The tag that means "follow the phone's language". */
private const val SYSTEM_LANGUAGE = ""

/** The choices under Appearance: an AppCompatDelegate night mode and its label. */
private val NightModes = listOf(
    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM to R.string.feature_auth_same_as_phone,
    AppCompatDelegate.MODE_NIGHT_NO to R.string.feature_auth_appearance_light,
    AppCompatDelegate.MODE_NIGHT_YES to R.string.feature_auth_appearance_dark,
)

@Composable
internal fun ProfileRoute(
    onBack: () -> Unit,
    onOpen: (NavKey) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    nameViewModel: NameViewModel = hiltViewModel(),
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val nameState by nameViewModel.state.collectAsStateWithLifecycle()
    val deleteState by viewModel.deleteState.collectAsStateWithLifecycle()
    val verificationSent by viewModel.verificationSent.collectAsStateWithLifecycle()
    val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val photoFailed by viewModel.photoFailed.collectAsStateWithLifecycle()
    val keepFailed by viewModel.keepFailed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    // Kept here as well: a choice that looks the same as before, such as Light on a light phone,
    // does not restart the activity.
    var nightMode by remember { mutableIntStateOf(AppCompatDelegate.getDefaultNightMode()) }
    ProfileScreen(
        user = user,
        // Not observed: choosing a language restarts the activity, which reads this again.
        languageTag = AppCompatDelegate.getApplicationLocales()[0]?.language ?: SYSTEM_LANGUAGE,
        nightMode = nightMode,
        onLanguageChange = { tag ->
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        },
        onNightModeChange = { mode ->
            nightMode = mode
            saveNightMode(context, mode)
        },
        onSignOut = viewModel::signOut,
        deleteState = deleteState,
        onDeleteAccount = {
            scope.launch {
                // Google's account sheet stands in for "are you sure it is you": Firebase wants a
                // fresh sign-in before it deletes an account.
                val result = activity?.let { requestGoogleIdToken(it) }
                if (result != GoogleSignInResult.Cancelled) viewModel.deleteAccount((result as? GoogleSignInResult.Success)?.idToken)
            }
        },
        onDeleteWithPassword = viewModel::deleteAccountWithPassword,
        verificationSent = verificationSent,
        onSendVerification = viewModel::sendVerificationEmail,
        reminderHour = reminderHour,
        onReminderHourChange = viewModel::setReminderHour,
        onBack = onBack,
        onChangeName = nameViewModel::open,
        photoFailed = photoFailed,
        onSetPhoto = viewModel::setPhoto,
        onOpen = onOpen,
        keepFailed = keepFailed,
        onKeepLists = {
            scope.launch {
                val result = activity?.let { requestGoogleIdToken(it) }
                if (result != GoogleSignInResult.Cancelled) viewModel.keepLists((result as? GoogleSignInResult.Success)?.idToken)
            }
        },
    )
    NameDialog(nameState, user?.name, onSave = nameViewModel::save, onClose = nameViewModel::close)
}

@Composable
internal fun ProfileScreen(
    user: User?,
    languageTag: String,
    nightMode: Int,
    onLanguageChange: (String) -> Unit,
    onNightModeChange: (Int) -> Unit,
    onSignOut: () -> Unit,
    deleteState: DeleteState,
    onDeleteAccount: () -> Unit,
    onDeleteWithPassword: (String) -> Unit,
    verificationSent: Boolean,
    onSendVerification: () -> Unit,
    onBack: () -> Unit,
    reminderHour: Int = 9,
    onReminderHourChange: (Int) -> Unit = {},
    onChangeName: () -> Unit = {},
    photoFailed: Boolean = false,
    onSetPhoto: (photoUri: String?) -> Unit = {},
    onOpen: (NavKey) -> Unit = {},
    keepFailed: Boolean = false,
    onKeepLists: () -> Unit = {},
) {
    val prefs = devicePrefs()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val noScreenLock = stringResource(R.string.feature_auth_app_lock_no_screen_lock)
    val isGuest = user?.isGuest == true
    val title = stringResource(R.string.feature_auth_profile_title)
    val snackbarHostState = remember { SnackbarHostState() }
    // The system's own photo picker, which needs no permission.
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSetPhoto(uri.toString())
    }
    var pickingHour by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var askPassword by rememberSaveable { mutableStateOf(false) }
    val usesPassword = user?.usesPassword == true
    Scaffold(
        modifier = Modifier.semantics { paneTitle = title },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { BackButton(onBack) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.padding(padding).pageWidth().verticalScroll(rememberScrollState())) {
            val name = user?.name.orEmpty()
            ListItem(
                leadingContent = { InitialAvatar(name, size = 56.dp, photo = user?.photo) },
                headlineContent = { Text(name, style = MaterialTheme.typography.titleLarge) },
                supportingContent = user?.email?.let { email -> { Text(email) } },
                trailingContent = { AppIcon(AppIcons.Edit, null) },
                modifier = Modifier.clickable(
                    enabled = user != null,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.feature_auth_change_name),
                    onClick = onChangeName,
                ),
            )
            ListItem(
                leadingContent = { AppIcon(AppIcons.Camera, null) },
                headlineContent = { Text(stringResource(R.string.feature_auth_profile_photo)) },
                supportingContent = {
                    Text(
                        stringResource(if (photoFailed) R.string.feature_auth_profile_photo_failed else R.string.feature_auth_profile_photo_text),
                        color = if (photoFailed) MaterialTheme.colorScheme.error else Color.Unspecified,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                },
                trailingContent = if (user?.photo != null) {
                    { TextButton(onClick = { onSetPhoto(null) }) { Text(stringResource(R.string.feature_auth_profile_photo_remove)) } }
                } else {
                    null
                },
                modifier = Modifier.clickable(
                    enabled = user != null,
                    role = Role.Button,
                    onClick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                ),
            )
            // A guest's lists live with this install alone until an account takes them over.
            if (isGuest) {
                ListItem(
                    leadingContent = { AppIcon(AppIcons.Lock, null) },
                    headlineContent = { Text(stringResource(R.string.feature_auth_keep_lists)) },
                    supportingContent = {
                        Text(
                            stringResource(if (keepFailed) R.string.feature_auth_keep_lists_failed else R.string.feature_auth_keep_lists_text),
                            color = if (keepFailed) MaterialTheme.colorScheme.error else Color.Unspecified,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    },
                    modifier = Modifier.clickable(role = Role.Button, onClick = onKeepLists),
                )
            }
            // Invites by email only reach a confirmed address, so an unconfirmed one says so here.
            if (user != null && !user.emailVerified && !isGuest) {
                ListItem(
                    leadingContent = { AppIcon(AppIcons.Mail, null) },
                    headlineContent = { Text(stringResource(R.string.feature_auth_confirm_email)) },
                    supportingContent = {
                        Text(
                            if (verificationSent) stringResource(R.string.feature_auth_confirm_email_sent)
                            else stringResource(R.string.feature_auth_confirm_email_text, user.email.orEmpty()),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    },
                    modifier = Modifier.clickable(enabled = !verificationSent, role = Role.Button, onClick = onSendVerification),
                )
            }
            HorizontalDivider()

            ChoiceRow(
                title = stringResource(R.string.feature_auth_appearance),
                options = NightModes.map { (mode, label) -> mode to stringResource(label) },
                selected = nightMode,
                onSelect = onNightModeChange,
                icon = AppIcons.Palette,
            )
            ChoiceRow(
                title = stringResource(R.string.feature_auth_text_size),
                options = TextScales.zip(TextSizeLabels) { scale, label -> scale to stringResource(label) },
                selected = prefs.textScale,
                onSelect = { prefs.textScale = it },
                icon = AppIcons.TextSize,
            )
            AboutRow(AppIcons.Swipe, R.string.feature_auth_look) { onOpen(LookKey) }
            ChoiceRow(
                title = stringResource(R.string.feature_auth_language),
                options = listOf(SYSTEM_LANGUAGE to stringResource(R.string.feature_auth_same_as_phone)) + Languages,
                selected = languageTag,
                onSelect = onLanguageChange,
                icon = AppIcons.Language,
            )
            val time = LocalTime.of(reminderHour, 0).format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"))
            ListItem(
                leadingContent = { AppIcon(AppIcons.Alarm, null) },
                headlineContent = { Text(stringResource(R.string.feature_auth_daily_reminder, time)) },
                supportingContent = { Text(stringResource(R.string.feature_auth_daily_reminder_hint)) },
                modifier = Modifier.clickable(role = Role.Button, onClick = { pickingHour = true }),
            )
            AboutRow(AppIcons.Help, R.string.feature_auth_reminders_help) { onOpen(RemindersHelpKey) }
            HorizontalDivider(Modifier.padding(vertical = DsSpace.space8))

            ToggleRow(
                title = stringResource(R.string.feature_auth_app_lock),
                checked = prefs.appLock,
                onChange = { on ->
                    // Without a screen lock on the phone there is nothing to ask for.
                    if (on && context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure != true) {
                        scope.launch { snackbarHostState.showSnackbar(noScreenLock) }
                    } else {
                        prefs.appLock = on
                    }
                },
                icon = AppIcons.Lock,
                hint = stringResource(R.string.feature_auth_app_lock_hint),
            )
            ToggleRow(
                title = stringResource(R.string.feature_auth_hide_reminder_text),
                checked = prefs.hideReminderText,
                onChange = { prefs.hideReminderText = it },
                icon = AppIcons.NotificationsOff,
                hint = stringResource(R.string.feature_auth_hide_reminder_text_hint),
            )
            AboutRow(AppIcons.Sync, R.string.feature_auth_data) { onOpen(DataKey) }
            HorizontalDivider(Modifier.padding(top = DsSpace.space8))

            AboutRows(snackbarHostState, onOpen)
            HorizontalDivider(Modifier.padding(top = DsSpace.space8))

            ListItem(
                leadingContent = { AppIcon(AppIcons.Logout, null) },
                headlineContent = { Text(stringResource(R.string.feature_auth_sign_out)) },
                modifier = Modifier.clickable(role = Role.Button, onClick = { confirmSignOut = true }),
            )
            val deleting = deleteState == DeleteState.Deleting
            // A guest has no account to delete: signing out already takes their lists with it.
            if (!isGuest) ListItem(
                leadingContent = { AppIcon(AppIcons.Delete, null, tint = MaterialTheme.colorScheme.error) },
                headlineContent = { Text(stringResource(R.string.feature_auth_delete_account), color = MaterialTheme.colorScheme.error) },
                supportingContent = if (deleteState == DeleteState.Failed) {
                    {
                        Text(
                            stringResource(
                                if (usesPassword) R.string.feature_auth_delete_account_failed_password
                                else R.string.feature_auth_delete_account_failed,
                            ),
                        )
                    }
                } else {
                    null
                },
                trailingContent = if (deleting) {
                    { CircularProgressIndicator(Modifier.size(DsSpace.sizeIconLg)) }
                } else {
                    null
                },
                modifier = Modifier.clickable(enabled = !deleting, role = Role.Button, onClick = { confirmDelete = true }),
            )
            // The maker, said once to a screen reader: the wordmark alone would say only "AnyKind".
            val maker = stringResource(R.string.feature_auth_maker)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = DsSpace.space24)
                    .clearAndSetSemantics { contentDescription = maker },
            ) {
                AnyKindWordmark()
                Text(
                    maker,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = DsSpace.space8),
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.feature_auth_delete_account),
            text = stringResource(
                if (usesPassword) R.string.feature_auth_delete_account_confirm_text_password
                else R.string.feature_auth_delete_account_confirm_text,
            ),
            confirmLabel = stringResource(CoreR.string.core_ui_delete),
            onConfirm = {
                confirmDelete = false
                // Firebase wants a fresh proof that it is them: their password, or Google's account sheet.
                if (usesPassword) askPassword = true else onDeleteAccount()
            },
            onDismiss = { confirmDelete = false },
        )
    }
    if (askPassword) {
        TextInputDialog(
            title = stringResource(R.string.feature_auth_confirm_its_you),
            label = stringResource(R.string.feature_auth_password),
            confirmLabel = stringResource(CoreR.string.core_ui_delete),
            onConfirm = { password ->
                askPassword = false
                onDeleteWithPassword(password)
            },
            onDismiss = { askPassword = false },
            maxLength = 128,
            isPassword = true,
        )
    }
    if (pickingHour) {
        // Only the hour counts: the reminder comes on the hour.
        val picked = rememberTimePickerState(initialHour = reminderHour, initialMinute = 0, is24Hour = DateFormat.is24HourFormat(LocalContext.current))
        AlertDialog(
            onDismissRequest = { pickingHour = false },
            title = { Text(stringResource(R.string.feature_auth_remind_at)) },
            text = { TimePicker(picked) },
            confirmButton = {
                TextButton(onClick = {
                    onReminderHourChange(picked.hour)
                    pickingHour = false
                }) { Text(stringResource(CoreR.string.core_ui_save)) }
            },
            dismissButton = { TextButton(onClick = { pickingHour = false }) { Text(stringResource(CoreR.string.core_ui_cancel)) } },
        )
    }
    if (confirmSignOut) {
        ConfirmDialog(
            title = stringResource(R.string.feature_auth_sign_out),
            text = stringResource(if (isGuest) R.string.feature_auth_sign_out_guest_text else R.string.feature_auth_sign_out_confirm_text),
            confirmLabel = stringResource(R.string.feature_auth_sign_out),
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}

/** Help, the store page and the legal pages: the rows about the app, not about the account. */
@Composable
private fun AboutRows(snackbarHostState: SnackbarHostState, onOpen: (NavKey) -> Unit) {
    val context = LocalContext.current
    val devicePrefs = devicePrefs()
    val scope = rememberCoroutineScope()
    val noApp = stringResource(R.string.feature_auth_no_app)
    val start = { intent: Intent ->
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            scope.launch { snackbarHostState.showSnackbar(noApp) }
        }
    }
    val open = { url: String -> start(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    // On a phone with Google Play this link opens the Play app on the page where stars are given.
    val storePage = storePage(context)
    val feedback = feedbackMail(context, stringResource(R.string.feature_auth_feedback_subject), stringResource(R.string.feature_auth_feedback_ask))
    val unseen = remember { devicePrefs.seenVersion < appVersion(context).first }
    val shareText = stringResource(R.string.feature_auth_share_app_text, storePage)
    val privacyUrl = stringResource(R.string.feature_auth_privacy_url)
    val termsUrl = stringResource(R.string.feature_auth_terms_url)
    AboutRow(AppIcons.New, if (unseen) R.string.feature_auth_whats_new_unseen else R.string.feature_auth_whats_new) { onOpen(WhatsNewKey) }
    AboutRow(AppIcons.Help, R.string.feature_auth_help) { onOpen(HelpKey) }
    AboutRow(AppIcons.Star, R.string.feature_auth_rate, leavesApp = true) { open(storePage) }
    AboutRow(AppIcons.Share, R.string.feature_auth_share_app) {
        start(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText), null))
    }
    AboutRow(AppIcons.Feedback, R.string.feature_auth_feedback, leavesApp = true) { start(feedback) }
    // Play's own page for joining the test versions of an app.
    AboutRow(AppIcons.Download, R.string.feature_auth_beta, leavesApp = true) { open("https://play.google.com/apps/testing/${context.packageName}") }
    AboutRow(AppIcons.Policy, R.string.feature_auth_privacy, leavesApp = true) { open(privacyUrl) }
    AboutRow(AppIcons.Description, R.string.feature_auth_terms, leavesApp = true) { open(termsUrl) }
}

@Composable
private fun AboutRow(@DrawableRes icon: Int, @StringRes title: Int, leavesApp: Boolean = false, onClick: () -> Unit) {
    ListItem(
        leadingContent = { AppIcon(icon, null) },
        headlineContent = { Text(stringResource(title)) },
        // Says before the tap that the row leaves the app; a screen reader hears it in the click label.
        trailingContent = if (leavesApp) {
            { AppIcon(AppIcons.OpenInNew, null) }
        } else {
            null
        },
        modifier = Modifier.clickable(
            role = Role.Button,
            onClickLabel = if (leavesApp) stringResource(R.string.feature_auth_open_outside) else null,
            onClick = onClick,
        ),
    )
}

@PreviewLightDark
@Composable
private fun ProfileScreenPreview() {
    ListAnythingTheme {
        ProfileScreen(
            user = User("u1", "Panos", "panos@example.com"),
            languageTag = "el",
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            onLanguageChange = {},
            onNightModeChange = {},
            onSignOut = {},
            deleteState = DeleteState.Idle,
            onDeleteAccount = {},
            onDeleteWithPassword = {},
            verificationSent = false,
            onSendVerification = {},
            onBack = {},
        )
    }
}
