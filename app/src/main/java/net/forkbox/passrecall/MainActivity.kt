package net.forkbox.passrecall

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.forkbox.passrecall.data.BackupCodec
import net.forkbox.passrecall.notification.AlarmScheduler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import net.forkbox.passrecall.notification.HibernationHelper
import net.forkbox.passrecall.notification.NotificationHelper
import net.forkbox.passrecall.ui.components.AddEditCardDialog
import net.forkbox.passrecall.ui.components.AllCaughtUpCard
import net.forkbox.passrecall.ui.components.BackupRestoreDialog
import net.forkbox.passrecall.ui.components.DeleteTargetConfirmDialog
import net.forkbox.passrecall.ui.components.HibernationHealthCard
import net.forkbox.passrecall.ui.components.ImportConfirmDialog
import net.forkbox.passrecall.ui.components.ImportErrorDialog
import net.forkbox.passrecall.ui.components.OnboardingDialog
import net.forkbox.passrecall.ui.components.ReviewDialog
import net.forkbox.passrecall.ui.components.SecondaryCardsSection
import net.forkbox.passrecall.ui.components.SpotlightCard
import net.forkbox.passrecall.ui.components.StatsSection
import net.forkbox.passrecall.ui.theme.MyApplicationTheme
import net.forkbox.passrecall.ui.theme.PassRecallTheme
import net.forkbox.passrecall.ui.util.EmulatorDetector

class MainActivity : ComponentActivity() {

    private val viewModel: net.forkbox.passrecall.ui.viewmodel.PasswordRecallViewModel by viewModels {
        net.forkbox.passrecall.ui.viewmodel.PasswordRecallViewModel.Factory(
            (application as PassRecallApplication).repository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        handleIntent(intent, allowBackupUri = savedInstanceState == null)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val useLightSystemBars = uiState.isHighContrast && !isSystemDark

            DisposableEffect(useLightSystemBars) {
                val systemBarStyle = if (useLightSystemBars) {
                    androidx.activity.SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                } else {
                    androidx.activity.SystemBarStyle.dark(
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = systemBarStyle,
                    navigationBarStyle = systemBarStyle
                )
                onDispose {}
            }

            MyApplicationTheme(
                highContrast = uiState.isHighContrast,
                darkTheme = isSystemDark
            ) {
                PassRecallApp(viewModel = viewModel, uiState = uiState)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        NotificationHelper.dismissNotification(this)
        val app = application as PassRecallApplication
        lifecycleScope.launch(Dispatchers.IO) {
            app.repository.checkMonthlyVacuum()
        }
    }

    override fun onStop() {
        super.onStop()
        val app = application as PassRecallApplication
        lifecycleScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val dueCards = app.repository.getCardsDueBefore(now)
            if (dueCards.isNotEmpty()) {
                // If user backgrounds or exits the app with reviews still due, resurface reminder in 5 minutes
                val resurfaceTime = now + (5 * 60 * 1000L)
                AlarmScheduler.scheduleNextAlarm(this@MainActivity, resurfaceTime)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent, allowBackupUri = true)
    }

    private fun handleIntent(intent: Intent?, allowBackupUri: Boolean) {
        if (intent == null) return
        val openReview = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_REVIEW, false)
        val cardId = intent.getLongExtra(NotificationHelper.EXTRA_CARD_ID, -1L)
        if (openReview) {
            // Dismiss active notification when entered via notification
            NotificationHelper.dismissNotification(this)
            val app = application as PassRecallApplication
            lifecycleScope.launch {
                val card = if (cardId != -1L) app.repository.getCardById(cardId) else null
                if (card != null) {
                    viewModel.startReview(card)
                } else {
                    val firstCard = viewModel.uiState.value.allCards.firstOrNull()
                    if (firstCard != null) {
                        viewModel.startReview(firstCard)
                    }
                }
            }
        }

        if (allowBackupUri) {
            val incomingUri: Uri? = when (intent.action) {
                Intent.ACTION_SEND -> {
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                }
                Intent.ACTION_VIEW -> intent.data
                else -> null
            }

            if (incomingUri != null) {
                lifecycleScope.launch {
                    val readResult = withContext(Dispatchers.IO) {
                        readBackupTextFromUri(this@MainActivity, incomingUri)
                    }
                    readResult.onSuccess { rawJson ->
                        viewModel.prepareImportFromJson(rawJson)
                    }.onFailure { err ->
                        viewModel.reportImportError(
                            "Could not read shared file: ${err.message ?: "Access error"}"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassRecallApp(
    viewModel: net.forkbox.passrecall.ui.viewmodel.PasswordRecallViewModel,
    uiState: net.forkbox.passrecall.ui.viewmodel.RecallUiState = viewModel.uiState.collectAsStateWithLifecycle().value
) {
    val colors = PassRecallTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val isEmulator = remember { EmulatorDetector.isEmulator() }

    var scheduleTickTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val (dueCards, upcomingCards) = remember(uiState.allCards, scheduleTickTime) {
        val now = maxOf(scheduleTickTime, System.currentTimeMillis())
        val due = mutableListOf<net.forkbox.passrecall.model.PasswordCard>()
        val upcoming = mutableListOf<net.forkbox.passrecall.model.PasswordCard>()
        for (card in uiState.allCards) {
            if (card.nextReviewDue <= now) due.add(card) else upcoming.add(card)
        }
        due to upcoming
    }

    val nextDueTimestamp = remember(upcomingCards) {
        upcomingCards.minOfOrNull { it.nextReviewDue }
    }

    LaunchedEffect(nextDueTimestamp) {
        if (nextDueTimestamp != null) {
            val waitMillis = (nextDueTimestamp - System.currentTimeMillis()).coerceAtLeast(0L) + 50L
            delay(waitMillis)
            scheduleTickTime = System.currentTimeMillis()
        }
    }

    var hadDueCards by remember { mutableStateOf(false) }
    var celebrateAllCaughtUp by remember { mutableStateOf(false) }

    LaunchedEffect(dueCards.isNotEmpty(), uiState.allCards.isNotEmpty()) {
        if (dueCards.isNotEmpty()) {
            hadDueCards = true
            celebrateAllCaughtUp = false
        } else if (hadDueCards && uiState.allCards.isNotEmpty()) {
            celebrateAllCaughtUp = true
            hadDueCards = false
        }
    }

    var notificationsEnabled by remember {
        mutableStateOf(NotificationHelper.areNotificationsEnabled(context))
    }
    var isChannelDisabled by remember {
        mutableStateOf(NotificationHelper.isChannelSpecificallyDisabled(context))
    }

    var isHibernationRestricted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        HibernationHelper.checkHibernationRestricted(context) { restricted ->
            isHibernationRestricted = restricted
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scheduleTickTime = System.currentTimeMillis()
                notificationsEnabled = NotificationHelper.areNotificationsEnabled(context)
                isChannelDisabled = NotificationHelper.isChannelSpecificallyDisabled(context)
                HibernationHelper.checkHibernationRestricted(context) { restricted ->
                    isHibernationRestricted = restricted
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val hibernationSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        HibernationHelper.checkHibernationRestricted(context) { restricted ->
            isHibernationRestricted = restricted
        }
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val app = context.applicationContext as PassRecallApplication
            coroutineScope.launch {
                try {
                    val json = app.repository.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open destination file for writing.")
                    }
                    viewModel.dismissBackupDialog()
                    viewModel.showFeedbackMessage("Backup saved successfully.")
                } catch (e: Exception) {
                    viewModel.showFeedbackMessage(
                        "Failed to save backup: ${e.message ?: "Write error"}"
                    )
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    readBackupTextFromUri(context, uri)
                }
                readResult.onSuccess { rawJson ->
                    viewModel.prepareImportFromJson(rawJson)
                }.onFailure { err ->
                    viewModel.reportImportError(
                        "Could not read backup file: ${err.message ?: "Read error"}"
                    )
                }
            }
        }
    }

    fun shareBackupViaIntent() {
        val app = context.applicationContext as PassRecallApplication
        coroutineScope.launch {
            try {
                val file = app.repository.stageBackupFileForShare()
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, file.name)
                    clipData = ClipData.newRawUri(file.name, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                viewModel.dismissBackupDialog()
                context.startActivity(Intent.createChooser(sendIntent, "Share PassRecall Backup"))
            } catch (e: Exception) {
                viewModel.showFeedbackMessage(
                    "Could not share backup: ${e.message ?: "Share error"}"
                )
            }
        }
    }

    fun openHibernationSettings() {
        try {
            hibernationSettingsLauncher.launch(
                HibernationHelper.createManageRestrictionsIntent(context)
            )
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                hibernationSettingsLauncher.launch(fallback)
            } catch (_: Exception) {}
        }
    }

    val hasLongIntervalCard = remember(uiState.allCards) {
        HibernationHelper.hasCardExceedingDay(uiState.allCards)
    }
    val showHibernationCard = isHibernationRestricted && hasLongIntervalCard

    // Notification Permission for Android 13+
    var hasRequestedPermissionInSession by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        notificationsEnabled = isGranted || NotificationHelper.areNotificationsEnabled(context)
        isChannelDisabled = NotificationHelper.isChannelSpecificallyDisabled(context)
    }

    fun openNotificationSettingsOrRequestPermission() {
        val isChannelBlocked = NotificationHelper.isChannelSpecificallyDisabled(context)
        if (isChannelBlocked) {
            // User disabled the specific "Password Review Reminders" channel
            try {
                val intent = Intent().apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        action = Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        putExtra(Settings.EXTRA_CHANNEL_ID, NotificationHelper.CHANNEL_ID)
                    } else {
                        action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return
            } catch (_: Exception) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            val activity = context as? android.app.Activity
            val canShowDialog = !hasPermission && activity != null && (
                !hasRequestedPermissionInSession ||
                androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            )

            if (canShowDialog) {
                hasRequestedPermissionInSession = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        // When permission is permanently denied or app-level notifications are toggled off in settings
        try {
            val intent = Intent().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                } else {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    data = Uri.fromParts("package", context.packageName, null)
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallbackIntent)
        }
    }

    fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Dismiss notification when entering review
    LaunchedEffect(uiState.reviewingCard) {
        if (uiState.reviewingCard != null) {
            NotificationHelper.dismissNotification(context)
        }
    }

    // Feedback message display
    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.obsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.passrecall_icon_1794003390006),
                            contentDescription = "PassRecall icon",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "PassRecall",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Zero-Knowledge Spaced Repetition",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.emeraldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (isEmulator) {
                        IconButton(
                            onClick = {
                                val targetCard = dueCards.firstOrNull() ?: uiState.allCards.firstOrNull()
                                if (targetCard != null) {
                                    val otherCount = (dueCards.size - 1).coerceAtLeast(0)
                                    NotificationHelper.showReviewNotification(
                                        context = context,
                                        cardId = targetCard.id,
                                        cardLabel = targetCard.label,
                                        totalChars = targetCard.totalCharacters,
                                        otherDueCount = otherCount
                                    )
                                } else {
                                    NotificationHelper.showReviewNotification(
                                        context = context,
                                        cardId = 1L,
                                        cardLabel = "Vault Master Key",
                                        totalChars = 16,
                                        otherDueCount = 0
                                    )
                                }
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Test review notification posted")
                                }
                            },
                            modifier = Modifier.testTag("test_notification_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Trigger test review notification (Emulator Only)",
                                tint = colors.amberDue
                            )
                        }
                    }
                    OutlinedIconToggleButton(
                        checked = uiState.isHighContrast,
                        onCheckedChange = { viewModel.setHighContrast(it) },
                        border = BorderStroke(1.5.dp, colors.contrastToggleBorder),
                        colors = IconButtonDefaults.outlinedIconToggleButtonColors(
                            containerColor = colors.contrastToggleContainer,
                            contentColor = colors.contrastToggleContent,
                            checkedContainerColor = colors.contrastToggleContent,
                            checkedContentColor = colors.contrastToggleContainer
                        ),
                        modifier = Modifier.testTag("top_bar_contrast_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Contrast,
                            contentDescription = if (uiState.isHighContrast) {
                                "Disable High-Contrast Mode"
                            } else {
                                "Enable High-Contrast Mode"
                            }
                        )
                    }
                    IconButton(
                        onClick = { viewModel.openOnboarding() },
                        modifier = Modifier.testTag("top_bar_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Zero-Knowledge Disclosure & Info",
                            tint = colors.textSecondary
                        )
                    }
                    IconButton(
                        onClick = { viewModel.openAddCard() },
                        modifier = Modifier.testTag("top_bar_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add password target",
                            tint = colors.emeraldPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.obsidianBg
                )
            )
        },
        floatingActionButton = {
            if (uiState.allCards.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(visible = dueCards.isEmpty()) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                (context as? android.app.Activity)?.finish()
                            },
                            containerColor = colors.slateContainer,
                            contentColor = colors.textPrimary,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("fab_done_quit")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.emeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Done for now (quit)",
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = { viewModel.openAddCard() },
                        containerColor = colors.emeraldPrimary,
                        contentColor = colors.onAccent,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("fab_add_card")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add another password"
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                bottom = innerPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Notification Disabled Alert Banner (visible when turned off by user, channel, or OS optimization)
            if (!notificationsEnabled && !uiState.isOnboardingOpen) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.tintSurface(colors.amberDue, standardAlpha = 0.12f),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = SolidColor(colors.accentBorder(colors.amberDue, standardAlpha = 0.7f)),
                            width = colors.borderWidth
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notifications_disabled_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = colors.amberDue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isChannelDisabled) "Review reminder channel is disabled" else "Notifications are disabled",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.amberDue
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Practice reminders won't be delivered while notifications or the reminder channel are turned off in settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { openNotificationSettingsOrRequestPermission() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.amberDue,
                                    contentColor = colors.onAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("enable_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Enable Notifications",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // Zero-State Onboarding when no cards exist
            if (uiState.allCards.isEmpty()) {
                item {
                    EmptyStateCard(
                        onAddClicked = { viewModel.openAddCard() },
                        onSelectPreset = { label, chars, hint ->
                            viewModel.saveCard(null, label, chars, hint)
                        }
                    )
                }
            } else {
                // Dynamic Due Queue:
                // If any cards are due, render ALL due cards expanded so the user can review them sequentially.
                if (dueCards.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.amberDue)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Due for Review (${dueCards.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.amberDue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(
                        count = dueCards.size,
                        key = { index -> dueCards[index].id }
                    ) { index ->
                        val card = dueCards[index]
                        SpotlightCard(
                            card = card,
                            onStartReview = { viewModel.startReview(card) },
                            onEdit = { viewModel.openEditCard(card) },
                            onDelete = { viewModel.requestDeleteCard(card) },
                            testTag = if (index == 0) "spotlight_card" else "spotlight_card_${card.id}"
                        )
                    }

                    // Hibernation Protection Card sorted below Due cards and above Upcoming cards / Stats
                    if (showHibernationCard) {
                        item(key = "hibernation_health_card") {
                            HibernationHealthCard(
                                onKeepAppActive = { openHibernationSettings() }
                            )
                        }
                    }

                    // Remaining upcoming cards shown in compact form below
                    if (upcomingCards.isNotEmpty()) {
                        item {
                            SecondaryCardsSection(
                                cards = upcomingCards,
                                onReviewCard = { viewModel.startReview(it) },
                                onEditCard = { viewModel.openEditCard(it) },
                                onDeleteCard = { viewModel.requestDeleteCard(it) },
                                title = "Upcoming Reviews (${upcomingCards.size})"
                            )
                        }
                    }
                } else {
                    // No cards are due: show a single "All caught up!" card and keep all upcoming targets collapsed
                    item(key = "all_caught_up_card") {
                        AllCaughtUpCard(
                            soonestCard = upcomingCards.firstOrNull(),
                            upcomingCount = upcomingCards.size,
                            celebrate = celebrateAllCaughtUp
                        )
                    }

                    // Hibernation Protection Card sits below status/due cards and above Upcoming cards / Stats
                    if (showHibernationCard) {
                        item(key = "hibernation_health_card") {
                            HibernationHealthCard(
                                onKeepAppActive = { openHibernationSettings() }
                            )
                        }
                    }

                    if (upcomingCards.isNotEmpty()) {
                        item {
                            SecondaryCardsSection(
                                cards = upcomingCards,
                                onReviewCard = { viewModel.startReview(it) },
                                onEditCard = { viewModel.openEditCard(it) },
                                onDeleteCard = { viewModel.requestDeleteCard(it) },
                                title = "Upcoming Reviews (${upcomingCards.size})"
                            )
                        }
                    }
                }

                // Recent Activity / Retention Stats
                item {
                    StatsSection(recentLogs = uiState.recentLogs)
                }
            }

            // Bottom non-floating Backup & Restore entry point (always accessible, even when empty)
            item(key = "backup_restore_entry") {
                OutlinedButton(
                    onClick = { viewModel.openBackupDialog() },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(colors.borderWidth, colors.borderOutline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.slateSurface,
                        contentColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("open_backup_restore_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ImportExport,
                        contentDescription = null,
                        tint = colors.cyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }
            }

            // Generous bottom clearance so floating "Done for now (quit)" and "+" FAB never obscure Backup & Restore
            item {
                Spacer(modifier = Modifier.height(120.dp))
            }
        }
    }

    // Modal Sheet: Review Recall Assessment
    if (uiState.reviewingCard != null) {
        val reviewing = uiState.reviewingCard!!
        ReviewDialog(
            card = reviewing,
            onConfirmReview = { recalledChars ->
                viewModel.submitScore(reviewing.id, recalledChars)
            },
            onConfirmMasteredReview = { remembered, newLength ->
                viewModel.submitMasteredScore(reviewing.id, remembered, newLength)
            },
            onSnooze = {
                viewModel.snoozeCard(reviewing.id)
            },
            onDismiss = {
                viewModel.dismissReview()
            }
        )
    }

    // Modal Sheet: Add or Edit Card
    if (uiState.isAddEditOpen) {
        val editingId = uiState.cardToEdit?.id
        val otherLabels = remember(uiState.allCards, editingId) {
            uiState.allCards
                .filter { it.id != editingId }
                .mapTo(mutableSetOf()) { it.label.trim() }
        }
        AddEditCardDialog(
            cardToEdit = uiState.cardToEdit,
            existingLabels = otherLabels,
            onSave = { id, label, totalChars, hint ->
                viewModel.saveCard(id, label, totalChars, hint)
            },
            onDismiss = {
                viewModel.dismissAddEdit()
            },
            onReviewEarly = { card ->
                viewModel.startReview(card)
            },
            onDelete = { card ->
                viewModel.requestDeleteCard(card)
            }
        )
    }

    // Modal Sheet: First-Run Onboarding & Zero-Knowledge Disclosure
    if (uiState.isOnboardingOpen) {
        OnboardingDialog(
            onGetStarted = {
                viewModel.completeOnboarding()
                checkAndRequestNotificationPermission()
            },
            onDismiss = {
                viewModel.completeOnboarding()
            },
            isHighContrast = uiState.isHighContrast,
            onToggleHighContrast = { enabled ->
                viewModel.setHighContrast(enabled)
            }
        )
    }

    // Modal Sheet: Backup & Restore
    if (uiState.isBackupDialogOpen) {
        BackupRestoreDialog(
            cardCount = uiState.allCards.size,
            logCount = uiState.recentLogs.size,
            onShareBackup = { shareBackupViaIntent() },
            onSaveToFile = {
                saveBackupLauncher.launch(BackupCodec.suggestedFileName())
            },
            onPickImportFile = {
                importBackupLauncher.launch(
                    arrayOf("application/json", "application/octet-stream", "*/*")
                )
            },
            onDismiss = { viewModel.dismissBackupDialog() }
        )
    }

    // Modal Sheet: Import Preview & Conflict Confirmation
    if (uiState.pendingImportPayload != null) {
        val payload = uiState.pendingImportPayload!!
        val existingLabels = remember(uiState.allCards) {
            uiState.allCards.mapTo(mutableSetOf()) { it.label }
        }
        ImportConfirmDialog(
            payload = payload,
            existingLabels = existingLabels,
            onConfirm = { mode -> viewModel.confirmImport(mode) },
            onDismiss = { viewModel.dismissPendingImport() }
        )
    }

    // Alert Dialog: Rejected / Unreadable Backup
    if (uiState.importErrorMessage != null) {
        ImportErrorDialog(
            errorMessage = uiState.importErrorMessage!!,
            onChooseAnotherFile = {
                viewModel.dismissImportError()
                importBackupLauncher.launch(
                    arrayOf("application/json", "application/octet-stream", "*/*")
                )
            },
            onDismiss = { viewModel.dismissImportError() }
        )
    }

    // Alert Dialog: Confirm Target Deletion
    if (uiState.cardPendingDelete != null) {
        DeleteTargetConfirmDialog(
            card = uiState.cardPendingDelete!!,
            onConfirm = { viewModel.confirmDeleteCard() },
            onDismiss = { viewModel.dismissDeleteDialog() }
        )
    }
}

private fun readBackupTextFromUri(context: Context, uri: Uri): Result<String> {
    return try {
        val stream = context.contentResolver.openInputStream(uri)
            ?: return Result.failure(IllegalStateException("Could not open selected file."))
        stream.use { input ->
            val buffer = ByteArray(8192)
            val output = java.io.ByteArrayOutputStream()
            var totalRead = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                totalRead += read
                if (totalRead > BackupCodec.MAX_BACKUP_BYTES) {
                    return Result.failure(
                        IllegalArgumentException("Backup file exceeds maximum 5 MB size.")
                    )
                }
                output.write(buffer, 0, read)
            }
            Result.success(output.toString(Charsets.UTF_8.name()))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

@Composable
fun EmptyStateCard(
    onAddClicked: () -> Unit,
    onSelectPreset: (label: String, chars: Int, hint: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PassRecallTheme.colors
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_state_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.slateSurface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(colors.borderOutline),
            width = colors.borderWidth
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(colors.slateContainer),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.passrecall_icon_1794003390006),
                    contentDescription = "PassRecall app icon",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Train Your Password Memory",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "PassRecall accelerates long-term password retention without ever asking for or storing the password text.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onAddClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_first_target_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.emeraldPrimary,
                    contentColor = colors.onAccent
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Password Target", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Preset Starter Ideas
            Text(
                text = "Or start with a common template:",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            val presets = listOf(
                Triple("Password Vault Master Key", 20, "4 diceware words + punctuation"),
                Triple("Laptop LUKS Full-Disk Encryption", 16, "Alpha-numeric + 2 symbols"),
                Triple("Primary Email Account Password", 18, "Passphrase with title casing")
            )

            presets.forEach { (label, chars, hint) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.slateContainer,
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = SolidColor(colors.borderOutline),
                        width = colors.borderWidth
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clickable { onSelectPreset(label, chars, hint) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$chars chars · $hint",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = colors.cyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
