package com.syedhunain.hisaabi.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import android.os.Build
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.syedhunain.hisaabi.BuildConfig
import com.syedhunain.hisaabi.data.Prefs
import java.lang.ref.WeakReference

/**
 * AdMob in one place. Debug builds use Google's test ad units (see app/build.gradle.kts).
 * Kept light so the app stays easy to use:
 * - one banner that stays on screen as you move around the app (it never reloads per page);
 * - full-screen ads only at app launch, every 5th new khata and every 15th entry,
 *   and never two within 3 minutes;
 * - no ad when coming back to the app from the background.
 */
object Ads {
    var ready by mutableStateOf(false)
        private set

    private const val MIN_GAP_MS = 3 * 60 * 1000L
    private var interstitial: InterstitialAd? = null
    private var loadingInterstitial = false
    private var lastShownAt = 0L
    private val counters = mutableMapOf<String, Int>()

    val isRobolectric: Boolean get() = Build.FINGERPRINT == "robolectric"

    @Suppress("UNUSED_PARAMETER")
    fun allowed(prefs: Prefs): Boolean = ready

    /** Ask for consent where the law needs it (Google UMP), then start the SDK. */
    private var prefsRef: Prefs? = null

    fun start(activity: Activity, prefs: Prefs) {
        prefsRef = prefs
        if (isRobolectric || ready) return
        runCatching {
            val consent = UserMessagingPlatform.getConsentInformation(activity)
            consent.requestConsentInfoUpdate(
                activity,
                ConsentRequestParameters.Builder().build(),
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        if (consent.canRequestAds()) initSdk(activity)
                    }
                },
                { if (consent.canRequestAds()) initSdk(activity) },
            )
            if (consent.canRequestAds()) initSdk(activity)
        }
    }

    private var initStarted = false

    private fun initSdk(activity: Activity) {
        if (initStarted) return
        initStarted = true
        runCatching {
            MobileAds.initialize(activity.applicationContext) {
                ready = true
                loadInterstitial(activity.applicationContext)
                loadAppOpen(activity.applicationContext)
            }
        }
    }

    private fun loadInterstitial(context: Context) {
        if (loadingInterstitial || interstitial != null) return
        loadingInterstitial = true
        InterstitialAd.load(
            context, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad; loadingInterstitial = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null; loadingInterstitial = false
                }
            },
        )
    }

    /**
     * Call at a natural break (e.g. after saving). Shows an interstitial on every [every]-th
     * event of this kind, if one is loaded and none was shown in the last 3 minutes.
     */
    fun onBreak(activity: Activity?, prefs: Prefs, event: String, every: Int) {
        if (activity == null || !allowed(prefs)) return
        val n = (counters[event] ?: 0) + 1
        counters[event] = n
        if (n % every != 0) return
        val now = System.currentTimeMillis()
        if (now - lastShownAt < MIN_GAP_MS) return
        val ad = interstitial
        if (ad == null) {
            loadInterstitial(activity.applicationContext); return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                loadInterstitial(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(e: com.google.android.gms.ads.AdError) {
                interstitial = null
                loadInterstitial(activity.applicationContext)
            }
        }
        lastShownAt = now
        suppressNextReturn()
        ad.show(activity)
    }

    // ---------- App open ads (app launch and coming back to the app) ----------

    private const val APP_OPEN_MAX_AGE_MS = 4 * 60 * 60 * 1000L
    private const val LAUNCH_WAIT_MS = 8_000L
    private var appOpen: AppOpenAd? = null
    private var appOpenLoadedAt = 0L
    private var loadingAppOpen = false
    private var launchActivity: WeakReference<Activity>? = null
    private var launchDeadline = 0L
    private var suppressReturn = false

    /** Call before opening another app/screen of ours (share, dial, pickers) so coming back shows no ad. */
    fun suppressNextReturn() {
        suppressReturn = true
    }

    private fun appOpenFresh(): Boolean =
        appOpen != null && System.currentTimeMillis() - appOpenLoadedAt < APP_OPEN_MAX_AGE_MS

    private fun loadAppOpen(context: Context) {
        if (BuildConfig.AD_APP_OPEN.isEmpty() || loadingAppOpen || appOpenFresh()) return
        loadingAppOpen = true
        AppOpenAd.load(
            context, BuildConfig.AD_APP_OPEN, AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpen = ad
                    appOpenLoadedAt = System.currentTimeMillis()
                    loadingAppOpen = false
                    // Cold start: show it if it arrived while the app is still opening.
                    val act = launchActivity?.get()
                    if (act != null && System.currentTimeMillis() < launchDeadline && !act.isFinishing) {
                        launchDeadline = 0L
                        showAppOpen(act)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingAppOpen = false
                }
            },
        )
    }

    /** Called from the activity's onStart. Only a fresh app launch shows an ad; coming back does not. */
    fun onAppStart(activity: Activity, coldStart: Boolean) {
        if (isRobolectric) return
        if (suppressReturn) {
            suppressReturn = false
            return
        }
        if (coldStart) {
            launchActivity = WeakReference(activity)
            launchDeadline = System.currentTimeMillis() + LAUNCH_WAIT_MS
            if (appOpenFresh()) {
                launchDeadline = 0L
                showAppOpen(activity)
            }
        }
    }

    private fun showAppOpen(activity: Activity) {
        val prefs = prefsRef ?: return
        if (!allowed(prefs)) return
        val ad = appOpen?.takeIf { appOpenFresh() }
        if (ad == null) {
            loadAppOpen(activity.applicationContext); return
        }
        val now = System.currentTimeMillis()
        if (now - lastShownAt < MIN_GAP_MS) return
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpen = null
                loadAppOpen(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(e: com.google.android.gms.ads.AdError) {
                appOpen = null
                loadAppOpen(activity.applicationContext)
            }
        }
        appOpen = null
        lastShownAt = now
        suppressNextReturn()
        ad.show(activity)
    }
}

/**
 * One banner for the whole app. The same AdView moves from screen to screen, so changing pages
 * never reloads it or leaves an empty gap. It is rebuilt only if the activity or width changes.
 */
internal object SharedBanner {
    private var adView: AdView? = null
    private var owner: WeakReference<Activity>? = null
    private var widthDp = 0

    fun attach(ctx: Context, width: Int): AdView {
        val activity = ctx.findActivityOrNull()
        var v = adView
        if (v == null || owner?.get() !== activity || widthDp != width) {
            v?.let { old ->
                (old.parent as? ViewGroup)?.removeView(old)
                runCatching { old.destroy() }
            }
            v = AdView(ctx).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, width))
                adUnitId = BuildConfig.AD_BANNER
                loadAd(AdRequest.Builder().build())
            }
            adView = v
            owner = WeakReference(activity)
            widthDp = width
        }
        // Take it from the previous screen (if any) and give it to this one.
        (v.parent as? ViewGroup)?.removeView(v)
        return v
    }

    private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivityOrNull()
        else -> null
    }
}

/** The app's banner. Every screen shows the same loaded ad, so it stays put when pages change. */
@Composable
fun BannerAd(prefs: Prefs, modifier: Modifier = Modifier) {
    if (!Ads.allowed(prefs)) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.toInt()
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx -> SharedBanner.attach(ctx, widthDp) },
            // Keep the ad alive: the next screen picks the same view up.
            onRelease = { },
        )
    }
}
