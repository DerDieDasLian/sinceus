package app.sinceus.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.sinceus.BuildConfig
import app.sinceus.data.FolderSync
import app.sinceus.data.LoveSettings
import app.sinceus.data.Pairing

/** Was die gemeinsamen Einstellungen auf Android zusätzlich zeigen: Abgleich, Sprache, Schriften, Updates */
@Composable
fun androidSettingsPlatform(
    settings: LoveSettings,
    /** Gewählte App-Sprache, "" = wie das Handy */
    language: String = "",
    onLanguage: (String) -> Unit = {},
    onFont: (String) -> Unit = {},
    /** Kopplung für den Abgleich, null = nicht gekoppelt */
    pairing: Pairing? = null,
    sync: SyncActions = SyncActions(),
    folderSync: FolderSync.State? = null,
): SettingsPlatform {
    val context = LocalContext.current
    return SettingsPlatform(
        versionName = BuildConfig.VERSION_NAME,
        source = BuildConfig.FLAVOR,
        bugUrl = Feedback.bugUrl(),
        onMailBug = { Feedback.mailBug(context) },
        updateCheck = BuildConfig.UPDATE_CHECK,
        supportLink = BuildConfig.SUPPORT_LINK,
        appLock = true,
        autoBackup = true,
        lockedFiles = true,
        widgets = true,
        testNotification = true,
        syncPage = { SyncPage(settings, pairing, sync, folderSync) },
        syncPaired = pairing != null,
        languageLabel = languageLabel(language),
        languageDialog = { onDismiss ->
            LanguageDialog(language, onDismiss = onDismiss) {
                onDismiss()
                onLanguage(it)
            }
        },
        fontLabel = AppFonts.find(settings.font).label(),
        fontPage = { onClose -> FontPage(settings.font, onSelect = onFont, onClose = onClose) },
    )
}
