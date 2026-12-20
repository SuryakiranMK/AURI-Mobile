# Audio processing

## Equalizer and gain

The AURI Equalizer presents the five active PC preset curves: Flat, FPS footsteps, Bass punch, Vocal clarity and Cinematic. Its editor draws a smooth, draggable curve with 10 fixed bands at 31 Hz through 16 kHz, a 0 dB centerline, and a -12 to +12 dB preamp. A selected band's slider and frequency button provide another way to adjust it. Edits are saved as the current working profile immediately; Save stores a named profile. New profiles use Q 1.414 fixed bands. Existing saved parametric profiles and file imports remain readable; they continue through the compatibility processor rather than being silently converted or discarded. Output volume carries attenuation and crossfade fades; do not apply crossfade gain before silence skipping or tempo processing.

The Android Rust DSP applies compatible 10-band profiles, loudness normalization and soft peak limiting. As on PC, the limiter runs when normalization or EQ processing is active; disabling both leaves decoded PCM unchanged. PC and Mobile use the versioned `auri-dsp` crate for EQ coefficients, presets, loudness gain and limiting. Mobile's `auri-core` owns only the Android PCM adapter. The shared crate also defines headphone AutoEQ curves, but PC does not connect them to playback, so Mobile does not offer those as active sound controls.

For the v2.5 comparison, the original PC DSP and Mobile's Rust core processed the same 4,096-sample, 48 kHz stereo float signal with bypass, Flat EQ, a boosted 10-band EQ and preamp, normalization, and both effects enabled. The maximum absolute sample difference was 0.00000000 in all five cases, below the comparison tolerance of 0.00001. This measures the Rust algorithms before platform decoding, output volume, device effects and DAC conversion; audible route parity still requires device checks. The crate extraction makes the EQ and limiter implementation common to both apps.

- Android uses Media3 for streaming and decoding. Its PCM processor chain loads the checked-in AURI Rust core for loudness normalization, soft limiting, and compatible 10-band ISO EQ profiles. Older parametric profiles retain the Kotlin processor so saved custom filters remain audible. When the native core cannot load, the existing Kotlin EQ and normalization processors handle PCM. Eligible compressed streams can offload when software effects, tempo and pitch do not require PCM. Libopus always decodes to PCM. An output error or playback stall can disable offload for the player lifetime and recover on PCM.
- Desktop decodes through FFmpeg. `AudioRenderer` applies EQ and gain before silence skipping, then normalization and user volume at output. If an output line closes, recovery opens a replacement, keeps the media-frame position and gain continuous, and replays retained PCM that has not yet played exactly once.
- iOS attaches `MTAudioProcessingTap` through `AVAudioMix` before starting a prepared player. Each tap owns its processing state. HLS fallback bypasses the tap, so EQ and independent pitch are unavailable for that stream. Speed remains available.

Android broadcasts audio session changes to installed system effects. The primary player, gapless next tracks and ordinary stream replacements share one session ID, so system effects stay attached across those track changes. A next track prepared in its own player, as for crossfades and videos, gets its own ID because some ROMs, including HyperOS, stall a whole session after a muted track idles on it for about a minute in the background. The preload's ID becomes the current session when it is promoted, so that handoff sends one open and one close notification. The session stays open until its last attached player releases. Bluetooth stuck-output recovery prepares a fresh ID and adopts it after a successful handoff, with one close and one open notification. A failed replacement leaves the current session unchanged. EQ and normalization still process PCM separately for each player. Changing hardware audio processing requires restart because the sink reads it at construction.

## Tempo and pitch

Keep speed and pitch independent. Android uses the software path when pitch requires it. Desktop uses `AudioTempoProcessor`; iOS uses AVPlayer's spectral algorithm for speed and a tap-owned NewTimePitch unit for independent pitch.

Pitch changes must reach both players during a crossfade. HLS cannot apply pitch-changing presets. Device Connect sends pitch only to peers advertising support; see [compatibility](device-connect.md#compatibility-and-queues).

## Silence and recovery

Android and desktop detect sustained silence before compressing it. Preserve the removed-frame accounting in playback clocks. Android instant silence skipping uses a separate detector and seek path; disabling it must stop detection work without changing ordinary PCM output.

Recovery budgets span replacement players. Preparing a candidate does not reset the budget. Preserve the current position and playback intent, and keep a warm candidate muted until promotion. Intentional crossfades retain their overlap and gain ramps.

Android Bluetooth recovery observes the actual AudioTrack route and available output signals. Pauses, buffering, muted output and transitions defer recovery. Do not infer audible failure from source silence or missing Bluetooth permission. Validate route recovery on real hardware.

Android configures the native DSP before preparing each source and updates normalization from the tagged resource at a gapless stream flush. Offload eligibility uses the actual normalization gain so hardware offload cannot bypass required PCM normalization.

## Verification

Run affected [platform checks](checks.md#platform-checks). Check audible output on each affected route with effects on and off, speed/pitch changes, silence skipping, crossfade and interruption. iOS HLS needs a separate check for its unavailable-processing state. Backend tests cannot verify offload, Bluetooth output or tap installation on devices.
