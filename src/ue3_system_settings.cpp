// borderlands - default-preserving UE3 GSystemSettings overrides.
//
// Hooks FSystemSettings::ApplyNewSettings (sub_824ED050). When the caller
// passes the GSystemSettings global base in r3 (0x83A1F12C), any non-default
// bl_ue3_* CVAR override is written into the FSystemSettings struct at
// 0x83A1F130 before the original runs, so ApplyNewSettings snapshots and
// applies the overridden fields. With every CVAR at its sentinel the plan
// is empty and the guest struct is left exactly as the game set it up.
//
// The planning itself is the rex-free helper in ue3_system_settings_logic.h
// (covered by tests/tier_a_tests.cpp); this file only owns the guest writes.
#include <cstdint>

#include <rex/hook.h>
#include <rex/logging.h>
#include <rex/ppc/func.h>
#include <rex/types.h>

#include "borderlands_cvars.h"
#include "hook_utils.h"
#include "ue3_system_settings_logic.h"

// Original entry (always-original body; our REX_HOOK_RAW overrides the weak
// alias at link time).
REX_EXTERN(__imp__sub_824ED050);

REX_HOOK_RAW(sub_824ED050) {
  namespace ue3_settings = borderlands::ue3_system_settings;

  if (ctx.r3.u32 == ue3_settings::kGlobalBase) {
    ue3_settings::SettingsValues values;
    values.draw_distance_percent = REXCVAR_GET(bl_ue3_draw_distance_scale);
    values.detail_mode = REXCVAR_GET(bl_ue3_detail_mode);
    values.dynamic_shadows = REXCVAR_GET(bl_ue3_dynamic_shadows);
    values.scale_foliage = true;
    values.post_processing = REXCVAR_GET(bl_ue3_post_processing);
    values.particle_lod_bias = REXCVAR_GET(bl_ue3_particle_lod_bias);
    values.motion_blur = REXCVAR_GET(bl_ue3_motion_blur);
    values.depth_of_field = REXCVAR_GET(bl_ue3_depth_of_field);
    values.ambient_occlusion = REXCVAR_GET(bl_ue3_ambient_occlusion);
    values.bloom = REXCVAR_GET(bl_ue3_bloom);
    values.allow_light_shafts = REXCVAR_GET(bl_ue3_allow_light_shafts);
    values.distortion = REXCVAR_GET(bl_ue3_distortion);
    values.fog_volumes = REXCVAR_GET(bl_ue3_fog_volumes);
    values.filtered_distortion = REXCVAR_GET(bl_ue3_filtered_distortion);
    values.lens_flares = REXCVAR_GET(bl_ue3_lens_flares);
    values.allow_radial_blur = REXCVAR_GET(bl_ue3_allow_radial_blur);
    values.allow_subsurface_scattering =
        REXCVAR_GET(bl_ue3_allow_subsurface_scattering);
    values.dynamic_lights = REXCVAR_GET(bl_ue3_dynamic_lights);
    values.light_environment_shadows = REXCVAR_GET(bl_ue3_light_environment_shadows);
    values.sh_secondary_lighting = REXCVAR_GET(bl_ue3_sh_secondary_lighting);
    values.static_decals = REXCVAR_GET(bl_ue3_static_decals);
    values.dynamic_decals = REXCVAR_GET(bl_ue3_dynamic_decals);
    values.unbatched_decals = REXCVAR_GET(bl_ue3_unbatched_decals);
    values.foreground_shadows_on_world = REXCVAR_GET(bl_ue3_foreground_shadows_on_world);
    values.hardware_shadow_filtering = REXCVAR_GET(bl_ue3_hardware_shadow_filtering);
    values.whole_scene_dominant_shadows =
        REXCVAR_GET(bl_ue3_whole_scene_dominant_shadows);
    values.high_precision_gbuffers = REXCVAR_GET(bl_ue3_high_precision_gbuffers);
    values.texture_quality = REXCVAR_GET(bl_ue3_texture_quality);
    values.view_distance = REXCVAR_GET(bl_ue3_view_distance);
    values.max_anisotropy = REXCVAR_GET(bl_ue3_max_anisotropy);
    values.shadow_cascades = REXCVAR_GET(bl_ue3_shadow_cascades);
    values.max_shadow_resolution = REXCVAR_GET(bl_ue3_max_shadow_resolution);
    values.shadow_distance_multiplier_percent =
        REXCVAR_GET(bl_ue3_shadow_distance_multiplier);
    values.number_of_decals = REXCVAR_GET(bl_ue3_number_of_decals);
    values.decal_cull_distance_scale_percent =
        REXCVAR_GET(bl_ue3_decal_cull_distance_scale);
    values.skeletal_mesh_lod_bias = REXCVAR_GET(bl_ue3_skeletal_mesh_lod_bias);
    const ue3_settings::OverridePlan plan = ue3_settings::PlanOverrides(values);

    if (!plan.empty()) {
      uint32_t written = 0;
      for (const ue3_settings::GuestWrite& write : plan) {
        // WriteGuestU32 byte-swaps to big-endian guest order (float fields
        // arrive here as IEEE-754 bits) and refuses unmapped ranges.
        if (borderlands::hooks::WriteGuestU32(write.address, write.value)) {
          ++written;
        }
      }
      static borderlands::hooks::CappedLog log("ue3-system-settings");
      if (log()) {
        REXKRNL_INFO(
            "[borderlands][ue3-settings] sub_824ED050 overrides draw_distance_scale={} "
            "detail_mode={} dynamic_shadows={} post_processing={} particle_lod_bias={} "
            "motion_blur={} depth_of_field={} ambient_occlusion={} bloom={} "
            "allow_light_shafts={} distortion={} fog_volumes={} writes={}/{}",
            values.draw_distance_percent, values.detail_mode, values.dynamic_shadows,
            values.post_processing, values.particle_lod_bias, values.motion_blur,
            values.depth_of_field, values.ambient_occlusion, values.bloom,
            values.allow_light_shafts, values.distortion, values.fog_volumes, written,
            static_cast<uint32_t>(plan.size));
      }
    }
  }

  __imp__sub_824ED050(ctx, base);
}
