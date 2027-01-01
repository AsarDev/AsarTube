package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Animatable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * In-app launch animation played over Home's first frame once per process.
 *
 * <p>The default ({@link #ASARTUBE_LAUNCH}, "AsarTube Launch") runs the exact 3-phase
 * YouTube cold-start sequence using the 100% transparent {@code ic_asartube_logo_transparent}
 * vector centered at 112dp × 112dp over {@code #000000} (Dark) or {@code #FFFFFF} (Light):
 * <ol>
 *   <li>Phase 1 — Static Hold (0ms → 350ms): 1.0f scale, 1.0f alpha.</li>
 *   <li>Phase 2 — Subtle Scale-Down (350ms → 650ms): 1.0f → 0.82f with {@link FastOutSlowInInterpolator}.</li>
 *   <li>Phase 3 — Fast Clean Fade-Out (650ms → 830ms): alpha 1.0f → 0.0f holding scale at 0.82f.</li>
 * </ol>
 */
public final class LaunchSplash {
    public static final int OFF = 0;
    public static final int GLASS_TILE = 1;
    public static final int GLASS_SHADOW = 2;
    public static final int TRACE = 3;
    public static final int PILL = 4;
    public static final int RIPPLE = 5;
    public static final int ASARTUBE_LAUNCH = 7;

    private static final String PREFS = "launch_splash";
    private static final String STYLE = "style";

    // Exact YouTube 3-phase launch timing.
    private static final long YT_HOLD_MS = 350L;
    private static final long YT_SCALE_MS = 300L;
    private static final long YT_FADE_MS = 180L;
    private static final float YT_END_SCALE = 0.82f;
    private static final int YT_LOGO_DP = 112;

    // Legacy AVD splash timing.
    private static final long PLAY_MS = 520L;
    private static final long MAX_WAIT_MS = 2400L;
    private static final long FADE_MS = 180L;

    private static boolean sPlayed;
    private static boolean sAnimDone;
    private static boolean sContentReady;
    private static boolean sDismissed;
    @androidx.annotation.Nullable
    private static android.view.View sSplash;
    @androidx.annotation.Nullable
    private static Runnable sMaxWait;

    private LaunchSplash() {
    }

    public static int style(Context context) {
        int saved = prefs(context).getInt(STYLE, ASARTUBE_LAUNCH);
        // Migrate removed Soundwave Pop (6) cleanly to AsarTube Launch.
        return saved == 6 ? ASARTUBE_LAUNCH : saved;
    }

    public static void setStyle(Context context, int style) {
        prefs(context).edit().putInt(STYLE, style).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static int drawable(int style) {
        switch (style) {
            case GLASS_SHADOW: return R.drawable.avd_splash_shadow;
            case TRACE: return R.drawable.avd_splash_trace;
            case PILL: return R.drawable.avd_splash_pill;
            case RIPPLE: return R.drawable.avd_splash_ripple;
            case ASARTUBE_LAUNCH: return R.drawable.ic_asartube_logo_transparent;
            default: return R.drawable.avd_splash_glass;
        }
    }

    public static void skip() {
        sPlayed = true;
        sContentReady = true;
    }

    /** Signals that Home's initial feed/cards are ready to show beneath the splash animation. */
    public static void markContentReady() {
        sContentReady = true;
        tryDismiss();
    }

    private static void tryDismiss() {
        android.view.View splash = sSplash;
        if (splash == null || sDismissed || !sAnimDone || !sContentReady) {
            return;
        }
        sDismissed = true;
        if (sMaxWait != null) {
            splash.removeCallbacks(sMaxWait);
            sMaxWait = null;
        }
        splash.animate().alpha(0f).setDuration(FADE_MS).setInterpolator(Motion.STANDARD)
                .withEndAction(() -> {
                    if (splash.getParent() instanceof ViewGroup) {
                        ((ViewGroup) splash.getParent()).removeView(splash);
                    }
                    if (sSplash == splash) {
                        sSplash = null;
                    }
                });
    }

    public static void play(Activity activity) {
        if (sPlayed) {
            return;
        }
        sPlayed = true;
        int style = style(activity);
        if (style == OFF) {
            sContentReady = true;
            return;
        }
        if (style == ASARTUBE_LAUNCH) {
            playYouTubeExact(activity);
            return;
        }
        sAnimDone = false;
        sDismissed = false;
        ImageView splash = new ImageView(activity);
        splash.setBackgroundColor(ContextCompat.getColor(activity, R.color.mobile_color_background));
        splash.setScaleType(ImageView.ScaleType.CENTER);
        splash.setImageResource(drawable(style));
        splash.setClickable(true);
        sSplash = splash;
        ((ViewGroup) activity.getWindow().getDecorView()).addView(splash,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (splash.getDrawable() instanceof Animatable) {
            ((Animatable) splash.getDrawable()).start();
        }
        splash.postDelayed(() -> {
            sAnimDone = true;
            tryDismiss();
        }, PLAY_MS);
        sMaxWait = () -> {
            sContentReady = true;
            sAnimDone = true;
            tryDismiss();
        };
        splash.postDelayed(sMaxWait, MAX_WAIT_MS);
    }

    /**
     * Exact 3-phase YouTube launch sequence:
     * 0–350ms hold at 1.0f → 350–650ms shrink 1.0f→0.82f (FastOutSlowIn) → 650–830ms fade out.
     */
    private static void playYouTubeExact(Activity activity) {
        int bgColor = ThemeMode.isLight(activity) ? 0xFFFFFFFF : 0xFF000000;
        int logoPx = Math.round(YT_LOGO_DP * activity.getResources().getDisplayMetrics().density);

        FrameLayout overlay = new FrameLayout(activity);
        overlay.setBackgroundColor(bgColor);
        overlay.setClickable(true);
        overlay.setFocusable(true);

        ImageView logo = new ImageView(activity);
        logo.setImageResource(R.drawable.ic_asartube_logo_transparent);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(logoPx, logoPx, Gravity.CENTER);
        overlay.addView(logo, lp);

        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        decor.addView(overlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        sSplash = overlay;

        FastOutSlowInInterpolator curve = new FastOutSlowInInterpolator();
        // Phase 1 (0–350ms): static hold at 1.0f scale, 1.0f alpha.
        overlay.postDelayed(() -> {
            // Phase 2 (350–650ms): smooth scale down 1.0f -> 0.82f (no bounce/overshoot).
            logo.animate()
                    .scaleX(YT_END_SCALE)
                    .scaleY(YT_END_SCALE)
                    .setDuration(YT_SCALE_MS)
                    .setInterpolator(curve)
                    .withEndAction(() -> {
                        // Phase 3 (650–830ms): clean fade-out holding scale at 0.82f.
                        overlay.animate()
                                .alpha(0f)
                                .setDuration(YT_FADE_MS)
                                .setInterpolator(curve)
                                .withEndAction(() -> {
                                    if (overlay.getParent() instanceof ViewGroup) {
                                        ((ViewGroup) overlay.getParent()).removeView(overlay);
                                    }
                                    if (sSplash == overlay) {
                                        sSplash = null;
                                    }
                                })
                                .start();
                    })
                    .start();
        }, YT_HOLD_MS);
    }
}
