import com.borderlands.recomp.ConfigStore;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Offline unit tests for ConfigStore (borderlands.toml parsing, presets, and preservation).
 */
public final class ConfigStoreTest {
    public static void main(String[] args) throws Exception {
        File tmpRoot = Files.createTempDirectory("config-store-test").toFile();
        try {
            testDefaultsWhenMissing(tmpRoot);
            testParseAllKeysAndInlineComments(tmpRoot);
            testRenderScaleSanitize();
            testPresentEffectSanitizeAndParse(tmpRoot);
            testInvalidValuesFallback(tmpRoot);
            testAllPresets();
            testUe3PerEffectKeysResetAndRoundTrip(tmpRoot);
            testSaveCreatesHomeDir(tmpRoot);
            testSavePreservesCommentsCustomKeysAndDeduplicates(tmpRoot);
            testSaveOverwritesReadOnlyToml(tmpRoot);
            testSaveLeavesNoTempOrBackupOnSuccess(tmpRoot);
            testReplaceFileFallbackSucceedsWithoutArtifacts(tmpRoot);
            testReplaceFileRestoresOriginalOnFallbackFailure(tmpRoot);
            System.out.println("ALL ConfigStoreTest CHECKS PASSED");
        } finally {
            deleteRecursive(tmpRoot);
        }
    }

    private static void testDefaultsWhenMissing(File tmpRoot) {
        ConfigStore s = ConfigStore.load(new File(tmpRoot, "does-not-exist"));
        assertEq(true, s.rbSwap, "default rbSwap");
        assertEq(true, s.noMsaa, "default noMsaa");
        assertEq("fast", s.readbackResolve, "default readbackResolve");
        assertEq(true, s.asyncShaders, "default asyncShaders");
        assertEq(-1, s.pipelineThreads, "default pipelineThreads");
        assertEq(false, s.threadPlacement, "default threadPlacement");
        assertEq(false, s.introSkip, "default introSkip");
        assertEq(false, s.newGameIntroSkip, "default newGameIntroSkip");
        assertEq(false, s.perfBaseline, "default perfBaseline");
        // No-TOML defaults must equal the Balanced preset field-for-field, so
        // a fresh home boots in the same working state as a saved Balanced
        // config (launcher field defaults vs the "balanced" applyPreset branch).
        ConfigStore balanced = new ConfigStore();
        balanced.applyPreset("balanced");
        assertEq(balanced.rbSwap, s.rbSwap, "default==balanced rbSwap");
        assertEq(balanced.noMsaa, s.noMsaa, "default==balanced noMsaa");
        assertEq(balanced.readbackResolve, s.readbackResolve, "default==balanced readback");
        assertEq(balanced.asyncShaders, s.asyncShaders, "default==balanced asyncShaders");
        assertEq(balanced.pipelineThreads, s.pipelineThreads, "default==balanced pipelineThreads");
        assertEq(balanced.threadPlacement, s.threadPlacement, "default==balanced threadPlacement");
        assertEq(balanced.atalhoResolve, s.atalhoResolve, "default==balanced atalhoResolve");
        assertEq(balanced.performanceHints, s.performanceHints, "default==balanced performanceHints");
        assertEq(balanced.rtAlign16, s.rtAlign16, "default==balanced rtAlign16");
        assertEq(balanced.atalhoRgba16f, s.atalhoRgba16f, "default==balanced atalhoRgba16f");
        assertEq(balanced.atalhoPartialStampOnly, s.atalhoPartialStampOnly,
                "default==balanced atalhoPartialStampOnly");
        assertEq(balanced.descriptorMemoCapacity, s.descriptorMemoCapacity,
                "default==balanced descriptorMemoCapacity");
        assertEq(balanced.constantDedupCache, s.constantDedupCache,
                "default==balanced constantDedupCache");
        assertEq(balanced.renderScalePct, s.renderScalePct, "default==balanced renderScalePct");
        assertEq(100, s.renderScalePct, "default renderScalePct is native 100");
        assertEq(balanced.presentEffect, s.presentEffect, "default==balanced presentEffect");
        assertEq(balanced.presentFsrSharpnessReduction, s.presentFsrSharpnessReduction,
                "default==balanced presentFsrSharpnessReduction");
        assertEq(balanced.presentDither, s.presentDither, "default==balanced presentDither");
        assertEq(balanced.presentScalePct, s.presentScalePct,
                "default==balanced presentScalePct");
        assertEq("cas", s.presentEffect, "default presentEffect is CAS (Balanced)");
        assertEq(0.2, s.presentFsrSharpnessReduction,
                "default presentFsrSharpnessReduction is 0.2");
        assertEq(false, s.presentDither, "default presentDither is false");
        assertEq(100, s.presentScalePct, "default presentScalePct is 100");
        assertUe3BalancedProfile(s, "field defaults");
        assertUe3BalancedProfile(balanced, "balanced preset");
        assertEq(balanced.ue3DrawDistanceScale, s.ue3DrawDistanceScale,
                "default==balanced ue3DrawDistanceScale");
        assertEq(balanced.ue3DetailMode, s.ue3DetailMode, "default==balanced ue3DetailMode");
        assertEq(balanced.ue3DynamicShadows, s.ue3DynamicShadows,
                "default==balanced ue3DynamicShadows");
        assertEq(balanced.ue3PostProcessing, s.ue3PostProcessing,
                "default==balanced ue3PostProcessing");
        assertEq(balanced.ue3ParticleLodBias, s.ue3ParticleLodBias,
                "default==balanced ue3ParticleLodBias");
        assertEq(balanced.ue3MotionBlur, s.ue3MotionBlur, "default==balanced ue3MotionBlur");
        assertEq(balanced.ue3DepthOfField, s.ue3DepthOfField,
                "default==balanced ue3DepthOfField");
        assertEq(balanced.ue3AmbientOcclusion, s.ue3AmbientOcclusion,
                "default==balanced ue3AmbientOcclusion");
        assertEq(balanced.ue3Bloom, s.ue3Bloom, "default==balanced ue3Bloom");
        assertEq(balanced.ue3AllowLightShafts, s.ue3AllowLightShafts,
                "default==balanced ue3AllowLightShafts");
        assertEq(balanced.ue3Distortion, s.ue3Distortion, "default==balanced ue3Distortion");
        assertEq(balanced.ue3FogVolumes, s.ue3FogVolumes, "default==balanced ue3FogVolumes");
        assertEq(balanced.ue3StaticDecals, s.ue3StaticDecals,
                "default==balanced ue3StaticDecals");
        assertEq(balanced.ue3TextureQuality, s.ue3TextureQuality,
                "default==balanced ue3TextureQuality");
        assertEq(balanced.ue3SkeletalMeshLodBias, s.ue3SkeletalMeshLodBias,
                "default==balanced ue3SkeletalMeshLodBias");
        assertEq(balanced.audioMaxqframes, s.audioMaxqframes, "default==balanced audioMaxqframes");
        assertEq(balanced.audioBombaCola, s.audioBombaCola, "default==balanced audioBombaCola");
        assertEq(balanced.audioDeviceFrames, s.audioDeviceFrames,
                "default==balanced audioDeviceFrames");
        assertEq(balanced.audioLowLatency, s.audioLowLatency, "default==balanced audioLowLatency");
        assertEq(balanced.audioGainPct, s.audioGainPct, "default==balanced audioGainPct");
    }

    private static void testParseAllKeysAndInlineComments(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "parse-all");
        home.mkdirs();
        Files.writeString(new File(home, ConfigStore.FILE_NAME).toPath(),
                "gpu_cor_presenta_rb_swap = false # comment\n"
                + "gpu_sin_msaa = false\n"
                + "readback_resolve = 'none' # inline\n"
                + "async_shader_compilation = true\n"
                + "vulkan_pipeline_creation_threads = 4 # threads\n"
                + "bl_thread_placement = true\n"
                + "bl_intro_skip = false\n"
                 + "bl_intro_frameskip = true\n"
                + "perf_baseline = true\n"
                + "gpu_escala_render = 75 # percent\n",
                StandardCharsets.UTF_8);

        ConfigStore s = ConfigStore.load(home);
        assertEq(false, s.rbSwap, "rbSwap");
        assertEq(false, s.noMsaa, "noMsaa");
        assertEq("none", s.readbackResolve, "readbackResolve");
        assertEq(true, s.asyncShaders, "asyncShaders");
        assertEq(4, s.pipelineThreads, "pipelineThreads");
        assertEq(true, s.threadPlacement, "threadPlacement");
        assertEq(false, s.introSkip, "introSkip");
        assertEq(true, s.newGameIntroSkip, "newGameIntroSkip");
        assertEq(true, s.perfBaseline, "perfBaseline");
        assertEq(75, s.renderScalePct, "renderScalePct parses gpu_escala_render");
    }

    private static void testRenderScaleSanitize() {
        assertEq(100, ConfigStore.sanitizeRenderScalePct(100), "100 stays native");
        assertEq(100, ConfigStore.sanitizeRenderScalePct(200), "above-native snaps to 100");
        assertEq(75, ConfigStore.sanitizeRenderScalePct(75), "75 stays");
        assertEq(75, ConfigStore.sanitizeRenderScalePct(80), "80 snaps to 75");
        assertEq(50, ConfigStore.sanitizeRenderScalePct(50), "50 stays");
        assertEq(50, ConfigStore.sanitizeRenderScalePct(62), "62 snaps to 50");
        assertEq(100, ConfigStore.sanitizeRenderScalePct(0), "0 falls back to native");
        assertEq(100, ConfigStore.sanitizeRenderScalePct(-25), "negative falls back to native");
    }

    private static void testPresentEffectSanitizeAndParse(File tmpRoot) throws Exception {
        assertEq("bilinear", ConfigStore.sanitizePresentEffect(null), "null effect -> bilinear");
        assertEq("bilinear", ConfigStore.sanitizePresentEffect("bogus"), "unknown effect -> bilinear");
        assertEq("bilinear", ConfigStore.sanitizePresentEffect("fsr2"), "temporal fsr2 not exposed");
        assertEq("bilinear", ConfigStore.sanitizePresentEffect("fsr3"), "temporal fsr3 not exposed");
        assertEq("cas", ConfigStore.sanitizePresentEffect(" CAS "), "cas normalized");
        assertEq("fsr", ConfigStore.sanitizePresentEffect("Fsr"), "fsr normalized");
        assertEq(0.0, ConfigStore.sanitizePresentFsrSharpness(-1.0), "negative sharpness clamps");
        assertEq(2.0, ConfigStore.sanitizePresentFsrSharpness(9.0), "high sharpness clamps");
        assertEq(0.2, ConfigStore.sanitizePresentFsrSharpness(Double.NaN), "NaN -> default");
        assertEq(0.2, ConfigStore.sanitizePresentFsrSharpness(
                Double.POSITIVE_INFINITY), "Inf -> default");
        assertEq(100, ConfigStore.sanitizePresentScalePct(100), "100 stays full present");
        assertEq(75, ConfigStore.sanitizePresentScalePct(75), "75 stays present scale");
        assertEq(75, ConfigStore.sanitizePresentScalePct(80), "80 snaps to 75");
        assertEq(75, ConfigStore.sanitizePresentScalePct(63), "63 snaps to 75");
        assertEq(75, ConfigStore.sanitizePresentScalePct(87), "87 snaps to 75");
        assertEq(100, ConfigStore.sanitizePresentScalePct(88), "88 falls back to 100");
        assertEq(50, ConfigStore.sanitizePresentScalePct(62), "62 snaps to 50");
        assertEq(50, ConfigStore.sanitizePresentScalePct(37), "37 snaps to 50");
        assertEq(100, ConfigStore.sanitizePresentScalePct(36), "36 falls back to 100");
        assertEq(100, ConfigStore.sanitizePresentScalePct(0), "0 falls back to 100");
        assertEq(100, ConfigStore.sanitizePresentScalePct(-25), "negative falls back to 100");
        assertEq(100, ConfigStore.sanitizePresentScalePct(200), "above 100 falls back to 100");

        File home = new File(tmpRoot, "present-parse");
        home.mkdirs();
        Files.writeString(new File(home, ConfigStore.FILE_NAME).toPath(),
                "present_effect = 'FSR' # inline comment\n"
                + "present_fsr_sharpness_reduction = 0.45\n"
                + "present_dither = true\n"
                + "present_scale = 75 # percent\n",
                StandardCharsets.UTF_8);
        ConfigStore s = ConfigStore.load(home);
        assertEq("fsr", s.presentEffect, "parsed present_effect");
        assertEq(0.45, s.presentFsrSharpnessReduction, "parsed sharpness");
        assertEq(true, s.presentDither, "parsed dither");
        assertEq(75, s.presentScalePct, "parsed present_scale");

        s.presentEffect = "cas";
        s.presentFsrSharpnessReduction = 0.75;
        s.presentDither = false;
        s.presentScalePct = 50;
        s.save(home);
        String content = Files.readString(new File(home, ConfigStore.FILE_NAME).toPath(),
                StandardCharsets.UTF_8);
        assertTrue(content.contains("present_effect = \"cas\""), "effect quoted on save");
        assertTrue(content.contains("present_fsr_sharpness_reduction = 0.75"),
                "sharpness saved");
        assertTrue(content.contains("present_dither = false"), "dither saved");
        assertTrue(content.contains("present_scale = 50"), "present scale saved");

        ConfigStore reloaded = ConfigStore.load(home);
        assertEq("cas", reloaded.presentEffect, "round-trip effect");
        assertEq(0.75, reloaded.presentFsrSharpnessReduction, "round-trip sharpness");
        assertEq(false, reloaded.presentDither, "round-trip dither");
        assertEq(50, reloaded.presentScalePct, "round-trip present scale");

        // Invalid in-memory values sanitize on save as well as on load.
        reloaded.presentScalePct = 80;
        reloaded.save(home);
        assertTrue(Files.readString(new File(home, ConfigStore.FILE_NAME).toPath(),
                StandardCharsets.UTF_8).contains("present_scale = 75"),
                "save snaps present scale to 75");
        reloaded.presentScalePct = 36;
        reloaded.save(home);
        assertTrue(Files.readString(new File(home, ConfigStore.FILE_NAME).toPath(),
                StandardCharsets.UTF_8).contains("present_scale = 100"),
                "save falls back to present scale 100");

        // Out-of-range/invalid TOML values sanitize on load.
        Files.writeString(new File(home, ConfigStore.FILE_NAME).toPath(),
                "present_effect = \"fsr3\"\n"
                + "present_fsr_sharpness_reduction = 5.5\n"
                + "present_dither = true\n"
                + "present_scale = 80\n",
                StandardCharsets.UTF_8);
        ConfigStore clamped = ConfigStore.load(home);
        assertEq("bilinear", clamped.presentEffect, "fsr3 falls back to bilinear");
        assertEq(2.0, clamped.presentFsrSharpnessReduction, "sharpness clamps on load");
        assertEq(true, clamped.presentDither, "dither true on load");
        assertEq(75, clamped.presentScalePct, "present scale snaps on load");

        Files.writeString(new File(home, ConfigStore.FILE_NAME).toPath(),
                "present_scale = notanumber\n", StandardCharsets.UTF_8);
        ConfigStore invalidScale = ConfigStore.load(home);
        assertEq(100, invalidScale.presentScalePct,
                "invalid present scale falls back to 100");
    }

    private static void testInvalidValuesFallback(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "invalid-vals");
        home.mkdirs();
        Files.writeString(new File(home, ConfigStore.FILE_NAME).toPath(),
                "readback_resolve = \"bogus\"\n"
                + "vulkan_pipeline_creation_threads = notanumber\n",
                StandardCharsets.UTF_8);

        ConfigStore s = ConfigStore.load(home);
        assertEq("fast", s.readbackResolve, "invalid readback falls back to fast");
        assertEq(-1, s.pipelineThreads, "invalid threads falls back to -1");
    }

    private static void testAllPresets() {
        ConfigStore s = new ConfigStore();

        s.presentScalePct = 50;
        s.applyPreset("performance");
        assertEq(75, s.renderScalePct, "perf renderScalePct uses 75 after menu re-screen");
        assertEq("bilinear", s.presentEffect, "perf presentEffect stays bilinear");
        assertEq(0.2, s.presentFsrSharpnessReduction, "perf FSR sharpness default");
        assertEq(false, s.presentDither, "perf dither default off");
        assertEq(100, s.presentScalePct, "perf presentScalePct stays 100");
        assertEq(true, s.rbSwap, "perf rbSwap");
        assertEq(true, s.noMsaa, "perf noMsaa");
        assertEq("fast", s.readbackResolve, "perf readback");
        assertEq(true, s.asyncShaders, "perf asyncShaders");
        assertEq(-1, s.pipelineThreads, "perf threads");
        assertEq(false, s.threadPlacement, "perf threadPlacement");

        s.presentScalePct = 50;
        s.applyPreset("compatibility");
        assertEq("bilinear", s.presentEffect, "compat presentEffect stays bilinear");
        assertEq(0.2, s.presentFsrSharpnessReduction, "compat FSR sharpness default");
        assertEq(false, s.presentDither, "compat dither default off");
        assertEq(100, s.presentScalePct, "compat presentScalePct stays 100");
        assertEq(true, s.rbSwap, "compat rbSwap");
        assertEq(false, s.noMsaa, "compat noMsaa");
        assertEq("full", s.readbackResolve, "compat readback");
        assertEq(false, s.asyncShaders, "compat asyncShaders");
        assertEq(0, s.pipelineThreads, "compat threads");
        assertEq(false, s.threadPlacement, "compat threadPlacement");

        s.presentScalePct = 50;
        s.applyPreset("balanced");
        assertEq("cas", s.presentEffect, "bal presentEffect is CAS");
        assertEq(0.2, s.presentFsrSharpnessReduction, "bal FSR sharpness default");
        assertEq(false, s.presentDither, "bal dither default off");
        assertEq(100, s.presentScalePct, "bal presentScalePct stays 100");
        assertEq(true, s.rbSwap, "bal rbSwap");
        assertEq(true, s.noMsaa, "bal noMsaa");
        assertEq("fast", s.readbackResolve, "bal readback");
        assertEq(true, s.asyncShaders, "bal asyncShaders");
        assertEq(-1, s.pipelineThreads, "bal threads");
        assertEq(false, s.threadPlacement, "bal threadPlacement");
    }

    private static void assertUe3ExtendedDefaults(ConfigStore s, String tag) {
        assertEq(-1, s.ue3MotionBlur, tag + " motion blur");
        assertEq(-1, s.ue3DepthOfField, tag + " depth of field");
        assertEq(-1, s.ue3AmbientOcclusion, tag + " ambient occlusion");
        assertEq(-1, s.ue3Bloom, tag + " bloom");
        assertEq(-1, s.ue3AllowLightShafts, tag + " light shafts");
        assertEq(-1, s.ue3Distortion, tag + " distortion");
        assertEq(-1, s.ue3FogVolumes, tag + " fog volumes");
        assertEq(-1, s.ue3FilteredDistortion, tag + " filtered distortion");
        assertEq(-1, s.ue3LensFlares, tag + " lens flares");
        assertEq(-1, s.ue3AllowRadialBlur, tag + " radial blur");
        assertEq(-1, s.ue3AllowSubsurfaceScattering, tag + " sss");
        assertEq(-1, s.ue3DynamicLights, tag + " dynamic lights");
        assertEq(-1, s.ue3LightEnvironmentShadows, tag + " light env shadows");
        assertEq(-1, s.ue3ShSecondaryLighting, tag + " sh secondary lighting");
        assertEq(-1, s.ue3StaticDecals, tag + " static decals");
        assertEq(-1, s.ue3DynamicDecals, tag + " dynamic decals");
        assertEq(-1, s.ue3UnbatchedDecals, tag + " unbatched decals");
        assertEq(-1, s.ue3ForegroundShadowsOnWorld, tag + " foreground shadows");
        assertEq(-1, s.ue3HardwareShadowFiltering, tag + " hardware shadow filtering");
        assertEq(-1, s.ue3WholeSceneDominantShadows, tag + " whole scene shadows");
        assertEq(-1, s.ue3HighPrecisionGBuffers, tag + " high precision gbuffers");
        assertEq(-1, s.ue3TextureQuality, tag + " texture quality");
        assertEq(-1, s.ue3ViewDistance, tag + " view distance");
        assertEq(-1, s.ue3MaxAnisotropy, tag + " max anisotropy");
        assertEq(-1, s.ue3ShadowCascades, tag + " shadow cascades");
        assertEq(-1, s.ue3MaxShadowResolution, tag + " max shadow resolution");
        assertEq(0, s.ue3ShadowDistanceMultiplier, tag + " shadow distance multiplier");
        assertEq(-1, s.ue3NumberOfDecals, tag + " number of decals");
        assertEq(0, s.ue3DecalCullDistanceScale, tag + " decal cull scale");
        assertEq(-99, s.ue3SkeletalMeshLodBias, tag + " skeletal mesh lod bias");
        assertEq(-1, s.ue3PostProcessing, tag + " legacy post processing");
    }

    private static void assertUe3BalancedProfile(ConfigStore s, String tag) {
        assertEq(80, s.ue3DrawDistanceScale, tag + " draw distance");
        assertEq(1, s.ue3DetailMode, tag + " detail mode");
        assertEq(-1, s.ue3DynamicShadows, tag + " dynamic shadows");
        assertEq(1, s.ue3ParticleLodBias, tag + " particle lod");
        assertEq(-1, s.ue3PostProcessing, tag + " legacy post processing");
        assertEq(0, s.ue3MotionBlur, tag + " motion blur");
        assertEq(1, s.ue3DepthOfField, tag + " depth of field");
        assertEq(1, s.ue3AmbientOcclusion, tag + " ambient occlusion");
        assertEq(1, s.ue3Bloom, tag + " bloom");
        assertEq(1, s.ue3AllowLightShafts, tag + " light shafts");
        assertEq(1, s.ue3Distortion, tag + " distortion");
        assertEq(0, s.ue3FogVolumes, tag + " fog volumes");
        assertEq(1, s.ue3FilteredDistortion, tag + " filtered distortion");
        assertEq(1, s.ue3LensFlares, tag + " lens flares");
        assertEq(1, s.ue3AllowRadialBlur, tag + " radial blur");
        assertEq(1, s.ue3AllowSubsurfaceScattering, tag + " sss");
        assertEq(1, s.ue3DynamicLights, tag + " dynamic lights");
        assertEq(1, s.ue3LightEnvironmentShadows, tag + " light env shadows");
        assertEq(1, s.ue3ShSecondaryLighting, tag + " sh secondary lighting");
        assertEq(1, s.ue3StaticDecals, tag + " static decals");
        assertEq(1, s.ue3DynamicDecals, tag + " dynamic decals");
        assertEq(1, s.ue3UnbatchedDecals, tag + " unbatched decals");
        assertEq(1, s.ue3ForegroundShadowsOnWorld, tag + " foreground shadows");
        assertEq(1, s.ue3HardwareShadowFiltering, tag + " hardware shadow filtering");
        assertEq(1, s.ue3WholeSceneDominantShadows, tag + " whole scene shadows");
        assertEq(0, s.ue3HighPrecisionGBuffers, tag + " high precision gbuffers");
        assertEq(1, s.ue3TextureQuality, tag + " texture quality");
        assertEq(1, s.ue3ViewDistance, tag + " view distance");
        assertEq(4, s.ue3MaxAnisotropy, tag + " max anisotropy");
        assertEq(2, s.ue3ShadowCascades, tag + " shadow cascades");
        assertEq(1024, s.ue3MaxShadowResolution, tag + " max shadow resolution");
        assertEq(100, s.ue3ShadowDistanceMultiplier, tag + " shadow distance multiplier");
        assertEq(1, s.ue3NumberOfDecals, tag + " number of decals");
        assertEq(80, s.ue3DecalCullDistanceScale, tag + " decal cull scale");
        assertEq(0, s.ue3SkeletalMeshLodBias, tag + " skeletal mesh lod bias");
    }

    private static void assertUe3CompatibilityProfile(ConfigStore s, String tag) {
        assertEq(0, s.ue3DrawDistanceScale, tag + " draw distance sentinel");
        assertEq(-1, s.ue3DetailMode, tag + " detail mode sentinel");
        assertEq(-1, s.ue3DynamicShadows, tag + " dynamic shadows sentinel");
        assertEq(-1, s.ue3ParticleLodBias, tag + " particle lod sentinel");
        assertEq(-1, s.ue3PostProcessing, tag + " legacy post processing");
        assertEq(0, s.ue3MotionBlur, tag + " motion blur");
        assertEq(1, s.ue3DepthOfField, tag + " depth of field");
        assertEq(1, s.ue3AmbientOcclusion, tag + " ambient occlusion");
        assertEq(1, s.ue3Bloom, tag + " bloom");
        assertEq(1, s.ue3AllowLightShafts, tag + " light shafts");
        assertEq(1, s.ue3Distortion, tag + " distortion");
        assertEq(0, s.ue3FogVolumes, tag + " fog volumes");
        assertEq(1, s.ue3FilteredDistortion, tag + " filtered distortion");
        assertEq(1, s.ue3LensFlares, tag + " lens flares");
        assertEq(1, s.ue3AllowRadialBlur, tag + " radial blur");
        assertEq(1, s.ue3AllowSubsurfaceScattering, tag + " sss");
        assertEq(1, s.ue3DynamicLights, tag + " dynamic lights");
        assertEq(1, s.ue3LightEnvironmentShadows, tag + " light env shadows");
        assertEq(1, s.ue3ShSecondaryLighting, tag + " sh secondary lighting");
        assertEq(1, s.ue3StaticDecals, tag + " static decals");
        assertEq(1, s.ue3DynamicDecals, tag + " dynamic decals");
        assertEq(1, s.ue3UnbatchedDecals, tag + " unbatched decals");
        assertEq(1, s.ue3ForegroundShadowsOnWorld, tag + " foreground shadows");
        assertEq(1, s.ue3HardwareShadowFiltering, tag + " hardware shadow filtering");
        assertEq(1, s.ue3WholeSceneDominantShadows, tag + " whole scene shadows");
        assertEq(0, s.ue3HighPrecisionGBuffers, tag + " high precision gbuffers");
        assertEq(2, s.ue3TextureQuality, tag + " texture quality");
        assertEq(2, s.ue3ViewDistance, tag + " view distance");
        assertEq(8, s.ue3MaxAnisotropy, tag + " max anisotropy");
        assertEq(3, s.ue3ShadowCascades, tag + " shadow cascades");
        assertEq(1024, s.ue3MaxShadowResolution, tag + " max shadow resolution");
        assertEq(100, s.ue3ShadowDistanceMultiplier, tag + " shadow distance multiplier");
        assertEq(1, s.ue3NumberOfDecals, tag + " number of decals");
        assertEq(100, s.ue3DecalCullDistanceScale, tag + " decal cull scale");
        assertEq(0, s.ue3SkeletalMeshLodBias, tag + " skeletal mesh lod bias");
    }

    private static void assertUe3PerformanceProfile(ConfigStore s, String tag) {
        assertEq(50, s.ue3DrawDistanceScale, tag + " draw distance");
        assertEq(0, s.ue3DetailMode, tag + " detail mode");
        assertEq(0, s.ue3DynamicShadows, tag + " dynamic shadows");
        assertEq(2, s.ue3ParticleLodBias, tag + " particle lod");
        assertEq(-1, s.ue3PostProcessing, tag + " legacy post processing");
        assertEq(0, s.ue3MotionBlur, tag + " motion blur");
        assertEq(0, s.ue3DepthOfField, tag + " depth of field");
        assertEq(0, s.ue3AmbientOcclusion, tag + " ambient occlusion");
        assertEq(0, s.ue3Bloom, tag + " bloom");
        assertEq(0, s.ue3AllowLightShafts, tag + " light shafts");
        assertEq(0, s.ue3Distortion, tag + " distortion");
        assertEq(0, s.ue3FogVolumes, tag + " fog volumes");
        assertEq(0, s.ue3FilteredDistortion, tag + " filtered distortion");
        assertEq(0, s.ue3LensFlares, tag + " lens flares");
        assertEq(0, s.ue3AllowRadialBlur, tag + " radial blur");
        assertEq(0, s.ue3AllowSubsurfaceScattering, tag + " sss");
        assertEq(0, s.ue3DynamicLights, tag + " dynamic lights");
        assertEq(0, s.ue3LightEnvironmentShadows, tag + " light env shadows");
        assertEq(0, s.ue3ShSecondaryLighting, tag + " sh secondary lighting");
        assertEq(0, s.ue3StaticDecals, tag + " static decals");
        assertEq(0, s.ue3DynamicDecals, tag + " dynamic decals");
        assertEq(0, s.ue3UnbatchedDecals, tag + " unbatched decals");
        assertEq(0, s.ue3ForegroundShadowsOnWorld, tag + " foreground shadows");
        assertEq(0, s.ue3HardwareShadowFiltering, tag + " hardware shadow filtering");
        assertEq(0, s.ue3WholeSceneDominantShadows, tag + " whole scene shadows");
        assertEq(0, s.ue3HighPrecisionGBuffers, tag + " high precision gbuffers");
        assertEq(0, s.ue3TextureQuality, tag + " texture quality");
        assertEq(0, s.ue3ViewDistance, tag + " view distance");
        assertEq(1, s.ue3MaxAnisotropy, tag + " max anisotropy");
        assertEq(1, s.ue3ShadowCascades, tag + " shadow cascades");
        assertEq(512, s.ue3MaxShadowResolution, tag + " max shadow resolution");
        assertEq(50, s.ue3ShadowDistanceMultiplier, tag + " shadow distance multiplier");
        assertEq(0, s.ue3NumberOfDecals, tag + " number of decals");
        assertEq(20, s.ue3DecalCullDistanceScale, tag + " decal cull scale");
        assertEq(2, s.ue3SkeletalMeshLodBias, tag + " skeletal mesh lod bias");
    }

    private static void testUe3PerEffectKeysResetAndRoundTrip(File tmpRoot) throws Exception {
        ConfigStore extendedDefaults = new ConfigStore();
        assertUe3BalancedProfile(extendedDefaults, "field defaults");
        extendedDefaults.applyPreset("balanced");
        assertUe3BalancedProfile(extendedDefaults, "balanced");
        // Compatibility must also clear the legacy aggregate fallback, even
        // when the loaded config had it set.
        extendedDefaults.ue3PostProcessing = 0;
        extendedDefaults.applyPreset("compatibility");
        assertUe3CompatibilityProfile(extendedDefaults, "compatibility");
        extendedDefaults.applyPreset("performance");
        assertUe3PerformanceProfile(extendedDefaults, "performance");

        File home = new File(tmpRoot, "ue3-extended");
        ConfigStore s = new ConfigStore();
        s.ue3DrawDistanceScale = 65;
        s.ue3DetailMode = 2;
        s.ue3DynamicShadows = 1;
        s.ue3PostProcessing = -1;
        s.ue3ParticleLodBias = 2;
        s.ue3MotionBlur = 0;
        s.ue3DepthOfField = 1;
        s.ue3AmbientOcclusion = 0;
        s.ue3Bloom = 1;
        s.ue3AllowLightShafts = 0;
        s.ue3Distortion = 1;
        s.ue3FogVolumes = 0;
        s.ue3FilteredDistortion = 1;
        s.ue3LensFlares = 0;
        s.ue3AllowRadialBlur = 1;
        s.ue3AllowSubsurfaceScattering = 0;
        s.ue3DynamicLights = 1;
        s.ue3LightEnvironmentShadows = 0;
        s.ue3ShSecondaryLighting = 1;
        s.ue3StaticDecals = 1;
        s.ue3DynamicDecals = 0;
        s.ue3UnbatchedDecals = 1;
        s.ue3ForegroundShadowsOnWorld = 0;
        s.ue3HardwareShadowFiltering = 1;
        s.ue3WholeSceneDominantShadows = 0;
        s.ue3HighPrecisionGBuffers = 1;
        s.ue3TextureQuality = 2;
        s.ue3ViewDistance = 3;
        s.ue3MaxAnisotropy = 16;
        s.ue3ShadowCascades = 4;
        s.ue3MaxShadowResolution = 2048;
        s.ue3ShadowDistanceMultiplier = 150;
        s.ue3NumberOfDecals = 2;
        s.ue3DecalCullDistanceScale = 80;
        s.ue3SkeletalMeshLodBias = -2;
        s.save(home);

        String content = Files.readString(new File(home, ConfigStore.FILE_NAME).toPath(),
                StandardCharsets.UTF_8);
        assertTrue(content.contains(ConfigStore.KEY_UE3_MOTION_BLUR + " = 0"),
                "motion blur saved");
        assertTrue(content.contains(ConfigStore.KEY_UE3_SKELETAL_MESH_LOD_BIAS + " = -2"),
                "skeletal lod bias saved");
        assertTrue(content.contains(ConfigStore.KEY_UE3_SHADOW_DISTANCE_MULTIPLIER + " = 150"),
                "shadow distance multiplier saved");
        assertTrue(content.contains(ConfigStore.KEY_UE3_DECAL_CULL_DISTANCE_SCALE + " = 80"),
                "decal cull scale saved");

        ConfigStore r = ConfigStore.load(home);
        assertEq(65, r.ue3DrawDistanceScale, "reloaded draw distance");
        assertEq(2, r.ue3DetailMode, "reloaded detail mode");
        assertEq(1, r.ue3DynamicShadows, "reloaded dynamic shadows");
        assertEq(-1, r.ue3PostProcessing, "reloaded legacy post processing");
        assertEq(2, r.ue3ParticleLodBias, "reloaded particle lod");
        assertEq(0, r.ue3MotionBlur, "reloaded motion blur");
        assertEq(1, r.ue3DepthOfField, "reloaded dof");
        assertEq(0, r.ue3AmbientOcclusion, "reloaded ao");
        assertEq(1, r.ue3Bloom, "reloaded bloom");
        assertEq(0, r.ue3AllowLightShafts, "reloaded light shafts");
        assertEq(1, r.ue3Distortion, "reloaded distortion");
        assertEq(0, r.ue3FogVolumes, "reloaded fog volumes");
        assertEq(1, r.ue3FilteredDistortion, "reloaded filtered distortion");
        assertEq(0, r.ue3LensFlares, "reloaded lens flares");
        assertEq(1, r.ue3AllowRadialBlur, "reloaded radial blur");
        assertEq(0, r.ue3AllowSubsurfaceScattering, "reloaded sss");
        assertEq(1, r.ue3DynamicLights, "reloaded dynamic lights");
        assertEq(0, r.ue3LightEnvironmentShadows, "reloaded light env shadows");
        assertEq(1, r.ue3ShSecondaryLighting, "reloaded sh secondary lighting");
        assertEq(1, r.ue3StaticDecals, "reloaded static decals");
        assertEq(0, r.ue3DynamicDecals, "reloaded dynamic decals");
        assertEq(1, r.ue3UnbatchedDecals, "reloaded unbatched decals");
        assertEq(0, r.ue3ForegroundShadowsOnWorld, "reloaded foreground shadows");
        assertEq(1, r.ue3HardwareShadowFiltering, "reloaded hardware shadow filtering");
        assertEq(0, r.ue3WholeSceneDominantShadows, "reloaded whole scene shadows");
        assertEq(1, r.ue3HighPrecisionGBuffers, "reloaded high precision gbuffers");
        assertEq(2, r.ue3TextureQuality, "reloaded texture quality");
        assertEq(3, r.ue3ViewDistance, "reloaded view distance");
        assertEq(16, r.ue3MaxAnisotropy, "reloaded max anisotropy");
        assertEq(4, r.ue3ShadowCascades, "reloaded shadow cascades");
        assertEq(2048, r.ue3MaxShadowResolution, "reloaded max shadow resolution");
        assertEq(150, r.ue3ShadowDistanceMultiplier, "reloaded shadow distance multiplier");
        assertEq(2, r.ue3NumberOfDecals, "reloaded number of decals");
        assertEq(80, r.ue3DecalCullDistanceScale, "reloaded decal cull scale");
        assertEq(-2, r.ue3SkeletalMeshLodBias, "reloaded skeletal mesh lod bias");

        r.resetUe3Defaults();
        assertEq(0, r.ue3DrawDistanceScale, "reset draw distance sentinel");
        assertEq(-1, r.ue3DetailMode, "reset detail mode sentinel");
        assertEq(-1, r.ue3DynamicShadows, "reset dynamic shadows sentinel");
        assertEq(-1, r.ue3ParticleLodBias, "reset particle lod sentinel");
        assertUe3ExtendedDefaults(r, "reset");
        r.save(home);
        ConfigStore rr = ConfigStore.load(home);
        assertUe3ExtendedDefaults(rr, "reloaded reset");
        assertEq(0, rr.ue3DrawDistanceScale, "reloaded reset draw distance");
        assertEq(-1, rr.ue3DetailMode, "reloaded reset detail mode");

        // Legacy aggregate key still parses for old TOMLs.
        Files.writeString(new File(home, ConfigStore.FILE_NAME).toPath(),
                "bl_ue3_post_processing = 0\n", StandardCharsets.UTF_8);
        ConfigStore legacy = ConfigStore.load(home);
        assertEq(0, legacy.ue3PostProcessing, "legacy aggregate key parsed");
    }

    private static void testSaveCreatesHomeDir(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "nested/new-home");
        ConfigStore s = new ConfigStore();
        s.applyPreset("compatibility");
        s.save(home);

        File toml = new File(home, ConfigStore.FILE_NAME);
        assertTrue(toml.isFile(), "toml created");
        ConfigStore reloaded = ConfigStore.load(home);
        assertEq("full", reloaded.readbackResolve, "reloaded compat readback");
        assertEq(0, reloaded.pipelineThreads, "reloaded compat threads");
        assertEq(false, reloaded.introSkip, "reloaded default introSkip");
        assertEq(false, reloaded.newGameIntroSkip, "reloaded default newGameIntroSkip");
    }

    private static void testSavePreservesCommentsCustomKeysAndDeduplicates(File tmpRoot)
            throws Exception {
        File home = new File(tmpRoot, "preserve");
        home.mkdirs();
        File toml = new File(home, ConfigStore.FILE_NAME);
        Files.writeString(toml.toPath(),
                "# Header comment\n"
                + "[section]\n"
                + "custom_flag = true\n"
                + "readback_resolve = \"full\"\n"
                + "readback_resolve = \"fast\"\n",
                StandardCharsets.UTF_8);

        ConfigStore s = ConfigStore.load(home);
        s.readbackResolve = "none";
        s.save(home);

        String content = Files.readString(toml.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("# Header comment"), "comment preserved");
        assertTrue(content.contains("[section]"), "section preserved");
        assertTrue(content.contains("custom_flag = true"), "custom key preserved");

        int first = content.indexOf("readback_resolve = \"none\"");
        int second = content.indexOf("readback_resolve =", first + 1);
        assertTrue(first >= 0, "updated key present");
        assertEq(-1, second, "duplicate key removed");
    }

    private static void testSaveOverwritesReadOnlyToml(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "readonly");
        home.mkdirs();
        File toml = new File(home, ConfigStore.FILE_NAME);
        Files.writeString(toml.toPath(), "readback_resolve = \"fast\"\n", StandardCharsets.UTF_8);
        toml.setWritable(false);

        ConfigStore s = ConfigStore.load(home);
        s.readbackResolve = "none";
        s.save(home);

        ConfigStore reloaded = ConfigStore.load(home);
        assertEq("none", reloaded.readbackResolve, "overwrote read-only toml");
    }

    private static void testSaveLeavesNoTempOrBackupOnSuccess(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "clean");
        ConfigStore s = new ConfigStore();
        s.save(home);
        assertTrue(new File(home, ConfigStore.FILE_NAME).isFile(), "toml exists");
        assertTrue(!new File(home, ConfigStore.FILE_NAME + ".tmp").exists(), "no .tmp left");
        assertTrue(!new File(home, ConfigStore.FILE_NAME + ".bak").exists(), "no .bak left");
    }

    private static void testReplaceFileFallbackSucceedsWithoutArtifacts(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "fallback-ok");
        home.mkdirs();
        File target = new File(home, ConfigStore.FILE_NAME);
        File tmp = new File(home, ConfigStore.FILE_NAME + ".tmp");
        Files.writeString(target.toPath(), "old\n", StandardCharsets.UTF_8);
        Files.writeString(tmp.toPath(), "new\n", StandardCharsets.UTF_8);

        // Simulate a filesystem where renameTo fails if destination exists.
        ConfigStore.replaceFile(tmp, target, (from, to) -> !to.exists() && from.renameTo(to));

        assertEq("new\n", Files.readString(target.toPath(), StandardCharsets.UTF_8), "new content installed");
        assertTrue(!tmp.exists(), "no .tmp left");
        assertTrue(!new File(home, ConfigStore.FILE_NAME + ".bak").exists(), "no .bak left");
    }

    private static void testReplaceFileRestoresOriginalOnFallbackFailure(File tmpRoot) throws Exception {
        File home = new File(tmpRoot, "fallback-fail");
        home.mkdirs();
        File target = new File(home, ConfigStore.FILE_NAME);
        File tmp = new File(home, ConfigStore.FILE_NAME + ".tmp");
        Files.writeString(target.toPath(), "original\n", StandardCharsets.UTF_8);
        Files.writeString(tmp.toPath(), "new\n", StandardCharsets.UTF_8);

        boolean threw = false;
        try {
            // Deny any rename from tmp, while allowing target <-> backup renames.
            ConfigStore.replaceFile(tmp, target, (from, to) -> !from.equals(tmp) && from.renameTo(to));
        } catch (java.io.IOException expected) {
            threw = true;
        }
        assertTrue(threw, "replaceFile must throw on failure");
        assertTrue(target.isFile(), "original file must be restored on failure");
        assertEq("original\n", Files.readString(target.toPath(), StandardCharsets.UTF_8),
                "original content preserved on failure");
        assertTrue(!tmp.exists(), "no .tmp left after failure");
        assertTrue(!new File(home, ConfigStore.FILE_NAME + ".bak").exists(), "no .bak left after failure");
    }

    private static void assertEq(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + ": expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Expected true: " + msg);
        }
    }

    private static void deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) {
                    deleteRecursive(c);
                }
            }
        }
        f.delete();
    }
}
