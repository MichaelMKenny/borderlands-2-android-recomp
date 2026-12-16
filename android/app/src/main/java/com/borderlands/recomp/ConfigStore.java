package com.borderlands.recomp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-Java reader/writer for files/home/borderlands.toml.
 *
 * Updates curated keys in place while preserving comments and any
 * unrecognized/custom keys already in the file.
 */
public final class ConfigStore {
    public static final String FILE_NAME = "borderlands.toml";

    public static final String KEY_RB_SWAP = "gpu_cor_presenta_rb_swap";
    public static final String KEY_NO_MSAA = "gpu_sin_msaa";
    public static final String KEY_READBACK = "readback_resolve";
    public static final String KEY_ASYNC_SHADERS = "async_shader_compilation";
    public static final String KEY_PIPELINE_THREADS = "vulkan_pipeline_creation_threads";
    public static final String KEY_THREAD_PLACEMENT = "bl_thread_placement";
    public static final String KEY_INTRO_SKIP = "bl_intro_skip";
    public static final String KEY_NEW_GAME_INTRO_SKIP = "bl_intro_frameskip";
    public static final String KEY_PERF_BASELINE = "perf_baseline";
    public static final String KEY_ATALHO_RESOLVE = "gpu_atalho_resolve";
    public static final String KEY_PERFORMANCE_HINTS = "android_performance_hints";
    public static final String KEY_RT_ALIGN_16 = "gpu_rt_align_16";
    public static final String KEY_ATALHO_RGBA16F = "gpu_atalho_rgba16f";
    public static final String KEY_ATALHO_PARTIAL_STAMP_ONLY = "gpu_atalho_partial_stamp_only";
    public static final String KEY_DESCRIPTOR_MEMO_CAPACITY = "vulkan_descriptor_memo_capacity";
    public static final String KEY_CONSTANT_DEDUP_CACHE = "vulkan_constant_dedup_cache";
    public static final String KEY_RENDER_SCALE_PCT = "gpu_escala_render";
    public static final String KEY_PRESENT_EFFECT = "present_effect";
    public static final String KEY_PRESENT_FSR_SHARPNESS = "present_fsr_sharpness_reduction";
    public static final String KEY_PRESENT_DITHER = "present_dither";
    public static final String KEY_PRESENT_SCALE = "present_scale";
    public static final String KEY_UE3_DRAW_DISTANCE_SCALE = "bl_ue3_draw_distance_scale";
    public static final String KEY_UE3_DETAIL_MODE = "bl_ue3_detail_mode";
    public static final String KEY_UE3_DYNAMIC_SHADOWS = "bl_ue3_dynamic_shadows";
    public static final String KEY_UE3_POST_PROCESSING = "bl_ue3_post_processing";
    public static final String KEY_UE3_PARTICLE_LOD_BIAS = "bl_ue3_particle_lod_bias";
    public static final String KEY_UE3_MOTION_BLUR = "bl_ue3_motion_blur";
    public static final String KEY_UE3_DEPTH_OF_FIELD = "bl_ue3_depth_of_field";
    public static final String KEY_UE3_AMBIENT_OCCLUSION = "bl_ue3_ambient_occlusion";
    public static final String KEY_UE3_BLOOM = "bl_ue3_bloom";
    public static final String KEY_UE3_ALLOW_LIGHT_SHAFTS = "bl_ue3_allow_light_shafts";
    public static final String KEY_UE3_DISTORTION = "bl_ue3_distortion";
    public static final String KEY_UE3_FOG_VOLUMES = "bl_ue3_fog_volumes";
    public static final String KEY_UE3_FILTERED_DISTORTION = "bl_ue3_filtered_distortion";
    public static final String KEY_UE3_LENS_FLARES = "bl_ue3_lens_flares";
    public static final String KEY_UE3_ALLOW_RADIAL_BLUR = "bl_ue3_allow_radial_blur";
    public static final String KEY_UE3_ALLOW_SUBSURFACE_SCATTERING =
            "bl_ue3_allow_subsurface_scattering";
    public static final String KEY_UE3_DYNAMIC_LIGHTS = "bl_ue3_dynamic_lights";
    public static final String KEY_UE3_LIGHT_ENVIRONMENT_SHADOWS =
            "bl_ue3_light_environment_shadows";
    public static final String KEY_UE3_SH_SECONDARY_LIGHTING =
            "bl_ue3_sh_secondary_lighting";
    public static final String KEY_UE3_STATIC_DECALS = "bl_ue3_static_decals";
    public static final String KEY_UE3_DYNAMIC_DECALS = "bl_ue3_dynamic_decals";
    public static final String KEY_UE3_UNBATCHED_DECALS = "bl_ue3_unbatched_decals";
    public static final String KEY_UE3_FOREGROUND_SHADOWS_ON_WORLD =
            "bl_ue3_foreground_shadows_on_world";
    public static final String KEY_UE3_HARDWARE_SHADOW_FILTERING =
            "bl_ue3_hardware_shadow_filtering";
    public static final String KEY_UE3_WHOLE_SCENE_DOMINANT_SHADOWS =
            "bl_ue3_whole_scene_dominant_shadows";
    public static final String KEY_UE3_HIGH_PRECISION_GBUFFERS =
            "bl_ue3_high_precision_gbuffers";
    public static final String KEY_UE3_TEXTURE_QUALITY = "bl_ue3_texture_quality";
    public static final String KEY_UE3_VIEW_DISTANCE = "bl_ue3_view_distance";
    public static final String KEY_UE3_MAX_ANISOTROPY = "bl_ue3_max_anisotropy";
    public static final String KEY_UE3_SHADOW_CASCADES = "bl_ue3_shadow_cascades";
    public static final String KEY_UE3_MAX_SHADOW_RESOLUTION =
            "bl_ue3_max_shadow_resolution";
    public static final String KEY_UE3_SHADOW_DISTANCE_MULTIPLIER =
            "bl_ue3_shadow_distance_multiplier";
    public static final String KEY_UE3_NUMBER_OF_DECALS = "bl_ue3_number_of_decals";
    public static final String KEY_UE3_DECAL_CULL_DISTANCE_SCALE =
            "bl_ue3_decal_cull_distance_scale";
    public static final String KEY_UE3_SKELETAL_MESH_LOD_BIAS =
            "bl_ue3_skeletal_mesh_lod_bias";
    public static final String KEY_AUDIO_MAXQFRAMES = "audio_maxqframes";
    public static final String KEY_AUDIO_BOMBA_COLA = "audio_sdl_bomba_cola";
    public static final String KEY_AUDIO_DEVICE_FRAMES = "audio_sdl_tramas_dispositivo";
    public static final String KEY_AUDIO_LOW_LATENCY = "audio_android_low_latency";
    public static final String KEY_AUDIO_GAIN_PCT = "audio_ganancia_pct";

    public static final String PRESENT_EFFECT_BILINEAR = "bilinear";
    public static final String PRESENT_EFFECT_CAS = "cas";
    public static final String PRESENT_EFFECT_FSR = "fsr";
    public static final double PRESENT_FSR_SHARPNESS_MIN = 0.0;
    public static final double PRESENT_FSR_SHARPNESS_MAX = 2.0;
    public static final double PRESENT_FSR_SHARPNESS_DEFAULT = 0.2;

    public boolean rbSwap = true;
    public boolean noMsaa = true;
    public String readbackResolve = "fast";
    public boolean asyncShaders = true;
    public int pipelineThreads = -1;
    public boolean threadPlacement = false;
    public boolean introSkip = false;
    public boolean newGameIntroSkip = false;
    public boolean perfBaseline = false;
    public boolean atalhoResolve = true;
    public boolean performanceHints = false;
    public boolean rtAlign16 = false;
    public boolean atalhoRgba16f = true;
    public boolean atalhoPartialStampOnly = true;
    public int descriptorMemoCapacity = 4096;
    public boolean constantDedupCache = true;
    // Render resolution in percent of the guest size (gpu_escala_render,
    // InitOnly; rounded to eighths in the SDK). 100 = native. Values below
    // 100 draw the 3D smaller and stretch it back. The 2026-11-22 screen
    // corrupted dependent passes at 50/75; the 2026-12-10 MAIN MENU
    // re-screen on 30c1f958 was clean (75: 11.4 ms GPU/58.4 fps, 50:
    // 9.7 ms/61.6 fps vs 14.7 ms/49.95 fps control) and the scale setting
    // is marked experimental in the overlay. Performance preset uses 75%;
    // Balanced/Compatibility stay at 100 pending a gameplay-HUD gate.
    public int renderScalePct = 100;
    // ReXGlue presenter effect (present_effect, restart-to-apply). The pinned
    // Android SDK enables spatial FSR 1 EASU+RCAS and CAS shaders; temporal
    // fsr2/fsr3 are intentionally not exposed. Keep bilinear as the default
    // until device validation, and note this upscales guest output to the
    // screen rather than the internal gpu_escala_render 3D stretch.
    // Balanced preset uses the cheap spatial CAS sharpen; Performance and
    // Compatibility keep bilinear.
    public String presentEffect = PRESENT_EFFECT_CAS;
    // FSR RCAS sharpness reduction in stops (0.0 sharpest, 2.0 softest;
    // SDK default 0.2).
    public double presentFsrSharpnessReduction = PRESENT_FSR_SHARPNESS_DEFAULT;
    public boolean presentDither = false;
    // Final presented-frame scale percent (present_scale, restart-to-apply).
    // 100 = full size; 75/50 shrink only the presenter's swapchain/upscaler
    // output and Android stretches the buffer to the screen. The 3D scene
    // stays at gpu_escala_render. All presets keep 100 pending device
    // validation.
    public int presentScalePct = 100;
    // UE3 GSystemSettings overrides. Field defaults mirror the Balanced
    // preset (see applyPreset) so a missing TOML boots in the Balanced
    // state; sentinels (-1/0-off) remain available via Compatibility/reset.
    public int ue3DrawDistanceScale = 80;
    public int ue3DetailMode = 1;
    public int ue3DynamicShadows = -1;
    // Legacy aggregate post-processing fallback (kept for old TOMLs).
    public int ue3PostProcessing = -1;
    public int ue3ParticleLodBias = 1;
    // Per-effect post-processing overrides (-1=default, 0=Off, 1=On).
    // Balanced profile matches the game's usual baseline: motion blur and
    // fog volumes off, other post effects on.
    public int ue3MotionBlur = 0;
    public int ue3DepthOfField = 1;
    public int ue3AmbientOcclusion = 1;
    public int ue3Bloom = 1;
    public int ue3AllowLightShafts = 1;
    public int ue3Distortion = 1;
    public int ue3FogVolumes = 0;
    // Additional guest-verified per-effect booleans (-1=default, 0=Off, 1=On).
    public int ue3FilteredDistortion = 1;
    public int ue3LensFlares = 1;
    public int ue3AllowRadialBlur = 1;
    public int ue3AllowSubsurfaceScattering = 1;
    public int ue3DynamicLights = 1;
    public int ue3LightEnvironmentShadows = 1;
    public int ue3ShSecondaryLighting = 1;
    public int ue3StaticDecals = 1;
    public int ue3DynamicDecals = 1;
    public int ue3UnbatchedDecals = 1;
    public int ue3ForegroundShadowsOnWorld = 1;
    public int ue3HardwareShadowFiltering = 1;
    public int ue3WholeSceneDominantShadows = 1;
    public int ue3HighPrecisionGBuffers = 0;
    // Verified quality stops. -1=default where -1 is not a valid stop; percent
    // stops use 0=default; SkeletalMeshLODBias allows -2..2 so its sentinel is -99.
    public int ue3TextureQuality = 1;
    public int ue3ViewDistance = 1;
    public int ue3MaxAnisotropy = 4;
    public int ue3ShadowCascades = 2;
    public int ue3MaxShadowResolution = 1024;
    public int ue3ShadowDistanceMultiplier = 100;
    public int ue3NumberOfDecals = 1;
    public int ue3DecalCullDistanceScale = 80;
    public int ue3SkeletalMeshLodBias = 0;
    // Audio latency profile (see getAudioLatencyMode/setAudioLatencyMode);
    // defaults to "balanced" (8, 12, 1024).
    public int audioMaxqframes = 8;
    public int audioBombaCola = 12;
    public int audioDeviceFrames = 1024;
    public boolean audioLowLatency = true;
    public int audioGainPct = 75;

    private final List<String> originalLines = new ArrayList<>();

    public static ConfigStore load(File homeDir) {
        ConfigStore store = new ConfigStore();
        File file = new File(homeDir, FILE_NAME);
        if (!file.isFile()) {
            return store;
        }
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            store.originalLines.addAll(lines);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("[")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String val = stripInlineComment(line.substring(eq + 1)).trim();
                store.applyParsed(key, val);
            }
        } catch (IOException ignored) {
            // Fall back to defaults if unreadable.
        }
        return store;
    }

    /**
     * Audio latency profiles as (audioMaxqframes, audioBombaCola, audioDeviceFrames):
     * "low" -&gt; (6, 8, 512), lowest latency (~70-90 ms);
     * "balanced" -&gt; (8, 12, 1024), snappy + smooth (~130 ms);
     * "safe" -&gt; (12, 32, 2048), SDK Android default (~300 ms, best for low-end devices).
     * Unknown/null modes fall back to "balanced".
     */
    public String getAudioLatencyMode() {
        if (audioMaxqframes == 6 && audioBombaCola == 8 && audioDeviceFrames == 512) {
            return "low";
        }
        if (audioMaxqframes == 12 && audioBombaCola == 32 && audioDeviceFrames == 2048) {
            return "safe";
        }
        if (audioMaxqframes == 8 && audioBombaCola == 12 && audioDeviceFrames == 1024) {
            return "balanced";
        }
        // Custom/manual values: approximate by device buffer size for the UI.
        if (audioDeviceFrames <= 512) {
            return "low";
        }
        if (audioDeviceFrames <= 1024) {
            return "balanced";
        }
        return "safe";
    }

    public void setAudioLatencyMode(String mode) {
        if ("low".equals(mode)) {
            audioMaxqframes = 6;
            audioBombaCola = 8;
            audioDeviceFrames = 512;
            audioLowLatency = true;
            audioGainPct = 75;
        } else if ("safe".equals(mode)) {
            audioMaxqframes = 12;
            audioBombaCola = 32;
            audioDeviceFrames = 2048;
            audioLowLatency = false;
            audioGainPct = 75;
        } else {
            // "balanced" (and any unknown/null mode).
            audioMaxqframes = 8;
            audioBombaCola = 12;
            audioDeviceFrames = 1024;
            audioLowLatency = true;
            audioGainPct = 75;
        }
    }

    private void resetUe3ExtendedDefaults() {
        ue3PostProcessing = -1;
        ue3MotionBlur = -1;
        ue3DepthOfField = -1;
        ue3AmbientOcclusion = -1;
        ue3Bloom = -1;
        ue3AllowLightShafts = -1;
        ue3Distortion = -1;
        ue3FogVolumes = -1;
        ue3FilteredDistortion = -1;
        ue3LensFlares = -1;
        ue3AllowRadialBlur = -1;
        ue3AllowSubsurfaceScattering = -1;
        ue3DynamicLights = -1;
        ue3LightEnvironmentShadows = -1;
        ue3ShSecondaryLighting = -1;
        ue3StaticDecals = -1;
        ue3DynamicDecals = -1;
        ue3UnbatchedDecals = -1;
        ue3ForegroundShadowsOnWorld = -1;
        ue3HardwareShadowFiltering = -1;
        ue3WholeSceneDominantShadows = -1;
        ue3HighPrecisionGBuffers = -1;
        ue3TextureQuality = -1;
        ue3ViewDistance = -1;
        ue3MaxAnisotropy = -1;
        ue3ShadowCascades = -1;
        ue3MaxShadowResolution = -1;
        ue3ShadowDistanceMultiplier = 0;
        ue3NumberOfDecals = -1;
        ue3DecalCullDistanceScale = 0;
        ue3SkeletalMeshLodBias = -99;
    }

    private void applyUe3BalancedExtended() {
        ue3PostProcessing = -1;
        ue3MotionBlur = 0;
        ue3DepthOfField = 1;
        ue3AmbientOcclusion = 1;
        ue3Bloom = 1;
        ue3AllowLightShafts = 1;
        ue3Distortion = 1;
        ue3FogVolumes = 0;
        ue3FilteredDistortion = 1;
        ue3LensFlares = 1;
        ue3AllowRadialBlur = 1;
        ue3AllowSubsurfaceScattering = 1;
        ue3DynamicLights = 1;
        ue3LightEnvironmentShadows = 1;
        ue3ShSecondaryLighting = 1;
        ue3StaticDecals = 1;
        ue3DynamicDecals = 1;
        ue3UnbatchedDecals = 1;
        ue3ForegroundShadowsOnWorld = 1;
        ue3HardwareShadowFiltering = 1;
        ue3WholeSceneDominantShadows = 1;
        ue3HighPrecisionGBuffers = 0;
        ue3TextureQuality = 1;
        ue3ViewDistance = 1;
        ue3MaxAnisotropy = 4;
        ue3ShadowCascades = 2;
        ue3MaxShadowResolution = 1024;
        ue3ShadowDistanceMultiplier = 100;
        ue3NumberOfDecals = 1;
        ue3DecalCullDistanceScale = 80;
        ue3SkeletalMeshLodBias = 0;
    }

    private void applyUe3CompatibilityExtended() {
        ue3PostProcessing = -1;
        ue3MotionBlur = 0;
        ue3DepthOfField = 1;
        ue3AmbientOcclusion = 1;
        ue3Bloom = 1;
        ue3AllowLightShafts = 1;
        ue3Distortion = 1;
        ue3FogVolumes = 0;
        ue3FilteredDistortion = 1;
        ue3LensFlares = 1;
        ue3AllowRadialBlur = 1;
        ue3AllowSubsurfaceScattering = 1;
        ue3DynamicLights = 1;
        ue3LightEnvironmentShadows = 1;
        ue3ShSecondaryLighting = 1;
        ue3StaticDecals = 1;
        ue3DynamicDecals = 1;
        ue3UnbatchedDecals = 1;
        ue3ForegroundShadowsOnWorld = 1;
        ue3HardwareShadowFiltering = 1;
        ue3WholeSceneDominantShadows = 1;
        ue3HighPrecisionGBuffers = 0;
        ue3TextureQuality = 2;
        ue3ViewDistance = 2;
        ue3MaxAnisotropy = 8;
        ue3ShadowCascades = 3;
        ue3MaxShadowResolution = 1024;
        ue3ShadowDistanceMultiplier = 100;
        ue3NumberOfDecals = 1;
        ue3DecalCullDistanceScale = 100;
        ue3SkeletalMeshLodBias = 0;
    }

    private void applyUe3PerformanceExtended() {
        ue3PostProcessing = -1;
        ue3MotionBlur = 0;
        ue3DepthOfField = 0;
        ue3AmbientOcclusion = 0;
        ue3Bloom = 0;
        ue3AllowLightShafts = 0;
        ue3Distortion = 0;
        ue3FogVolumes = 0;
        ue3FilteredDistortion = 0;
        ue3LensFlares = 0;
        ue3AllowRadialBlur = 0;
        ue3AllowSubsurfaceScattering = 0;
        ue3DynamicLights = 0;
        ue3LightEnvironmentShadows = 0;
        ue3ShSecondaryLighting = 0;
        ue3StaticDecals = 0;
        ue3DynamicDecals = 0;
        ue3UnbatchedDecals = 0;
        ue3ForegroundShadowsOnWorld = 0;
        ue3HardwareShadowFiltering = 0;
        ue3WholeSceneDominantShadows = 0;
        ue3HighPrecisionGBuffers = 0;
        ue3TextureQuality = 0;
        ue3ViewDistance = 0;
        ue3MaxAnisotropy = 1;
        ue3ShadowCascades = 1;
        ue3MaxShadowResolution = 512;
        ue3ShadowDistanceMultiplier = 50;
        ue3NumberOfDecals = 0;
        ue3DecalCullDistanceScale = 20;
        ue3SkeletalMeshLodBias = 2;
    }

    /** Resets every UE3 override to its default-preserving sentinel (game defaults). */
    public void resetUe3Defaults() {
        ue3DrawDistanceScale = 0;
        ue3DetailMode = -1;
        ue3DynamicShadows = -1;
        ue3PostProcessing = -1;
        ue3ParticleLodBias = -1;
        resetUe3ExtendedDefaults();
    }

    public void applyPreset(String preset) {
        if ("performance".equals(preset)) {
            rbSwap = true;
            noMsaa = true;
            readbackResolve = "fast";
            asyncShaders = true;
            pipelineThreads = -1;
            threadPlacement = false;
            atalhoResolve = true;
            performanceHints = true;
            rtAlign16 = false;
            atalhoRgba16f = true;
            atalhoPartialStampOnly = true;
            descriptorMemoCapacity = 4096;
            constantDedupCache = true;
            renderScalePct = 75;
            presentEffect = PRESENT_EFFECT_BILINEAR;
            presentFsrSharpnessReduction = PRESENT_FSR_SHARPNESS_DEFAULT;
            presentDither = false;
            presentScalePct = 100;
            ue3DrawDistanceScale = 50;
            ue3DetailMode = 0;
            ue3DynamicShadows = 0;
            ue3ParticleLodBias = 2;
            applyUe3PerformanceExtended();
            setAudioLatencyMode("balanced");
        } else if ("compatibility".equals(preset)) {
            rbSwap = true;
            noMsaa = false;
            readbackResolve = "full";
            asyncShaders = false;
            pipelineThreads = 0;
            threadPlacement = false;
            atalhoResolve = false;
            performanceHints = false;
            rtAlign16 = false;
            atalhoRgba16f = false;
            atalhoPartialStampOnly = false;
            descriptorMemoCapacity = 0;
            constantDedupCache = false;
            renderScalePct = 100;
            presentEffect = PRESENT_EFFECT_BILINEAR;
            presentFsrSharpnessReduction = PRESENT_FSR_SHARPNESS_DEFAULT;
            presentDither = false;
            presentScalePct = 100;
            ue3DrawDistanceScale = 0;
            ue3DetailMode = -1;
            ue3DynamicShadows = -1;
            ue3ParticleLodBias = -1;
            applyUe3CompatibilityExtended();
            setAudioLatencyMode("safe");
        } else {
            // balanced (matches m11_presenta_rb.toml baseline)
            rbSwap = true;
            noMsaa = true;
            readbackResolve = "fast";
            asyncShaders = true;
            pipelineThreads = -1;
            threadPlacement = false;
            atalhoResolve = true;
            performanceHints = false;
            rtAlign16 = false;
            atalhoRgba16f = true;
            atalhoPartialStampOnly = true;
            descriptorMemoCapacity = 4096;
            constantDedupCache = true;
            renderScalePct = 100;
            presentEffect = PRESENT_EFFECT_CAS;
            presentFsrSharpnessReduction = PRESENT_FSR_SHARPNESS_DEFAULT;
            presentDither = false;
            presentScalePct = 100;
            ue3DrawDistanceScale = 80;
            ue3DetailMode = 1;
            ue3DynamicShadows = -1;
            ue3ParticleLodBias = 1;
            applyUe3BalancedExtended();
            setAudioLatencyMode("balanced");
        }
    }

    public void save(File homeDir) throws IOException {
        if (!homeDir.exists() && !homeDir.mkdirs()) {
            throw new IOException("Could not create home directory: " + homeDir);
        }
        Map<String, String> desired = new LinkedHashMap<>();
        desired.put(KEY_RB_SWAP, Boolean.toString(rbSwap));
        desired.put(KEY_NO_MSAA, Boolean.toString(noMsaa));
        desired.put(KEY_READBACK, "\"" + sanitizeReadback(readbackResolve) + "\"");
        desired.put(KEY_ASYNC_SHADERS, Boolean.toString(asyncShaders));
        desired.put(KEY_PIPELINE_THREADS, Integer.toString(pipelineThreads));
        desired.put(KEY_THREAD_PLACEMENT, Boolean.toString(threadPlacement));
        desired.put(KEY_INTRO_SKIP, Boolean.toString(introSkip));
        desired.put(KEY_NEW_GAME_INTRO_SKIP, Boolean.toString(newGameIntroSkip));
        desired.put(KEY_PERF_BASELINE, Boolean.toString(perfBaseline));
        desired.put(KEY_ATALHO_RESOLVE, Boolean.toString(atalhoResolve));
        desired.put(KEY_PERFORMANCE_HINTS, Boolean.toString(performanceHints));
        desired.put(KEY_RT_ALIGN_16, Boolean.toString(rtAlign16));
        desired.put(KEY_ATALHO_RGBA16F, Boolean.toString(atalhoRgba16f));
        desired.put(KEY_ATALHO_PARTIAL_STAMP_ONLY, Boolean.toString(atalhoPartialStampOnly));
        desired.put(KEY_DESCRIPTOR_MEMO_CAPACITY, Integer.toString(descriptorMemoCapacity));
        desired.put(KEY_CONSTANT_DEDUP_CACHE, Boolean.toString(constantDedupCache));
        desired.put(KEY_RENDER_SCALE_PCT, Integer.toString(sanitizeRenderScalePct(renderScalePct)));
        desired.put(KEY_PRESENT_EFFECT,
                "\"" + sanitizePresentEffect(presentEffect) + "\"");
        desired.put(KEY_PRESENT_FSR_SHARPNESS,
                Double.toString(sanitizePresentFsrSharpness(presentFsrSharpnessReduction)));
        desired.put(KEY_PRESENT_DITHER, Boolean.toString(presentDither));
        desired.put(KEY_PRESENT_SCALE,
                Integer.toString(sanitizePresentScalePct(presentScalePct)));
        desired.put(KEY_UE3_DRAW_DISTANCE_SCALE, Integer.toString(ue3DrawDistanceScale));
        desired.put(KEY_UE3_DETAIL_MODE, Integer.toString(ue3DetailMode));
        desired.put(KEY_UE3_DYNAMIC_SHADOWS, Integer.toString(ue3DynamicShadows));
        desired.put(KEY_UE3_POST_PROCESSING, Integer.toString(ue3PostProcessing));
        desired.put(KEY_UE3_PARTICLE_LOD_BIAS, Integer.toString(ue3ParticleLodBias));
        desired.put(KEY_UE3_MOTION_BLUR, Integer.toString(ue3MotionBlur));
        desired.put(KEY_UE3_DEPTH_OF_FIELD, Integer.toString(ue3DepthOfField));
        desired.put(KEY_UE3_AMBIENT_OCCLUSION, Integer.toString(ue3AmbientOcclusion));
        desired.put(KEY_UE3_BLOOM, Integer.toString(ue3Bloom));
        desired.put(KEY_UE3_ALLOW_LIGHT_SHAFTS, Integer.toString(ue3AllowLightShafts));
        desired.put(KEY_UE3_DISTORTION, Integer.toString(ue3Distortion));
        desired.put(KEY_UE3_FOG_VOLUMES, Integer.toString(ue3FogVolumes));
        desired.put(KEY_UE3_FILTERED_DISTORTION, Integer.toString(ue3FilteredDistortion));
        desired.put(KEY_UE3_LENS_FLARES, Integer.toString(ue3LensFlares));
        desired.put(KEY_UE3_ALLOW_RADIAL_BLUR, Integer.toString(ue3AllowRadialBlur));
        desired.put(KEY_UE3_ALLOW_SUBSURFACE_SCATTERING,
                Integer.toString(ue3AllowSubsurfaceScattering));
        desired.put(KEY_UE3_DYNAMIC_LIGHTS, Integer.toString(ue3DynamicLights));
        desired.put(KEY_UE3_LIGHT_ENVIRONMENT_SHADOWS,
                Integer.toString(ue3LightEnvironmentShadows));
        desired.put(KEY_UE3_SH_SECONDARY_LIGHTING,
                Integer.toString(ue3ShSecondaryLighting));
        desired.put(KEY_UE3_STATIC_DECALS, Integer.toString(ue3StaticDecals));
        desired.put(KEY_UE3_DYNAMIC_DECALS, Integer.toString(ue3DynamicDecals));
        desired.put(KEY_UE3_UNBATCHED_DECALS, Integer.toString(ue3UnbatchedDecals));
        desired.put(KEY_UE3_FOREGROUND_SHADOWS_ON_WORLD,
                Integer.toString(ue3ForegroundShadowsOnWorld));
        desired.put(KEY_UE3_HARDWARE_SHADOW_FILTERING,
                Integer.toString(ue3HardwareShadowFiltering));
        desired.put(KEY_UE3_WHOLE_SCENE_DOMINANT_SHADOWS,
                Integer.toString(ue3WholeSceneDominantShadows));
        desired.put(KEY_UE3_HIGH_PRECISION_GBUFFERS,
                Integer.toString(ue3HighPrecisionGBuffers));
        desired.put(KEY_UE3_TEXTURE_QUALITY, Integer.toString(ue3TextureQuality));
        desired.put(KEY_UE3_VIEW_DISTANCE, Integer.toString(ue3ViewDistance));
        desired.put(KEY_UE3_MAX_ANISOTROPY, Integer.toString(ue3MaxAnisotropy));
        desired.put(KEY_UE3_SHADOW_CASCADES, Integer.toString(ue3ShadowCascades));
        desired.put(KEY_UE3_MAX_SHADOW_RESOLUTION,
                Integer.toString(ue3MaxShadowResolution));
        desired.put(KEY_UE3_SHADOW_DISTANCE_MULTIPLIER,
                Integer.toString(ue3ShadowDistanceMultiplier));
        desired.put(KEY_UE3_NUMBER_OF_DECALS, Integer.toString(ue3NumberOfDecals));
        desired.put(KEY_UE3_DECAL_CULL_DISTANCE_SCALE,
                Integer.toString(ue3DecalCullDistanceScale));
        desired.put(KEY_UE3_SKELETAL_MESH_LOD_BIAS,
                Integer.toString(ue3SkeletalMeshLodBias));
        desired.put(KEY_AUDIO_MAXQFRAMES, Integer.toString(audioMaxqframes));
        desired.put(KEY_AUDIO_BOMBA_COLA, Integer.toString(audioBombaCola));
        desired.put(KEY_AUDIO_DEVICE_FRAMES, Integer.toString(audioDeviceFrames));
        desired.put(KEY_AUDIO_LOW_LATENCY, Boolean.toString(audioLowLatency));
        desired.put(KEY_AUDIO_GAIN_PCT, Integer.toString(audioGainPct));

        List<String> outLines = new ArrayList<>();
        Map<String, Boolean> written = new LinkedHashMap<>();

        for (String raw : originalLines) {
            String trimmed = raw.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("[")) {
                int eq = trimmed.indexOf('=');
                if (eq > 0) {
                    String key = trimmed.substring(0, eq).trim();
                    if (desired.containsKey(key)) {
                        if (!written.containsKey(key)) {
                            outLines.add(key + " = " + desired.get(key));
                            written.put(key, Boolean.TRUE);
                        }
                        continue;
                    }
                }
            }
            outLines.add(raw);
        }

        for (Map.Entry<String, String> entry : desired.entrySet()) {
            if (!written.containsKey(entry.getKey())) {
                outLines.add(entry.getKey() + " = " + entry.getValue());
            }
        }

        StringBuilder sb = new StringBuilder();
        for (String line : outLines) {
            sb.append(line).append('\n');
        }
        File file = new File(homeDir, FILE_NAME);
        File tmp = new File(homeDir, FILE_NAME + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (IOException e) {
            tmp.delete();
            throw e;
        }
        replaceFile(tmp, file, File::renameTo);
    }

    public interface RenameOp {
        boolean rename(File from, File to);
    }

    public static void replaceFile(File tmp, File file, RenameOp renamer) throws IOException {
        if (renamer.rename(tmp, file)) {
            return;
        }
        // Fallback for filesystems where renameTo does not overwrite an existing file:
        // move the existing target to a backup first so it can be restored if replacement fails.
        File backup = new File(file.getParentFile(), file.getName() + ".bak");
        backup.delete();
        boolean backedUp = false;
        if (file.exists()) {
            backedUp = renamer.rename(file, backup);
            if (!backedUp) {
                tmp.delete();
                throw new IOException("Could not replace " + file.getName());
            }
        }
        if (renamer.rename(tmp, file)) {
            if (backedUp) {
                backup.delete();
            }
            return;
        }
        if (backedUp) {
            renamer.rename(backup, file);
        }
        tmp.delete();
        throw new IOException("Could not replace " + file.getName());
    }

    private void applyParsed(String key, String val) {
        switch (key) {
            case KEY_RB_SWAP:
                rbSwap = Boolean.parseBoolean(val);
                break;
            case KEY_NO_MSAA:
                noMsaa = Boolean.parseBoolean(val);
                break;
            case KEY_READBACK:
                readbackResolve = sanitizeReadback(unquote(val));
                break;
            case KEY_ASYNC_SHADERS:
                asyncShaders = Boolean.parseBoolean(val);
                break;
            case KEY_PIPELINE_THREADS:
                try {
                    pipelineThreads = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_THREAD_PLACEMENT:
                threadPlacement = Boolean.parseBoolean(val);
                break;
            case KEY_INTRO_SKIP:
                introSkip = Boolean.parseBoolean(val);
                break;
            case KEY_NEW_GAME_INTRO_SKIP:
                newGameIntroSkip = Boolean.parseBoolean(val);
                break;
            case KEY_PERF_BASELINE:
                perfBaseline = Boolean.parseBoolean(val);
                break;
            case KEY_ATALHO_RESOLVE:
                atalhoResolve = Boolean.parseBoolean(val);
                break;
            case KEY_PERFORMANCE_HINTS:
                performanceHints = Boolean.parseBoolean(val);
                break;
            case KEY_RT_ALIGN_16:
                rtAlign16 = Boolean.parseBoolean(val);
                break;
            case KEY_ATALHO_RGBA16F:
                atalhoRgba16f = Boolean.parseBoolean(val);
                break;
            case KEY_ATALHO_PARTIAL_STAMP_ONLY:
                atalhoPartialStampOnly = Boolean.parseBoolean(val);
                break;
            case KEY_DESCRIPTOR_MEMO_CAPACITY:
                try {
                    descriptorMemoCapacity = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_CONSTANT_DEDUP_CACHE:
                constantDedupCache = Boolean.parseBoolean(val);
                break;
            case KEY_RENDER_SCALE_PCT:
                try {
                    renderScalePct = sanitizeRenderScalePct(Integer.parseInt(val));
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_PRESENT_EFFECT:
                presentEffect = sanitizePresentEffect(unquote(val));
                break;
            case KEY_PRESENT_FSR_SHARPNESS:
                try {
                    presentFsrSharpnessReduction =
                            sanitizePresentFsrSharpness(Double.parseDouble(val));
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_PRESENT_DITHER:
                presentDither = Boolean.parseBoolean(val);
                break;
            case KEY_PRESENT_SCALE:
                try {
                    presentScalePct = sanitizePresentScalePct(Integer.parseInt(val));
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_UE3_DRAW_DISTANCE_SCALE:
                try {
                    ue3DrawDistanceScale = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_UE3_DETAIL_MODE:
                try {
                    ue3DetailMode = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_UE3_DYNAMIC_SHADOWS:
                try {
                    ue3DynamicShadows = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_UE3_POST_PROCESSING:
                try {
                    ue3PostProcessing = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_UE3_PARTICLE_LOD_BIAS:
                try {
                    ue3ParticleLodBias = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_UE3_MOTION_BLUR:
                ue3MotionBlur = parseIntOr(val, ue3MotionBlur);
                break;
            case KEY_UE3_DEPTH_OF_FIELD:
                ue3DepthOfField = parseIntOr(val, ue3DepthOfField);
                break;
            case KEY_UE3_AMBIENT_OCCLUSION:
                ue3AmbientOcclusion = parseIntOr(val, ue3AmbientOcclusion);
                break;
            case KEY_UE3_BLOOM:
                ue3Bloom = parseIntOr(val, ue3Bloom);
                break;
            case KEY_UE3_ALLOW_LIGHT_SHAFTS:
                ue3AllowLightShafts = parseIntOr(val, ue3AllowLightShafts);
                break;
            case KEY_UE3_DISTORTION:
                ue3Distortion = parseIntOr(val, ue3Distortion);
                break;
            case KEY_UE3_FOG_VOLUMES:
                ue3FogVolumes = parseIntOr(val, ue3FogVolumes);
                break;
            case KEY_UE3_FILTERED_DISTORTION:
                ue3FilteredDistortion = parseIntOr(val, ue3FilteredDistortion);
                break;
            case KEY_UE3_LENS_FLARES:
                ue3LensFlares = parseIntOr(val, ue3LensFlares);
                break;
            case KEY_UE3_ALLOW_RADIAL_BLUR:
                ue3AllowRadialBlur = parseIntOr(val, ue3AllowRadialBlur);
                break;
            case KEY_UE3_ALLOW_SUBSURFACE_SCATTERING:
                ue3AllowSubsurfaceScattering =
                        parseIntOr(val, ue3AllowSubsurfaceScattering);
                break;
            case KEY_UE3_DYNAMIC_LIGHTS:
                ue3DynamicLights = parseIntOr(val, ue3DynamicLights);
                break;
            case KEY_UE3_LIGHT_ENVIRONMENT_SHADOWS:
                ue3LightEnvironmentShadows =
                        parseIntOr(val, ue3LightEnvironmentShadows);
                break;
            case KEY_UE3_SH_SECONDARY_LIGHTING:
                ue3ShSecondaryLighting = parseIntOr(val, ue3ShSecondaryLighting);
                break;
            case KEY_UE3_STATIC_DECALS:
                ue3StaticDecals = parseIntOr(val, ue3StaticDecals);
                break;
            case KEY_UE3_DYNAMIC_DECALS:
                ue3DynamicDecals = parseIntOr(val, ue3DynamicDecals);
                break;
            case KEY_UE3_UNBATCHED_DECALS:
                ue3UnbatchedDecals = parseIntOr(val, ue3UnbatchedDecals);
                break;
            case KEY_UE3_FOREGROUND_SHADOWS_ON_WORLD:
                ue3ForegroundShadowsOnWorld =
                        parseIntOr(val, ue3ForegroundShadowsOnWorld);
                break;
            case KEY_UE3_HARDWARE_SHADOW_FILTERING:
                ue3HardwareShadowFiltering =
                        parseIntOr(val, ue3HardwareShadowFiltering);
                break;
            case KEY_UE3_WHOLE_SCENE_DOMINANT_SHADOWS:
                ue3WholeSceneDominantShadows =
                        parseIntOr(val, ue3WholeSceneDominantShadows);
                break;
            case KEY_UE3_HIGH_PRECISION_GBUFFERS:
                ue3HighPrecisionGBuffers = parseIntOr(val, ue3HighPrecisionGBuffers);
                break;
            case KEY_UE3_TEXTURE_QUALITY:
                ue3TextureQuality = parseIntOr(val, ue3TextureQuality);
                break;
            case KEY_UE3_VIEW_DISTANCE:
                ue3ViewDistance = parseIntOr(val, ue3ViewDistance);
                break;
            case KEY_UE3_MAX_ANISOTROPY:
                ue3MaxAnisotropy = parseIntOr(val, ue3MaxAnisotropy);
                break;
            case KEY_UE3_SHADOW_CASCADES:
                ue3ShadowCascades = parseIntOr(val, ue3ShadowCascades);
                break;
            case KEY_UE3_MAX_SHADOW_RESOLUTION:
                ue3MaxShadowResolution = parseIntOr(val, ue3MaxShadowResolution);
                break;
            case KEY_UE3_SHADOW_DISTANCE_MULTIPLIER:
                ue3ShadowDistanceMultiplier =
                        parseIntOr(val, ue3ShadowDistanceMultiplier);
                break;
            case KEY_UE3_NUMBER_OF_DECALS:
                ue3NumberOfDecals = parseIntOr(val, ue3NumberOfDecals);
                break;
            case KEY_UE3_DECAL_CULL_DISTANCE_SCALE:
                ue3DecalCullDistanceScale =
                        parseIntOr(val, ue3DecalCullDistanceScale);
                break;
            case KEY_UE3_SKELETAL_MESH_LOD_BIAS:
                ue3SkeletalMeshLodBias = parseIntOr(val, ue3SkeletalMeshLodBias);
                break;
            case KEY_AUDIO_MAXQFRAMES:
                try {
                    audioMaxqframes = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_AUDIO_BOMBA_COLA:
                try {
                    audioBombaCola = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_AUDIO_DEVICE_FRAMES:
                try {
                    audioDeviceFrames = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            case KEY_AUDIO_LOW_LATENCY:
                audioLowLatency = Boolean.parseBoolean(val);
                break;
            case KEY_AUDIO_GAIN_PCT:
                try {
                    audioGainPct = Integer.parseInt(val);
                } catch (NumberFormatException ignored) {
                }
                break;
            default:
                break;
        }
    }

    /**
     * Clamps a render-scale percent to the launcher's offered steps
     * (50 / 75 / 100). The SDK rounds to eighths and clamps to [12.5%, 100%]
     * (render_eighths.h), but the overlay only intentionally supports these
     * three; anything else (hand-edited TOML, stale values) snaps to the
     * nearest step, with invalid/low values falling back to native 100.
     */
    public static int sanitizeRenderScalePct(int pct) {
        return sanitizeScaleStepPct(pct);
    }

    /**
     * Clamps present_scale to the same offered steps (100 / 75 / 50). 100 is
     * the full presented frame and the default; it matches
     * SanitizePresentScalePercent in the SDK's rex/ui/present_scale.h.
     */
    public static int sanitizePresentScalePct(int pct) {
        return sanitizeScaleStepPct(pct);
    }

    private static int sanitizeScaleStepPct(int pct) {
        if (pct <= 62) {
            return pct >= 37 ? 50 : 100;
        }
        if (pct <= 87) {
            return 75;
        }
        return 100;
    }

    /**
     * Clamps and normalizes the presenter effect to the spatial effects this
     * launcher exposes. Temporal fsr2/fsr3 remain intentionally unreachable.
     */
    public static String sanitizePresentEffect(String v) {
        if (v == null) {
            return PRESENT_EFFECT_BILINEAR;
        }
        String lowered = v.trim().toLowerCase(Locale.ROOT);
        if (PRESENT_EFFECT_CAS.equals(lowered) || PRESENT_EFFECT_FSR.equals(lowered)) {
            return lowered;
        }
        return PRESENT_EFFECT_BILINEAR;
    }

    /** Clamps FSR sharpness reduction (stops) to the SDK range [0, 2]. */
    public static double sanitizePresentFsrSharpness(double v) {
        if (!Double.isFinite(v)) {
            return PRESENT_FSR_SHARPNESS_DEFAULT;
        }
        return Math.max(PRESENT_FSR_SHARPNESS_MIN,
                Math.min(PRESENT_FSR_SHARPNESS_MAX, v));
    }

    private static String sanitizeReadback(String v) {
        if ("none".equals(v) || "full".equals(v) || "fast".equals(v)) {
            return v;
        }
        return "fast";
    }

    private static int parseIntOr(String val, int fallback) {
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String unquote(String v) {
        if (v.length() >= 2 && ((v.startsWith("\"") && v.endsWith("\""))
                || (v.startsWith("'") && v.endsWith("'")))) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }

    private static String stripInlineComment(String v) {
        boolean inQuotes = false;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == '#' && !inQuotes) {
                return v.substring(0, i);
            }
        }
        return v;
    }
}
