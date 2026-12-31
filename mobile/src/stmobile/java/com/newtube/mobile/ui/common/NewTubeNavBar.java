package com.newtube.mobile.ui.common;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Single shared mount point for shteeeb/NewTube_Plus's Liquid Glass navigation bar
 * ({@link BackdropBlurDrawable} + {@link LiquidGlass} + {@link LiquidNav} + {@link Pills}).
 *
 * <p>Attaches the exact same bar geometry (fixed 56dp height, 12dp side margins, 8dp bottom
 * margin, capsule outline, rim, and travelling/lifting liquid pill lens) across Browse, Search,
 * Channel, MeeTune, and Shorts so every screen looks and feels identical.</p>
 */
public final class NewTubeNavBar {
    /** Fixed bar height matching NewTube_Plus's stock M2 BottomNavigationView row (56dp). */
    public static final int BAR_HEIGHT_DP = 56;
    /** Tight, balanced bottom gap above both gesture bars and 3-button navigation bars. */
    public static final int NAV_GAP_DP = 6;

    // Exact shteeeb/NewTube_Plus scroll-tuck constants.
    private static final float NAV_COMPACT_WIDTH = 0.62f;
    private static final float NAV_COMPACT_HEIGHT = 0.74f;
    private static final float NAV_COMPACT_ICON = 0.86f;
    private static final int NAV_COMPACT_TRIGGER_DP = 14;
    private static final int NAV_COMPACT_DROP_DP = 10;
    private static final long NAV_COMPACT_MS = 220;

    private static final String PREFS_MIGRATION = "newtube_nav_migration";
    private static final String KEY_MIGRATED_UNIFIED = "unified_liquid_nav_v3";

    private NewTubeNavBar() {
    }

    /**
     * Runs once on existing installs updating from older builds so stale saved prefs match
     * a fresh install identically (Tab names ON, scroll-tuck ON, mini player 80%, search glow OFF).
     * User changes made after this migration are always preserved.
     */
    private static void normalizeDefaultsOnce(@NonNull Activity activity) {
        android.content.SharedPreferences prefs = activity.getApplicationContext()
                .getSharedPreferences(PREFS_MIGRATION, android.content.Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_MIGRATED_UNIFIED, false)) {
            return;
        }
        com.newtube.mobile.ui.browse.NavTabs.setShowLabels(activity, true);
        NavHider.setFixed(activity, false, false);
        com.newtube.mobile.ui.playback.MiniSize.setPercent(activity, 80);
        com.newtube.mobile.ui.search.GlowEditText.setEnabled(activity, false);
        NavStyle.setStyle(activity, NavStyle.LIQUID);
        UiPrefs.setGlassStyle(activity, UiPrefs.GLASS_LIQUID);
        prefs.edit().putBoolean(KEY_MIGRATED_UNIFIED, true).apply();
    }

    /**
     * Configures {@code nav} with NewTube_Plus's exact LiquidNav + BackdropBlurDrawable + Pills
     * surface and consistent 56dp size across all 5 screens.
     */
    @NonNull
    public static LiquidNav attach(
            @NonNull Activity activity,
            @NonNull BottomNavigationView nav,
            @Nullable View container,
            @Nullable View source) {
        normalizeDefaultsOnce(activity);
        int pageColor = ContextCompat.getColor(activity, R.color.mobile_color_background);
        int tint = LiquidGlass.tint(activity);
        int heightPx = Pills.px(activity, BAR_HEIGHT_DP);
        int sidePx = Pills.px(activity, Pills.SIDE_DP);
        int gapPx = Pills.px(activity, NAV_GAP_DP);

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
            if (container instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) container;
                group.setClipChildren(false);
                group.setClipToPadding(false);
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

        BackdropBlurDrawable.Layers layers = source != null
                ? out -> {
                    if (source.isShown() && source.getWidth() > 0 && source.getHeight() > 0) {
                        out.add(source);
                    }
                }
                : null;

        LiquidNav liquidNav = new LiquidNav(nav, overlayRoot, layers, pageColor);

        Drawable surface;
        if (layers != null) {
            BackdropBlurDrawable glass = new BackdropBlurDrawable(source, nav, pageColor, tint);
            glass.setLayers(layers);
            glass.setLiquid(LiquidGlass.isSupported());
            if (nav.getId() == R.id.mobile_shorts_bottom_nav) {
                android.graphics.drawable.GradientDrawable sheen = new android.graphics.drawable.GradientDrawable();
                sheen.setCornerRadius(Pills.px(activity, 999));
                sheen.setColor(0x1EFFFFFF);
                surface = new LayerDrawable(new Drawable[] { glass, sheen, liquidNav.flatPill() });
            } else {
                surface = new LayerDrawable(new Drawable[] { glass, liquidNav.flatPill() });
            }
        } else {
            surface = liquidNav.flatPill();
        }

        // Exact shteeeb/NewTube_Plus call: capsule outline, rim, tints, and no competing item pill.
        Pills.applyToNav(nav, surface, true);

        // CRITICAL: Pills.applyToNav() installs an inset listener on `nav` that adds
        // navigationBars().bottom + GAP_DP to the INNER bar. Override it AFTER Pills.applyToNav()
        // so system-bar inset is applied ONLY ONCE on the outer wrapper container (never doubled
        // on 3-button or gesture navigation phones).
        ViewCompat.setOnApplyWindowInsetsListener(nav, (v, insets) -> insets);
        nav.setPadding(0, 0, 0, 0);
        if (container != null && nav.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) nav.getLayoutParams();
            mlp.leftMargin = 0;
            mlp.rightMargin = 0;
            mlp.bottomMargin = 0;
            mlp.setMarginStart(0);
            mlp.setMarginEnd(0);
            nav.setLayoutParams(mlp);
        }

        return liquidNav;
    }

    /** Clears Material's monochrome icon tint on a single nav item (e.g. Meedot on the You tab). */
    public static void clearItemTint(@NonNull BottomNavigationView nav, int itemId) {
        nav.post(() -> {
            View item = nav.findViewById(itemId);
            if (item instanceof ViewGroup) {
                View icon = firstImage((ViewGroup) item);
                if (icon instanceof ImageView) {
                    ImageView iv = (ImageView) icon;
                    iv.setImageTintList(null);
                    iv.clearColorFilter();
                }
            }
        });
    }

    /**
     * Applies the exact same AGSL {@link LiquidGlass} + {@link BackdropBlurDrawable} + capsule rim
     * surface used by the bottom navigation bar to any floating top-bar pill.
     */
    public static void applyGlassPill(
            @NonNull Activity activity,
            @Nullable View pill,
            @Nullable View source) {
        if (pill == null) {
            return;
        }
        if (pill instanceof GlassView) {
            GlassView glassView = (GlassView) pill;
            glassView.setPlain();
            glassView.setTint(0x00000000);
            glassView.setBlur(0f);
        }
        int pageColor = ContextCompat.getColor(activity, R.color.mobile_color_background);
        int tint = LiquidGlass.tint(activity);
        Drawable surface = null;
        if (source != null) {
            BackdropBlurDrawable.Layers layers = out -> {
                if (source.isShown() && source.getWidth() > 0 && source.getHeight() > 0) {
                    out.add(source);
                }
            };
            BackdropBlurDrawable glass = new BackdropBlurDrawable(source, pill, pageColor, tint);
            glass.setLayers(layers);
            glass.setLiquid(LiquidGlass.isSupported());
            surface = glass;
        }
        Pills.shape(pill, surface, true);
    }

    /**
     * Exact shteeeb/NewTube_Plus scroll-tuck behavior: scrolling down gently shrinks/tucks the
     * floating nav pill (62% width, 74% height, 86% icon, labels hidden), and scrolling up brings
     * it smoothly back to full 56dp size.
     */
    public static void attachScrollTuck(
            @NonNull RecyclerView list,
            @NonNull BottomNavigationView nav,
            @Nullable View container) {
        final View target = container != null ? container : nav;
        final int baseSide = Pills.px(nav.getContext(), Pills.SIDE_DP);
        final int fullHeight = Pills.px(nav.getContext(), BAR_HEIGHT_DP);
        final int trigger = Pills.px(nav.getContext(), NAV_COMPACT_TRIGGER_DP);

        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            private float compact = 0f;
            private boolean targetCompact = false;
            private int scrollRun = 0;
            @Nullable
            private ValueAnimator animator;

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy == 0) {
                    return;
                }
                if (NavHider.isFixed(recyclerView.getContext(), false) || !recyclerView.canScrollVertically(-1)) {
                    setCompact(false);
                    return;
                }
                scrollRun = (dy > 0) == (scrollRun > 0) ? scrollRun + dy : dy;
                if (scrollRun > trigger) {
                    setCompact(true);
                } else if (scrollRun < -trigger / 2) {
                    setCompact(false);
                }
            }

            private void setCompact(boolean on) {
                if (on == targetCompact) {
                    return;
                }
                targetCompact = on;
                if (animator != null) {
                    animator.cancel();
                }
                if (on) {
                    nav.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_UNLABELED);
                } else {
                    nav.setLabelVisibilityMode(UiPrefs.isNavLabels(nav.getContext())
                            ? NavigationBarView.LABEL_VISIBILITY_LABELED
                            : NavigationBarView.LABEL_VISIBILITY_UNLABELED);
                }
                ValueAnimator anim = ValueAnimator.ofFloat(compact, on ? 1f : 0f);
                anim.setDuration(NAV_COMPACT_MS);
                anim.setInterpolator(new DecelerateInterpolator(1.5f));
                anim.addUpdateListener(a -> apply((float) a.getAnimatedValue()));
                animator = anim;
                anim.start();
            }

            private void apply(float value) {
                compact = value;
                View parent = target.getParent() instanceof View ? (View) target.getParent() : null;
                if (parent == null || parent.getWidth() <= 0) {
                    return;
                }
                int fullWidth = parent.getWidth() - 2 * baseSide;
                int side = baseSide + Math.round(fullWidth * (1f - NAV_COMPACT_WIDTH) / 2f * value);
                int height = Math.round(fullHeight * (1f - (1f - NAV_COMPACT_HEIGHT) * value));

                ViewGroup.LayoutParams tlp = target.getLayoutParams();
                if (tlp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) tlp;
                    if (mlp.leftMargin != side || mlp.rightMargin != side) {
                        mlp.leftMargin = side;
                        mlp.rightMargin = side;
                        mlp.setMarginStart(side);
                        mlp.setMarginEnd(side);
                        target.setLayoutParams(mlp);
                        target.requestLayout();
                    }
                }
                // Subtle downward tuck while shrinking so the bar settles lower on scroll.
                target.setTranslationY(Pills.px(nav.getContext(), NAV_COMPACT_DROP_DP) * value);
                ViewGroup.LayoutParams nlp = nav.getLayoutParams();
                if (nlp != null && nlp.height != height) {
                    nlp.height = height;
                    nav.setLayoutParams(nlp);
                }
                fitIcons(nav, value);
                nav.invalidate();
            }

            private void fitIcons(BottomNavigationView bar, float value) {
                float scale = 1f - (1f - NAV_COMPACT_ICON) * value;
                for (int i = 0; i < bar.getChildCount(); i++) {
                    View menuView = bar.getChildAt(i);
                    if (!(menuView instanceof ViewGroup)) {
                        continue;
                    }
                    ViewGroup mv = (ViewGroup) menuView;
                    for (int j = 0; j < mv.getChildCount(); j++) {
                        View item = mv.getChildAt(j);
                        if (!(item instanceof ViewGroup)) {
                            continue;
                        }
                        View icon = firstImage((ViewGroup) item);
                        if (icon == null) {
                            continue;
                        }
                        if (icon instanceof ImageView) {
                            ImageView iv = (ImageView) icon;
                            if (iv.getScaleType() != ImageView.ScaleType.FIT_CENTER) {
                                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                            }
                        }
                        icon.setScaleX(scale);
                        icon.setScaleY(scale);
                    }
                }
            }
        });
    }

    @Nullable
    private static View firstImage(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ImageView && child.getVisibility() == View.VISIBLE) {
                return child;
            }
            if (child instanceof ViewGroup) {
                View found = firstImage((ViewGroup) child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
