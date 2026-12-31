package com.newtube.mobile.ui.common;

import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * OriginOS 7 Glow Touch interactive refraction tracker.
 *
 * <p>Tracks finger down and drag coordinates to drive a smooth radial bloom on a
 * {@link LiquidGlassDrawable}, fading out smoothly on release/cancel. Optionally pairs with
 * {@link AtomicSpring} tactile press physics without consuming click events.
 */
public final class GlowTouchTracker {
    private static final long FADE_IN_MS = 110L;
    private static final long FADE_OUT_MS = 280L;

    private final LiquidGlassDrawable mDrawable;
    private final boolean mWithPressPhysics;
    private float mGlowX;
    private float mGlowY;
    private float mGlowAlpha;
    @Nullable private ValueAnimator mAnimator;

    public GlowTouchTracker(@NonNull LiquidGlassDrawable drawable, boolean withPressPhysics) {
        mDrawable = drawable;
        mWithPressPhysics = withPressPhysics;
    }

    /** Attaches this tracker to {@code view} without interfering with clicks/scrolls. */
    public static GlowTouchTracker attach(@NonNull View view, @NonNull LiquidGlassDrawable drawable, boolean withPressPhysics) {
        GlowTouchTracker tracker = new GlowTouchTracker(drawable, withPressPhysics);
        view.setOnTouchListener((v, event) -> {
            tracker.onTouchEvent(v, event);
            return false;
        });
        return tracker;
    }

    /** Updates glow state and optional spring press physics for a touch event. */
    public void onTouchEvent(@NonNull View view, @NonNull MotionEvent event) {
        if (mWithPressPhysics) {
            AtomicSpring.handlePressEvent(view, event);
        }
        if (BatterySaver.lite()) {
            return;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mGlowX = event.getX();
                mGlowY = event.getY();
                animateAlpha(1f, FADE_IN_MS);
                break;
            case MotionEvent.ACTION_MOVE:
                mGlowX = event.getX();
                mGlowY = event.getY();
                mDrawable.setGlow(mGlowX, mGlowY, mGlowAlpha);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                animateAlpha(0f, FADE_OUT_MS);
                break;
            default:
                break;
        }
    }

    private void animateAlpha(float target, long durationMs) {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        mAnimator = ValueAnimator.ofFloat(mGlowAlpha, target);
        mAnimator.setDuration(durationMs);
        mAnimator.setInterpolator(new DecelerateInterpolator());
        mAnimator.addUpdateListener(a -> {
            mGlowAlpha = (float) a.getAnimatedValue();
            mDrawable.setGlow(mGlowX, mGlowY, mGlowAlpha);
        });
        mAnimator.start();
    }

    /** Stops any running glow fade animator cleanly when detached. */
    public void cancel() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        mGlowAlpha = 0f;
        mDrawable.setGlow(mGlowX, mGlowY, 0f);
    }
}
