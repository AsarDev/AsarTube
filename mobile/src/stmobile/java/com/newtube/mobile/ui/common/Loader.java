package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;

import androidx.annotation.DrawableRes;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * MEETUBE(loader): the loading spinner picked in Settings > Customization. Every spinner reads the
 * theme's {@code meetubeLoader} (Widget.MeeTube.GlassSpinner, Widget.MeeTube.Loader), so a pick is
 * a theme overlay applied to each screen as it is created ({@link MobileActivity}); screens open
 * at the time are rebuilt on their next resume, the player keeps its spinner until it reopens.
 */
public final class Loader {
    public static final String NEON = "neon";
    public static final String FROSTED = "frosted";
    public static final String COOKIE = "cookie";
    public static final String FROSTED_COOKIE = "frosted_cookie";
    // The liquid glass pack.
    public static final String LIQUID_RING = "liquid_ring";
    public static final String GLASS_ORB = "glass_orb";
    public static final String MORPHING_BLOB = "morphing_blob";
    public static final String GLASS_ORBIT = "glass_orbit";
    public static final String PULSE_DOTS = "pulse_dots";
    public static final String WAVE_BARS = "wave_bars";
    public static final String DUAL_ARC = "dual_arc";
    public static final String AURORA_GLOW = "aurora_glow";
    public static final String HELIX_WAVE = "helix_wave";
    public static final String PRISM_SPIN = "prism_spin";
    public static final String COMET_TRAIL = "comet_trail";
    public static final String RIPPLE_BLOOM = "ripple_bloom";
    public static final String MIST_HALO = "mist_halo";
    public static final String CRYSTAL_DROP = "crystal_drop";
    public static final String FROST_LENS = "frost_lens";
    public static final String SILK_VORTEX = "silk_vortex";
    private static final String PREFS = "meetube_loader";
    private static final String KEY = "loader";

    private Loader() {
    }

    public static String current(Context context) {
        return prefs(context).getString(KEY, COOKIE);
    }

    public static void set(Context context, String loader) {
        prefs(context).edit().putString(KEY, loader).apply();
    }

    /** The loader's drawable, for the picker's tiles. */
    @DrawableRes
    public static int drawable(String loader) {
        return FROSTED.equals(loader) ? R.drawable.avd_frosted_ring
                : COOKIE.equals(loader) ? R.drawable.meetube_loader
                : FROSTED_COOKIE.equals(loader) ? R.drawable.avd_frosted_cookie
                : LIQUID_RING.equals(loader) ? R.drawable.avd_liquid_ring
                : GLASS_ORB.equals(loader) ? R.drawable.avd_glass_orb
                : MORPHING_BLOB.equals(loader) ? R.drawable.avd_morphing_blob
                : GLASS_ORBIT.equals(loader) ? R.drawable.avd_glass_orbit
                : PULSE_DOTS.equals(loader) ? R.drawable.avd_pulse_dots
                : WAVE_BARS.equals(loader) ? R.drawable.avd_wave_bars
                : DUAL_ARC.equals(loader) ? R.drawable.avd_dual_arc
                : AURORA_GLOW.equals(loader) ? R.drawable.avd_aurora_glow
                : HELIX_WAVE.equals(loader) ? R.drawable.avd_helix_wave
                : PRISM_SPIN.equals(loader) ? R.drawable.avd_prism_spin
                : COMET_TRAIL.equals(loader) ? R.drawable.avd_comet_trail
                : RIPPLE_BLOOM.equals(loader) ? R.drawable.avd_ripple_bloom
                : MIST_HALO.equals(loader) ? R.drawable.avd_mist_halo
                : CRYSTAL_DROP.equals(loader) ? R.drawable.avd_crystal_drop
                : FROST_LENS.equals(loader) ? R.drawable.avd_frost_lens
                : SILK_VORTEX.equals(loader) ? R.drawable.avd_silk_vortex : R.drawable.avd_neon_ring;
    }

    /** Puts the picked loader into {@code theme}; the neon ring is the base theme's own. */
    static void applyTo(Context context, Resources.Theme theme) {
        String loader = current(context);
        int overlay = FROSTED.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_Frosted
                : COOKIE.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_Cookie
                : FROSTED_COOKIE.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_FrostedCookie
                : LIQUID_RING.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_LiquidRing
                : GLASS_ORB.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_GlassOrb
                : MORPHING_BLOB.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_MorphingBlob
                : GLASS_ORBIT.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_GlassOrbit
                : PULSE_DOTS.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_PulseDots
                : WAVE_BARS.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_WaveBars
                : DUAL_ARC.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_DualArc
                : AURORA_GLOW.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_AuroraGlow
                : HELIX_WAVE.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_HelixWave
                : PRISM_SPIN.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_PrismSpin
                : COMET_TRAIL.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_CometTrail
                : RIPPLE_BLOOM.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_RippleBloom
                : MIST_HALO.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_MistHalo
                : CRYSTAL_DROP.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_CrystalDrop
                : FROST_LENS.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_FrostLens
                : SILK_VORTEX.equals(loader) ? R.style.ThemeOverlay_MeeTube_Loader_SilkVortex : 0;
        if (overlay != 0) {
            theme.applyStyle(overlay, true);
        }
        Accent.applyTo(context, theme); // MEETUBE(accent): the same two call sites
        YouTubeMode.applyTo(context, theme); // MEETUBE(youtube mode): and here
        Glass.applyTo(theme); // MEETUBE(issue #740): and here
        AppFont.applyTo(context, theme); // MEETUBE(font): and here
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
