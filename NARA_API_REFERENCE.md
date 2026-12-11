# Nara Audio API reference

Source: https://naraaudio.app/developers
Documentation last updated: 2026-10-24 (as shown on the page)

The public developer page documents REST TTS/STT endpoints and API-key authentication. It does not document the MCP connector transport, JSON-RPC initialization, tool names, or the exact MCP response schema. Therefore an Android MCP client should not be implemented from the MCP URL format alone; the connector-specific protocol documentation or a tested MCP client implementation is required.

## Verified MCP endpoint behavior

On 2026-12-11, a user-provided MCP URL was tested without storing the credential in the repository. `GET` returns HTTP 405 and identifies the endpoint as MCP Streamable HTTP. `POST` accepts JSON-RPC 2.0. An `initialize` request returned protocol version `2025-06-18`, and `tools/list` exposed `list_voices` and `generate_speech` among the available tools.

The Android integration uses the endpoint only at runtime. It sends `initialize`, then invokes `tools/call` with `name: "generate_speech"`, `text`, `voice_id`, and `confirm: true` after the user taps Generate. The URL/key is stored only in the app's local preferences and is not embedded in source, GitHub, or the APK build. The app retains the existing REST proxy and offline modes.

The current app now has an optional Nara online mode, while the offline engine remains available and unchanged as a separate mode.

## Available models

- `nara-drama-1`: default Studio TTS; supports free-form English delivery directions and segments; WAV output; 1 credit per 20 characters; up to 5,000 characters; generated audio includes an inaudible watermark.
- `nara-mini-1`: realtime-style Myanmar TTS; plain text only; up to 2,000 characters; documented voices include `shoon`, `thazin`, `ko-banyar`, and `htet-myat`; 1 credit per 50 characters.
- `nara-mini-2`: streaming TTS; plain text only; up to 5,000 characters; stream output is raw 24 kHz mono signed 16-bit little-endian PCM; 1 credit per 300 characters.
- `nara-sar-1`: Myanmar/English speech-to-text; accepts WAV, FLAC, or OGG; up to 30 seconds per request; billing is based on audio duration and only successful requests are charged.

## Authentication and security

Use either `Authorization: Bearer nara_sk_...` or `x-api-key: nara_sk_...`. The API key must remain server-side and must not be embedded in the Android APK or called directly from browser/client-side code.

## Endpoints documented

- `POST https://naraaudio.app/api/v1/text-to-speech/{voice_id}` — TTS WAV response; supports `text`, optional `delivery`, optional `segments`, optional `async` for Studio mode.
- `POST https://naraaudio.app/api/v1/text-to-speech/{voice_id}` with `model: nara-mini-1` — plain-text realtime TTS.
- `POST https://naraaudio.app/api/v1/text-to-speech/{voice_id}` with `model: nara-mini-2, stream: true` — streaming PCM output.
- `POST https://naraaudio.app/api/v1/speech-to-text` — audio upload for transcription.
- `GET https://naraaudio.app/api/v1/voices` — voice metadata: voice ID, name, category, gender, description.
- `GET https://naraaudio.app/api/v1/user` — account balance and character/credit information.
- `GET https://naraaudio.app/api/v1/jobs/{job_id}` — async job status.
- `GET https://naraaudio.app/api/v1/jobs/{job_id}/audio` — completed async WAV download.

## Integration implications for VideoEditing-

The app supports both a server-side proxy URL and a user-configured direct REST base URL for Nara online mode. When direct REST mode is selected, the user supplies the API key at runtime in the app settings; it is stored only in local app preferences and is not embedded in source or the APK build. The client can send the selected voice ID and subtitle text using either `nara-drama-1` (rendered WAV) or `nara-mini-2` with `stream: true` (raw PCM). The Mini 2 path wraps the 24 kHz mono signed 16-bit PCM response into a WAV file before fitting it to the subtitle timeline. The existing offline engine remains available separately with the four original voice packs.

The proxy must provide `POST {baseUrl}/api/v1/text-to-speech/{voice_id}` and forward the request to Nara with the server-side key. The current implementation does not automatically retry a failed stream and does not embed a Nara key in the APK.
