// borderlands - rex-free override planning for UE3 GSystemSettings.
//
// Extracted so the (address, value) decisions can be tested offline
// (tests/tier_a_tests.cpp) without the SDK or guest memory. The hook in
// ue3_system_settings.cpp owns the guest reads/writes and passes the CVAR
// values in explicitly.
//
// Containing global: FSystemSettings sits at 0x83A1F130u, four bytes into
// the global whose base (the `this` passed to FSystemSettings::
// ApplyNewSettings, sub_824ED050) is 0x83A1F12Cu. All offsets below are from
// 0x83A1F130u and all fields are 4-byte big-endian guest values; float
// fields travel as their IEEE-754 bits in a u32 so the caller can hand them
// straight to WriteGuestU32 (which byte-swaps to big-endian).
//
// Guest layout verification (default.xex SHA-256 0C30B8D4..., 2026-12-15):
// sub_824E9150 builds the FSystemSettings config-name -> field-pointer tables
// (47 Switches, 23 IntValues, 34 FloatValues) with field pointers computed as
// THIS + offset where THIS is 0x83A1F130 (kSettingsAddress). The mappings
// below are copied from that guest table (and match the pre-existing 12
// fields):
//   Bools: StaticDecals 0x14, DynamicDecals 0x18, UnbatchedDecals 0x1C,
//   DynamicLights 0x24, SHSecondaryLighting 0x2C, MotionBlur 0x34,
//   DepthOfField 0x3C, AmbientOcclusion 0x40, Bloom 0x44,
//   bAllowLightShafts 0x48, Distortion 0x4C, FilteredDistortion 0x50,
//   LensFlares 0x5C, FogVolumes 0x60, AllowRadialBlur 0x7C,
//   AllowSubsurfaceScattering 0x80, HighPrecisionGBuffers 0x8C,
//   DynamicShadows 0x3B0, LightEnvironmentShadows 0x3B4,
//   bAllowHardwareShadowFiltering 0x3D8,
//   bEnableForegroundShadowsOnWorld 0x3DC,
//   bAllowWholeSceneDominantShadows 0x3E4.
//   Stops: DecalCullDistanceScale 0x20 (float), SkeletalMeshLODBias 0x6C
//   (int), ParticleLODBias 0x70 (int), ViewDistance 0xA0 (int),
//   NumberOfDecals 0xB8 (int), MaxAnisotropy 0x370 (int), TextureQuality
//   0x37C (int), MaxShadowResolution 0x3C4 (int), ShadowDistanceMultiplier
//   0x42C (float), ShadowCascades 0x430 (int), MaxDrawDistanceScale 0x04
//   (float), FoliageDrawRadiusMultiplier 0x378 (float), DetailMode 0x00
//   (int), ScreenPercentage 0x384 (float). UseVsync 0x380 is also verified
//   but intentionally not exposed.
//   Rejected/unverified (not present in the guest FSystemSettings table):
//   AllowImageReflections, bEnableVSMShadows, FXAA (FXAA strings in the image
//   are unrelated to this struct). DirectionalLightmaps (0x30) is present in
//   the guest table but is also rejected for runtime override: setting it Off
//   makes Menumap material shader lookup fail ("Couldn't find Shader
//   TBasePassVertexShaderFSimpleLightMapTexturePolicyFNoDensityPolicy ...")
//   and crashes in sub_824BF2F8 on device (2026-12-15).
//   Shadow-filter/cascade internals (ResX/ResY, ShadowFilterQualityBias,
//   MinShadowResolution, MinPreShadowResolution, Min/MaxWholeScene...,
//   ShadowFadeResolution, etc.) are verified in the same table but not exposed
//   in this pass.
#pragma once

#include <algorithm>
#include <array>
#include <bit>
#include <cstddef>
#include <cstdint>
#include <optional>

namespace borderlands::ue3_system_settings {

// Global base passed in r3 to sub_824ED050 (FSystemSettings::ApplyNewSettings).
inline constexpr uint32_t kGlobalBase = 0x83A1F12Cu;
inline constexpr uint32_t kApplyNewSettingsAddress = 0x824ED050u;

// FSystemSettings fields (offsets from kSettingsAddress).
inline constexpr uint32_t kSettingsAddress = 0x83A1F130u;
inline constexpr uint32_t kDetailModeOffset = 0x000u;
inline constexpr uint32_t kMaxDrawDistanceScaleOffset = 0x004u;
inline constexpr uint32_t kMotionBlurOffset = 52u;          // 0x34
inline constexpr uint32_t kDepthOfFieldOffset = 60u;        // 0x3C
inline constexpr uint32_t kAmbientOcclusionOffset = 64u;    // 0x40
inline constexpr uint32_t kBloomOffset = 68u;               // 0x44
inline constexpr uint32_t kAllowLightShaftsOffset = 72u;    // bAllowLightShafts, 0x48
inline constexpr uint32_t kDistortionOffset = 76u;          // 0x4C
inline constexpr uint32_t kFogVolumesOffset = 96u;          // 0x60
inline constexpr uint32_t kParticleLodBiasOffset = 112u;    // 0x70
inline constexpr uint32_t kFoliageDrawRadiusMultiplierOffset = 0x378u;
inline constexpr uint32_t kDynamicShadowsOffset = 0x3B0u;
// Guest-verified candidate offsets (see layout note above).
inline constexpr uint32_t kStaticDecalsOffset = 0x14u;
inline constexpr uint32_t kDynamicDecalsOffset = 0x18u;
inline constexpr uint32_t kUnbatchedDecalsOffset = 0x1Cu;
inline constexpr uint32_t kDecalCullDistanceScaleOffset = 0x20u;
inline constexpr uint32_t kDynamicLightsOffset = 0x24u;
inline constexpr uint32_t kShSecondaryLightingOffset = 0x2Cu;
inline constexpr uint32_t kFilteredDistortionOffset = 0x50u;
inline constexpr uint32_t kLensFlaresOffset = 0x5Cu;
inline constexpr uint32_t kSkeletalMeshLodBiasOffset = 0x6Cu;
inline constexpr uint32_t kAllowRadialBlurOffset = 0x7Cu;
inline constexpr uint32_t kAllowSubsurfaceScatteringOffset = 0x80u;
inline constexpr uint32_t kHighPrecisionGBuffersOffset = 0x8Cu;
inline constexpr uint32_t kViewDistanceOffset = 0xA0u;
inline constexpr uint32_t kNumberOfDecalsOffset = 0xB8u;
inline constexpr uint32_t kMaxAnisotropyOffset = 0x370u;
inline constexpr uint32_t kTextureQualityOffset = 0x37Cu;
inline constexpr uint32_t kMaxShadowResolutionOffset = 0x3C4u;
inline constexpr uint32_t kHardwareShadowFilteringOffset = 0x3D8u;
inline constexpr uint32_t kForegroundShadowsOnWorldOffset = 0x3DCu;
inline constexpr uint32_t kWholeSceneDominantShadowsOffset = 0x3E4u;
inline constexpr uint32_t kShadowDistanceMultiplierOffset = 0x42Cu;
inline constexpr uint32_t kShadowCascadesOffset = 0x430u;
inline constexpr uint32_t kLightEnvironmentShadowsOffset = 0x3B4u;

inline constexpr uint32_t kDetailModeAddress = kSettingsAddress + kDetailModeOffset;
inline constexpr uint32_t kMaxDrawDistanceScaleAddress =
    kSettingsAddress + kMaxDrawDistanceScaleOffset;
inline constexpr uint32_t kMotionBlurAddress = kSettingsAddress + kMotionBlurOffset;
inline constexpr uint32_t kDepthOfFieldAddress = kSettingsAddress + kDepthOfFieldOffset;
inline constexpr uint32_t kAmbientOcclusionAddress =
    kSettingsAddress + kAmbientOcclusionOffset;
inline constexpr uint32_t kBloomAddress = kSettingsAddress + kBloomOffset;
inline constexpr uint32_t kAllowLightShaftsAddress =
    kSettingsAddress + kAllowLightShaftsOffset;
inline constexpr uint32_t kDistortionAddress = kSettingsAddress + kDistortionOffset;
inline constexpr uint32_t kFogVolumesAddress = kSettingsAddress + kFogVolumesOffset;
inline constexpr uint32_t kParticleLodBiasAddress =
    kSettingsAddress + kParticleLodBiasOffset;
inline constexpr uint32_t kFoliageDrawRadiusMultiplierAddress =
    kSettingsAddress + kFoliageDrawRadiusMultiplierOffset;
inline constexpr uint32_t kDynamicShadowsAddress =
    kSettingsAddress + kDynamicShadowsOffset;
inline constexpr uint32_t kStaticDecalsAddress = kSettingsAddress + kStaticDecalsOffset;
inline constexpr uint32_t kDynamicDecalsAddress = kSettingsAddress + kDynamicDecalsOffset;
inline constexpr uint32_t kUnbatchedDecalsAddress =
    kSettingsAddress + kUnbatchedDecalsOffset;
inline constexpr uint32_t kDecalCullDistanceScaleAddress =
    kSettingsAddress + kDecalCullDistanceScaleOffset;
inline constexpr uint32_t kDynamicLightsAddress = kSettingsAddress + kDynamicLightsOffset;
inline constexpr uint32_t kShSecondaryLightingAddress =
    kSettingsAddress + kShSecondaryLightingOffset;
inline constexpr uint32_t kFilteredDistortionAddress =
    kSettingsAddress + kFilteredDistortionOffset;
inline constexpr uint32_t kLensFlaresAddress = kSettingsAddress + kLensFlaresOffset;
inline constexpr uint32_t kSkeletalMeshLodBiasAddress =
    kSettingsAddress + kSkeletalMeshLodBiasOffset;
inline constexpr uint32_t kAllowRadialBlurAddress =
    kSettingsAddress + kAllowRadialBlurOffset;
inline constexpr uint32_t kAllowSubsurfaceScatteringAddress =
    kSettingsAddress + kAllowSubsurfaceScatteringOffset;
inline constexpr uint32_t kHighPrecisionGBuffersAddress =
    kSettingsAddress + kHighPrecisionGBuffersOffset;
inline constexpr uint32_t kViewDistanceAddress = kSettingsAddress + kViewDistanceOffset;
inline constexpr uint32_t kNumberOfDecalsAddress = kSettingsAddress + kNumberOfDecalsOffset;
inline constexpr uint32_t kMaxAnisotropyAddress = kSettingsAddress + kMaxAnisotropyOffset;
inline constexpr uint32_t kTextureQualityAddress = kSettingsAddress + kTextureQualityOffset;
inline constexpr uint32_t kMaxShadowResolutionAddress =
    kSettingsAddress + kMaxShadowResolutionOffset;
inline constexpr uint32_t kHardwareShadowFilteringAddress =
    kSettingsAddress + kHardwareShadowFilteringOffset;
inline constexpr uint32_t kForegroundShadowsOnWorldAddress =
    kSettingsAddress + kForegroundShadowsOnWorldOffset;
inline constexpr uint32_t kWholeSceneDominantShadowsAddress =
    kSettingsAddress + kWholeSceneDominantShadowsOffset;
inline constexpr uint32_t kShadowDistanceMultiplierAddress =
    kSettingsAddress + kShadowDistanceMultiplierOffset;
inline constexpr uint32_t kShadowCascadesAddress = kSettingsAddress + kShadowCascadesOffset;
inline constexpr uint32_t kLightEnvironmentShadowsAddress =
    kSettingsAddress + kLightEnvironmentShadowsOffset;

// Default-preserving sentinels: while a CVAR holds its sentinel the game
// default is untouched, so stock visuals are preserved unless the user
// explicitly chooses an override (TOML or the Android Config Overlay).
inline constexpr int32_t kDefaultDrawDistancePercent = 0;
inline constexpr int32_t kDefaultDetailMode = -1;
inline constexpr int32_t kDefaultDynamicShadows = -1;
// Legacy aggregate post-processing sentinel/fallback; per-effect sentinels use
// the same -1 default so untouched fields keep the game default.
inline constexpr int32_t kDefaultPostProcessing = -1;
inline constexpr int32_t kDefaultPostEffect = -1;
inline constexpr int32_t kDefaultParticleLodBias = -1;
inline constexpr int32_t kDefaultUe3Stop = -1;
inline constexpr int32_t kDefaultUe3Percent = 0;
// SkeletalMeshLODBias accepts -2..2, so its default sentinel cannot be -1.
inline constexpr int32_t kDefaultSkeletalMeshLodBias = -99;

// Draw-distance percent bounds applied to any non-sentinel value.
inline constexpr int32_t kMinDrawDistancePercent = 25;
inline constexpr int32_t kMaxDrawDistancePercent = 150;

// UE3 DetailMode values: 0=Low, 1=Medium, 2=High, 3=Ultra. The Config
// Overlay only exposes up to High; 3 stays accepted for hand-edited TOML.
inline constexpr int32_t kMinDetailMode = 0;
inline constexpr int32_t kMaxDetailMode = 3;

// ParticleLODBias values: 0=High, 1=Medium, 2=Low.
inline constexpr int32_t kMinParticleLodBias = 0;
inline constexpr int32_t kMaxParticleLodBias = 2;

// Verified stop ranges.
inline constexpr int32_t kMinTextureQuality = 0;
inline constexpr int32_t kMaxTextureQuality = 2;
inline constexpr int32_t kMinViewDistance = 0;
inline constexpr int32_t kMaxViewDistance = 3;
inline constexpr int32_t kMinMaxAnisotropy = 1;
inline constexpr int32_t kMaxMaxAnisotropy = 16;
inline constexpr int32_t kMinShadowCascades = 1;
inline constexpr int32_t kMaxShadowCascades = 4;
inline constexpr int32_t kMinMaxShadowResolution = 128;
inline constexpr int32_t kMaxMaxShadowResolution = 4096;
inline constexpr int32_t kMinShadowDistanceMultiplierPercent = 10;
inline constexpr int32_t kMaxShadowDistanceMultiplierPercent = 400;
inline constexpr int32_t kMinNumberOfDecals = 0;
inline constexpr int32_t kMaxNumberOfDecals = 2;
inline constexpr int32_t kMinDecalCullDistanceScalePercent = 1;
inline constexpr int32_t kMaxDecalCullDistanceScalePercent = 400;
inline constexpr int32_t kMinSkeletalMeshLodBias = -2;
inline constexpr int32_t kMaxSkeletalMeshLodBias = 2;

inline int32_t ClampDrawDistancePercent(int32_t percent) {
  return std::clamp(percent, kMinDrawDistancePercent, kMaxDrawDistancePercent);
}

inline uint32_t FloatBits(float value) { return std::bit_cast<uint32_t>(value); }

// One planned big-endian guest write: `value` is the host-order u32 to hand
// to WriteGuestU32 (float fields carry their IEEE-754 bits).
struct GuestWrite {
  uint32_t address = 0;
  uint32_t value = 0;
};

// Fixed-capacity plan (detail + draw distance + foliage + 7 legacy
// post-processing fields + 7 per-effect post fields + 14 verified bools +
// 9 stops = 39 max), so the hook needs no allocation and the tests can
// index/iterate it directly.
struct OverridePlan {
  std::array<GuestWrite, 40> writes{};
  std::size_t size = 0;

  [[nodiscard]] bool empty() const { return size == 0; }
  const GuestWrite* begin() const { return writes.data(); }
  const GuestWrite* end() const { return writes.data() + size; }
  const GuestWrite& operator[](std::size_t index) const { return writes[index]; }
};

struct SettingsValues {
  int32_t draw_distance_percent = kDefaultDrawDistancePercent;
  int32_t detail_mode = kDefaultDetailMode;
  int32_t dynamic_shadows = kDefaultDynamicShadows;
  // Scale FoliageDrawRadiusMultiplier alongside MaxDrawDistanceScale so a
  // reduced draw distance does not leave foliage popping at the old radius.
  bool scale_foliage = true;
  // Legacy aggregate fallback applied to any post-effect field whose own
  // per-effect CVAR is still at its -1 sentinel. Per-effect values override it.
  int32_t post_processing = kDefaultPostProcessing;
  int32_t particle_lod_bias = kDefaultParticleLodBias;
  // Per-effect overrides (all -1 = game default; 0=Off, 1=On).
  int32_t motion_blur = kDefaultPostEffect;
  int32_t depth_of_field = kDefaultPostEffect;
  int32_t ambient_occlusion = kDefaultPostEffect;
  int32_t bloom = kDefaultPostEffect;
  int32_t allow_light_shafts = kDefaultPostEffect;
  int32_t distortion = kDefaultPostEffect;
  int32_t fog_volumes = kDefaultPostEffect;
  // Verified per-effect booleans (all -1 = game default; 0=Off, 1=On).
  int32_t filtered_distortion = kDefaultPostEffect;
  int32_t lens_flares = kDefaultPostEffect;
  int32_t allow_radial_blur = kDefaultPostEffect;
  int32_t allow_subsurface_scattering = kDefaultPostEffect;
  int32_t dynamic_lights = kDefaultPostEffect;
  int32_t light_environment_shadows = kDefaultPostEffect;
  int32_t sh_secondary_lighting = kDefaultPostEffect;
  int32_t static_decals = kDefaultPostEffect;
  int32_t dynamic_decals = kDefaultPostEffect;
  int32_t unbatched_decals = kDefaultPostEffect;
  int32_t foreground_shadows_on_world = kDefaultPostEffect;
  int32_t hardware_shadow_filtering = kDefaultPostEffect;
  int32_t whole_scene_dominant_shadows = kDefaultPostEffect;
  int32_t high_precision_gbuffers = kDefaultPostEffect;
  // Verified quality stops.
  int32_t texture_quality = kDefaultUe3Stop;
  int32_t view_distance = kDefaultUe3Stop;
  int32_t max_anisotropy = kDefaultUe3Stop;
  int32_t shadow_cascades = kDefaultUe3Stop;
  int32_t max_shadow_resolution = kDefaultUe3Stop;
  int32_t shadow_distance_multiplier_percent = kDefaultUe3Percent;
  int32_t number_of_decals = kDefaultUe3Stop;
  int32_t decal_cull_distance_scale_percent = kDefaultUe3Percent;
  int32_t skeletal_mesh_lod_bias = kDefaultSkeletalMeshLodBias;
};

// Computes the exact (address, u32 value) writes for the given CVAR values,
// in ascending-address order. All-default sentinels produce an empty plan.
//
// - draw_distance_percent: 0 = game default (no write); any other value is
//   clamped to 25..150 and written as percent/100 as a BE float to both
//   MaxDrawDistanceScale and (when scale_foliage) FoliageDrawRadiusMultiplier.
// - detail_mode: any negative (the -1 sentinel) = game default; otherwise
//   clamped to 0..3 (Low..Ultra).
// - dynamic_shadows: any negative (the -1 sentinel) = game default;
//   otherwise normalized to a UBOOL (nonzero -> 1).
// - post_processing: legacy aggregate fallback; any negative (the -1
//   sentinel) = game default, otherwise normalized to a UBOOL (0 -> 0,
//   nonzero -> 1) and applied to each of the 7 post-processing fields whose
//   per-effect CVAR is also at -1.
// - motion_blur, depth_of_field, ambient_occlusion, bloom,
//   allow_light_shafts, distortion, fog_volumes: per-effect overrides. Any
//   negative = use the legacy post_processing fallback (or game default when
//   that is -1 too); otherwise normalized to a UBOOL (0 -> 0, nonzero -> 1).
// - particle_lod_bias: any negative (the -1 sentinel) = game default;
//   otherwise clamped to 0..2 (0=High, 1=Medium, 2=Low).
// - Verified bools (filtered_distortion, lens_flares, allow_radial_blur,
//   allow_subsurface_scattering, dynamic_lights, light_environment_shadows,
//   sh_secondary_lighting, static_decals,
//   dynamic_decals, unbatched_decals, foreground_shadows_on_world,
//   hardware_shadow_filtering, whole_scene_dominant_shadows,
//   high_precision_gbuffers): any negative = game default; otherwise
//   normalized to a UBOOL (0 -> 0, nonzero -> 1).
// - Stops: texture_quality 0..2, view_distance 0..3, max_anisotropy 1..16,
//   shadow_cascades 1..4, max_shadow_resolution 128..4096,
//   number_of_decals 0..2 clamp when non-sentinel; shadow_distance_multiplier
//   percent (0 = default, else clamped 10..400 -> float /100) and
//   decal_cull_distance_scale percent (0 = default, else clamped 1..400 ->
//   float /100); skeletal_mesh_lod_bias -99 = default, else clamped -2..2.
inline OverridePlan PlanOverrides(const SettingsValues& values) {
  OverridePlan plan;
  const auto push = [&plan](uint32_t address, uint32_t value) {
    plan.writes[plan.size++] = GuestWrite{address, value};
  };
  const auto push_ubool = [&push](uint32_t address, int32_t value) {
    if (value >= 0) {
      push(address, value != 0 ? 1u : 0u);
    }
  };
  const auto push_clamped_int = [&push](uint32_t address, int32_t value, int32_t min,
                                         int32_t max) {
    if (value >= 0) {
      push(address, static_cast<uint32_t>(std::clamp(value, min, max)));
    }
  };
  const auto push_percent_float = [&push](uint32_t address, int32_t percent, int32_t min,
                                          int32_t max) {
    if (percent != 0) {
      const int32_t clamped = std::clamp(percent, min, max);
      push(address, FloatBits(static_cast<float>(clamped) / 100.0f));
    }
  };

  // Writes are emitted in ascending guest-address order.
  if (values.detail_mode >= 0) {
    const int32_t detail_mode =
        std::clamp(values.detail_mode, kMinDetailMode, kMaxDetailMode);
    push(kDetailModeAddress, static_cast<uint32_t>(detail_mode));
  }

  if (values.draw_distance_percent != kDefaultDrawDistancePercent) {
    const int32_t percent = ClampDrawDistancePercent(values.draw_distance_percent);
    const uint32_t bits = FloatBits(static_cast<float>(percent) / 100.0f);
    push(kMaxDrawDistanceScaleAddress, bits);
  }

  push_ubool(kStaticDecalsAddress, values.static_decals);
  push_ubool(kDynamicDecalsAddress, values.dynamic_decals);
  push_ubool(kUnbatchedDecalsAddress, values.unbatched_decals);
  push_percent_float(kDecalCullDistanceScaleAddress,
                     values.decal_cull_distance_scale_percent,
                     kMinDecalCullDistanceScalePercent,
                     kMaxDecalCullDistanceScalePercent);
  push_ubool(kDynamicLightsAddress, values.dynamic_lights);
  push_ubool(kShSecondaryLightingAddress, values.sh_secondary_lighting);

  const auto post_effect_value = [&values](int32_t per_effect) -> std::optional<uint32_t> {
    const int32_t chosen = per_effect >= 0 ? per_effect : values.post_processing;
    if (chosen < 0) {
      return std::nullopt;
    }
    return chosen != 0 ? 1u : 0u;
  };
  if (const auto value = post_effect_value(values.motion_blur)) {
    push(kMotionBlurAddress, *value);
  }
  if (const auto value = post_effect_value(values.depth_of_field)) {
    push(kDepthOfFieldAddress, *value);
  }
  if (const auto value = post_effect_value(values.ambient_occlusion)) {
    push(kAmbientOcclusionAddress, *value);
  }
  if (const auto value = post_effect_value(values.bloom)) {
    push(kBloomAddress, *value);
  }
  if (const auto value = post_effect_value(values.allow_light_shafts)) {
    push(kAllowLightShaftsAddress, *value);
  }
  if (const auto value = post_effect_value(values.distortion)) {
    push(kDistortionAddress, *value);
  }
  push_ubool(kFilteredDistortionAddress, values.filtered_distortion);
  push_ubool(kLensFlaresAddress, values.lens_flares);
  if (const auto value = post_effect_value(values.fog_volumes)) {
    push(kFogVolumesAddress, *value);
  }

  if (values.skeletal_mesh_lod_bias != kDefaultSkeletalMeshLodBias) {
    const int32_t bias = std::clamp(values.skeletal_mesh_lod_bias,
                                    kMinSkeletalMeshLodBias, kMaxSkeletalMeshLodBias);
    push(kSkeletalMeshLodBiasAddress, static_cast<uint32_t>(bias));
  }

  if (values.particle_lod_bias >= 0) {
    const int32_t bias =
        std::clamp(values.particle_lod_bias, kMinParticleLodBias, kMaxParticleLodBias);
    push(kParticleLodBiasAddress, static_cast<uint32_t>(bias));
  }

  push_ubool(kAllowRadialBlurAddress, values.allow_radial_blur);
  push_ubool(kAllowSubsurfaceScatteringAddress, values.allow_subsurface_scattering);
  push_ubool(kHighPrecisionGBuffersAddress, values.high_precision_gbuffers);
  push_clamped_int(kViewDistanceAddress, values.view_distance, kMinViewDistance,
                   kMaxViewDistance);
  push_clamped_int(kNumberOfDecalsAddress, values.number_of_decals, kMinNumberOfDecals,
                   kMaxNumberOfDecals);
  push_clamped_int(kMaxAnisotropyAddress, values.max_anisotropy, kMinMaxAnisotropy,
                   kMaxMaxAnisotropy);

  if (values.draw_distance_percent != kDefaultDrawDistancePercent && values.scale_foliage) {
    const int32_t percent = ClampDrawDistancePercent(values.draw_distance_percent);
    const uint32_t bits = FloatBits(static_cast<float>(percent) / 100.0f);
    push(kFoliageDrawRadiusMultiplierAddress, bits);
  }

  push_clamped_int(kTextureQualityAddress, values.texture_quality, kMinTextureQuality,
                   kMaxTextureQuality);
  push_ubool(kDynamicShadowsAddress, values.dynamic_shadows);
  push_ubool(kLightEnvironmentShadowsAddress, values.light_environment_shadows);
  push_clamped_int(kMaxShadowResolutionAddress, values.max_shadow_resolution,
                   kMinMaxShadowResolution, kMaxMaxShadowResolution);
  push_ubool(kHardwareShadowFilteringAddress, values.hardware_shadow_filtering);
  push_ubool(kForegroundShadowsOnWorldAddress, values.foreground_shadows_on_world);
  push_ubool(kWholeSceneDominantShadowsAddress, values.whole_scene_dominant_shadows);
  push_percent_float(kShadowDistanceMultiplierAddress,
                     values.shadow_distance_multiplier_percent,
                     kMinShadowDistanceMultiplierPercent,
                     kMaxShadowDistanceMultiplierPercent);
  push_clamped_int(kShadowCascadesAddress, values.shadow_cascades, kMinShadowCascades,
                   kMaxShadowCascades);

  return plan;
}

inline OverridePlan PlanOverrides(int32_t draw_distance_percent, int32_t detail_mode,
                                  int32_t dynamic_shadows, bool scale_foliage = true) {
  return PlanOverrides(SettingsValues{draw_distance_percent, detail_mode, dynamic_shadows,
                                      scale_foliage});
}

inline OverridePlan PlanOverrides(int32_t draw_distance_percent, int32_t detail_mode,
                                  int32_t dynamic_shadows, int32_t post_processing,
                                  int32_t particle_lod_bias, bool scale_foliage = true) {
  return PlanOverrides(SettingsValues{draw_distance_percent, detail_mode, dynamic_shadows,
                                      scale_foliage, post_processing, particle_lod_bias});
}

inline std::optional<GuestWrite> FindWrite(const OverridePlan& plan, uint32_t address) {
  for (const GuestWrite& write : plan) {
    if (write.address == address) {
      return write;
    }
  }
  return std::nullopt;
}

}  // namespace borderlands::ue3_system_settings
