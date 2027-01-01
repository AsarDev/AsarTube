package com.newtube.mobile.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * OriginOS 7 "Premium Texture (Liquid Glass UI)" multi-layer surface drawable.
 *
 * <p>Layers rendered:
 * <ol>
 *   <li>Adaptive translucent glass fill ({@code 14%}–{@code 22%} opacity depending on theme) with
 *       a high-craft frosted multi-stop fallback when native blur is unavailable (API &lt; 31).</li>
 *   <li>Subtle inner luminance sheen across the upper edge.</li>
 *   <li>Interactive <b>Glow Touch</b> radial light bloom centered at {@code (glowX, glowY)}.</li>
 *   <li>Crisp {@code 1dp} directional specular rim stroke: bright translucent white
 *       ({@code #66FFFFFF} light / {@code #40FFFFFF} dark) top-left fading into {@code #12FFFFFF}
 *       bottom-right, intensified locally by the active touch glow.</li>
 * </ol>
 */
public final class LiquidGlassDrawable extends Drawable {
    private final float mDensity;
    private boolean mLightTheme;
    private boolean mFrostedFallback;
    private float mCornerRadiusPx;

    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mInnerGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTouchGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTouchRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF mBoundsF = new RectF();
    private final RectF mStrokeF = new RectF();

    private float mGlowX;
    private float mGlowY;
    private float mGlowAlpha;
    private float mGlowRadiusPx;

    public LiquidGlassDrawable(@NonNull Context context, float cornerRadiusDp, boolean frostedFallback) {
        mDensity = context.getResources().getDisplayMetrics().density;
        mLightTheme = ThemeMode.isLight(context);
        mFrostedFallback = frostedFallback;
        mCornerRadiusPx = cornerRadiusDp * mDensity;

        mStrokePaint.setStyle(Paint.Style.STROKE);
        mStrokePaint.setStrokeWidth(Math.max(1f, 1f * mDensity));

        mTouchRimPaint.setStyle(Paint.Style.STROKE);
        mTouchRimPaint.setStrokeWidth(Math.max(1.2f, 1.2f * mDensity));

        mGlowRadiusPx = 110f * mDensity;
        rebuildShaders();
    }

    public void setLightTheme(boolean lightTheme) {
        if (mLightTheme != lightTheme) {
            mLightTheme = lightTheme;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setFrostedFallback(boolean frostedFallback) {
        if (mFrostedFallback != frostedFallback) {
            mFrostedFallback = frostedFallback;
            rebuildShaders();
            invalidateSelf();
        }
    }

    public void setCornerRadiusDp(float cornerRadiusDp) {
        float px = cornerRadiusDp * mDensity;
        if (mCornerRadiusPx != px) {
            mCornerRadiusPx = px;
            invalidateSelf();
        }
    }

    public float getCornerRadiusPx() {
        return mCornerRadiusPx;
    }

    /** Updates the touch-tracking radial bloom center and opacity (0..1). */
    public void setGlow(float x, float y, float alpha) {
        mGlowX = x;
        mGlowY = y;
        mGlowAlpha = Math.max(0f, Math.min(1f, alpha));
        invalidateSelf();
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        super.onBoundsChange(bounds);
        mBoundsF.set(bounds);
        float halfStroke = mStrokePaint.getStrokeWidth() * 0.5f;
        mStrokeF.set(
                mBoundsF.left + halfStroke,
                mBoundsF.top + halfStroke,
                mBoundsF.right - halfStroke,
                mBoundsF.bottom - halfStroke);
        mGlowRadiusPx = Math.max(96f * mDensity, Math.max(mBoundsF.width(), mBoundsF.height()) * 0.58f);
        rebuildShaders();
    }

    private void rebuildShaders() {
        float w = Math.max(1f, mBoundsF.width());
        float h = Math.max(1f, mBoundsF.height());

        // 1. Adaptive contrast glass fill (14% - 22% with native blur; richer frosted multi-stop on API < 31)
        if (mLightTheme) {
            int topColor = mFrostedFallback ? 0xD9FFFFFF : 0x38FFFFFF; // ~22% on blur, ~85% frosted fallback
            int midColor = mFrostedFallback ? 0xBFFFFFFF : 0x2BFFFFFF; // ~17%
            int botColor = mFrostedFallback ? 0xA8F2F4F8 : 0x24FFFFFF; // ~14%
            mFillPaint.setShader(new LinearGradient(0f, 0f, 0f, h,
                    new int[] {topColor, midColor, botColor},
                    new float[] {0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP));
        } else {
            int topColor = mFrostedFallback ? 0xCC2A2A30 : 0x38FFFFFF; // ~22% tint highlight
            int midColor = mFrostedFallback ? 0xB81E1E24 : 0x26FFFFFF; // ~15%
            int botColor = mFrostedFallback ? 0xB016161B : 0x24141418; // ~14%
            mFillPaint.setShader(new LinearGradient(0f, 0f, 0f, h,
                    new int[] {topColor, midColor, botColor},
                    new float[] {0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));
        }

        // 2. Subtle inner luminance along top edge
        int innerTop = mLightTheme ? 0x2EFFFFFF : 0x1AFFFFFF;
        mInnerGlowPaint.setShader(new LinearGradient(0f, 0f, 0f, Math.min(h * 0.45f, 44f * mDensity),
                innerTop, 0x00FFFFFF, Shader.TileMode.CLAMP));

        // 3. Crisp 1dp directional specular rim stroke (top-left bright -> bottom-right subtle)
        int rimStart = mLightTheme ? 0x66FFFFFF : 0x40FFFFFF;
        int rimMid = mLightTheme ? 0x2EFFFFFF : 0x22FFFFFF;
        int rimEnd = 0x12FFFFFF;
        mStrokePaint.setShader(new LinearGradient(0f, 0f, w, h,
                new int[] {rimStart, rimMid, rimEnd},
                new float[] {0f, 0.48f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (mBoundsF.isEmpty()) {
            return;
        }
        float r = Math.min(mCornerRadiusPx, Math.min(mBoundsF.width(), mBoundsF.height()) * 0.5f);

        // Layer 1: Adaptive glass surface fill
        canvas.drawRoundRect(mBoundsF, r, r, mFillPaint);

        // Layer 2: Inner luminance sheen
        canvas.drawRoundRect(mBoundsF, r, r, mInnerGlowPaint);

        // Layer 3: Glow Touch radial bloom (under specular rim for optical depth)
        if (mGlowAlpha > 0.004f) {
            int centerAlpha = Math.round((mLightTheme ? 0x52 : 0x42) * mGlowAlpha);
            int midAlpha = Math.round((mLightTheme ? 0x20 : 0x18) * mGlowAlpha);
            int c0 = (centerAlpha << 24) | 0x00FFFFFF;
            int c1 = (midAlpha << 24) | 0x00FFFFFF;
            mTouchGlowPaint.setShader(new RadialGradient(
                    mGlowX, mGlowY, mGlowRadiusPx,
                    new int[] {c0, c1, 0x00FFFFFF},
                    new float[] {0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(mBoundsF, r, r, mTouchGlowPaint);
        }

        // Layer 4: Directional 1dp specular refraction stroke
        canvas.drawRoundRect(mStrokeF, r, r, mStrokePaint);

        // Layer 5: Localized specular rim illumination near touch point
        if (mGlowAlpha > 0.004f) {
            int rimAlpha = Math.round((mLightTheme ? 0xB3 : 0x8C) * mGlowAlpha);
            int rimGlow = (rimAlpha << 24) | 0x00FFFFFF;
            mTouchRimPaint.setShader(new RadialGradient(
                    mGlowX, mGlowY, mGlowRadiusPx * 0.72f,
                    rimGlow, 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(mStrokeF, r, r, mTouchRimPaint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        mFillPaint.setAlpha(alpha);
        mInnerGlowPaint.setAlpha(alpha);
        mStrokePaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        mFillPaint.setColorFilter(colorFilter);
        mStrokePaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
