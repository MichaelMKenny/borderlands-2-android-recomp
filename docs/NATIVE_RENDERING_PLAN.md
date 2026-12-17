# Native Rendering Research Report — Borderlands 2 (Xbox 360 on ReXGlue/Android)

Research date: 2026-12-16 (citation/attribution corrections and NativeXRenderer-vs-ReXNative fit assessment 2026-12-17). No implementation changes accompany this document.

## Bottom line

Adding native rendering is feasible and has multiple proven precedents, but it is a new
renderer project rather than an extension of the existing Xenos path. The established
approach for Xbox 360 recompilations is to hook the game's statically linked XDK Direct3D
library, read the D3D device state, and render directly to real Vulkan/D3D12 render targets,
eliminating emulated EDRAM, ownership transfers, resolves-through-guest-memory, and
predicated tiling. Reference projects report 38-56% less GPU time (NativeXRenderer, POTCAWE,
measured on RTX 4070 Ti at the same resolution)
and roughly half the per-draw GPU cost versus the FSI/emulated path (squarehole360, Gears of
War 3). For BL2 the main unknown is its UE3/XDK D3D layer and device layout; the first
concrete step should be a mapping + trace/observer experiment, not a renderer rewrite.
Only two generic, reusable D3D-layer native renderer libraries were found (NativeXRenderer
and ReXNative); everything else is a game-specific D3D-layer fork or a PM4/Xenos-level
renderer (see section 10). Of the two, **NativeXRenderer is the better fit for BL2 Android**
(as the architecture/renderer model; neither is drop-in); ReXNative is useful only for its
automated XDK-profile mapping ideas because its renderer is Direct3D 12-only (section 9).

## 1. What "native rendering" means for this project

Current rendering path:

```text
recompiled PPC (libmain.so)
  -> Borderlands 2's statically linked Xbox 360 XDK Direct3D library (D3D9-style API)
  -> PM4 command ring
  -> librexgpu-xenos.so: ReXGlue/Xenia command processor, 10 MB EDRAM model,
     address/ownership transfers, resolves, shader translation to SPIR-V
  -> Vulkan presenter / Turnip -> Android swapchain
```

Evidence: `android/README.md:155`, `docs/ANDROID_PERFORMANCE_PLAN.md:193`,
`docs/ANDROID_PERFORMANCE_PLAN.md:199-207`, and the GPU plugin source under
`tools/rexglue-sdk-android/src/graphics/vulkan/`.

Three different things are sometimes called "native rendering":

| Level | What changes | Examples | Fit |
|---|---|---|---|
| Xenos backend replacement | Still executes guest PM4/EDRAM, replaces the GPU backend/translator (e.g. custom GLES3/D3D11) | BioShock 1 custom renderer, FF13-LR tuning | Keeps EDRAM/transfer/translation costs; not what the reference "native renderer" projects mean |
| XDK Direct3D library replacement | Hooks the game's statically linked D3D entry points, reads the D3D device shadow, draws directly with native APIs | Unleashed Recompiled, HellsGate, NativeXRenderer, GTA V/Plume, Liberty/gta4_native, squarehole360, pgr4-native, sylpheed, ReXNative | Proven model; this is the realistic target for BL2 |
| Engine-level renderer replacement | Replaces UE3's renderer internals at the engine layer | None of these projects do this | Much larger reverse-engineering effort; not recommended |

The native-renderer model still lets the original D3D function run initially: the original
body writes the command ring, so fences, interrupts, vblank, swap callbacks, and waits still
work; the SDK command processor runs in a "sync-only" mode that skips host drawing. This
hybrid keeps the Xenos path as a per-run fallback and preserves game timing while the native
draw path is brought up. Later, the command processor and PM4 generation can be removed
entirely.

## 2. Reference projects for other Xbox 360 games

Sorted by usefulness to BL2.

| Project / game | Approach and results | What to reuse | Caveat |
|---|---|---|---|
| [NativeXRenderer](https://github.com/ElGuslml/NativeXRenderer) — Pirates of the Caribbean, GRAW, Rock Band 2, Kameo, Guitar Hero series | Reusable native Vulkan renderer core on DiligentCore + per-game XDK profile. Hooks XDK D3D entry points; original D3D still runs; SDK command processor becomes sync-only; observer verifies 100% of rebuilt draw state; trace dumps frames call-by-call. Measured 38-56% less GPU time than Xenos on RTX 4070 Ti at the same resolution. | The cleanest architecture reference: `DeviceLayout`/`ObjectLayout` profiles, bring-up trace/observer, draw-state rebuild rules, integration checklist, per-game timing estimates. Docs: `docs/architecture.md`, `docs/integrating-a-game.md`, `docs/xdk-d3d-reference.md`. | Windows-only, DiligentCore, depends on newer ReXGlue SDK forks (0.11.x `recomp` branch; 0.13 fork for the 0.12 line); not drop-in for our Android 0.10.0 fork. |
| [HellsGate](https://github.com/florinp93/hells-gate-recomp) — Dante's Inferno | ReXGlue port with native D3D-layer replacement on DiligentCore Vulkan; detailed design and D3D map docs. Design status (2026-10-11): M0-M4 done (menus/gameplay match Xenos), M5 parity in progress with M5b command-processor removal parked, M6 (resolution/aspect/frame rate) done; native renderer is the default since 0.8.0, Xenos is the fallback. Built on ReXGlue SDK v0.10.0 plus its own patch series (same SDK major line as BL2). | Design doc `docs/NATIVE_RENDERER_DESIGN.md` and `docs/NATIVE_D3D_MAP.md`; demonstrates keeping the ring as sync engine, reading the device register shadow, reusing SDK SPIR-V translator and texture/format helpers; its v0.10.0 SDK patch series is the closest SDK-version precedent for sync-only CP changes. | Game-specific code not portable; DiligentCore/Windows orientation. |
| [squarehole360](https://github.com/GloriousEggroll/squarehole360) — Gears of War 3 (UE3, same engine family as BL2) | Native Vulkan renderer hooked at D3D calls; planner/executor; real hardware render targets with EDRAM modeled only where needed. Stage 1 "direct execution" removes CP using the D3D library's GPU-less mode; Stage 2 hardware RTs became default (about half per-draw GPU cost vs FSI); async planner/submission workers. | `docs/direct-renderer-plan.md` is the closest UE3-specific engineering log: UE3 draw counts, occlusion-query round trips, 7e3/D24FS8 formats, hardware-RT tradeoffs, direct execution flow, profile scanning for Gears 2/Judgment. | Linux/desktop-focused, plume/Vulkan stack; direct execution and GPU-less-mode hooks are executable-specific. |
| [LibertyRecompAndroid](https://github.com/vaduur/LibertyRecompAndroid) — GTA IV, `gta4_native` | Native D3D-style renderer on ReXGlue, heavily optimized for Android/Snapdragon 865. Capture/assemble/record threads, command recycling, state coalescing, partial constant uploads, descriptor/texture caches, draw merging, Turnip fixes. Starting point was ~11 FPS at ~5,800 draws/frame with ~24 us/draw CPU cost; finalized CPU rewrite. | Best Android reference for CPU cost, thread split, Turnip workarounds (empty fragment shader, SPIR-V loop watchdog, descriptor set limit 4, UBO constants, bounded fence waits, sysmem) and performance cvars. `docs/android/PORTING.md`. | Its renderer is game-specific; no drop-in transport for BL2's D3D layer. |
| [GTA V recompiled / Plume](https://github.com/andrewnakas/gtav-recomp) — GTA V | ReXGlue + Plume native Vulkan renderer; XenosRecomp translates shaders; phone builds precompile shaders on PC because phones cannot run the translator. Extensive Android measurement docs. | Android driver facts (no shaderInt64 -> lower to uvec2; `vkWaitForFences` early timeout; minImageCount 3; rect-list geometry shader crashes; dynamic UBO constants; render scale 0.75), shader/CPU measurement methodology, release cleanliness rules. `docs/ANDROID_STATUS.md`. | Plume renderer not portable to BL2; requires XenosRecomp adaptation. |
| [nfsmw-android](https://github.com/codepdbh/nfsmw-android) — NFS Most Wanted, NFS Carbon Android, XDroid360 | Android-native renderer that **reads the PM4 ring and records Vulkan directly** (not a D3D-layer replacement, ~28k lines). Needs per-game D3D shader-constructor/VS-patcher/`Draw*` hooks and active VS/PS device offsets; shader library built with XenosRecomp + DXC (PC or on-phone WebAssembly). NFS Carbon runs full image at ~60 FPS 720p and 1080p on S25 Ultra (Adreno 830), with Adreno/Mali support. | Android-proven PM4-to-Vulkan backend and shader-library workflow; useful if a direct-Vulkan renderer is acceptable without removing D3D/PM4 generation. | GPL-3.0 (our repo is BSD-3-Clause); still consumes D3D-written PM4; only generic parts are reusable; per-game hook/shader work remains. |
| [WWE '12 PC](https://github.com/iMrBurn/wwe12-pc) / re:Blue — WWE '12 | Vulkan/D3D12/D3D11 renderer on Windows and Android, core adapted from re:Blue; README explicitly says it **still follows the Xbox 360 Xenos/PM4 model** (the game's graphics layer still writes PM4, which the renderer reads/translates), with a "truly native renderer" on the roadmap. | Android build proves Vulkan 1.2 + `descriptorIndexing` + `bufferDeviceAddress` on phones/Turnip; re:Blue core lineage shared with rr6/sylpheed/WWE ports. | GPL-3.0; not a D3D-layer rewrite; game-specific layer. |
| [Unleashed Recompiled](https://github.com/hedge-dev/UnleashedRecomp) + [XenosRecomp](https://github.com/hedge-dev/XenosRecomp) — Sonic Unleashed | The origin of the D3D-layer-replacement model: hooks D3D calls, modern D3D12/Vulkan renderer, offline Xenos shader -> HLSL -> DXIL/SPIR-V compilation, bindless, async shader compilation integrated into asset loading, skips unnecessary copies/shadow-map work. | Proof that shaders can be compiled offline with XenosRecomp; model for high-performance native rendering and pipeline caching. XenosRecomp notes explicitly state it is designed around Unleashed and game-specific assumptions (vertex declarations, instancing, endian swap, semantics) must be adapted. | No ReXGlue/Android path; XenosRecomp requires per-game extension. |
| [sylpheed](https://github.com/stuken/sylpheed) / rr6 / re:Blue — Project Sylpheed | ReXGlue native renderer on plume with XenosRecomp; shaders extracted from game files at build time, embedded cache; missing runtime shaders dumped and rebuilt. | Static build-time shader extraction and missing-shader dump/rebuild workflow; display gamma/output correction, resolution scale, pipeline precache, diagnostics cvars. | Windows-only; plume stack. |
| [pgr4-native](https://github.com/shaunsingh/pgr4-native) — PGR4, and [ReXNative](https://github.com/gtguerreiro-max/ReXNative) | pgr4-native: native D3D12 renderer, DXBC translator, worker untiling, compute resolves, deferred clears, gamma/HDR, motion-blur scaling. ReXNative: universal D3D12 native renderer with automatic game fitting, 37 games tried, 21 playable, runtime fallback, older-D3D push-buffer support. | ReXNative's automatic discovery of D3D addresses/offsets and its many-game findings show how much per-XDK variation exists and what can be automated. Windows-only/D3D12. | D3D12 on Android is not a practical direct target; useful for discovery tooling and design, not backend. |
| [rexglue-native-kit](https://github.com/crazyriddler/rexglue-native-kit) — Conan worked example | End-to-end autonomous porting kit with phases 0-10, frame-exact A/B tooling (47-58 dB PSNR vs emulated renderer), XDK signature scanners, error/experiment logs. | Process/checklist and validation methodology; phase gating and A/B rigor. | Windows/Claude-driven kit; Conan-specific reference. |
| [BioShock 1 native recomp](https://github.com/EddyGameDev/bioshock1-native-recomp), [FF13-LR recomp](https://github.com/Lazaer-YZY/ff13-lr-recomp) | Custom Xenos backend renderers (GLES3/D3D11 for BioShock; heavily tuned Xenia Vulkan for FF13-LR) on ReXGlue Android. | Android/Turnip/TBDR performance and stability lessons, texture write watches, shader caches, alignment cliffs. | Still emulates Xenos/PM4/EDRAM; not D3D-layer replacement. |

Local prior art already references these projects: `docs/ANDROID_PERFORMANCE_PLAN.md:199-205`,
`docs/ANDROID_PERFORMANCE_PLAN.md:1106-1135`. That plan deliberately excluded a custom-renderer
rewrite from the near-term optimization work (`docs/ANDROID_PERFORMANCE_PLAN.md:193`,
`docs/ANDROID_PERFORMANCE_PLAN.md:216`) and lists "9.7 native renderer" as a long-term track
(`docs/ANDROID_PERFORMANCE_PLAN.md:890`). The later 2026-12-15 section reuses the 9.6-9.7
heading for present upscaling and UE3 per-effect controls (`docs/ANDROID_PERFORMANCE_PLAN.md:900`).

## 3. What BL2 already has, and what is missing

| Area | State |
|---|---|
| Working reference renderer | Yes: Xenos path boots to title/menu/gameplay on Android/Turnip (`--gpu_plugin=xenos`: `android/README.md:155`; screenshot-verified MAIN MENU: `docs/VALIDATION.md:354`; gameplay HUD: `docs/VALIDATION.md:81`). It must remain the fallback and visual reference. |
| Shader translation | Yes: ReXGlue's Xenos ucode -> SPIR-V translator with persistent `.vkspv` cache already works for BL2 (`android/patches/README.md:211-227`). |
| Android/Turnip hardening | Yes: 70+ local SDK patches covering present R/B compensation, BC rebind, alignment, async pipelines, descriptor/constant dedup, cache compaction, etc. (`android/patches/README.md`). |
| UE3/guest hooks and probes | Partial: UE3 system settings, engine/HUD probes, guest memory helpers, D3D9 ring/query poll hooks already exist (`src/engine_state_probe.cpp`, `src/d3d9_poll_yield.cpp:152`, `src/borderlands_cvars.h`). |
| BL2 XDK D3D map | **Missing.** The Vd video entry points are Xbox kernel exports implemented by the SDK (`tools/rexglue-sdk-android/src/kernel/xboxkrnl/xboxkrnl_video.cpp:570-597`), not guest D3D-layer functions; the known anchors are guest call sites and one ring/query helper: `VdSwap` in `sub_82E64F40` (`generated/default/borderlands_recomp.140.cpp:22762`), `VdInitializeEngines`/`VdSetGraphicsInterruptCallback` in `sub_82E74AB8` (`generated/default/borderlands_recomp.285.cpp:22245`, `:22282`), `VdSetGraphicsInterruptCallback` in `sub_82E74DA0` (`generated/default/borderlands_recomp.113.cpp:21247`), `VdGetCurrentDisplayInformation` in `sub_82E72E08`/`sub_82E73178`/`sub_82E74810` (`generated/default/borderlands_recomp.301.cpp:21354`, `.296.cpp:22521`, `.239.cpp:22753`), and the D3D9 ring/query waits `sub_82E67CD8`/`sub_82E68B08` (`src/d3d9_poll_yield.cpp:152`, `src/d3d9_poll_yield.cpp:206`). These callers cluster around `0x82E5xxxx-0x82E75xxx`; whether the statically linked XDK D3D library is nearby is a hypothesis for step 1, and the draw/clear/resolve/tiling/query/object entry points and device layout are not mapped. |
| Sync-only command processor | **Missing** in our pinned SDK fork: `VulkanCommandProcessor::IssueDraw` runs host rendering directly (`tools/rexglue-sdk-android/src/graphics/vulkan/command_processor.cpp:4653`); no `gpu_host_rendering`/sync-only mode or draw observer was found in `tools/rexglue-sdk-android`. |
| Native renderer backend | **Missing** (no D3D-hook layer, device profile, native render-target/resolve registry, or native presenter). |

BL2-specific facts already observed that a native renderer would need to account for:

- UE3 on Xbox 360: statically linked XDK D3D, inlined setters/constant writes, dynamic
  vertex-buffer locking from worker threads; the project already has D3D9 busy-wait evidence
  (`docs/VALIDATION.md:43`, `docs/VALIDATION.md:4457`).
- Existing Xenos measurements: 4x MSAA targets, multiple EDRAM color/depth targets
  (`0x12F18000`, `0x139EE000`, `0x1F5F8000` frontbuffer), small non-16-aligned targets,
  depth resolves, and resolves/dumps (see `docs/VALIDATION.md:246-253` for the color/depth
  targets and `docs/VALIDATION.md:2647` for the `1F5F8000` frontbuffer,
  `android/patches/README.md:464-473`).
- Performance breakdown (patch 54, Odin3): combat GPU `28.4-42.2 ms`, split into `desenho`
  `14.4-25.1 ms`, `transferencias` `7.0-8.4 ms`, `atalho` `4.5-5.0 ms`, `dump+copia+cargas`
  `2.5-3.7 ms` (`android/patches/README.md:560-563`). Transfers/resolves/atalho are exactly
  the work a native renderer can eliminate; the scene draws remain.
- No memexport draws were found in the traced M51 mask window: zero uncapped memexport draws into
  that window for the whole session (`docs/VALIDATION.md:2542-2545`), which simplifies the first
  native path; the trace/observer must still confirm globally.
- Open items that the trace must answer for BL2: predicated tiling usage, engine-inlined
  `EndVertices`, occlusion-query behavior, CPU-read resolves/locks, Bink texture writes, and
  whether any shader/draw bypasses the D3D library directly into PM4.

## 4. What it would take — workstreams

| Workstream | Concrete tasks | Exit criterion |
|---|---|---|
| 0. Keep Xenos fallback and add selection | Add a restart-only renderer selection (XDK/native vs Xenos) so every stage is A/B-able on device; preserve current 71-patch SDK behavior and published defaults. | Xenos path unchanged with native off; clean fallback. |
| 1. Map BL2's XDK D3D layer | Record BL2's XDK build (`tools/xex_info.py --manifest borderlands_goty_manifest.toml`). Use generated C++ `loc_` labels/PM4 packet-header scans and the known anchors to locate: `DrawIndexedVertices`, `DrawVertices`, `DrawVerticesUP`, `BeginVertices`/`EndVertices`, `Clear`/`ClearF`, `Resolve`, `BeginTiling`/`EndTiling`/`SetPredication`, `Swap`/`Present`, `Query Issue`/`GetData`, `SetRenderTarget`/`SetDepthStencilSurface`, `SetVertex/PixelShader`, `SetStreamSource`/`SetIndices`/`SetTexture`, constants, program flush, resource layouts. Derive device offsets: dirty masks, command-buffer pointer/limit, fetch constants, VS/PS float constants, bool/loop constants, register-shadow groups, current objects, tiling/present-interval fields. | A BL2 D3D map document with addresses, evidence, device/object offsets, and frame structure. Compare with NativeXRenderer's XDK reference tables for the nearest XDK version. |
| 2. Trace + observer before drawing | Hook the mapped entry points; add a per-frame call trace and an observer that rebuilds each draw's GPU state from the D3D device and compares it against the SDK command processor's register file (NativeXRenderer/HellsGate method: render state after the call; packet-only regs; fetch constants; persistent literal constants; VS variant from `IM_LOAD`; bool/loop constants; per-tile differences). | 100% draw-state match across title/menu/gameplay scenes; answers on tiling/memexport/occlusion/videos/readback. This is the primary decision gate. |
| 3. Sync-only command processor | Port/add an SDK mode that keeps executing the ring for fences, interrupts, swap/vblank callbacks, and queries but skips `IssueDraw` host rendering; keep the Xenos presenter detached while native owns presentation. Our SDK is 0.10.0-based, so implement a minimal project patch (HellsGate's ReXGlue SDK v0.10.0 patch series is the closest precedent) or port only the needed changes from NativeXRenderer's newer SDK series without rebasing the whole Android fork. | Game boots to menu and through gameplay with no hangs or pacing change while native renders clears/resolves/swap (initially black/debug or pass-through). |
| 4. Native backend skeleton | Hook D3D entry points from `src/` with strong `REX_HOOK_RAW` overrides (generated functions are weak aliases; hooks must link into the executable/lib, not an archive); implement host render targets keyed by guest surface/EDRAM storage format, clears, resolves into a resolve registry keyed by `(address, width, height, format, slice)`, swap, gamma/swizzle, and presenter. | Menu shows native clears/resolves/frontbuffer; Xenos off in the command processor; device stays stable. |
| 5. Draws, shaders, buffers, textures, state | Reuse SDK `SpirvShaderTranslator`, shader analysis/modifications, `RegisterFile`, `draw_util`, `PrimitiveProcessor`, texture format/untile utilities; implement pipeline keys, vertex/index upload with big-endian handling, primitive expansion (quad/rect/point), constant uploads (system/float/bool/loop/fetch + literal persistence), texture cache with write watches/hashes, render state translation (blend, depth/stencil, cull, bias, masks, gamma/exponent). | Main menu + first gameplay level visually match Xenos; Scaleform/UI text and dynamic meshes correct. |
| 6. Full parity | Handle Bink video planes, UE3 post-processing (bloom/DOF/motion blur), shadow/depth resolves, MSAA semantics/7e3 quantization, format reinterpretation, resolve destinations reused by CPU, CPU-read resolves/readback, occlusion queries written where D3D expects, and all menus/cutscenes. Keep observer green. | Full playthrough checkpoint parity with Xenos at identical spots; saves/screenshots/queries correct. |
| 7. Android performance/native-only features | Move per-draw capture/planning/recording off the game thread if profiling demands; command/binding/texture/constant caches; async pipeline compilation and persistent caches; render-scale/native resolution; then optional features (MSAA, AA, ultrawide, HDR, FSR). Optionally later remove PM4 generation/command processor using the D3D library's GPU-less mode (as squarehole360 Stage 1 did). | Native path >= Xenos frame time/correctness on device; optional native-only features behind CVARs. |

## 5. Backend/architecture options

| Option | Description | Pros | Costs / risks | Fit for BL2 Android |
|---|---|---|---|---|
| A. Integrate NativeXRenderer core (DiligentCore Vulkan) + new BL2 XDK profile | Use the reusable native renderer core, trace/observer, and profile model; add BL2 hooks/profile and Android build support. | Mature core, tested across many games, observer/trace built in, clear separation core/profile/game integration. | Windows-only today; requires porting DiligentCore + relevant SDK changes (sync-only CP, request ranges, resolve hooks) onto our customized 0.10.0 Android fork; significant integration and patch-stack risk; DiligentCore adds a new large dependency and may clash with existing Android presenter/Turnip patches. | Medium |
| B. Project-owned native Vulkan renderer on the existing ReXGlue Android stack | Implement a BL2-specific renderer in `src/` (or a new library) reusing the SDK's translator, texture/format/untiling, primitive processor, and our existing Vulkan presenter/caches; add a minimal sync-only CP gate to the SDK patch stack. Model the profile/observer/trace design on NativeXRenderer. | Fits existing Android toolchain, NDK build, Turnip/Vulkan patches, presentation, and caches; no new renderer framework dependency; easiest to A/B per CVAR and fall back to Xenos. | Must build the renderer core ourselves (render targets, resolves, pipelines, descriptor management, texture cache integration, present), guided by reference projects; per-draw CPU work must be engineered for mobile from the start. | **Recommended first path** |
| C. Offline XenosRecomp + plume-style pipeline | Extract BL2 shaders from packages/runtime, adapt XenosRecomp to UE3 vertex declarations/instancing/semantics, compile to SPIR-V ahead of time, render with plume/host API. | Removes runtime shader translation stalls; strongest performance ceiling; proven by UnleashedRecompiled/GTA V/sylpheed. | New shader extraction/adaptation pipeline; XenosRecomp explicitly requires per-game work; plume/Android integration and build-time shader cache workflow; longer bring-up than reusing the already-working SDK translator. | Later optimization path |
| D. Fork/adapt an Android PM4-level direct-Vulkan renderer (nfsmw-android-style) | Use an Android-proven PM4-ring-to-Vulkan renderer as a base, adding BL2's shader-constructor/VS-patcher/`Draw*` hooks and active VS/PS device offsets; build the shader library with XenosRecomp + DXC. | Strongest existing Android arm64 Vulkan codebase (NFSMW/NFS Carbon/XDroid360); avoids rebuilding the D3D device-state observer; proven on Adreno/Mali at 720p/1080p. | Still a Xenos/PM4-model renderer, not a D3D-layer replacement: D3D library still builds PM4, and command/ring CPU cost remains; per-game hook/shader work; GPL-3.0 licensing differs from this BSD-3-Clause repo. | Fallback only if accepting a non-D3D-layer renderer |

Recommendation: start with **Option B plus Option 1's trace/observer** for the D3D-layer
native goal. The observer is the highest-value early experiment: it proves the
hook/device-layout map without needing the full renderer, and it reuses the SDK translator
that already passes BL2. If Windows/desktop support or a maintained renderer core later
becomes a goal, Option A's port can be reassessed; Option C can replace runtime shader
translation once draw paths are known. There is no third general-purpose reusable
D3D-layer renderer library: outside NativeXRenderer and ReXNative, the viable choices are
forking/porting one of them, adapting a game-specific D3D-layer renderer, or Option D if a
PM4-level direct-Vulkan renderer is acceptable. Between the two generic libraries,
NativeXRenderer is the better fit as the design/renderer model (Vulkan/DiligentCore, built-in
sync-only CP and draw-state observer, `xdk-d3d-reference.md`); ReXNative's D3D12 backend
cannot run on Android, so only its automated XDK-profile discovery is worth borrowing
(section 9).

## 6. Milestones and rough effort

Reference per-game timings from NativeXRenderer's integration doc (with the reusable core
already available): POTCAWE took a few hours to map the D3D layer and the rest of the day for
hooks/observer; GRAW took ~1.5 h to map and ~2 h for steps 2-3; Rock Band 2 and Kameo were
similar order (hours to one day) for map + observer/initial render. Those timings exclude
building/adapting the renderer core for a new platform and exclude full-game parity polish.

| Milestone | Relative effort for BL2 Android | Notes |
|---|---|---|
| Map BL2 D3D layer + write trace/observer | Days (the first decision gate) | Anchors exist; expected work is PM4-scan/function mapping, device/object layout inference, observer match iterations. UE3 inlining and literal constants are the likely snags. |
| Sync-only CP + native skeleton/present/clear/resolve | Days to ~1-2 weeks | Needs a new SDK patch on the 0.10.0 fork; verify game pacing/fences/Bink unaffected. |
| Draws/shaders/buffers/textures/state parity for menu + gameplay | ~1-3 weeks | Reuse SDK translator/utilities; most correctness bugs will be constants, VS variants, formats, and texture invalidation. |
| Full parity (movies, post-processing, shadows/DOF, Scaleform, readback/queries, all levels) | Weeks | This is the bulk of real porting effort; squarehole360/HellsGate logs show parity and regression cycles. |
| Android performance + native-only features/optional CP removal | Weeks (incremental) | CPU capture cost is the main mobile risk; native features are the payoff. |

Overall: a **multi-week to multi-month project** for a usable, parity-quality native renderer
on Android; not a small extension of the existing Xenos optimizations. The first gate (D3D map
+ trace/observer) is a bounded few-day to ~1-week investigation and answers most of the
unknowns.

## 7. Expected benefit

| Benefit | Evidence / estimate |
|---|---|
| Remove EDRAM ownership transfers and resolve dumps | Current BL2 patch data shows `transferencias` ~7-8 ms and `atalho` ~4.5-5 ms per combat frame (`android/patches/README.md:560-563`); NativeXRenderer's measured Xenos overhead was precisely these copies/resolves. |
| Remove predicated-tiling replay / whole-EDRAM constraints | NativeXRenderer escapes the console's 10 MB EDRAM tile limit; Gears of War 3 hardware-RT mode had roughly half the per-draw GPU cost vs FSI (`squarehole360/docs/direct-renderer-plan.md`). |
| Reference GPU reduction | 38-56% less GPU time in POTCAWE measured on RTX 4070 Ti at the same resolution (NativeXRenderer README); its `docs/architecture.md` estimates ~20-25% (AA off) to ~30-35% (2x MSAA) reduction from replay timings for its first game, explicitly not measurements. BL2 would need its own A/B. |
| Native future features | Arbitrary resolution scaling (already partially supported through `gpu_escala_render`/`present_scale`), MSAA/AA choices, ultrawide, HDR, temporal upscalers, faster post-processing; matches the native-only milestone in HellsGate M6. |
| Potential CPU savings later | Removing PM4 generation/command-processor work would also remove the D3D9 ring/query busy-wait costs already profiled in BL2; initially the hybrid path keeps them. |
| New CPU cost | Native capture/planning/recording adds per-draw CPU work; Liberty/GTA V show this can become the bottleneck on phones (tens of us/draw, multi-thousand draws). BL2 already has ~900-2,200 draws/frame in observed scenes; caching, command pooling, state/constant dedup, and off-thread recording will be required. |

## 8. Main risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| BL2 XDK D3D device/object layout not mapped | Blocks everything | Do trace/observer first; use NativeXRenderer's XDK reference layouts and PM4-scan method; validate 100% observer match before rendering. |
| UE3 engine writes D3D shadow/state inline or writes PM4 directly | Hooks miss state/draws | Read the device shadow after each draw and follow the draw call's packet range; trace catches unhooked packets; hook `BeginVertices`/`EndVertices`/`DrawVerticesUP` as the trace dictates. |
| Our Android SDK fork lacks NativeXRenderer's sync-only/observer SDK changes | Must port SDK behavior while on 0.10.0 | Implement a minimal, CVAR-gated sync-only CP patch in `tools/rexglue-sdk-android` (following `android/patches/` conventions), or backport only the required SDK changes; keep Xenos fallback. |
| Android/Turnip driver quirks | Visual/device-loss regressions | Reuse existing Turnip workarounds/patches and caches; validate empty fragment policy, descriptor set count, bounded fences, present swap-shader compensation, 16-px alignment, and no shaderInt64 assumptions; keep one-change-per-CVAR A/B discipline. |
| EDRAM format semantics (7e3 float, gamma, depth float24/half-tiles, format reinterpretation, reused resolve destinations) | Visual mismatches in shadows/post/UI | Follow NativeXRenderer/xdk reference rules: key host targets by EDRAM storage format; keep resolve registry by address+format+size+slice; quantize 7e3 at resolves; handle depth-as-color reads and CPU-written/reused memory invalidation. |
| CPU capture cost on mobile | Frame rate worse despite GPU savings | Measure first; recycle commands, coalesce state, partial constants, descriptor/binding caches, parallel/off-thread recording, and avoid host hashing/page-protect overhead where possible (use Lock/Unlock or write-watch findings; GTA V saw page-protection watch cost ~2x on Android). |
| Bink/Scaleform/readbacks/occlusion queries | Broken video/UI or hangs | Trace these paths explicitly; keep Xenos fallback via CVAR; implement readback-on-lock, query-result writes, and page-watch invalidation for CPU-written video planes. |
| Legal/publishing | Game-derived shaders/caches/layers leaked | Keep all game-derived shader caches/pipelines/recompiled output local and gitignored; extend publish checks if new cache files are created; the repo already enforces no game code/data in releases (`scripts/check-publish.sh`, `android/README.md:6-10`). |

## 9. Deep comparison: ReXNative vs NativeXRenderer

Both projects are native renderers for ReXGlue-recompiled Xbox 360 games (ReXNative is MIT;
NativeXRenderer's LICENSE is MIT text with an added scope paragraph, so GitHub reports its
SPDX as `NOASSERTION` — read it before reusing code), both hook
the game's statically linked XDK Direct3D library, and both use per-game data for XDK-specific
addresses/offsets. They differ sharply in backend, automation, game coverage, and maturity.

### At a glance

| Dimension | [ReXNative](https://github.com/gtguerreiro-max/ReXNative) | [NativeXRenderer](https://github.com/ElGuslml/NativeXRenderer) |
|---|---|---|
| Graphics API | Direct3D 12 on Windows; Steam Deck through Proton/vkd3d-proton | Vulkan through DiligentCore (Windows x64) |
| ReXGlue line | Pinned ReXGlue v0.11.0 fork with SDK patches | 0.12 line builds with ReXGlue SDK 0.13 fork; 0.11.x line builds with the SDK `recomp` branch |
| Origin | Grew out of pgr4-native; single maintainer | Grew out of POTCAWE/HellsGate design work; single author |
| Activity as of 2026-12-16 | Created 2026-11-14; tags v0.1.0-v0.1.2 (Early Access); last push 2026-12-07 | Created 2026-10-15; tags v0.11.0, v0.12.0, v0.12.1; last push 2026-12-08 |
| Positioning | Universal end-to-end porting tool: one renderer for every game | Reusable renderer library with versioned public interface, observer, and profiles |
| Game coverage | 37 games tried, 21 playable on PC per README | 10 projects listed in the README (POTCAWE, Kameo, Rock Band, Guitar Hero titles; GRAW is covered extensively in the docs but not in the README table) |
| Per-game setup | Automatic: `python -m rexnative adapt` matches generated code against a reference game and emits `game_layer.h` + `d3d_surface.inc` + `report.md` | Manual hook file + `Profile` (`DeviceLayout`/`ObjectLayout`), guided by `docs/integrating-a-game.md` and Python mapping tools |
| Bring-up tools | Frame traces `.rxt` record/play, RenderDoc/oracle/Xenia comparison, frame journal/triage, snapshots, crash cards, local-LLM triage | Built-in trace (F9) and draw-state observer (F10), PPC/PM4 mapping tools, detailed `xdk-d3d-reference.md` |
| Runtime fallback | F9 or HUD switches between ReXNative and ReXGlue Xenos live; auto-handover on fault | 0.11.x keeps Xenos fallback; 0.12 has no runtime fallback (launcher chooses) |
| Release/documentation style | Early Access tags, settings/architecture/notes/roadmap docs, Steam Deck/Manager ecosystem | Formal public-interface/versioning rules, changelog, D1-D200 decision log, performance notes |
| Primary strength | Automation, broad game compatibility, integrated HUD/Deck/modding features | Clean architecture, observer/trace rigor, Vulkan/DiligentCore, reusable library discipline |

### Architecture and integration

| Area | ReXNative | NativeXRenderer |
|---|---|---|
| Hook discovery | Matches the game's ReXGlue-generated C++ against reference game listings; votes device offsets; handles LTCG-inlined wrappers and argument remapping; fallback push-buffer-only support for D3D older than references | Hook file with one `NATIVE_X_RENDERER_HOOK(address, Call)` per entry point; profile fields for device/object layout; static mapping via generated C++ `loc_` labels and PM4 scans |
| Renderer core | D3D12 device, command stream, draw/translate/resolve/render-target modules, command-buffer replay, geometry shader fallback, shader specialization/translation, scene learning from resolves | DiligentCore Vulkan core, SDK SPIR-V translator compiled in-process, host render targets/resolve registry, primitive processor, guest memory mirror/page watches, pipelines, queries, scaling/upscaling |
| Sync-only command processor | Not described in `docs/ARCHITECTURE.md`; the native path is the D3D12 renderer and the doc does not say how Xenos rendering is turned off | Designed in: the SDK command processor keeps executing the ring for fences/events/queries and skips host rendering (SDK patch, "D10") |
| Scope split | Renderer in `renderer/src/native/`; game-specific values generated into layer files; per-game hooks live in the game's own project | Core in `src/`; public headers/profile; hooks file and engine-specific callbacks live in each game's repo; strict no-game-specific-code rule |
| Integration | `rexnative_add(... LAYER_DIR ...)` in CMake; app calls `rexnative::host::Configure`, `Attach`, HUD `Initialize`/`Shutdown`; `rexnative prepare ... --project` automates extraction, title update, DLC/content, codegen, hooks, layer, build | Add as submodule + `add_subdirectory`, link `native_x_renderer`; 0.12 registers as `gpu.driver = native` via `RegisterSettings`/`SetProfile`/`RegisterModules`; tool modes run through `ToolModeRequested`/`RunToolMode` |
| Automation | Very high: title updates, DLC, install-disc content, FPS Boost patches from Xenia Canary, per-title hooks, function discovery, Steam Deck deployment and ReXNative Manager | Medium: mapping tools and observer reduce risk, but the profile/hook file is authored per game; pipeline-list and profiling tools exist |

### Feature comparison

| Feature | ReXNative | NativeXRenderer |
|---|---|---|
| Resolution scaling | 1x/2x/3x (`rexnative.resolution_scale`); Steam Deck forces 1x | Screen-derived arbitrary scale (including fractional), per-axis aspect handling, shadow scale, scene scale |
| Anti-aliasing | Hardware MSAA up to 8x; DLAA; DLSS/DLSS 5; FSR 4/3.1/1 | SMAA, FXAA, DLAA, DLSS modes, FSR 3.1, FSR 1, NIS, CAS |
| Frame generation | AMD FSR frame generation; experimental reprojection/extrapolation; HUD kept sharp | FSR 3.1 frame generation; HUD from scene resolve; temporal history reset on camera cuts |
| Ambient occlusion | Not documented in README/SETTINGS | XeGTAO-based AO with settings |
| Scene detection | Learns scene at runtime from resolves; requires override for a scene with neither MSAA nor an HDR format (UE3 Brothers/Bureau listed as open issue) | Profile-driven scene resolve callers (`scene_resolve_caller`, outer caller, view hooks); automatic camera vote and fallback modes |
| Shaders | ReXGlue DXBC/shader translation, specialization, persistent pipeline store/prewarm, pipeline list | SDK Xenos-to-SPIR-V translator, shader modification selection, async translation/pipelines, pipeline list/precompile, persistent pipeline cache, D146 specialization of texture state |
| Special game paths | Inline draws found at runtime, recorded/replayed command buffers (`RunCommandBuffer`), D3D 2.0.2135 push-buffer-only games, memexport, XEX DLL modules, per-title hooks | Inline draws (`BeginVertices`/`EndVertices`, engine-inlined cases), sync-only CP, read-back texture locks, cube/depth/7e3 resolve handling, videos written without Unlock, gamma ramps, occlusion queries per use |
| UI/modding | In-game settings HUD (F1 / Back+Start), snapshots/journal/triage, FPS counter, battery/GPU clock on Deck, FPS Boost, DLC/title-update tooling | Launcher rows/settings are game-side; texture replacement, AO, upscaler, pipeline storage, present modes; trace/observer diagnostics |
| Debugging | Frame trace record/play without game, RenderDoc queries, oracle vs Xenos, Xenia reference, frame journal/triage, crash card, local-LLM triage | Trace + observer (100% draw-state verification), RenderDoc/perf guidance, GPU pass timing, extensive decisions/xdk-d3d-reference docs |

### Coverage and maturity

| Aspect | ReXNative | NativeXRenderer |
|---|---|---|
| Game breadth | Very broad: From Dust, Iron Brigade, Jet Set Radio, Minecraft, Dark Souls II, Halo CEA, Forza Horizon/Motorsport 2, GTA V, Fable II, Overlord II, SSX, and more; 21 playable on PC per README | Narrow but deeper: Dante's Inferno/POTCAWE, GRAW, Kameo, Guitar Hero/Rock Band family; observer-verified and default on several games |
| Open issues | Perfect Dark levels, Spelunky text, Blur races, UE3 scene detection, CPU-read resolves (Minecraft save thumbnails), frame-generation particles | Documented "Later" items (partial clears, some signed formats, 1_5_5_5/DXT3A, 3D/cube resolves), DLSS/framegen work in progress on POTCAWE |
| Testing style | Automated adapt validation regenerating known ports, live captures/traces, Steam Deck test runs | Observer as regression test, multi-game test script in recomp-tools, long play sessions (64 min POTCAWE) |
| Release discipline | Early Access tags, stable/main branches, Manager integration | Formal public interface/versioning/changelog; 0.11 and 0.12 SDK lines maintained |
| Platform | Windows + Steam Deck (Proton); the `vulkan-experiment` branch still documents Direct3D 12 only and no Android support | Windows x64 only; Vulkan/DiligentCore backend and RHI, but no Android build or Turnip path yet |

### Relevance to BL2 Android

| Question | Assessment |
|---|---|
| Drop-in for our ReXGlue 0.10.0 Android fork? | Neither. Both require newer ReXGlue SDK forks (ReXNative: v0.11.0; NativeXRenderer: 0.11.x `recomp` branch / 0.13 fork for the 0.12 line), and both are desktop/Windows-oriented; our fork carries Android platform layers, Turnip patches, and a custom presenter. (HellsGate is on ReXGlue SDK v0.10.0 plus its own patch series, but is also game-specific, DiligentCore-based, and Windows-oriented.) |
| Best architecture/documentation reference | **NativeXRenderer**: its observer/trace model, `xdk-d3d-reference.md`, `integrating-a-game.md`, profile split, and draw-state rebuild rules are the clearest blueprint; Vulkan/DiligentCore is closer to our Android Vulkan target than D3D12. |
| Best automation ideas | **ReXNative**: its `adapt` matching/voting approach, generated `game_layer.h`/`d3d_surface.inc`, inline-draw detection, command-buffer replay, frame-trace record/play, and snapshot/triage tooling could accelerate BL2's D3D mapping and debugging. Generated layer files are game-derived and must stay local/gitignored. |
| Caveat for BL2 (UE3) | ReXNative lists UE3 titles (Brothers, The Bureau) that render but whose single-surface scene is not detected for upscaling. That affects scene/upscaler hooks rather than draw replacement, but BL2's UE3 pass structure still needs trace/observer work. |
| Backend implication | ReXNative's D3D12 renderer is not usable on Android; NativeXRenderer's DiligentCore/Vulkan core is structurally closer, though porting it to our 0.10.0 Android fork and Turnip constraints is separate engineering work. |
| Practical takeaway | Use NativeXRenderer's design, observer, and reference docs as the primary model for a BL2 Android native renderer; borrow ReXNative's automatic XDK-profile discovery and trace/triage tooling concepts. Neither can be adopted wholesale without a port. |

### Which one fits BL2 Android?

**NativeXRenderer fits better as the renderer/architecture model; ReXNative fits only as
mapping/tooling inspiration.** Neither is drop-in: both require newer ReXGlue SDK forks than
our 0.10.0 Android tree (or a port), and both are Windows-desktop projects.

| Factor | NativeXRenderer | ReXNative | Verdict |
|---|---|---|---|
| Backend / Android viability | Vulkan via DiligentCore (Windows x64 today, no Android support yet); same API family as our `librexgpu-xenos.so` Vulkan path, DiligentCore is portable in principle | Direct3D 12 only; Windows + Steam Deck via vkd3d-proton; the `vulkan-experiment` branch still documents D3D12 and no Android build | **NativeXRenderer** — ReXNative's renderer core cannot run on Android at all |
| Sync-only command processor | Designed in: CP executes the ring for fences/events/queries and skips host rendering, with Xenos fallback | Not described in its architecture doc | **NativeXRenderer** — this is the missing SDK behavior in our fork |
| Trace/observer | Built-in trace (F9) and per-draw state observer (F10) verifying 100% of rebuilt draw state; `xdk-d3d-reference.md` draw-state rules (`IM_LOAD`, literal persistence, per-tile differences) | Frame trace `.rxt` record/play, RenderDoc/oracle/Xenia comparison, crash cards; no CP register-file observer described | **NativeXRenderer** — observer is our primary Phase 2 gate |
| Core/profile split | `DeviceLayout`/`ObjectLayout` profile per game, strict no-game-code core, incomplete profile disables the feature and falls back to Xenos | Generated `game_layer.h` + `d3d_surface.inc`, `rexnative_add()`; very explicit separation | Tie |
| Per-game setup | Manual hook file + profile, guided docs and mapping tools; "a few hours to one day" to map + observer on a reusable core for reference games | Automatic `python -m rexnative adapt` matches generated code against a reference game and votes device offsets — the strongest mapping automation found | **ReXNative** for mapping; NativeXRenderer for design |
| SDK / licensing | 0.11.x `recomp` / 0.13 fork; MIT-style LICENSE with scope paragraph (GitHub `NOASSERTION`) | Pinned ReXGlue v0.11.0 fork; MIT | Port effort similar; check NativeXRenderer license text before copying code |
| Maturity | Observer-verified across several games; reusable library discipline; ~10 stars | Early-access single maintainer; ~37 games tried, mapping broad | Slight edge NativeXRenderer for rigor |

Practical plan: follow NativeXRenderer's design blueprint for Phases 1–4 (device/object layout,
trace/observer gate, sync-only CP, host Vulkan render targets and resolve registry), read its
`xdk-d3d-reference.md` / `integrating-a-game.md` / `architecture.md` but do not import its
DiligentCore/0.13-SDK code; use ReXNative's `adapt` matching idea as BL2 mapping tooling only
(seeding hook addresses and device offsets from its reference-game tables, validated against
our own observer); and keep implementation on Option B (project-owned Vulkan renderer on the
existing Android stack) with HellsGate's ReXGlue SDK v0.10.0 patch series as the closest
sync-only CP precedent.

## 10. Other alternatives outside the two generic libraries

Outside NativeXRenderer and ReXNative, there is no third reusable, Android-capable
D3D-layer native renderer. Other projects are either game-specific D3D-layer renderers,
Android-proven PM4/Xenos-level renderers (a different model), or lower-level building
blocks.

| Candidate | Category | Android / Vulkan? | Viable for BL2? | Key caveat |
|---|---|---|---|---|
| [nfsmw-android](https://github.com/codepdbh/nfsmw-android) native renderer | PM4 ring -> Vulkan directly, not D3D-layer replacement (~28k lines); per-game hooks for shader constructors, VS patcher, `Draw*`, active VS/PS device offsets; XenosRecomp + DXC shader library (also built on-phone via WebAssembly) | Yes: Android arm64, Vulkan 1.1 descriptor indexing, Adreno/Mali; used by NFS Carbon Android and XDroid360 | Viable as an Android custom-backend base if a PM4/Xenos-model renderer is acceptable | GPL-3.0; still consumes D3D-written PM4 and does not remove D3D/PM4 CPU cost; per-game hook/shader-library work remains; not a reusable library API |
| [WWE '12 PC](https://github.com/iMrBurn/wwe12-pc) / re:Blue core | Vulkan/D3D12/D3D11 renderer that still follows the Xenos/PM4 model; README explicitly says "truly native renderer" is future work | Yes: Android APK, Vulkan 1.2 with `descriptorIndexing`/`bufferDeviceAddress` (Turnip/custom driver can help) | Viable as Xenos-level backend reference; not D3D-call native | GPL-3.0; still PM4-based; game-specific layer |
| [LibertyRecompAndroid](https://github.com/vaduur/LibertyRecompAndroid) `gta4_native` | D3D-call native renderer on Android/Vulkan, bespoke to GTA IV | Yes | Best Android precedent for the D3D-hook model; fork/adapt is effectively custom | Game-specific renderer, not a reusable library; ReXGlue fork coupling |
| [HellsGate](https://github.com/florinp93/hells-gate-recomp) | D3D-layer native renderer on DiligentCore/Vulkan, Dante's Inferno-specific | No | Strong design/D3D-map reference (already used in section 4) | Not a library; game-specific hooks/profile |
| [squarehole360](https://github.com/GloriousEggroll/squarehole360) | D3D-call native Vulkan renderer, Gears of War 3 (UE3); profile-based, direct-execution stages | No (Linux/Windows desktop; Vulkan) | Strong UE3 reference and possible fork base, but Android port is custom | Game-specific, no Android support, plume/Vulkan stack |
| [pgr4-native](https://github.com/shaunsingh/pgr4-native) | D3D12 native renderer, PGR4; the codebase ReXNative grew from | No | Narrower predecessor of ReXNative; little reason to pick over it | Windows/D3D12; game-specific |
| [plume](https://github.com/renderbag/plume) | Low-level D3D12/Vulkan/Metal RHI used by GTA V recomp, sylpheed, rr6, pgr4-native lineage | Vulkan backend exists; Android proven via GTA V port fork | Useful to replace custom Vulkan plumbing, not a complete Xbox renderer | README says not production-ready/stable API; you still write all D3D-hook/state/translation logic |
| [DiligentCore](https://github.com/DiligentGraphics/DiligentCore) | Graphics engine/RHI behind NativeXRenderer/HellsGate | Portable; Android build would need integration | Backend option for a custom renderer | Still need renderer logic; adds dependency to NDK build |
| [XenosRecomp](https://github.com/hedge-dev/XenosRecomp) + DXC | Offline Xenos shader -> HLSL -> DXIL/SPIR-V compiler | Tooling; NFS Carbon builds its shader library on-phone with DXC WebAssembly | Useful shader-path upgrade/complement, not a renderer | Game-specific container/semantics/vertex-declaration adaptation |
| Experimental Android "native" renderers (e.g. FH2 Recompiled, XDroid360) | Mostly PM4/Xenos-model or game-specific forks | Yes for some | Evidence of what works on phones; not drop-in | Same limitations: per-game hooks, licenses vary, no generic API |

Practical conclusion:

- **D3D-call-level native rendering** (the model in sections 1-9) has only two reusable
  libraries: NativeXRenderer and ReXNative. The realistic choices are porting/forking one
  of them or building the BL2-specific renderer on our own Android Vulkan stack; forking a
  game-specific D3D-layer renderer such as `gta4_native` is still a large custom port.
- **If a PM4/Xenos-level direct-Vulkan renderer is acceptable**, nfsmw-android is a real
  third path: Android-proven, Vulkan 1.1, Adreno/Mali, with shader-library tooling and
  multiple games reusing it (NFSMW, NFS Carbon, XDroid360). It still requires BL2-specific
  hooks and shader extraction/adaptation, still consumes the game's D3D/PM4 output, and is
  GPL-3.0. It can reduce emulation overhead but does not remove the D3D library or PM4
  generation CPU cost.
- **WWE '12/re:Blue and FH2-style projects** are useful Android precedents but are also
  Xenos-model backends, not true D3D-layer native renderers.

## 11. Key references

- NativeXRenderer: [repo](https://github.com/ElGuslml/NativeXRenderer),
  [architecture](https://github.com/ElGuslml/NativeXRenderer/blob/main/docs/architecture.md),
  [integrating a game](https://github.com/ElGuslml/NativeXRenderer/blob/main/docs/integrating-a-game.md),
  [XDK D3D reference](https://github.com/ElGuslml/NativeXRenderer/blob/main/docs/xdk-d3d-reference.md)
- HellsGate:
  [native renderer design](https://github.com/florinp93/hells-gate-recomp/blob/3ce28ec04511756795402a363da8d9779889733f/docs/NATIVE_RENDERER_DESIGN.md),
  [Xbox D3D layer map](https://github.com/florinp93/hells-gate-recomp/blob/3ce28ec04511756795402a363da8d9779889733f/docs/NATIVE_D3D_MAP.md)
- squarehole360:
  [direct renderer plan](https://github.com/GloriousEggroll/squarehole360/blob/main/docs/direct-renderer-plan.md),
  [renderer vs Xenia](https://github.com/GloriousEggroll/squarehole360/blob/main/docs/renderer-vs-xenia.md)
- LibertyRecompAndroid:
  [Android porting doc](https://github.com/vaduur/LibertyRecompAndroid/blob/f4f6d8ae904d6d781671759d3d83c983768127d6/docs/android/PORTING.md)
- GTA V:
  [Android status](https://github.com/andrewnakas/gtav-recomp/blob/2a76184f563e4b604a88bea8eeed1334e77f3220/docs/ANDROID_STATUS.md)
- XenosRecomp: [README](https://github.com/hedge-dev/XenosRecomp);
  Unleashed Recompiled: [repo](https://github.com/hedge-dev/UnleashedRecomp)
- sylpheed: [repo](https://github.com/stuken/sylpheed);
  pgr4-native: [repo](https://github.com/shaunsingh/pgr4-native);
  rexglue-native-kit: [repo](https://github.com/crazyriddler/rexglue-native-kit)
- ReXNative: [repo](https://github.com/gtguerreiro-max/ReXNative),
  [architecture](https://github.com/gtguerreiro-max/ReXNative/blob/main/docs/ARCHITECTURE.md),
  [game layer](https://github.com/gtguerreiro-max/ReXNative/blob/main/docs/GAME_LAYER.md),
  [games](https://github.com/gtguerreiro-max/ReXNative/blob/main/docs/GAMES.md),
  [settings](https://github.com/gtguerreiro-max/ReXNative/blob/main/docs/SETTINGS.md),
  [debugging](https://github.com/gtguerreiro-max/ReXNative/blob/main/docs/DEBUGGING.md),
  [getting started](https://github.com/gtguerreiro-max/ReXNative/blob/main/docs/GETTING_STARTED.md)
- Other Android/Xenos-model references:
  [nfsmw-android](https://github.com/codepdbh/nfsmw-android),
  [NFS Carbon native renderer notes](https://github.com/codepdbh/NFS-CARBON-360-ANDROID-RECOMP/blob/main/docs/renderizador-nativo.md),
  [WWE '12 PC](https://github.com/iMrBurn/wwe12-pc),
  [plume](https://github.com/renderbag/plume),
  [DiligentCore](https://github.com/DiligentGraphics/DiligentCore)
- Local: `docs/ANDROID_PERFORMANCE_PLAN.md`, `docs/VALIDATION.md`, `android/README.md`,
  `android/patches/README.md`, `src/d3d9_poll_yield.cpp`
