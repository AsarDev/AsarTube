package com.newtube.mobile.ui.common;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import java.util.function.Consumer;

/**
 * Replaces the previous LiquidRod shader with NewTube_Plus's exact Liquid Glass shader
 * ({@link NewTubeLiquidGlass}) whenever {@link NavStyle#LIQUID} is selected.
 */
@RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
final class LiquidRod {
    static final int BAR = 0;
    static final int TAB = 1;

    private final RenderNode mNode;
    private final int mKind;
    private final boolean mLight;
    private final float mDp;
    private final Paint mRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mClipPath = new Path();
    private float mW;
    private float mH;
    private float mBlur;
    private float mX;
    private float mY;
    private float mAlpha = 1f;

    LiquidRod(int kind, boolean light, float density) {
        mNode = new RenderNode(kind == BAR ? "NewTubePlus liquid bar" : "NewTubePlus liquid tab");
        mKind = kind;
        mLight = light;
        mDp = density;
    }

    void setAlpha(float alpha) {
        mAlpha = Math.max(0f, Math.min(1f, alpha));
        mNode.setAlpha(mAlpha);
    }

    void draw(@NonNull Canvas canvas, @NonNull RectF box, float blur, @NonNull Consumer<Canvas> behind) {
        float w = box.width();
        float h = box.height();
        if (w < 1f || h < 1f) {
            return;
        }
        float pad = mKind == BAR ? NewTubeLiquidGlass.PAD_DP * mDp : 24f * mDp;
        int margin = Math.round(pad);
        float effectiveBlur = blur > 0f ? blur : NewTubeLiquidGlass.BLUR_DP * mDp;
        if (w != mW || h != mH || effectiveBlur != mBlur) {
            mW = w;
            mH = h;
            mBlur = effectiveBlur;
            mNode.setPosition(0, 0, Math.round(w) + 2 * margin, Math.round(h) + 2 * margin);
            boolean dark = !mLight;
            if (mKind == BAR) {
                Object eff = NewTubeLiquidGlass.effect(
                        Math.round(w), Math.round(h), margin, effectiveBlur, mDp, dark);
                mNode.setRenderEffect((RenderEffect) eff);
            } else {
                Object lens = NewTubeLiquidGlass.lensOnly(
                        Math.round(w), Math.round(h), margin, 1f, 1.3f, mDp, dark);
                mNode.setRenderEffect((RenderEffect) lens);
            }
        }
        mX = box.left - margin;
        mY = box.top - margin;
        Canvas recording = mNode.beginRecording();
        try {
            recording.translate(-mX, -mY);
            behind.accept(recording);
        } finally {
            mNode.endRecording();
        }
        redraw(canvas);
    }

    void redraw(@NonNull Canvas canvas) {
        if (!mNode.hasDisplayList()) {
            return;
        }
        float pad = mKind == BAR ? NewTubeLiquidGlass.PAD_DP * mDp : 24f * mDp;
        int margin = Math.round(pad);
        float left = mX + margin;
        float top = mY + margin;
        float right = left + mW;
        float bottom = top + mH;
        float r = Math.min(mW, mH) * 0.5f;

        mClipPath.reset();
        mClipPath.addRoundRect(left, top, right, bottom, r, r, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(mClipPath);
        canvas.translate(mX, mY);
        canvas.drawRenderNode(mNode);
        canvas.translate(-mX, -mY);

        // NewTube_Plus tint / selected-tab fill
        if (mKind == BAR) {
            mFillPaint.setColor(mLight ? NewTubeLiquidGlass.LIGHT_TINT : NewTubeLiquidGlass.DARK_TINT);
        } else {
            mFillPaint.setColor(mLight ? 0x80FFFFFF : 0x24FFFFFF);
        }
        mFillPaint.setAlpha(Math.round(mFillPaint.getAlpha() * mAlpha));
        canvas.drawRoundRect(left, top, right, bottom, r, r, mFillPaint);
        canvas.restoreToCount(save);

        // NewTube_Plus additive 45/225 glint rim highlight
        NewTubeLiquidGlass.drawRim(canvas, mRimPaint, left, top, right, bottom,
                NewTubeLiquidGlass.RIM_DP * mDp, mAlpha, !mLight);
    }
}
