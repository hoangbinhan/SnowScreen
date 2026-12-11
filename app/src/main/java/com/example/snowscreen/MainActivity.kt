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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

    // Ice Blue Theme Palette
    val icePrimary = Color(0xFF00BCD4)
    val iceSurfaceVariant = Color(0xFF1E293B).copy(alpha = 0.85f)
    val iceOnSurfaceVariant = Color(0xFFE0F7FA)

    // Sweeping Light Shimmer Animation
    val infiniteTransition = rememberInfiniteTransition(label = "ShimmerTransition")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerOffset"
    )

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B132B),
                        Color(0xFF1C2541),
                        Color(0xFF3A506B)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: title + live status pill
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.header_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8)
                    )
                }
                val (statusText, statusColor) = when {
                    !isRunning -> stringResource(R.string.status_off) to Color(0xFF94A3B8)
                    isPaused -> stringResource(R.string.status_paused) to Color(0xFFFFB74D)
                    else -> stringResource(R.string.status_on) to Color(0xFF69F0AE)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // "Share app" button: opens the share sheet with an invite message + Play link.
                    val shareColor = Color(0xFF80D8FF)
                    Surface(
                        onClick = {
                            analytics.appShared("header")
                            AppSharer.share(context)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .semantics { contentDescription = shareDescription },
                        shape = CircleShape,
                        color = shareColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, shareColor.copy(alpha = 0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ShareGlyph(color = shareColor, modifier = Modifier.size(18.dp))
                        }
                    }
                    // Manual "Rate app" button: always available, opens the Play Store listing.
                    val rateColor = Color(0xFFFFD54F)
                    Surface(
                        onClick = { ReviewPrompter.openStorePage(context) },
                        modifier = Modifier
                            .size(40.dp)
                            .semantics { contentDescription = rateDescription },
                        shape = CircleShape,
                        color = rateColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, rateColor.copy(alpha = 0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("★", color = rateColor, fontSize = 18.sp)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                            Text(statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                    }
                }
            }

            // Sweeping Light Gradient Brush
            val startX = shimmerOffset * 1000f
            val shimmerBrush = if (isRunning) {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFE53935), Color(0xFFFF8A80), Color(0xFFE53935)),
                    start = Offset(startX - 250f, 0f),
                    end = Offset(startX + 250f, 0f)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF00BCD4), Color(0xFFFFFFFF), Color(0xFF00BCD4)),
                    start = Offset(startX - 250f, 0f),
                    end = Offset(startX + 250f, 0f)
                )
            }

            // Main Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(shimmerBrush)
            ) {
                Button(
                    onClick = {
                        hasPermission = hasOverlayPermission()
                        if (!hasPermission) {
                            showGuideDialog = true
                            return@Button
                        }

                        if (isRunning) {
                            stopService()
                            // Natural break: user finished a snow session. Capped inside AdManager.
                            activity?.let { adManager.maybeShowInterstitial(it) }
                        } else {
                            if (areAllShapesDisabled()) {
                                Toast.makeText(context, shapeToastText, Toast.LENGTH_SHORT).show()
                                return@Button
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
                    },
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = if (isRunning) Color.White else Color(0xFF0B132B)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(text = if (isRunning) "🛑" else "❄️", fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isRunning) stringResource(R.string.button_stop_snow) else stringResource(R.string.button_start_snow),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // Permission Warning Card
            AnimatedVisibility(
                visible = !hasPermission,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF7F1D1D).copy(alpha = 0.9f),
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "⚠️", fontSize = 20.sp)
                            Text(
                                text = stringResource(R.string.permission_required_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = stringResource(R.string.permission_required_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFECACA)
                        )
                        Button(
                            onClick = { showGuideDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF7F1D1D)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.permission_guide_button), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Holiday Effects Card (Pro)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = iceSurfaceVariant,
                border = BorderStroke(1.dp, Color(0xFF334155)),
                tonalElevation = 2.dp
            ) {
                fun setHolidayEffect(enabled: Boolean, apply: (Boolean) -> Unit) {
                    if (isPro) {
                        apply(enabled)
                        sendUpdate()
                    } else {
                        showHolidayProDialog = true
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.holiday_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = iceOnSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.holiday_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    HolidayToggleRow(
                        emoji = "💡",
                        title = stringResource(R.string.holiday_lights_title),
                        subtitle = stringResource(R.string.holiday_lights_subtitle),
                        checked = isPro && enableLightBorder,
                        isPro = isPro,
                        accent = icePrimary,
                        textColor = iceOnSurfaceVariant,
                        onCheckedChange = { setHolidayEffect(it) { v -> enableLightBorder = v } }
                    )
                    HorizontalDivider(color = Color(0xFF334155))
                    HolidayToggleRow(
                        emoji = "⛄",
                        title = stringResource(R.string.holiday_pile_title),
                        subtitle = stringResource(R.string.holiday_pile_subtitle),
                        checked = isPro && enableSnowPile,
                        isPro = isPro,
                        accent = icePrimary,
                        textColor = iceOnSurfaceVariant,
                        onCheckedChange = { setHolidayEffect(it) { v -> enableSnowPile = v } }
                    )
                    HorizontalDivider(color = Color(0xFF334155))
                    HolidayToggleRow(
                        emoji = "🛷",
                        title = stringResource(R.string.holiday_sleigh_title),
                        subtitle = stringResource(R.string.holiday_sleigh_subtitle),
                        checked = isPro && enableSantaSleigh,
                        isPro = isPro,
                        accent = icePrimary,
                        textColor = iceOnSurfaceVariant,
                        onCheckedChange = { setHolidayEffect(it) { v -> enableSantaSleigh = v } }
                    )
                    HorizontalDivider(color = Color(0xFF334155))
                    HolidayToggleRow(
                        emoji = "🎁",
                        title = stringResource(R.string.holiday_gifts_title),
                        subtitle = stringResource(R.string.holiday_gifts_subtitle),
                        checked = isPro && enableFallingGifts,
                        isPro = isPro,
                        accent = icePrimary,
                        textColor = iceOnSurfaceVariant,
                        onCheckedChange = { setHolidayEffect(it) { v -> enableFallingGifts = v } }
                    )
                    HorizontalDivider(color = Color(0xFF334155))
                    HolidayToggleRow(
                        emoji = "🎆",
                        title = stringResource(R.string.holiday_fireworks_title),
                        subtitle = stringResource(R.string.holiday_fireworks_subtitle),
                        checked = isPro && enableFireworks,
                        isPro = isPro,
                        accent = icePrimary,
                        textColor = iceOnSurfaceVariant,
                        onCheckedChange = { setHolidayEffect(it) { v -> enableFireworks = v } }
                    )
                }
            }

            // Weather Presets Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.weather_presets_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF80D8FF),
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherMode.entries.forEach { mode ->
                        if (mode != WeatherMode.CUSTOM) {
                            FilterChip(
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
                                label = { Text(presetLabelRes(mode)?.let { stringResource(it) } ?: mode.name) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = icePrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = iceSurfaceVariant,
                                    labelColor = iceOnSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            // Fixed Google Screens Guard Card (between Weather Presets and Snowflake Shapes)
            GoogleScreensGuardCard(
                hasUsageAccess = hasUsageAccess,
                guardEnabled = googleGuardEnabled,
                surfaceColor = iceSurfaceVariant,
                accentColor = icePrimary,
                titleColor = iceOnSurfaceVariant,
                onOpenSettings = { UsageAccessHelper.openUsageAccessSettings(context) },
                onToggleChanged = { enabled ->
                    googleGuardEnabled = enabled
                    sendUpdate()
                }
            )

            // Live wallpaper: snow on the home and lock screen, over a picked photo or the night sky.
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = iceSurfaceVariant,
                border = BorderStroke(1.dp, Color(0xFF334155)),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.wallpaper_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = iceOnSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            if (isPro) R.string.wallpaper_subtitle_pro else R.string.wallpaper_subtitle_free
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                    Button(
                        onClick = {
                            openWallpaperFrom(0)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = icePrimary, contentColor = Color.White)
                    ) {
                        Text(stringResource(R.string.wallpaper_set_button), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                wallpaperPhotoPicker.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.wallpaper_pick_photo), color = Color(0xFF80D8FF))
                        }
                        if (hasWallpaperPhoto) {
                            TextButton(
                                onClick = {
                                    com.hoangbinhan.snowscreen.wallpaper.WallpaperLauncher.clearPhoto(context)
                                    hasWallpaperPhoto = false
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.wallpaper_use_night_sky), color = Color(0xFF94A3B8))
                            }
                        }
                    }
                }
            }

            // Snowflake Shapes Customization Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = iceSurfaceVariant,
                border = BorderStroke(1.dp, Color(0xFF334155)),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val hasCustomColors = isPro && shapeColors.values.any { it != SnowSettings.DEFAULT_SHAPE_COLOR }
                    fun displayedShapeColor(flakeType: Int): Int =
                        if (isPro) (shapeColors[flakeType] ?: SnowSettings.DEFAULT_SHAPE_COLOR) else SnowSettings.DEFAULT_SHAPE_COLOR
                    fun openShapeColorEditor(flakeType: Int, title: String) {
                        editingColorShape = flakeType to title
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.shapes_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = iceOnSurfaceVariant
                        )
                        if (hasCustomColors) {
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
                                    color = Color(0xFF80D8FF),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    val naturalTitle = stringResource(R.string.shape_natural_title)
                    ShapeToggleRow(
                        flakeType = 8,
                        title = naturalTitle,
                        subtitle = stringResource(R.string.shape_natural_subtitle),
                        checked = enableNaturalSnow,
                        colorArgb = displayedShapeColor(8),
                        onColorClick = { openShapeColorEditor(8, naturalTitle) },
                        onCheckedChange = {
                            enableNaturalSnow = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val dendriteTitle = stringResource(R.string.shape_dendrite_title)
                    ShapeToggleRow(
                        flakeType = 0,
                        title = dendriteTitle,
                        subtitle = stringResource(R.string.shape_dendrite_subtitle),
                        checked = enableDendrite,
                        colorArgb = displayedShapeColor(0),
                        onColorClick = { openShapeColorEditor(0, dendriteTitle) },
                        onCheckedChange = {
                            enableDendrite = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val hexagonTitle = stringResource(R.string.shape_hexagon_title)
                    ShapeToggleRow(
                        flakeType = 1,
                        title = hexagonTitle,
                        subtitle = stringResource(R.string.shape_hexagon_subtitle),
                        checked = enableHexagon,
                        colorArgb = displayedShapeColor(1),
                        onColorClick = { openShapeColorEditor(1, hexagonTitle) },
                        onCheckedChange = {
                            enableHexagon = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val starTitle = stringResource(R.string.shape_star_title)
                    ShapeToggleRow(
                        flakeType = 2,
                        title = starTitle,
                        subtitle = stringResource(R.string.shape_star_subtitle),
                        checked = enableStar,
                        colorArgb = displayedShapeColor(2),
                        onColorClick = { openShapeColorEditor(2, starTitle) },
                        onCheckedChange = {
                            enableStar = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val clusterTitle = stringResource(R.string.shape_cluster_title)
                    ShapeToggleRow(
                        flakeType = 3,
                        title = clusterTitle,
                        subtitle = stringResource(R.string.shape_cluster_subtitle),
                        checked = enableCluster,
                        colorArgb = displayedShapeColor(3),
                        onColorClick = { openShapeColorEditor(3, clusterTitle) },
                        onCheckedChange = {
                            enableCluster = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val diamondTitle = stringResource(R.string.shape_diamond_title)
                    ShapeToggleRow(
                        flakeType = 4,
                        title = diamondTitle,
                        subtitle = stringResource(R.string.shape_diamond_subtitle),
                        checked = enableDiamond,
                        colorArgb = displayedShapeColor(4),
                        onColorClick = { openShapeColorEditor(4, diamondTitle) },
                        onCheckedChange = {
                            enableDiamond = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val star12Title = stringResource(R.string.shape_star12_title)
                    ShapeToggleRow(
                        flakeType = 5,
                        title = star12Title,
                        subtitle = stringResource(R.string.shape_star12_subtitle),
                        checked = enableStar12,
                        colorArgb = displayedShapeColor(5),
                        onColorClick = { openShapeColorEditor(5, star12Title) },
                        onCheckedChange = {
                            enableStar12 = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val crossTitle = stringResource(R.string.shape_cross_title)
                    ShapeToggleRow(
                        flakeType = 6,
                        title = crossTitle,
                        subtitle = stringResource(R.string.shape_cross_subtitle),
                        checked = enableCross,
                        colorArgb = displayedShapeColor(6),
                        onColorClick = { openShapeColorEditor(6, crossTitle) },
                        onCheckedChange = {
                            enableCross = it
                            sendUpdate()
                        }
                    )

                    HorizontalDivider(color = Color(0xFF334155))

                    val dustTitle = stringResource(R.string.shape_dust_title)
                    ShapeToggleRow(
                        flakeType = 7,
                        title = dustTitle,
                        subtitle = stringResource(R.string.shape_dust_subtitle),
                        checked = enableDust,
                        colorArgb = displayedShapeColor(7),
                        onColorClick = { openShapeColorEditor(7, dustTitle) },
                        onCheckedChange = {
                            enableDust = it
                            sendUpdate()
                        }
                    )
                }
            }

            // Physics & Smart Toggles Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = iceSurfaceVariant,
                border = BorderStroke(1.dp, Color(0xFF334155)),
                tonalElevation = 2.dp
            ) {
                fun requirePhysicsPro(action: () -> Unit) {
                    if (isPro) {
                        action()
                    } else {
                        showPhysicsProDialog = true
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.physics_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = iceOnSurfaceVariant
                    )

                    // Sensor Tilt Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "📱", fontSize = 22.sp)
                            Column {
                                Text(stringResource(R.string.tilt_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = iceOnSurfaceVariant)
                                Text(stringResource(R.string.tilt_subtitle), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                        }
                        Switch(
                            checked = tiltEnabled,
                            onCheckedChange = { enabled ->
                                requirePhysicsPro {
                                    tiltEnabled = enabled
                                    selectedWeather = WeatherMode.CUSTOM
                                    sendUpdate()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = icePrimary
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFF334155))

                    // Random Wind Gusts Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "🌪️", fontSize = 22.sp)
                            Column {
                                Text(stringResource(R.string.gusts_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = iceOnSurfaceVariant)
                                Text(stringResource(R.string.gusts_subtitle), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                        }
                        Switch(
                            checked = gustsEnabled,
                            onCheckedChange = { enabled ->
                                requirePhysicsPro {
                                    gustsEnabled = enabled
                                    selectedWeather = WeatherMode.CUSTOM
                                    sendUpdate()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = icePrimary
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFF334155))

                    // Natural Crystal Flakes Toggle (Pro-only, defaults to original classic OFF)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "❄️", fontSize = 22.sp)
                            Column {
                                Text(stringResource(R.string.physics_natural_classic_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = iceOnSurfaceVariant)
                                Text(stringResource(R.string.physics_natural_classic_subtitle), style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                        }
                        Switch(
                            checked = isPro && enableNaturalClassic,
                            onCheckedChange = { enabled ->
                                requirePhysicsPro {
                                    enableNaturalClassic = enabled
                                    sendUpdate()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = icePrimary
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFF334155))

                    // 3D Crystal Effect Toggle (Pro-only; requires Natural Crystal Flakes when Pro)
                    val canToggle3d = !isPro || enableNaturalClassic
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "✨", fontSize = 22.sp)
                            Column {
                                Text(
                                    stringResource(R.string.physics_3d_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = if (canToggle3d) iceOnSurfaceVariant else Color(0xFF64748B)
                                )
                                Text(
                                    stringResource(R.string.physics_3d_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (canToggle3d) Color(0xFF94A3B8) else Color(0xFF475569)
                                )
                            }
                        }
                        Switch(
                            checked = isPro && enableNaturalClassic && enable3dSnow,
                            enabled = canToggle3d,
                            onCheckedChange = { enabled ->
                                requirePhysicsPro {
                                    enable3dSnow = enabled
                                    sendUpdate()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = icePrimary
                            )
                        )
                    }
                }
            }

            // Advanced Sliders Card (Configuration)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = iceSurfaceVariant,
                border = BorderStroke(1.dp, Color(0xFF334155)),
                tonalElevation = 2.dp
            ) {
                fun updateConfigurationSlider(applyValue: () -> Unit) {
                    if (isProUnlocked) {
                        applyValue()
                        selectedWeather = WeatherMode.CUSTOM
                        sendUpdate()
                    } else {
                        showProDialog = true
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.configuration_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = iceOnSurfaceVariant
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
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = { sendFeedbackEmail(context) }) {
                Text(
                    text = stringResource(R.string.feedback_prompt, FEEDBACK_EMAIL),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )
            }

            // Required in the EEA/UK/CH so users can change or withdraw their ad consent at any time.
            if (privacyOptionsRequired && activity != null) {
                TextButton(onClick = { adManager.showPrivacyOptions(activity) }) {
                    Text(
                        text = stringResource(R.string.privacy_settings),
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (showAds) 80.dp else 16.dp))
        }

        // Anchored banner at the bottom; removed entirely for Pro users.
        if (showAds) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xFF0B132B))
                    .navigationBarsPadding()
            ) {
                BannerAd()
            }
        }
    }
}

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
fun ShapeToggleRow(
    flakeType: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    colorArgb: Int,
    onColorClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val colorButtonDescription = stringResource(R.string.shape_color_button_desc, title)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SnowflakePreviewIcon(
                flakeType = flakeType,
                color = Color(colorArgb),
                enabled = checked,
                modifier = Modifier.clickable(onClick = onColorClick)
            )
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = Color(0xFFE0F7FA))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (checked) Color(colorArgb) else Color(colorArgb).copy(alpha = 0.45f))
                .border(1.5.dp, Color(0xFF94A3B8), CircleShape)
                .semantics { contentDescription = colorButtonDescription }
                .clickable(onClick = onColorClick)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF00BCD4)
            )
        )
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

/**
 * One switch row in the Holiday Effects card. Free users see a PRO badge and the
 * switch stays off; tapping it opens the paywall (handled by [onCheckedChange]).
 */
@Composable
private fun HolidayToggleRow(
    emoji: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    isPro: Boolean,
    accent: Color,
    textColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(text = emoji, fontSize = 22.sp)
            Column {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = textColor
                    )
                    if (!isPro) {
                        Text(
                            text = stringResource(R.string.pro_badge),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFFC107))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent
            )
        )
    }
}
