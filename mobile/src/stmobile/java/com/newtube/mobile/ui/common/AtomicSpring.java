package com.newtube.mobile.ui.common;

import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * OriginOS 7 Atomic Animation 7.0 spring physics engine.
 *
 * <p>Uses calibrated springs ({@code stiffness = 380f}, {@code dampingRatio = 0.72f}) via
 * {@link androidx.dynamicanimation.animation.SpringAnimation} for snappy elastic rebound without
 * jitter. All animations are interruptible: calling {@code animateToFinalPosition} redirects
 * velocity from the current frame without snapping or resetting.
 */
public final class AtomicSpring {
    /** Calibrated OriginOS 7 Atomic spring stiffness. */
    public static final float STIFFNESS = 380f;
    /** Calibrated OriginOS 7 Atomic damping ratio (subtle elastic overshoot, no jitter). */
    public static final float DAMPING_RATIO = 0.72f;
    /** Tactile press compression scale. */
    public static final float PRESS_SCALE = 0.96f;
    /** Staggered entrance starting scale. */
    public static final float ENTRANCE_SCALE = 0.94f;
    /** Maximum stagger delay cap (ms) so long lists stay snappy. */
    private static final long MAX_STAGGER_DELAY_MS = 240L;
    private static final long STAGGER_STEP_MS = 38L;

    private AtomicSpring() {
    }

    /** Creates a fresh {@link SpringForce} calibrated to Atomic Animation 7.0 defaults. */
    @NonNull
    public static SpringForce force(float finalPosition) {
        return new SpringForce(finalPosition)
                .setStiffness(STIFFNESS)
                .setDampingRatio(DAMPING_RATIO);
    }

    /** Creates a {@link SpringForce} with custom stiffness/damping. */
    @NonNull
    public static SpringForce force(float finalPosition, float stiffness, float dampingRatio) {
        return new SpringForce(finalPosition)
                .setStiffness(stiffness)
                .setDampingRatio(dampingRatio);
    }

    /**
     * Interruptibly springs {@code view}'s scaleX and scaleY to {@code targetScale}.
     * Reuses running {@link SpringAnimation} instances tagged on the view so mid-flight
     * reversals preserve velocity seamlessly.
     */
    public static void scaleTo(@NonNull View view, float targetScale) {
        scaleTo(view, targetScale, STIFFNESS, DAMPING_RATIO);
    }

    public static void scaleTo(@NonNull View view, float targetScale, float stiffness, float dampingRatio) {
        if (BatterySaver.lite()) {
            view.setScaleX(targetScale);
            view.setScaleY(targetScale);
            return;
        }
        SpringAnimation animX = getOrCreate(view, R.id.atomic_spring_scale_x, DynamicAnimation.SCALE_X,
                targetScale, stiffness, dampingRatio);
        SpringAnimation animY = getOrCreate(view, R.id.atomic_spring_scale_y, DynamicAnimation.SCALE_Y,
                targetScale, stiffness, dampingRatio);
        animX.getSpring().setStiffness(stiffness).setDampingRatio(dampingRatio);
        animY.getSpring().setStiffness(stiffness).setDampingRatio(dampingRatio);
        animX.animateToFinalPosition(targetScale);
        animY.animateToFinalPosition(targetScale);
    }

    /**
     * Interruptibly springs {@code view}'s translationY to {@code targetY}.
     */
    public static void translateYTo(@NonNull View view, float targetY) {
        if (BatterySaver.lite()) {
            view.setTranslationY(targetY);
            return;
        }
        SpringAnimation anim = getOrCreate(view, R.id.atomic_spring_trans_y, DynamicAnimation.TRANSLATION_Y,
                targetY, STIFFNESS, DAMPING_RATIO);
        anim.animateToFinalPosition(targetY);
    }

    /**
     * Interruptibly springs {@code view}'s translationX to {@code targetX}.
     */
    public static void translateXTo(@NonNull View view, float targetX) {
        if (BatterySaver.lite()) {
            view.setTranslationX(targetX);
            return;
        }
        SpringAnimation anim = getOrCreate(view, R.id.atomic_spring_trans_x, DynamicAnimation.TRANSLATION_X,
                targetX, STIFFNESS, DAMPING_RATIO);
        anim.animateToFinalPosition(targetX);
    }

    /**
     * Interruptibly springs {@code view}'s alpha to {@code targetAlpha} (clamped 0..1).
     */
    public static void alphaTo(@NonNull View view, float targetAlpha) {
        float clamped = Math.max(0f, Math.min(1f, targetAlpha));
        if (BatterySaver.lite()) {
            view.setAlpha(clamped);
            return;
        }
        SpringAnimation anim = getOrCreate(view, R.id.atomic_spring_alpha, DynamicAnimation.ALPHA,
                clamped, STIFFNESS, 0.92f);
        anim.animateToFinalPosition(clamped);
    }

    /**
     * Attaches deformable press-and-release spring physics to any clickable card, tile, or nav item.
     * Smoothly compresses to {@link #PRESS_SCALE} on {@code ACTION_DOWN} and rebounds to {@code 1.0f}
     * on {@code ACTION_UP} / {@code ACTION_CANCEL}. Does not consume the touch event so click listeners
     * keep working normally.
     */
    public static void attachPressPhysics(@NonNull View view) {
        view.setOnTouchListener((v, event) -> {
            handlePressEvent(v, event);
            return false;
        });
    }

    /** Handles a single {@link MotionEvent} for deformable press physics without consuming it. */
    public static void handlePressEvent(@NonNull View view, @NonNull MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                scaleTo(view, PRESS_SCALE, 520f, 0.78f);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                scaleTo(view, 1f, STIFFNESS, DAMPING_RATIO);
                break;
            default:
                break;
        }
    }

    /**
     * Plays a tactile Atomic pop (compress to {@code pressScale} then spring back to {@code 1.0f}).
     */
    public static void pop(@NonNull View view, float pressScale) {
        if (BatterySaver.lite()) {
            return;
        }
        view.setScaleX(pressScale);
        view.setScaleY(pressScale);
        scaleTo(view, 1f, STIFFNESS, 0.58f);
    }

    /**
     * Staggered spring entrance animation (vertical slide + fade + scale from {@code 0.94f})
     * for dashboard cards and list items.
     */
    public static void staggerIn(@NonNull View view, int index) {
        if (BatterySaver.lite()) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            return;
        }
        float offsetPx = 18f * view.getResources().getDisplayMetrics().density;
        view.setAlpha(0f);
        view.setTranslationY(offsetPx);
        view.setScaleX(ENTRANCE_SCALE);
        view.setScaleY(ENTRANCE_SCALE);
        long delay = Math.min(Math.max(0, index) * STAGGER_STEP_MS, MAX_STAGGER_DELAY_MS);
        Runnable start = () -> {
            alphaTo(view, 1f);
            translateYTo(view, 0f);
            scaleTo(view, 1f, STIFFNESS, DAMPING_RATIO);
        };
        if (delay == 0L) {
            start.run();
        } else {
            view.postDelayed(start, delay);
        }
    }

    /** Cancels any active Atomic spring animations on {@code view}. */
    public static void cancelAll(@NonNull View view) {
        int[] ids = {
                R.id.atomic_spring_scale_x,
                R.id.atomic_spring_scale_y,
                R.id.atomic_spring_trans_x,
                R.id.atomic_spring_trans_y,
                R.id.atomic_spring_alpha
        };
        for (int id : ids) {
            Object tag = view.getTag(id);
            if (tag instanceof SpringAnimation) {
                ((SpringAnimation) tag).cancel();
            }
        }
    }

    private static SpringAnimation getOrCreate(
            @NonNull View view,
            int tagId,
            @NonNull DynamicAnimation.ViewProperty property,
            float target,
            float stiffness,
            float dampingRatio) {
        Object existing = view.getTag(tagId);
        if (existing instanceof SpringAnimation) {
            SpringAnimation anim = (SpringAnimation) existing;
            anim.getSpring().setStiffness(stiffness).setDampingRatio(dampingRatio);
            return anim;
        }
        SpringAnimation anim = new SpringAnimation(view, property, target);
        anim.setSpring(force(target, stiffness, dampingRatio));
        view.setTag(tagId, anim);
        return anim;
    }
}
