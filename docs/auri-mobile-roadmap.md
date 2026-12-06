# AURI Mobile release plan

| Version | Scope | Release check |
| --- | --- | --- |
| v2.5.0 | AURI PC sound parity and Home/Library in one release: versioned Rust DSP for EQ, preamp, normalization and limiting; Quick Picks, liked songs, recent listening, playlist creation and the frosted artwork header. Polish the Home actions and three-tab navigation. | Matching PC and phone audio samples stay within a documented tolerance. A user can find a recent track, play a Quick Pick and create a playlist. Existing EQ profiles, likes, history, playlists and downloads survive the upgrade. |
| v2.5.1 | Give the player queue a continuous artwork-derived background. Remove per-song card backgrounds so dragging from the player into the full queue stays visually seamless. | The queue uses one shared backdrop at every drag position; reorder handles, selected song and text remain readable. |
| v2.6.1 | Retire the remaining inherited features selected from the feature inventory, including their settings, background jobs, permissions and dependencies where safe. | Each retired feature has a named scope and upgrade check. Release notes describe what happens to stored data. |
| v2.7.0 | Continue on phone: transfer a YouTube Music queue, selected entry and position from paired AURI PC to Android. | PC pauses only after the phone confirms takeover; failed preparation leaves PC playing. |

The queue backdrop is scoped to v2.5.1 because the current player layout is already approved and the drag transition needs its own visual verification.
