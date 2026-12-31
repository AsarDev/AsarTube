package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Single shared mount point for shteeeb/NewTube_Plus's Liquid Glass navigation bar
 * ({@link BackdropBlurDrawable} + {@link LiquidGlass} + {@link LiquidNav} + {@link Pills}).
 *
 * <p>Attaches the exact same bar geometry (same height, margins, capsule shape, rim, and
 * travelling/lifting liquid pill lens) across Browse, Search, Channel, MeeTune, and Shorts so
 * every screen looks and feels identical.</p>
 */
public final class NewTubeNavBar {
    /** Fixed bar height matching NewTube_Plus's stock M2 BottomNavigationView row (56dp). */
    public static final int BAR_HEIGHT_DP = 56;

    private NewTubeNavBar() {
    }

    /**
     * Configures {@code nav} with NewTube_Plus's exact LiquidNav + BackdropBlurDrawable + Pills
     * surface and consistent size across all screens.
     *
     * @param activity host activity whose content root hosts the lifted lens overlay
     * @param nav      the {@link BottomNavigationView} to dress
     * @param container optional wrapper container (e.g. {@code mobile_nav_glass}); made transparent
     *                  and zero-padded so only NewTube_Plus's capsule is drawn
     * @param source   the scrolling content view blurred behind the glass pill (may be null)
     * @return the attached {@link LiquidNav} controller to forward touch events and resync calls
     */
    @NonNull
    public static LiquidNav attach(
            @NonNull Activity activity,
            @NonNull BottomNavigationView nav,
            @Nullable View container,
            @Nullable View source) {
        int pageColor = ContextCompat.getColor(activity, R.color.mobile_color_background);
        int tint = LiquidGlass.tint(activity);
        int heightPx = Pills.px(activity, BAR_HEIGHT_DP);
        int sidePx = Pills.px(activity, Pills.SIDE_DP);
        int gapPx = Pills.px(activity, Pills.GAP_DP);

        // Keep wrapper container transparent, zero-padded, and consistently sized on all 5 screens.
        if (container != null) {
            if (container instanceof GlassView) {
                GlassView glass = (GlassView) container;
                glass.setPlain();
                glass.setTint(0x00000000);
                glass.setBlur(0f);
            }
            container.setBackground(null);
            container.setPadding(0, 0, 0, 0);
            container.setElevation(0f);
            container.setClipChildren(false);
            if (container instanceof ViewGroup) {
                ((ViewGroup) container).setClipToPadding(false);
            }
            ViewGroup.LayoutParams clp = container.getLayoutParams();
            if (clp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) clp;
                mlp.leftMargin = sidePx;
                mlp.rightMargin = sidePx;
                mlp.bottomMargin = gapPx;
                container.setLayoutParams(mlp);
            }
        }

        // Prevent Material from adding duplicate system-bar bottom inset padding.
        ViewCompat.setOnApplyWindowInsetsListener(nav, (v, insets) -> insets);
        nav.setPadding(0, 0, 0, 0);
        nav.setElevation(0f);
        nav.setMinimumHeight(heightPx);
        ViewGroup.LayoutParams nlp = nav.getLayoutParams();
        if (nlp != null) {
            nlp.height = heightPx;
            nav.setLayoutParams(nlp);
        }

        nav.setLabelVisibilityMode(UiPrefs.isNavLabels(activity)
                ? BottomNavigationView.LABEL_VISIBILITY_LABELED
                : BottomNavigationView.LABEL_VISIBILITY_UNLABELED);

        // Attach the lifted liquid lens to the screen root so it swells past the bar unclipped.
        View contentRoot = activity.findViewById(android.R.id.content);
        ViewGroup overlayRoot = contentRoot instanceof ViewGroup
                ? (ViewGroup) contentRoot
                : (nav.getParent() instanceof ViewGroup ? (ViewGroup) nav.getParent() : nav);

        LiquidNav liquidNav = new LiquidNav(nav, overlayRoot, null, pageColor);

        Drawable surface;
        if (source != null) {
            BackdropBlurDrawable glass = new BackdropBlurDrawable(source, nav, pageColor, tint);
            glass.setLiquid(LiquidGlass.isSupported());
            surface = new LayerDrawable(new Drawable[] { glass, liquidNav.flatPill() });
        } else {
            surface = liquidNav.flatPill();
        }

        // Exact shteeeb/NewTube_Plus call: capsule outline, rim, tints, and no competing item pill.
        Pills.applyToNav(nav, surface, true);

        // applyToNav calls applyMargins(nav); keep margins on the wrapper container when present
        // so margins are never doubled.
        if (container != null && nav.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) nav.getLayoutParams();
            mlp.leftMargin = 0;
            mlp.rightMargin = 0;
            mlp.bottomMargin = 0;
            nav.setLayoutParams(mlp);
        }

        return liquidNav;
    }
}
