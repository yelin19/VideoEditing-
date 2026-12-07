# VideoEditing-

Native Android video editor built with Kotlin, Jetpack Compose and AndroidX Media3. Supports Android 10+ (API 29+) and uses the Android Photo Picker/Open Document picker rather than broad gallery permissions.

## Implemented

- Import and preview a video in a vertical 9:16 editor canvas that stays visible above the scrollable settings panel.
- Export H.264/MP4 at portrait 720×1280 using Media3 Transformer, targeting 1.2 Mbps video and 96 kbps encoded audio. Each complete exported video is saved as one file under `Documents/yelin/video` through `MediaStore`.
- Horizontal mirror, adjustable zoom, warm color and colored frame border. A dedicated saved scrolling-text card lets the user edit or clear the caption independently; the message is saved in app settings and restored when the app reopens.
- Named reusable editing presets: tap **Add**, enter a name, and save the current visual/audio adjustments, blur and logo placement, scrolling caption, and subtitle text/style. Choose a saved name to restore those settings for another edit. Presets are stored on the device; selected source video and audio files are not included.
- Includes the circular China AI logo as a built-in APK resource with transparent outside corners. It is applied by default; users can drag it on the preview (including partly past the frame edge), pinch with two fingers to resize, or use X/Y and size sliders or corner presets. Users may choose another PNG/JPG/GIF instead; custom logos persist in app-private storage and can be cleared to restore the built-in logo. Logo position and size are saved on-device and reloaded at startup; GIF logos loop in exports.
- Add a background music file, control its playback and volume independently, and mix it with generated subtitle voices. Turn off original video audio to remove the source sound; generated voices and background music remain mixed in the exported video. Shorter music loops to fill the video; longer music is trimmed at the video end.
- Extract the selected video's original audio as AAC/M4A audio-only files under `Documents/yelin/audio`. Audio longer than 5 minutes is split into sequential parts of at most 5 minutes, with any remainder saved as the final part; the video itself remains one complete MP4 under `Documents/yelin/video`. The editor checks for an audio track and reports per-part progress and failures.
- Burmese auto-subtitles: after installing the APK, download the Nara SAR INT8 ONNX engine from Hugging Face inside the app. The selected added audio is decoded to 16 kHz mono on-device, transcribed offline, and inserted as timed editable subtitle cues. The engine is not bundled in the APK; the first download is about 366 MB and requires internet, while later transcription runs offline. Generated text should be reviewed before export.
- Draggable/resizable subtitle-cover box with adjustable opacity. Note: this is a translucent cover, not optical region-only blur.
- Paste/edit timed subtitle lines directly in the app or import `.txt`/`.srt`. Plain-text format: `[start - end] subtitle text`, for example `[00:00 - 00:02.5] မြစ်ကမ်းဘေးမှာ လမ်းလျှောက်လာတဲ့`. Supports `mm:ss`, `hh:mm:ss` and decimal seconds. Applying subtitles pauses and seeks the preview to zero so the first `00:00` cue is visible; the app uses every cue's own time in preview and export.
- Subtitles use clean text with no box or frame in a compact, centered, maximum two-line style. Drag the text directly on the preview to move it. Sliders provide size control from 8sp upward, saved color choices including black, an automatic contrasting text outline for readability, X/Y position and global timing delay. Export scales the selected font, color, line breaks and position from the measured preview canvas to 720p.
- The Voice Dubbing page provides a full-width top video preview, a synced voice timeline, and one recording card per subtitle. Record, stop, replay, replace, or remove each subtitle's human voice recording. When original video audio is muted, recorded subtitle voices follow the video timeline in preview and export.
- The editor automatically saves the current draft, including selected video/audio URIs, visual/audio settings, captions, subtitle text, timing, color, size, and position. Persisted document permissions allow the same project to reopen after the app is closed, similar to a recent-project draft workflow.
- Background music export is aligned to the video timeline: shorter music loops from time zero to the video duration, longer music is clipped at the video end, and the selected volume is applied during encoding.
- Generated subtitle voices keep their natural speaking speed. If speech exceeds its subtitle interval, only the tail is hard-trimmed; it is never time-compressed. Subtitle voice tracks are exported as separate parallel audio sequences, so overlapping subtitle intervals play simultaneously rather than dropping one of the voices.
- NC Voice style presets: the dubbing picker includes 13 Burmese character styles from NC Voice (children, cartoon, female and male styles). Styles reuse the four compatible Yelinvoice model packs, apply their pitch preset in the native offline engine, and download each base pack only once.
- The editor automatically saves the current draft, including selected video/audio URIs, visual/audio settings, captions, subtitle text, timing, color, size, and position. Persisted document permissions allow the same project to reopen after the app is closed, similar to a recent-project draft workflow.

The app also supports editable timed text and `.txt`/`.srt` import. Nara SAR model source and attribution: https://huggingface.co/yelin201875/nara-sar (Apache-2.0; powered by Nara SAR and based on Meta's omniASR-CTC-300M).

## Build

Open the repository in Android Studio (AGP 8.7.3, Kotlin 2.0.21, JDK 17) and build the `app` debug variant, or run:

```bash
./gradlew assembleDebug
```

The build creates one universal debug APK at `app/build/outputs/apk/debug/app-debug.apk`.

The app requests the Android `RECORD_AUDIO` permission when the first subtitle voice is recorded. Recordings are stored in the app's private files directory and are restored with the saved draft.

## Voice timeline (CapCut-style)

- Fixed white playhead; the timeline scrolls (with fling) under it. Tap ruler / filmstrip / empty lane to jump instantly; dragging scrubs and pauses playback.
- Pinch or use `−` / `+` to zoom. Ruler ticks and labels adapt to the zoom level.
- Subtitle track (tap a block to select + jump) and a Voice track with real audio waveforms.
- Voice clips: tap to select, drag to move, drag the white handles to trim the start or the end (non-destructive; original recording is kept). Magnetic snapping to the playhead, other clips and subtitle edges with a haptic tick.
- Clips cannot overlap their neighbours, so preview and export always match.
- Scrub seeks use keyframe seeking for speed, then an exact seek once the finger rests.
