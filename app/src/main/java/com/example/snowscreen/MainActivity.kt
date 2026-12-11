package com.hoangbinhan.snowscreen

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hoangbinhan.snowscreen.ads.AdManager
import com.hoangbinhan.snowscreen.ads.BannerAd
import com.hoangbinhan.snowscreen.billing.BillingManager
import com.hoangbinhan.snowscreen.analytics.AnalyticsTracker
import com.hoangbinhan.snowscreen.billing.ProPreferences
import com.hoangbinhan.snowscreen.remoteconfig.RemoteConfigRepository
import com.hoangbinhan.snowscreen.model.SnowPreferences
import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.model.SnowShape
import com.hoangbinhan.snowscreen.model.WeatherMode
import com.hoangbinhan.snowscreen.onboarding.Oem
import com.hoangbinhan.snowscreen.service.EXTRA_SHOW_GUIDE
import com.hoangbinhan.snowscreen.service.putSnowSettings
import com.hoangbinhan.snowscreen.onboarding.OemHints
import androidx.compose.ui.res.stringResource
import com.hoangbinhan.snowscreen.review.ReviewPrompter
import com.hoangbinhan.snowscreen.share.AppSharer
import com.hoangbinhan.snowscreen.share.ShareGlyph
import com.hoangbinhan.snowscreen.service.SnowService
import com.hoangbinhan.snowscreen.service.guard.UsageAccessHelper
import com.hoangbinhan.snowscreen.ui.ProUnlockDialog
import com.hoangbinhan.snowscreen.ui.ShapeColorPickerDialog
import com.hoangbinhan.snowscreen.ui.home.CollapsibleSection
import com.hoangbinhan.snowscreen.ui.home.ColorDot
import com.hoangbinhan.snowscreen.ui.home.EffectTile
import com.hoangbinhan.snowscreen.ui.home.EmojiBadge
import com.hoangbinhan.snowscreen.ui.home.HomeSection
import com.hoangbinhan.snowscreen.ui.home.PermissionBanner
import com.hoangbinhan.snowscreen.ui.home.PowerHero
import com.hoangbinhan.snowscreen.ui.home.PresetCard
import com.hoangbinhan.snowscreen.ui.home.ProLockBadge
import com.hoangbinhan.snowscreen.ui.home.SectionHeader
import com.hoangbinhan.snowscreen.ui.home.SettingSwitchRow
import com.hoangbinhan.snowscreen.ui.home.SnowCard
import com.hoangbinhan.snowscreen.ui.home.SnowPalette
import com.hoangbinhan.snowscreen.ui.home.SnowSpacing
import com.hoangbinhan.snowscreen.ui.home.TileGrid
import com.hoangbinhan.snowscreen.ui.theme.SnowScreenTheme
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

private fun restoreMessage(context: Context, result: BillingManager.RestoreResult): String = context.getString(
    when (result) {
        BillingManager.RestoreResult.RESTORED -> R.string.restore_restored
        BillingManager.RestoreResult.NOT_FOUND -> R.string.restore_not_found
        BillingManager.RestoreResult.UNAVAILABLE -> R.string.restore_unavailable
    }
)

private fun presetLabelRes(mode: WeatherMode): Int? = when (mode) {
    WeatherMode.GENTLE -> R.string.preset_gentle
    WeatherMode.BLIZZARD -> R.string.preset_blizzard
    WeatherMode.MAGICAL -> R.string.preset_magical
    else -> null
}

class MainActivity : ComponentActivity() {

    private lateinit var proPreferences: ProPreferences
    private lateinit var billingManager: BillingManager
    private lateinit var adManager: AdManager
    private lateinit var reviewPrompter: ReviewPrompter
    private lateinit var analyticsTracker: AnalyticsTracker
    private lateinit var remoteConfig: RemoteConfigRepository

    /** Incremented each time the tile asks for the permission guide; the screen opens it on change. */
    private var guideRequest by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGuideIntent(intent)
    }

    private fun handleGuideIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_SHOW_GUIDE, false) == true) {
            guideRequest++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // App background is always dark, so keep light (white) system bar icons regardless of system theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        handleGuideIntent(intent)
        proPreferences = ProPreferences(this)
        analyticsTracker = AnalyticsTracker(this)
        remoteConfig = RemoteConfigRepository()
        remoteConfig.refresh()
        billingManager = BillingManager(
            this,
            proPreferences,
            analyticsTracker,
            onBillingFlowFinished = { SnowService.setBillingGuarded(this, false) }
        )
        billingManager.startConnection()

        // Pro users never get ads: AdManager re-checks this on every load/show.
        // Analytics collection follows the same consent decision (see AdManager.refreshPrivacyOptions).
        adManager = AdManager(
            applicationContext,
            isPro = { billingManager.isProUnlocked.value },
            onAnalyticsAllowed = analyticsTracker::setCollectionAllowed
        )
        adManager.initialize(this)

        // One-time rating prompt: only on a real app open (not rotation), after the UI has settled.
        reviewPrompter = ReviewPrompter(this)
        if (savedInstanceState == null) {
            window.decorView.postDelayed({ reviewPrompter.maybeRequestReview(this) }, 2_000L)
        }

        setContent {
            SnowScreenTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F172A)
                ) {
                    SnowControlScreen(
                        billingManager = billingManager,
                        adManager = adManager,
                        reviewPrompter = reviewPrompter,
                        analytics = analyticsTracker,
                        remoteConfig = remoteConfig,
                        guideRequest = guideRequest,
                        onCheckOverlayPermission = { checkOverlayPermission() },
                        hasOverlayPermission = { hasOverlayPermission() },
                        onRequestPurchase = { origin ->
                            SnowService.setBillingGuarded(this@MainActivity, true)
                            if (!billingManager.launchPurchaseFlow(this@MainActivity, origin)) {
                                SnowService.setBillingGuarded(this@MainActivity, false)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            SnowService.setBillingGuarded(this, false)
        }
        billingManager.destroy()
    }

    private fun hasOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }
}

private const val FEEDBACK_EMAIL = "hoangbinhana3@gmail.com"

/** Opens the user's email app with the feedback address filled in. */
private fun sendFeedbackEmail(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$FEEDBACK_EMAIL"))
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_email_subject))
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.feedback_no_email_app, FEEDBACK_EMAIL), Toast.LENGTH_LONG).show()
    }
}

@Composable
fun loadAssetImage(context: Context, path: String): ImageBitmap? {
    return remember(path) {
        try {
            context.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnowControlScreen(
    billingManager: BillingManager,
    adManager: AdManager,
    reviewPrompter: ReviewPrompter,
    analytics: AnalyticsTracker,
    remoteConfig: RemoteConfigRepository,
    guideRequest: Int,
    onCheckOverlayPermission: () -> Unit,
    hasOverlayPermission: () -> Boolean,
    onRequestPurchase: (origin: String) -> Unit
) {
    val context = LocalContext.current
    var isRunning by remember { mutableStateOf(SnowService.isRunning) }
    var isPaused by remember { mutableStateOf(SnowService.isPaused) }
    var hasPermission by remember { mutableStateOf(hasOverlayPermission()) }
    var hasUsageAccess by remember { mutableStateOf(UsageAccessHelper.hasUsageAccess(context)) }

    // Android 13+ hides the foreground notification (and its Pause/Stop buttons) until this is granted.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    var showGuideDialog by remember { mutableStateOf(!hasPermission) }
    // Opens the guide when the Quick Settings tile (or any other entry point) requests it.
    LaunchedEffect(guideRequest) {
        if (guideRequest > 0) showGuideDialog = true
    }

    val isPro by billingManager.isProUnlocked.collectAsState()
    val remoteValues by remoteConfig.values.collectAsState()
    // Remote copy wins only when set on the server; otherwise the localized string is shown.
    val paywallHeadline = remoteValues.paywallHeadline ?: stringResource(R.string.paywall_headline)
    val paywallSubheadline = remoteValues.paywallSubheadline ?: stringResource(R.string.paywall_subheadline)
    val paywallCtaLabel = remoteValues.paywallCtaLabel ?: stringResource(R.string.paywall_cta)
    // Holiday sale labels: shown only when set on the server.
    val paywallSaleBadge = remoteValues.paywallSaleBadge
    val paywallOriginalPrice = remoteValues.paywallOriginalPrice
    // Resolved here, not inside click lambdas, so lint allows the lookup in composable scope.
    val adUnavailableText = stringResource(R.string.ad_unavailable)
    val rateDescription = stringResource(R.string.rate_app_description)
    val shareDescription = stringResource(R.string.share_app_description)
    val shapeToastText = stringResource(R.string.toast_turn_on_shape)
    val adsReady by adManager.adsReady.collectAsState()
    val privacyOptionsRequired by adManager.privacyOptionsRequired.collectAsState()
    val rewardedReady by adManager.rewardedReady.collectAsState()
    val productDetails by billingManager.productDetails.collectAsState()
    // Localized price from Google Play (null until the product is loaded)
    val priceText = productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
    val showAds = !isPro && adsReady
    var showProDialog by remember { mutableStateOf(false) }
    // Physics & Smart Toggles and Custom Shape Colors are Pro-only (purchase only, no rewarded ad).
    var showPhysicsProDialog by remember { mutableStateOf(false) }
    var showShapeColorProDialog by remember { mutableStateOf(false) }
    // Holiday Effects are Pro-only (purchase only, no rewarded ad).
    var showHolidayProDialog by remember { mutableStateOf(false) }

    // Rewarded ad => Configuration unlocked for this app session only (survives rotation, resets on a fresh launch).
    // Pro stays the permanent unlock and removes ads.
    var rewardActive by rememberSaveable { mutableStateOf(false) }
    val isProUnlocked = isPro || rewardActive
    val activity = context as? android.app.Activity

    // Restored from disk so choices survive leaving or closing the app. sendUpdate() saves every change.
    val snowPreferences = remember { SnowPreferences(context) }
    val saved = remember { snowPreferences.load() }

    var flakeCount by remember { mutableStateOf(saved.flakeCount.toFloat()) }
    var speed by remember { mutableStateOf(saved.speedMultiplier) }
    var size by remember { mutableStateOf(saved.sizeMultiplier) }
    var wind by remember { mutableStateOf(saved.wind) }
    var tiltEnabled by remember { mutableStateOf(saved.sensorTiltEnabled) }
    var gustsEnabled by remember { mutableStateOf(saved.randomWindGusts) }
    var enable3dSnow by remember { mutableStateOf(saved.enable3dSnow) }
    var enableNaturalClassic by remember { mutableStateOf(saved.enableNaturalClassic) }
    var googleGuardEnabled by remember { mutableStateOf(saved.googleGuardEnabled) }

    // 8 Snowflake shape states
    var enableDendrite by remember { mutableStateOf(saved.enableDendrite) }
    var enableHexagon by remember { mutableStateOf(saved.enableHexagon) }
    var enableStar by remember { mutableStateOf(saved.enableStar) }
    var enableCluster by remember { mutableStateOf(saved.enableCluster) }
    var enableDiamond by remember { mutableStateOf(saved.enableDiamond) }
    var enableStar12 by remember { mutableStateOf(saved.enableStar12) }
    var enableCross by remember { mutableStateOf(saved.enableCross) }
    var enableDust by remember { mutableStateOf(saved.enableDust) }
    var enableNaturalSnow by remember { mutableStateOf(saved.enableNaturalSnow) }
    var shapeColors by remember {
        mutableStateOf(
            SnowShape.entries.associate { it.flakeType to saved.colorForType(it.flakeType) }
        )
    }
    var editingColorShape by remember { mutableStateOf<Pair<Int, String>?>(null) }

    var selectedWeather by remember { mutableStateOf(saved.weatherMode) }

    // Holiday Effects (Pro)
    var enableLightBorder by remember { mutableStateOf(saved.enableLightBorder) }
    var enableSnowPile by remember { mutableStateOf(saved.enableSnowPile) }
    var enableSantaSleigh by remember { mutableStateOf(saved.enableSantaSleigh) }
    var enableFallingGifts by remember { mutableStateOf(saved.enableFallingGifts) }
    var enableFireworks by remember { mutableStateOf(saved.enableFireworks) }

    fun stopService() {
        val intent = Intent(context, SnowService::class.java).apply {
            action = SnowService.ACTION_STOP
        }
        context.startService(intent)
        isRunning = false
        isPaused = false
    }

    fun currentSnowSettings() = SnowSettings(
        flakeCount = flakeCount.toInt(),
        speedMultiplier = speed,
        sizeMultiplier = size,
        wind = wind,
        sensorTiltEnabled = tiltEnabled,
        randomWindGusts = gustsEnabled,
        enable3dSnow = enable3dSnow,
        enableNaturalClassic = enableNaturalClassic,
        googleGuardEnabled = googleGuardEnabled,
        enableDendrite = enableDendrite,
        enableHexagon = enableHexagon,
        enableStar = enableStar,
        enableCluster = enableCluster,
        enableDiamond = enableDiamond,
        enableStar12 = enableStar12,
        enableCross = enableCross,
        enableDust = enableDust,
        enableNaturalSnow = enableNaturalSnow,
        colorDendrite = shapeColors[SnowShape.DENDRITE.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorHexagon = shapeColors[SnowShape.HEXAGON.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorStar = shapeColors[SnowShape.STAR.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorCluster = shapeColors[SnowShape.CLUSTER.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorDiamond = shapeColors[SnowShape.DIAMOND.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorStar12 = shapeColors[SnowShape.STAR12.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorCross = shapeColors[SnowShape.CROSS.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorDust = shapeColors[SnowShape.DUST.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        colorNaturalSnow = shapeColors[SnowShape.NATURAL_SNOW.flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR,
        weatherMode = selectedWeather,
        enableLightBorder = enableLightBorder,
        enableSnowPile = enableSnowPile,
        enableSantaSleigh = enableSantaSleigh,
        enableFallingGifts = enableFallingGifts,
        enableFireworks = enableFireworks
    )

    fun areAllShapesDisabled(): Boolean =
        !enableDendrite && !enableHexagon && !enableStar && !enableCluster &&
            !enableDiamond && !enableStar12 && !enableCross && !enableDust &&
            !enableNaturalSnow

    fun sendUpdate() {
        val settings = currentSnowSettings()
        snowPreferences.save(settings)

        if (areAllShapesDisabled()) {
            if (isRunning) {
                stopService()
            }
            return
        }

        if (SnowService.isRunning) {
            val intent = Intent(context, SnowService::class.java).apply {
                action = SnowService.ACTION_UPDATE
                putSnowSettings(settings)
            }
            context.startService(intent)
        }
    }

    // Lifecycle observer to auto-detect permission changes when user returns from system Settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // The notification's Pause button can change state while the app is in the background.
                isRunning = SnowService.isRunning
                isPaused = SnowService.isPaused
                SnowService.setBillingGuarded(context, false)
                val updatedPermission = hasOverlayPermission()
                if (updatedPermission && !hasPermission) {
                    // Logged once per install by the tracker; "guide" when the guide was open at the time of grant.
                    analytics.permissionGranted(if (showGuideDialog) "guide" else "settings")
                }
                hasPermission = updatedPermission
                if (updatedPermission) {
                    showGuideDialog = false
                }

                val prevUsageAccess = hasUsageAccess
                val updatedUsageAccess = UsageAccessHelper.hasUsageAccess(context)
                hasUsageAccess = updatedUsageAccess
                if (updatedUsageAccess && !prevUsageAccess && SnowService.isRunning) {
                    sendUpdate()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (showGuideDialog && !hasPermission) {
        PermissionGuideDialog(
            onDismiss = { showGuideDialog = false },
            onOpenSettings = { onCheckOverlayPermission() }
        )
    }

    // Funnel: paywall_viewed once per time a Pro dialog actually opens.
    LaunchedEffect(showProDialog) {
        if (showProDialog) analytics.paywallViewed("configuration")
    }
    LaunchedEffect(showPhysicsProDialog) {
        if (showPhysicsProDialog) analytics.paywallViewed("physics")
    }
    LaunchedEffect(showShapeColorProDialog) {
        if (showShapeColorProDialog) analytics.paywallViewed("shape_colors")
    }
    LaunchedEffect(showHolidayProDialog) {
        if (showHolidayProDialog) analytics.paywallViewed("holiday")
    }

    if (showHolidayProDialog) {
        ProUnlockDialog(
            priceText = priceText,
            headline = paywallHeadline,
            subheadline = paywallSubheadline,
            ctaLabel = paywallCtaLabel,
            onDismiss = { showHolidayProDialog = false },
            onUnlockClick = {
                onRequestPurchase("holiday")
                showHolidayProDialog = false
            },
            onRestoreClick = {
                showHolidayProDialog = false
                billingManager.queryPurchases(origin = "holiday") { result ->
                    Toast.makeText(context, restoreMessage(context, result), Toast.LENGTH_LONG).show()
                }
            },
            // Purchase only: no rewarded-ad option for holiday effects.
            onWatchAdClick = null,
            saleBadge = paywallSaleBadge,
            originalPrice = paywallOriginalPrice
        )
    }

    if (showProDialog) {
        ProUnlockDialog(
            priceText = priceText,
            headline = paywallHeadline,
            subheadline = paywallSubheadline,
            ctaLabel = paywallCtaLabel,
            onDismiss = { showProDialog = false },
            onUnlockClick = {
                onRequestPurchase("configuration")
                showProDialog = false
            },
            onRestoreClick = {
                showProDialog = false
                billingManager.queryPurchases(origin = "configuration") { result ->
                    Toast.makeText(context, restoreMessage(context, result), Toast.LENGTH_LONG).show()
                }
            },
            // Shown whenever ads are enabled; button is disabled with a "loading" label until the ad is ready.
            adLoading = !rewardedReady,
            onWatchAdClick = if (showAds && activity != null) {
                {
                    showProDialog = false
                    adManager.showRewarded(
                        activity,
                        onReward = {
                            rewardActive = true
                        },
                        onUnavailable = {
                            android.widget.Toast.makeText(context, adUnavailableText, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            } else null,
            saleBadge = paywallSaleBadge,
            originalPrice = paywallOriginalPrice
        )
    }

    if (showPhysicsProDialog) {
        ProUnlockDialog(
            priceText = priceText,
            headline = paywallHeadline,
            subheadline = paywallSubheadline,
            ctaLabel = paywallCtaLabel,
            onDismiss = { showPhysicsProDialog = false },
            onUnlockClick = {
                onRequestPurchase("physics")
                showPhysicsProDialog = false
            },
            onRestoreClick = {
                showPhysicsProDialog = false
                billingManager.queryPurchases(origin = "physics") { result ->
                    Toast.makeText(context, restoreMessage(context, result), Toast.LENGTH_LONG).show()
                }
            },
            // Purchase only: no rewarded-ad option for this feature.
            onWatchAdClick = null,
            saleBadge = paywallSaleBadge,
            originalPrice = paywallOriginalPrice
        )
    }

    if (showShapeColorProDialog) {
        ProUnlockDialog(
            priceText = priceText,
            headline = paywallHeadline,
            subheadline = paywallSubheadline,
            ctaLabel = paywallCtaLabel,
            onDismiss = { showShapeColorProDialog = false },
            onUnlockClick = {
                onRequestPurchase("shape_colors")
                showShapeColorProDialog = false
            },
            onRestoreClick = {
                showShapeColorProDialog = false
                billingManager.queryPurchases(origin = "shape_colors") { result ->
                    Toast.makeText(context, restoreMessage(context, result), Toast.LENGTH_LONG).show()
                }
            },
            // Purchase only: no rewarded-ad option for custom shape colors.
            onWatchAdClick = null,
            saleBadge = paywallSaleBadge,
            originalPrice = paywallOriginalPrice
        )
    }

    editingColorShape?.let { (shapeType, shapeTitle) ->
        fun applyShapeColor(updateColors: () -> Map<Int, Int>) {
            editingColorShape = null
            if (isPro) {
                shapeColors = updateColors()
                sendUpdate()
            } else {
                showShapeColorProDialog = true
            }
        }

        ShapeColorPickerDialog(
            flakeType = shapeType,
            shapeTitle = shapeTitle,
            initialColor = if (isPro) {
                shapeColors[shapeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR
            } else {
                SnowSettings.DEFAULT_SHAPE_COLOR
            },
            onDismiss = { editingColorShape = null },
            onApplySingle = { selectedColor ->
                applyShapeColor { shapeColors + (shapeType to selectedColor) }
            },
            onApplyAll = { selectedColor ->
                applyShapeColor { SnowShape.entries.associate { it.flakeType to selectedColor } }
            }
        )
    }

    // Starts or stops the overlay. Same steps as the old Start/Stop button.
    fun toggleSnow() {
        hasPermission = hasOverlayPermission()
        if (!hasPermission) {
            showGuideDialog = true
            return
        }

        if (isRunning) {
            stopService()
            // Natural break: user finished a snow session. Capped inside AdManager.
            activity?.let { adManager.maybeShowInterstitial(it) }
        } else {
            if (areAllShapesDisabled()) {
                Toast.makeText(context, shapeToastText, Toast.LENGTH_SHORT).show()
                return
            }

            val settings = currentSnowSettings()
            snowPreferences.save(settings)

            val intent = Intent(context, SnowService::class.java).apply {
                action = SnowService.ACTION_START
                putSnowSettings(settings)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            isRunning = true
            reviewPrompter.recordStart()
            // Logged once per install.
            analytics.firstSnowStart()
        }
    }

    fun setHolidayEffect(enabled: Boolean, apply: (Boolean) -> Unit) {
        if (isPro) {
            apply(enabled)
            sendUpdate()
        } else {
            showHolidayProDialog = true
        }
    }

    fun requirePhysicsPro(action: () -> Unit) {
        if (isPro) {
            action()
        } else {
            showPhysicsProDialog = true
        }
    }

    fun updateConfigurationSlider(applyValue: () -> Unit) {
        if (isProUnlocked) {
            applyValue()
            selectedWeather = WeatherMode.CUSTOM
            sendUpdate()
        } else {
            showProDialog = true
        }
    }

    val proLabel = stringResource(R.string.pro_badge)
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SnowPalette.backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .padding(horizontal = SnowSpacing.screen, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(SnowSpacing.section)
        ) {
            // 1. Header: app name, share, rate.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SnowPalette.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.header_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SnowPalette.TextSecondary
                    )
                }
                // "Share app" button: opens the share sheet with an invite message + Play link.
                Surface(
                    onClick = {
                        analytics.appShared("header")
                        AppSharer.share(context)
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = shareDescription },
                    shape = CircleShape,
                    color = SnowPalette.Card,
                    border = BorderStroke(1.dp, SnowPalette.CardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ShareGlyph(color = SnowPalette.IceSoft, modifier = Modifier.size(18.dp))
                    }
                }
                // Manual "Rate app" button: always available, opens the Play Store listing.
                Surface(
                    onClick = { ReviewPrompter.openStorePage(context) },
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = rateDescription },
                    shape = CircleShape,
                    color = SnowPalette.Card,
                    border = BorderStroke(1.dp, SnowPalette.CardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("★", color = SnowPalette.Gold, fontSize = 18.sp)
                    }
                }
            }

            // 2. The one big on/off, with the permission warning right under it.
            Column(verticalArrangement = Arrangement.spacedBy(SnowSpacing.item)) {
                PowerHero(
                    isRunning = isRunning,
                    isPaused = isPaused,
                    statusPill = stringResource(
                        when {
                            !isRunning -> R.string.status_off
                            isPaused -> R.string.status_paused
                            else -> R.string.status_on
                        }
                    ),
                    statusTitle = stringResource(
                        when {
                            !isRunning -> R.string.home_status_off
                            isPaused -> R.string.home_status_paused
                            else -> R.string.home_status_on
                        }
                    ),
                    actionHint = stringResource(if (isRunning) R.string.home_tap_to_stop else R.string.home_tap_to_start),
                    accessibilityLabel = stringResource(if (isRunning) R.string.button_stop_snow else R.string.button_start_snow),
                    onToggle = { toggleSnow() }
                )
                PermissionBanner(
                    visible = !hasPermission,
                    title = stringResource(R.string.permission_required_title),
                    body = stringResource(R.string.permission_required_body),
                    buttonLabel = stringResource(R.string.permission_guide_button),
                    onClick = { showGuideDialog = true }
                )
            }

            // 3. Weather presets as picture cards.
            HomeSection(title = stringResource(R.string.weather_presets_title)) {
                val presets = listOf(
                    Triple(WeatherMode.GENTLE, "🌨️", R.string.preset_gentle),
                    Triple(WeatherMode.BLIZZARD, "🌬️", R.string.preset_blizzard),
                    Triple(WeatherMode.MAGICAL, "✨", R.string.preset_magical)
                )
                TileGrid(items = presets, columns = 3) { (mode, emoji, labelRes) ->
                    PresetCard(
                        emoji = emoji,
                        label = stringResource(labelRes),
                        selected = selectedWeather == mode,
                        onClick = {
                            selectedWeather = mode
                            when (mode) {
                                WeatherMode.GENTLE -> { flakeCount = 70f; speed = 0.7f; size = 0.7f; wind = -1.0f }
                                WeatherMode.BLIZZARD -> { flakeCount = 250f; speed = 2.2f; size = 1.3f; wind = 1.5f }
                                WeatherMode.MAGICAL -> { flakeCount = 180f; speed = 1.2f; size = 1.5f; wind = 0.0f }
                                else -> {}
                            }
                            sendUpdate()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Snowflake shapes: tap a tile to turn it on or off, tap its dot to change its color.
            val hasCustomColors = isPro && shapeColors.values.any { it != SnowSettings.DEFAULT_SHAPE_COLOR }
            fun displayedShapeColor(flakeType: Int): Int =
                if (isPro) (shapeColors[flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR) else SnowSettings.DEFAULT_SHAPE_COLOR
            HomeSection(
                title = stringResource(R.string.shapes_title),
                subtitle = stringResource(R.string.home_shapes_hint),
                trailing = if (hasCustomColors) {
                    {
                        TextButton(
                            onClick = {
                                shapeColors = SnowShape.entries.associate {
                                    it.flakeType to SnowSettings.DEFAULT_SHAPE_COLOR
                                }
                                sendUpdate()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 32.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shape_color_reset_all),
                                color = SnowPalette.IceSoft,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    null
                }
            ) {
                val shapes = listOf(
                    ShapeOption(8, stringResource(R.string.shape_natural_title), stringResource(R.string.shape_natural_subtitle), enableNaturalSnow) { enableNaturalSnow = it },
                    ShapeOption(0, stringResource(R.string.shape_dendrite_title), stringResource(R.string.shape_dendrite_subtitle), enableDendrite) { enableDendrite = it },
                    ShapeOption(1, stringResource(R.string.shape_hexagon_title), stringResource(R.string.shape_hexagon_subtitle), enableHexagon) { enableHexagon = it },
                    ShapeOption(2, stringResource(R.string.shape_star_title), stringResource(R.string.shape_star_subtitle), enableStar) { enableStar = it },
                    ShapeOption(3, stringResource(R.string.shape_cluster_title), stringResource(R.string.shape_cluster_subtitle), enableCluster) { enableCluster = it },
                    ShapeOption(4, stringResource(R.string.shape_diamond_title), stringResource(R.string.shape_diamond_subtitle), enableDiamond) { enableDiamond = it },
                    ShapeOption(5, stringResource(R.string.shape_star12_title), stringResource(R.string.shape_star12_subtitle), enableStar12) { enableStar12 = it },
                    ShapeOption(6, stringResource(R.string.shape_cross_title), stringResource(R.string.shape_cross_subtitle), enableCross) { enableCross = it },
                    ShapeOption(7, stringResource(R.string.shape_dust_title), stringResource(R.string.shape_dust_subtitle), enableDust) { enableDust = it }
                )
                TileGrid(items = shapes, columns = 2) { shape ->
                    val color = Color(displayedShapeColor(shape.flakeType))
                    EffectTile(
                        title = shape.title,
                        description = shape.subtitle,
                        selected = shape.checked,
                        onClick = {
                            shape.setChecked(!shape.checked)
                            sendUpdate()
                        },
                        modifier = Modifier.weight(1f),
                        corner = {
                            ColorDot(
                                color = color,
                                description = stringResource(R.string.shape_color_button_desc, shape.title),
                                locked = !isPro,
                                onClick = { editingColorShape = shape.flakeType to shape.title }
                            )
                        }
                    ) {
                        SnowflakePreviewIcon(flakeType = shape.flakeType, color = color, enabled = shape.checked)
                    }
                }
            }

            // 5. Holiday effects (Pro): same tiles, gold lock until Pro.
            HomeSection(
                title = stringResource(R.string.holiday_title),
                subtitle = stringResource(R.string.holiday_subtitle),
                trailing = if (!isPro) { { ProLockBadge(proLabel) } } else null
            ) {
                val holidays = listOf(
                    HolidayOption("💡", stringResource(R.string.holiday_lights_title), stringResource(R.string.holiday_lights_subtitle), enableLightBorder) { enableLightBorder = it },
                    HolidayOption("⛄", stringResource(R.string.holiday_pile_title), stringResource(R.string.holiday_pile_subtitle), enableSnowPile) { enableSnowPile = it },
                    HolidayOption("🛷", stringResource(R.string.holiday_sleigh_title), stringResource(R.string.holiday_sleigh_subtitle), enableSantaSleigh) { enableSantaSleigh = it },
                    HolidayOption("🎁", stringResource(R.string.holiday_gifts_title), stringResource(R.string.holiday_gifts_subtitle), enableFallingGifts) { enableFallingGifts = it },
                    HolidayOption("🎆", stringResource(R.string.holiday_fireworks_title), stringResource(R.string.holiday_fireworks_subtitle), enableFireworks) { enableFireworks = it }
                )
                TileGrid(items = holidays, columns = 2) { holiday ->
                    val on = isPro && holiday.checked
                    EffectTile(
                        title = holiday.title,
                        description = holiday.subtitle,
                        selected = on,
                        locked = !isPro,
                        proLabel = proLabel,
                        onClick = { setHolidayEffect(!on, holiday.setChecked) },
                        modifier = Modifier.weight(1f)
                    ) {
                        EmojiBadge(emoji = holiday.emoji, active = on)
                    }
                }
            }

            // 6. Live wallpaper: snow on the home and lock screen, over a picked photo or the night sky.
            val wallpaperScope = rememberCoroutineScope()
            var hasWallpaperPhoto by remember {
                mutableStateOf(com.hoangbinhan.snowscreen.wallpaper.WallpaperBackground.file(context).exists())
            }
            val wallpaperPhotoSaved = stringResource(R.string.wallpaper_photo_saved)
            val wallpaperPhotoFailed = stringResource(R.string.wallpaper_photo_failed)
            val wallpaperManualHint = stringResource(R.string.wallpaper_manual_hint)
            // Tries each way to the wallpaper preview in turn: some phones accept the first intent and close
            // it straight away, which looked like "nothing happens".
            val wallpaperIntents = remember { com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.pickerIntents(context) }
            val wallpaperAttempt = remember { intArrayOf(0) }
            val wallpaperOpenedAt = remember { longArrayOf(0L) }
            var openWallpaperFrom: (Int) -> Unit = {}
            val wallpaperPickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val launcher = com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher
                val outcome = launcher.afterPicker(
                    resultOk = result.resultCode == android.app.Activity.RESULT_OK,
                    snowActive = launcher.isSnowWallpaperActive(context),
                    elapsedMs = android.os.SystemClock.elapsedRealtime() - wallpaperOpenedAt[0]
                )
                if (outcome == com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.PickerOutcome.TRY_NEXT) {
                    launcher.logSkipped(wallpaperIntents[wallpaperAttempt[0]], "closed at once, result ${result.resultCode}")
                    openWallpaperFrom(wallpaperAttempt[0] + 1)
                }
            }
            openWallpaperFrom = { start ->
                var index = start
                var opened = false
                while (!opened && index < wallpaperIntents.size) {
                    try {
                        wallpaperAttempt[0] = index
                        wallpaperOpenedAt[0] = android.os.SystemClock.elapsedRealtime()
                        wallpaperPickerLauncher.launch(wallpaperIntents[index])
                        opened = true
                    } catch (_: android.content.ActivityNotFoundException) {
                        com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.logSkipped(wallpaperIntents[index], "no app")
                        index++
                    } catch (_: SecurityException) {
                        com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.logSkipped(wallpaperIntents[index], "refused")
                        index++
                    }
                }
                if (!opened) Toast.makeText(context, wallpaperManualHint, Toast.LENGTH_LONG).show()
            }
            val wallpaperPhotoPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    wallpaperScope.launch {
                        val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.savePickedPhoto(context, uri)
                        }
                        if (saved) hasWallpaperPhoto = true
                        Toast.makeText(
                            context,
                            if (saved) wallpaperPhotoSaved else wallpaperPhotoFailed,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            HomeSection(
                title = stringResource(R.string.wallpaper_title),
                subtitle = stringResource(
                    if (isPro) R.string.wallpaper_subtitle_pro else R.string.wallpaper_subtitle_free
                )
            ) {
                SnowCard {
                    Button(
                        onClick = { openWallpaperFrom(0) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SnowPalette.Ice,
                            contentColor = SnowPalette.BackgroundTop
                        )
                    ) {
                        Text(stringResource(R.string.wallpaper_set_button), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                wallpaperPhotoPicker.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SnowPalette.CardBorder)
                        ) {
                            Text(
                                stringResource(R.string.wallpaper_pick_photo),
                                color = SnowPalette.IceSoft,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (hasWallpaperPhoto) {
                            OutlinedButton(
                                onClick = {
                                    com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.clearPhoto(context)
                                    hasWallpaperPhoto = false
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SnowPalette.CardBorder)
                            ) {
                                Text(
                                    stringResource(R.string.wallpaper_use_night_sky),
                                    color = SnowPalette.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 7. Advanced: physics, sliders and the Google screens guard, folded away by default.
            CollapsibleSection(
                title = stringResource(R.string.home_advanced_title),
                subtitle = stringResource(R.string.home_advanced_subtitle),
                expanded = advancedExpanded,
                onToggle = { advancedExpanded = !advancedExpanded }
            ) {
                SnowCard {
                    SectionHeader(
                        title = stringResource(R.string.physics_title),
                        trailing = if (!isPro) { { ProLockBadge(proLabel) } } else null
                    )
                    SettingSwitchRow(
                        emoji = "📱",
                        title = stringResource(R.string.tilt_title),
                        subtitle = stringResource(R.string.tilt_subtitle),
                        checked = tiltEnabled,
                        locked = !isPro,
                        proLabel = proLabel,
                        onCheckedChange = { enabled ->
                            requirePhysicsPro {
                                tiltEnabled = enabled
                                selectedWeather = WeatherMode.CUSTOM
                                sendUpdate()
                            }
                        }
                    )
                    HorizontalDivider(color = SnowPalette.CardBorder)
                    SettingSwitchRow(
                        emoji = "🌪️",
                        title = stringResource(R.string.gusts_title),
                        subtitle = stringResource(R.string.gusts_subtitle),
                        checked = gustsEnabled,
                        locked = !isPro,
                        proLabel = proLabel,
                        onCheckedChange = { enabled ->
                            requirePhysicsPro {
                                gustsEnabled = enabled
                                selectedWeather = WeatherMode.CUSTOM
                                sendUpdate()
                            }
                        }
                    )
                    HorizontalDivider(color = SnowPalette.CardBorder)
                    // Natural crystal flakes (Pro-only, defaults to original classic OFF).
                    SettingSwitchRow(
                        emoji = "❄️",
                        title = stringResource(R.string.physics_natural_classic_title),
                        subtitle = stringResource(R.string.physics_natural_classic_subtitle),
                        checked = isPro && enableNaturalClassic,
                        locked = !isPro,
                        proLabel = proLabel,
                        onCheckedChange = { enabled ->
                            requirePhysicsPro {
                                enableNaturalClassic = enabled
                                sendUpdate()
                            }
                        }
                    )
                    HorizontalDivider(color = SnowPalette.CardBorder)
                    // 3D crystal effect (Pro-only; requires natural crystal flakes when Pro).
                    SettingSwitchRow(
                        emoji = "✨",
                        title = stringResource(R.string.physics_3d_title),
                        subtitle = stringResource(R.string.physics_3d_subtitle),
                        checked = isPro && enableNaturalClassic && enable3dSnow,
                        enabled = !isPro || enableNaturalClassic,
                        locked = !isPro,
                        proLabel = proLabel,
                        onCheckedChange = { enabled ->
                            requirePhysicsPro {
                                enable3dSnow = enabled
                                sendUpdate()
                            }
                        }
                    )
                }

                SnowCard {
                    SectionHeader(
                        title = stringResource(R.string.configuration_title),
                        subtitle = if (!isProUnlocked) stringResource(R.string.home_sliders_locked) else null,
                        trailing = if (!isProUnlocked) { { ProLockBadge(proLabel) } } else null
                    )
                    SettingSlider(
                        title = stringResource(R.string.density_label, flakeCount.toInt()),
                        value = flakeCount,
                        valueRange = 50f..300f,
                        onValueChange = { value ->
                            updateConfigurationSlider { flakeCount = value }
                        }
                    )
                    SettingSlider(
                        title = stringResource(R.string.fall_speed_label, String.format(Locale.US, "%.1f", speed)),
                        value = speed,
                        valueRange = 0.5f..3.0f,
                        onValueChange = { value ->
                            updateConfigurationSlider { speed = value }
                        }
                    )
                    SettingSlider(
                        title = stringResource(R.string.flake_size_label, String.format(Locale.US, "%.1f", size)),
                        value = size,
                        valueRange = 0.5f..2.0f,
                        onValueChange = { value ->
                            updateConfigurationSlider { size = value }
                        }
                    )
                    SettingSlider(
                        title = stringResource(R.string.wind_label, String.format(Locale.US, "%.1f", wind)),
                        value = wind,
                        valueRange = -3.0f..3.0f,
                        onValueChange = { value ->
                            updateConfigurationSlider { wind = value }
                        }
                    )
                }

                GoogleScreensGuardCard(
                    hasUsageAccess = hasUsageAccess,
                    guardEnabled = googleGuardEnabled,
                    surfaceColor = SnowPalette.Card,
                    accentColor = SnowPalette.Ice,
                    titleColor = SnowPalette.TextPrimary,
                    onOpenSettings = { UsageAccessHelper.openUsageAccessSettings(context) },
                    onToggleChanged = { enabled ->
                        googleGuardEnabled = enabled
                        sendUpdate()
                    }
                )
            }

            // 8. Footer: feedback and ad privacy.
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TextButton(onClick = { sendFeedbackEmail(context) }) {
                    Text(
                        text = stringResource(R.string.feedback_prompt, FEEDBACK_EMAIL),
                        style = MaterialTheme.typography.bodySmall,
                        color = SnowPalette.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                // Required in the EEA/UK/CH so users can change or withdraw their ad consent at any time.
                if (privacyOptionsRequired && activity != null) {
                    TextButton(onClick = { adManager.showPrivacyOptions(activity) }) {
                        Text(
                            text = stringResource(R.string.privacy_settings),
                            color = SnowPalette.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (showAds) 64.dp else 0.dp))
        }

        // Anchored banner at the bottom; removed entirely for Pro users.
        if (showAds) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(SnowPalette.BackgroundTop)
                    .navigationBarsPadding()
            ) {
                BannerAd()
            }
        }
    }
}

/** One snowflake shape tile on the home screen. */
private class ShapeOption(
    val flakeType: Int,
    val title: String,
    val subtitle: String,
    val checked: Boolean,
    val setChecked: (Boolean) -> Unit
)

/** One holiday effect tile on the home screen. */
private class HolidayOption(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val checked: Boolean,
    val setChecked: (Boolean) -> Unit
)

@Composable
fun PermissionGuideDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var currentStep by remember { mutableStateOf(0) }
    // Steps 1-4 are the standard overlay permission flow; step 5 is the manufacturer-specific hint
    // and reuses the last screenshot (no separate asset).
    val stepPaths = remember {
        listOf("guide/1.png", "guide/2.png", "guide/3.png", "guide/4.png", "guide/4.png")
    }
    val oem = remember { OemHints.detect() }
    val oemHintRes = when (oem) {
        Oem.XIAOMI -> R.string.oem_hint_xiaomi
        Oem.OPPO -> R.string.oem_hint_oppo
        Oem.SAMSUNG -> R.string.oem_hint_samsung
        Oem.GENERIC -> R.string.oem_hint_generic
    }
    val currentImageBitmap = loadAssetImage(context, stepPaths[currentStep])

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E293B),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.permission_guide_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE0F7FA)
                    )
                    IconButton(onClick = onDismiss) {
                        Text("✕", color = Color(0xFF94A3B8), fontSize = 18.sp)
                    }
                }

                Text(
                    text = stringResource(R.string.permission_guide_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentImageBitmap != null) {
                        Image(
                            bitmap = currentImageBitmap,
                            contentDescription = stringResource(R.string.guide_step_label, currentStep + 1),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(stringResource(R.string.guide_step_label, currentStep + 1), color = Color.White)
                    }
                }

                if (currentStep == stepPaths.size - 1) {
                    Text(
                        text = stringResource(oemHintRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE0F7FA),
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { if (currentStep > 0) currentStep-- },
                        enabled = currentStep > 0
                    ) {
                        Text(stringResource(R.string.guide_prev), color = if (currentStep > 0) Color(0xFF00E5FF) else Color.Gray)
                    }

                    Text(
                        text = stringResource(R.string.guide_step_counter, currentStep + 1, stepPaths.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFE0F7FA),
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = { if (currentStep < stepPaths.size - 1) currentStep++ },
                        enabled = currentStep < stepPaths.size - 1
                    ) {
                        Text(stringResource(R.string.guide_next), color = if (currentStep < stepPaths.size - 1) Color(0xFF00E5FF) else Color.Gray)
                    }
                }

                Button(
                    onClick = {
                        onOpenSettings()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00E5FF),
                        contentColor = Color(0xFF0F172A)
                    )
                ) {
                    Text(stringResource(R.string.guide_grant), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun SnowflakePreviewIcon(
    flakeType: Int,
    color: Color = Color(0xFF80D8FF),
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val surfaceColor = if (enabled) color else color.copy(alpha = 0.38f)
    val backdropColor = when {
        color == Color.White -> Color(0xFF00BCD4).copy(alpha = 0.2f)
        color.luminance() < 0.18f -> Color(0xFFE2E8F0).copy(alpha = 0.24f)
        else -> Color(0xFF334155).copy(alpha = 0.55f)
    }

    val hexPath = remember { Path() }
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(backdropColor)
            .border(1.dp, Color(0xFF475569).copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2.5f
            val path = hexPath

            // Soft icy ambient glow behind crystal/snow forms
            if (flakeType != 8) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(surfaceColor.copy(alpha = surfaceColor.alpha * 0.32f), Color.Transparent),
                        center = center,
                        radius = r * 1.9f
                    ),
                    radius = r * 1.9f,
                    center = center
                )
            }

            when (flakeType) {
                0 -> {
                    // Stellar Dendrite: soft core + 6 arms with feathery sub-branches
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(surfaceColor, surfaceColor.copy(alpha = 0f)),
                            center = center,
                            radius = r * 0.7f
                        ),
                        radius = r * 0.7f,
                        center = center
                    )
                    for (i in 0..5) {
                        val angle = i * Math.PI / 3.0
                        val cosA = cos(angle).toFloat()
                        val sinA = sin(angle).toFloat()
                        val tip = Offset(center.x + cosA * r * 1.85f, center.y + sinA * r * 1.85f)
                        drawLine(color = surfaceColor, start = center, end = tip, strokeWidth = 1.6f, cap = StrokeCap.Round)

                        val mid = Offset(center.x + cosA * r * 0.98f, center.y + sinA * r * 0.98f)
                        val bLen = r * 0.62f
                        for (dir in listOf(-1.0, 1.0)) {
                            val ba = angle + dir * (Math.PI / 3.2)
                            drawLine(
                                color = surfaceColor.copy(alpha = surfaceColor.alpha * 0.85f),
                                start = mid,
                                end = Offset(mid.x + cos(ba).toFloat() * bLen, mid.y + sin(ba).toFloat() * bLen),
                                strokeWidth = 1.25f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                1 -> {
                    // Hexagonal Plate: translucent inner plates + soft rim + crystal veins
                    path.reset()
                    for (i in 0..5) {
                        val a = i * Math.PI / 3.0
                        val px = center.x + cos(a).toFloat() * r * 1.55f
                        val py = center.y + sin(a).toFloat() * r * 1.55f
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    drawPath(path = path, color = surfaceColor.copy(alpha = surfaceColor.alpha * 0.28f))
                    drawPath(path = path, color = surfaceColor.copy(alpha = surfaceColor.alpha * 0.9f), style = Stroke(width = 1.5f))
                    for (i in 0..5) {
                        val a = i * Math.PI / 3.0
                        drawLine(
                            color = surfaceColor.copy(alpha = surfaceColor.alpha * 0.55f),
                            start = center,
                            end = Offset(center.x + cos(a).toFloat() * r * 1.48f, center.y + sin(a).toFloat() * r * 1.48f),
                            strokeWidth = 1.1f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = surfaceColor, radius = r * 0.36f, center = center)
                }
                2 -> {
                    // 8-Point Crystal Star: glowing center + primary & diagonal rays
                    drawCircle(color = surfaceColor, radius = r * 0.42f, center = center)
                    for (i in 0..7) {
                        val angle = i * Math.PI / 4.0
                        val isPrimary = i % 2 == 0
                        val len = if (isPrimary) r * 1.85f else r * 1.32f
                        val sw = if (isPrimary) 1.7f else 1.2f
                        val rayAlpha = if (isPrimary) 0.95f else 0.72f
                        drawLine(
                            color = surfaceColor.copy(alpha = surfaceColor.alpha * rayAlpha),
                            start = center,
                            end = Offset(center.x + cos(angle).toFloat() * len, center.y + sin(angle).toFloat() * len),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                    }
                }
                3 -> {
                    // Fluffy Cluster: soft layered cotton/snow puffs
                    val puffs = listOf(
                        Triple(0f, 0f, 1.05f),
                        Triple(-0.62f, -0.35f, 0.78f),
                        Triple(0.65f, -0.25f, 0.74f),
                        Triple(0.28f, 0.62f, 0.80f),
                        Triple(-0.55f, 0.50f, 0.68f)
                    )
                    puffs.forEach { (ox, oy, pr) ->
                        val pCenter = Offset(center.x + ox * r, center.y + oy * r)
                        val pRadius = pr * r
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    surfaceColor.copy(alpha = surfaceColor.alpha * 0.85f),
                                    surfaceColor.copy(alpha = surfaceColor.alpha * 0.25f),
                                    Color.Transparent
                                ),
                                center = pCenter,
                                radius = pRadius
                            ),
                            radius = pRadius,
                            center = pCenter
                        )
                    }
                }
                4 -> {
                    // Diamond Tip Crystal: slender rays + faceted glowing diamond buds
                    drawCircle(color = surfaceColor, radius = r * 0.34f, center = center)
                    for (i in 0..5) {
                        val angle = i * Math.PI / 3.0
                        val cosA = cos(angle).toFloat()
                        val sinA = sin(angle).toFloat()
                        val tip = Offset(center.x + cosA * r * 1.35f, center.y + sinA * r * 1.35f)
                        drawLine(color = surfaceColor, start = center, end = tip, strokeWidth = 1.4f, cap = StrokeCap.Round)
                        val tipCenter = Offset(center.x + cosA * r * 1.55f, center.y + sinA * r * 1.55f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(surfaceColor, Color.Transparent),
                                center = tipCenter,
                                radius = r * 0.42f
                            ),
                            radius = r * 0.42f,
                            center = tipCenter
                        )
                    }
                }
                5 -> {
                    // 12-Point Radiant Star: bright core + alternating tapered rays
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(surfaceColor, surfaceColor.copy(alpha = 0f)),
                            center = center,
                            radius = r * 0.68f
                        ),
                        radius = r * 0.68f,
                        center = center
                    )
                    for (i in 0..11) {
                        val angle = i * Math.PI / 6.0
                        val isPrimary = i % 2 == 0
                        val len = if (isPrimary) r * 1.85f else r * 1.18f
                        val sw = if (isPrimary) 1.5f else 1.05f
                        drawLine(
                            color = surfaceColor.copy(alpha = surfaceColor.alpha * (if (isPrimary) 0.95f else 0.72f)),
                            start = center,
                            end = Offset(center.x + cos(angle).toFloat() * len, center.y + sin(angle).toFloat() * len),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                    }
                }
                6 -> {
                    // Cross Ice Crystal: 4 main needles with soft pearl tips + 4 diagonal barbs
                    drawCircle(color = surfaceColor, radius = r * 0.36f, center = center)
                    for (i in 0..3) {
                        val angle = i * Math.PI / 2.0
                        val cosA = cos(angle).toFloat()
                        val sinA = sin(angle).toFloat()
                        val tip = Offset(center.x + cosA * r * 1.72f, center.y + sinA * r * 1.72f)
                        drawLine(color = surfaceColor, start = center, end = tip, strokeWidth = 1.55f, cap = StrokeCap.Round)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(surfaceColor, Color.Transparent),
                                center = tip,
                                radius = r * 0.36f
                            ),
                            radius = r * 0.36f,
                            center = tip
                        )
                        val diag = angle + Math.PI / 4.0
                        drawLine(
                            color = surfaceColor.copy(alpha = surfaceColor.alpha * 0.72f),
                            start = center,
                            end = Offset(center.x + cos(diag).toFloat() * r * 1.02f, center.y + sin(diag).toFloat() * r * 1.02f),
                            strokeWidth = 1.1f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                7 -> {
                    // Soft Snow Dust: luminous radial snow mist speck
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                surfaceColor,
                                surfaceColor.copy(alpha = surfaceColor.alpha * 0.55f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = r * 1.55f
                        ),
                        radius = r * 1.55f,
                        center = center
                    )
                }
                8 -> {
                    // Natural Snowfall: multi-depth organic particles with subtle foreground bokeh halo
                    drawCircle(color = surfaceColor.copy(alpha = 0.22f), radius = r * 1.45f, center = center)
                    drawCircle(color = surfaceColor.copy(alpha = 0.9f), radius = r * 0.72f, center = Offset(center.x - r * 0.45f, center.y - r * 0.2f))
                    drawCircle(color = surfaceColor.copy(alpha = 0.65f), radius = r * 0.48f, center = Offset(center.x + r * 0.7f, center.y - r * 0.65f))
                    drawCircle(color = surfaceColor.copy(alpha = 0.75f), radius = r * 0.56f, center = Offset(center.x + r * 0.45f, center.y + r * 0.7f))
                    drawCircle(color = surfaceColor.copy(alpha = 0.35f), radius = r * 0.32f, center = Offset(center.x - r * 0.85f, center.y + r * 0.85f))
                }
            }
        }
    }
}

@Composable
fun SettingSlider(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Color(0xFFE0F7FA) else Color(0xFF64748B)
        )
        Slider(
            value = value,
            valueRange = valueRange,
            enabled = enabled,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = if (enabled) Color(0xFF80D8FF) else Color(0xFF475569),
                activeTrackColor = if (enabled) Color(0xFF00BCD4) else Color(0xFF334155),
                inactiveTrackColor = Color(0xFF1E293B)
            )
        )
    }
}

@Composable
fun GoogleScreensGuardCard(
    hasUsageAccess: Boolean,
    guardEnabled: Boolean,
    surfaceColor: Color,
    accentColor: Color,
    titleColor: Color,
    onOpenSettings: () -> Unit,
    onToggleChanged: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, Color(0xFF334155)),
        tonalElevation = 2.dp
    ) {
        if (!hasUsageAccess) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🛡️", fontSize = 20.sp)
                    Text(
                        text = stringResource(R.string.guard_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                }
                Text(
                    text = stringResource(R.string.guard_description_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF80D8FF)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.guard_action_allow),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "🛡️", fontSize = 22.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.guard_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = stringResource(R.string.guard_status_allowed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.guard_description_allowed),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = guardEnabled,
                    onCheckedChange = onToggleChanged,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = accentColor
                    )
                )
            }
        }
    }
}
