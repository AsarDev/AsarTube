package com.newtube.mobile.ui.common;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Outline;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Shared-origin zero-flicker capsule morph animation modeled directly after Recap 2026
 * ({@code MobileRecapActivity}).
 *
 * <p>Records the exact screen bounds of the tapped button ({@link #putBounds}), grows the new
 * screen cleanly out of that button via {@link ViewOutlineProvider} rounded-capsule clipping
 * with {@code overridePendingTransition(0, 0)}, and shrinks back into the exact same button on
 * close.
 */
public final class MorphOrigin {
    public static final String EXTRA_FROM = "asartube:morph_from";
    private static final long OPEN_MS = 440L;
    private static final long CLOSE_MS = 360L;
    private static final Interpolator OPEN_CURVE = new PathInterpolator(0.2f, 0f, 0f, 1f);
    private static final Interpolator CLOSE_CURVE = new PathInterpolator(0.32f, 0f, 0.2f, 1f);
    private static final Interpolator SPRING_SCALE = new android.view.animation.OvershootInterpolator(0.42f);
    @Nullable private static int[] sPendingBounds;

    private final View mRoot;
    private final Rect mFrom = new Rect();
    private float mMorph = 1f;
    private boolean mClosing;
    @Nullable private ValueAnimator mAnimator;

    private MorphOrigin(@NonNull View root, @NonNull int[] rawBounds) {
        mRoot = root;
        mFrom.set(rawBounds[0], rawBounds[1], rawBounds[2], rawBounds[3]);
    }

    /** Stores the tapped button's screen bounds into {@code intent}. */
    public static void putBounds(@NonNull Intent intent, @Nullable View from) {
        int[] bounds = captureBounds(from);
        if (bounds != null) {
            intent.putExtra(EXTRA_FROM, bounds);
        }
    }

    /**
     * Captures the tapped button's screen bounds for presenter-driven launches (such as Search)
     * that construct their own {@link Intent} internally. Consumed once by {@link #attach}.
     */
    public static void setPendingBounds(@Nullable View from) {
        sPendingBounds = captureBounds(from);
    }

    /** Returns and clears pending tapped-view bounds (used by Settings sub-page morphs). */
    @Nullable
    public static int[] consumePendingBounds() {
        int[] bounds = sPendingBounds;
        sPendingBounds = null;
        return bounds;
    }

    @Nullable
    private static int[] captureBounds(@Nullable View from) {
        if (from == null || from.getWidth() == 0 || from.getHeight() == 0) {
            return null;
        }
        int[] at = new int[2];
        from.getLocationOnScreen(at);
        return new int[] {
                at[0], at[1], at[0] + from.getWidth(), at[1] + from.getHeight()
        };
    }

    /**
     * Launches {@code intent} growing out of {@code from} with zero window transition flicker.
     */
    public static void start(@NonNull Activity activity, @NonNull Intent intent, @Nullable View from) {
        putBounds(intent, from);
        activity.startActivity(intent);
        activity.overridePendingTransition(0, 0);
    }

    /**
     * Attaches the capsule morph opening animation to {@code root} if {@code intent} carries
     * {@link #EXTRA_FROM} or {@link #setPendingBounds} was set before launch. Returns the
     * controller (stored as a tag on {@code root}) or {@code null}.
     */
    @Nullable
    public static MorphOrigin attach(@NonNull View root, @Nullable Intent intent, boolean isFreshCreate) {
        if (!isFreshCreate) {
            sPendingBounds = null;
            return null;
        }
        int[] raw = intent != null ? intent.getIntArrayExtra(EXTRA_FROM) : null;
        if (raw == null || raw.length != 4) {
            raw = sPendingBounds;
        }
        sPendingBounds = null;
        if (raw == null || raw.length != 4) {
            return null;
        }
        final int bgColor = androidx.core.content.ContextCompat.getColor(
                root.getContext(), R.color.mobile_color_background);
        final android.graphics.drawable.Drawable prevBg = root.getBackground();
        final View child = (root instanceof android.view.ViewGroup
                && ((android.view.ViewGroup) root).getChildCount() > 0)
                ? ((android.view.ViewGroup) root).getChildAt(0) : null;

        MorphOrigin controller = new MorphOrigin(root, raw);
        controller.mMorph = 0f;
        root.setTag(R.id.morph_origin_controller, controller);
        root.setBackground(new android.graphics.drawable.ColorDrawable(bgColor));
        root.setAlpha(1f);
        if (child != null) {
            child.setAlpha(0f);
            child.setScaleX(0.96f);
            child.setScaleY(0.96f);
        }
        root.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                int w = view.getWidth();
                int h = view.getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                float m = controller.mMorph;
                int left = Math.round(controller.mFrom.left * (1f - m));
                int top = Math.round(controller.mFrom.top * (1f - m));
                int right = Math.round(controller.mFrom.right + (w - controller.mFrom.right) * m);
                int bottom = Math.round(controller.mFrom.bottom + (h - controller.mFrom.bottom) * m);
                // Exact Recap 2026 capsule smoothstep: fully round pill squaring at the very end.
                float square = Math.max(0f, (m - 0.72f) / 0.28f);
                square = square * square * (3f - 2f * square);
                float round = Math.min(right - left, bottom - top) * 0.5f;
                outline.setRoundRect(left, top, right, bottom, round * (1f - square));
            }
        });
        root.setClipToOutline(true);
        root.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                root.getViewTreeObserver().removeOnPreDrawListener(this);
                int[] at = new int[2];
                root.getLocationOnScreen(at);
                controller.mFrom.offset(-at[0], -at[1]);
                root.invalidateOutline();
                if (child != null) {
                    child.setScaleX(0.90f);
                    child.setScaleY(0.90f);
                    child.animate().alpha(1f).setStartDelay(0L).setDuration(OPEN_MS - 60L)
                            .setInterpolator(OPEN_CURVE).start();
                    android.animation.ObjectAnimator sx = android.animation.ObjectAnimator.ofFloat(child, View.SCALE_X, 0.90f, 1f);
                    android.animation.ObjectAnimator sy = android.animation.ObjectAnimator.ofFloat(child, View.SCALE_Y, 0.90f, 1f);
                    sx.setDuration(OPEN_MS).setInterpolator(SPRING_SCALE);
                    sy.setDuration(OPEN_MS).setInterpolator(SPRING_SCALE);
                    sx.start();
                    sy.start();
                }
                controller.animateTo(1f, OPEN_MS, OPEN_CURVE, () -> {
                    root.setClipToOutline(false);
                    root.setBackground(prevBg);
                    if (child != null) {
                        child.setAlpha(1f);
                        child.setScaleX(1f);
                        child.setScaleY(1f);
                    }
                });
                return true;
            }
        });
        return controller;
    }

    /**
     * Shrinks {@code root} back into the originating button before invoking {@code onDone},
     * matching {@code MobileRecapActivity.closeAnimated()} identically: inner content fades out
     * first (no top-right flicker inside the tiny circle) while the opaque capsule shrinks cleanly
     * all the way back into the tapped button.
     */
    public static boolean close(@NonNull View root, @NonNull Runnable onDone) {
        Object tag = root.getTag(R.id.morph_origin_controller);
        if (!(tag instanceof MorphOrigin)) {
            return false;
        }
        MorphOrigin controller = (MorphOrigin) tag;
        if (controller.mClosing) {
            return false; // second back press exits immediately instead of hanging
        }
        controller.mClosing = true;
        final boolean[] ran = {false};
        Runnable finishOnce = () -> {
            if (!ran[0]) {
                ran[0] = true;
                onDone.run();
            }
        };
        if (!root.isAttachedToWindow()) {
            finishOnce.run();
            return true;
        }
        int bgColor = androidx.core.content.ContextCompat.getColor(
                root.getContext(), R.color.mobile_color_background);
        root.setBackground(new android.graphics.drawable.ColorDrawable(bgColor));
        root.setAlpha(1f);
        root.setClipToOutline(true);
        // Cancel open mid-flight and reverse smoothly from current mMorph right back into the button!
        long dur = Math.max(140L, Math.round(CLOSE_MS * Math.max(0.25f, controller.mMorph)));
        if (root instanceof android.view.ViewGroup && ((android.view.ViewGroup) root).getChildCount() > 0) {
            View child = ((android.view.ViewGroup) root).getChildAt(0);
            child.animate().cancel();
            child.animate().alpha(0f).scaleX(0.96f).scaleY(0.96f)
                    .setStartDelay(0L).setDuration(dur).setInterpolator(CLOSE_CURVE).start();
        }
        root.postDelayed(finishOnce, dur + 80L);
        controller.animateTo(0f, dur, CLOSE_CURVE, finishOnce);
        return true;
    }

    private void animateTo(float target, long durationMs, @NonNull Interpolator interpolator,
                           @Nullable Runnable onEnd) {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        mAnimator = ValueAnimator.ofFloat(mMorph, target);
        mAnimator.setDuration(durationMs);
        mAnimator.setInterpolator(interpolator);
        mAnimator.addUpdateListener(a -> {
            mMorph = (float) a.getAnimatedValue();
            mRoot.invalidateOutline();
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (onEnd != null) {
                    onEnd.run();
                }
            }
        });
        mAnimator.start();
    }

    /**
     * Reusable in-activity capsule morph (used for every Settings sub-page opening from a row).
     * Grows {@code target} smoothly out of {@code rawBounds} with the exact Recap 2026 curve.
     */
    public static void morphView(@Nullable View target, @Nullable int[] rawBounds) {
        if (target == null || rawBounds == null || rawBounds.length != 4) {
            return;
        }
        Object prevTag = target.getTag(R.id.morph_origin_controller);
        if (prevTag instanceof MorphOrigin && ((MorphOrigin) prevTag).mAnimator != null) {
            ((MorphOrigin) prevTag).mAnimator.cancel();
        }
        final MorphOrigin controller = new MorphOrigin(target, rawBounds);
        controller.mMorph = 0f;
        target.setTag(R.id.morph_origin_controller, controller);
        target.setAlpha(0.18f);
        target.setScaleX(0.91f);
        target.setScaleY(0.91f);
        target.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                int w = view.getWidth();
                int h = view.getHeight();
                if (w <= 0 || h <= 0) return;
                float m = controller.mMorph;
                int left = Math.round(controller.mFrom.left * (1f - m));
                int top = Math.round(controller.mFrom.top * (1f - m));
                int right = Math.round(controller.mFrom.right + (w - controller.mFrom.right) * m);
                int bottom = Math.round(controller.mFrom.bottom + (h - controller.mFrom.bottom) * m);
                float square = Math.max(0f, (m - 0.72f) / 0.28f);
                square = square * square * (3f - 2f * square);
                float round = Math.min(Math.max(1, right - left), Math.max(1, bottom - top)) * 0.5f;
                outline.setRoundRect(left, top, right, bottom, round * (1f - square));
            }
        });
        target.setClipToOutline(true);
        target.post(() -> {
            int[] at = new int[2];
            target.getLocationOnScreen(at);
            controller.mFrom.offset(-at[0], -at[1]);
            target.setPivotX(controller.mFrom.centerX());
            target.setPivotY(controller.mFrom.centerY());
            target.invalidateOutline();
            target.animate().alpha(1f).setStartDelay(0L).setDuration(OPEN_MS - 60L)
                    .setInterpolator(OPEN_CURVE).start();
            android.animation.ObjectAnimator sx = android.animation.ObjectAnimator.ofFloat(target, View.SCALE_X, 0.91f, 1f);
            android.animation.ObjectAnimator sy = android.animation.ObjectAnimator.ofFloat(target, View.SCALE_Y, 0.91f, 1f);
            sx.setDuration(OPEN_MS).setInterpolator(SPRING_SCALE);
            sy.setDuration(OPEN_MS).setInterpolator(SPRING_SCALE);
            sx.start();
            sy.start();
            controller.animateTo(1f, OPEN_MS, OPEN_CURVE, () -> {
                target.setClipToOutline(false);
                target.setAlpha(1f);
                target.setScaleX(1f);
                target.setScaleY(1f);
            });
        });
    }

    /**
     * Smoothly shrinks {@code target} back into {@code rawBounds} (even mid-open!) and runs {@code onDone}.
     */
    public static boolean unmorphView(@Nullable View target, @Nullable int[] rawBounds, @NonNull Runnable onDone) {
        if (target == null || !target.isAttachedToWindow()) {
            return false;
        }
        Object tag = target.getTag(R.id.morph_origin_controller);
        final MorphOrigin controller;
        if (tag instanceof MorphOrigin) {
            controller = (MorphOrigin) tag;
            if (controller.mClosing) {
                return false;
            }
        } else if (rawBounds != null && rawBounds.length == 4) {
            controller = new MorphOrigin(target, rawBounds);
            int[] at = new int[2];
            target.getLocationOnScreen(at);
            controller.mFrom.offset(-at[0], -at[1]);
            controller.mMorph = 1f;
            target.setTag(R.id.morph_origin_controller, controller);
        } else {
            return false;
        }
        controller.mClosing = true;
        final boolean[] ran = {false};
        Runnable finishOnce = () -> {
            if (!ran[0]) {
                ran[0] = true;
                target.setClipToOutline(false);
                target.setAlpha(1f);
                target.setScaleX(1f);
                target.setScaleY(1f);
                target.setTag(R.id.morph_origin_controller, null);
                onDone.run();
            }
        };
        long dur = Math.max(140L, Math.round(CLOSE_MS * Math.max(0.25f, controller.mMorph)));
        target.animate().cancel();
        target.setPivotX(controller.mFrom.centerX());
        target.setPivotY(controller.mFrom.centerY());
        target.setClipToOutline(true);
        target.animate().alpha(0f).scaleX(0.94f).scaleY(0.94f)
                .setStartDelay(0L).setDuration(dur).setInterpolator(CLOSE_CURVE).start();
        target.postDelayed(finishOnce, dur + 80L);
        controller.animateTo(0f, dur, CLOSE_CURVE, finishOnce);
        return true;
    }
}
