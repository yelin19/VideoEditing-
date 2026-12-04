# Yelinvoice integration notes

Verified external sources on 2026-12-04:

- Yelinvoice model card: https://huggingface.co/yelin201875/Yelinvoice
- Yelinvoice README: https://huggingface.co/yelin201875/Yelinvoice/raw/main/README.md
- Yelinvoice file tree/API: https://huggingface.co/api/models/yelin201875/Yelinvoice/tree/main?recursive=true
- Yelinvoice LICENSE: https://huggingface.co/yelin201875/Yelinvoice/raw/main/LICENSE
- Yelinvoice NOTICE: https://huggingface.co/yelin201875/Yelinvoice/raw/main/NOTICE
- Yelinvoice reference inference: https://huggingface.co/yelin201875/Yelinvoice/raw/main/synthesize.py
- SagaPyaw GitHub port: https://github.com/kowinhtike/SagaPyaw

Findings:

- Yelinvoice is Nara Mini v1, Burmese + English TTS, Apache-2.0, four voices: shoon, thazin, ko-banyar, htet-myat.
- Output is 24 kHz mono. Each voice has an ONNX encoder (~78 MB), ONNX decoder (~112 MB), and voice.json metadata; one voice is about 181 MB. Four voices are about 725 MB.
- The model's Python inference requires a Burmese/English frontend, token vocabulary, styles, encoder and decoder. It is not a plain Android TextToSpeech model that accepts raw text directly.
- SagaPyaw is an Apache-2.0 GitHub project that ports the same Nara Mini v1 frontend and ONNX inference to TypeScript/WASM. It reports exact phoneme/token/duration parity against the Python reference and exposes `SagaSynthesizer`, `encodeWav`, and browser model loading.
- SagaPyaw repository contains `dist/sagapyaw.mjs`, `web/vendor/ort.wasm.bundle.min.mjs`, `web/model-store.js`, and `web/player.js`; models are normally downloaded from Hugging Face at build/runtime and cached on device. It does not include model weights in Git.
- SagaPyaw NOTICE requires retaining Apache-2.0 attribution for Nara Mini v1, Kokoro, VoxCPM2, and SagaPyaw if redistributed.
- Practical Android integration route: embed the SagaPyaw JS/WASM bundle in an Android WebView/local asset bridge, package or build-download one selected voice model, call `SagaSynthesizer.synthesize(text)`, return WAV bytes to Kotlin, save generated audio into the app's subtitle-voice directory, and use the existing timeline/preview/export path. Packaging all four voices is too large; start with one default voice or download/cache a selected voice once.

Current Android project context:
- Repository: /home/ubuntu/VideoEditing-
- Current app uses Jetpack Compose and already has `onnxruntime-android` in app/build.gradle.kts, but the current native code does not yet implement Yelinvoice TTS.
- The current updated DubbingScreen supports voice files, offsets, trim starts/durations, synchronized preview/export, and a Record/Record again workflow.
