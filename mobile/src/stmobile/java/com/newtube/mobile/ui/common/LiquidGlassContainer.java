package com.newtube.mobile.ui.common;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Reusable OriginOS 7 "Premium Texture (Liquid Glass UI)" container.
 *
 * <p>Features:
 * <ul>
 *   <li>Real-time background blur via native {@code RenderEffect.createBlurEffect(28f, 28f, CLAMP)}
 *       on Android 12+ (API 31+) applied strictly on a dedicated backdrop layer so child text and
 *       icons stay sharp. Automatically skips nested {@code RenderEffect} layers inside parent
 *       {@link LiquidGlassContainer}s or Lite/flat mode to stay locked at 60/120 FPS.</li>
 *   <li>High-craft translucent frosted fallback (multi-stop gradient + luminance tint) on API &lt; 31.</li>
 *   <li>Crisp {@code 1dp} directional specular rim stroke and adaptive {@code 14%–22%} glass tint
 *       via {@link LiquidGlassDrawable}.</li>
 *   <li>Built-in {@link GlowTouchTracker} touch-tracking radial bloom and optional
 *       {@link AtomicSpring} tactile press physics.</li>
 * </ul>
 */
public class LiquidGlassContainer extends FrameLayout {
    /** Native RenderEffect blur radius (px) for OriginOS 7 Premium Texture. */
    public static final float BLUR_RADIUS_PX = 28f;
    private static final float DEFAULT_CORNER_DP = 22f;
    private static final float DEFAULT_ELEVATION_DP = 8f;

    private final View mBackdropLayer;
    private final LiquidGlassDrawable mGlassDrawable;
    private final GlowTouchTracker mGlowTracker;
    private float mCornerRadiusDp = DEFAULT_CORNER_DP;
    private boolean mAllowBlur = true;

    public LiquidGlassContainer(@NonNull Context context) {
        this(context, null, 0);
    }

    public LiquidGlassContainer(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LiquidGlassContainer(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float dp = context.getResources().getDisplayMetrics().density;

        boolean useFrostedFallback = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || Glass.flat();
        mGlassDrawable = new LiquidGlassDrawable(context, mCornerRadiusDp, useFrostedFallback);
        mGlowTracker = new GlowTouchTracker(mGlassDrawable, true);

        // Dedicated backdrop layer so RenderEffect blur never blurs foreground text or icons
        mBackdropLayer = new View(context);
        mBackdropLayer.setBackground(mGlassDrawable);
        mBackdropLayer.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        super.addView(mBackdropLayer, 0, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Rounded clip outline + soft elevated ambient shadow
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), mCornerRadiusDp * dp);
            }
        });
        setClipToOutline(true);
        setElevation(DEFAULT_ELEVATION_DP * dp);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            boolean light = ThemeMode.isLight(context);
            setOutlineAmbientShadowColor(light ? 0x26000000 : 0x66000000);
            setOutlineSpotShadowColor(light ? 0x22000000 : 0x55000000);
        }
    }

    public void setCornerRadiusDp(float cornerRadiusDp) {
        mCornerRadiusDp = cornerRadiusDp;
        mGlassDrawable.setCornerRadiusDp(cornerRadiusDp);
        invalidateOutline();
    }

    /** Disable native RenderEffect blur for lightweight RecyclerView list cards (uses frosted fallback). */
    public void setAllowBlur(boolean allowBlur) {
        mAllowBlur = allowBlur;
        applyBackdropEffect();
    }

    public void refreshTheme() {
        mGlassDrawable.setLightTheme(ThemeMode.isLight(getContext()));
        applyBackdropEffect();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        applyBackdropEffect();
    }

    @Override
    protected void onDetachedFromWindow() {
        mGlowTracker.cancel();
        AtomicSpring.cancelAll(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        mGlowTracker.onTouchEvent(this, ev);
        return super.dispatchTouchEvent(ev);
    }

    private void applyBackdropEffect() {
        boolean nestedGlass = hasGlassAncestor();
        boolean canNativeBlur = mAllowBlur
                && !nestedGlass
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !Glass.flat();
        mGlassDrawable.setFrostedFallback(!canNativeBlur);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (canNativeBlur) {
                mBackdropLayer.setRenderEffect(
                        RenderEffect.createBlurEffect(BLUR_RADIUS_PX, BLUR_RADIUS_PX, Shader.TileMode.CLAMP));
            } else {
                mBackdropLayer.setRenderEffect(null);
            }
        }
    }

    private boolean hasGlassAncestor() {
        ViewParent parent = getParent();
        while (parent != null) {
            if (parent instanceof LiquidGlassContainer || parent instanceof GlassView) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }
}
