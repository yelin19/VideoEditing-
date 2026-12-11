package com.example.videoediting

/** The original four selectable voices shared by the offline engine and Nara mini mode. */
internal data class YelinvoiceVoiceOption(
    val id: String,
    val packId: String,
    val displayName: String,
    val pitchSemitones: Float = 0f,
)

internal val YelinvoiceVoiceOptions = listOf(
    YelinvoiceVoiceOption("shoon", "shoon", "Shoon"),
    YelinvoiceVoiceOption("thazin", "thazin", "Thazin"),
    YelinvoiceVoiceOption("ko-banyar", "ko-banyar", "Ko Banyar"),
    YelinvoiceVoiceOption("htet-myat", "htet-myat", "Htet Myat"),
)

internal val YelinvoiceVoices = YelinvoiceVoiceOptions.map { it.id }
internal fun isYelinvoiceSelectableVoice(id: String): Boolean =
    id in YelinvoiceVoices || YelinvoiceVoicePacks.any { it.id == id } || isNaraSelectableVoice(id)

internal fun yelinvoiceOption(id: String): YelinvoiceVoiceOption =
    YelinvoiceVoiceOptions.firstOrNull { it.id == id }
        ?: naraVoiceOption(id)
        ?: when (id) {
            "shoon" -> YelinvoiceVoiceOptions[0]
            "thazin" -> YelinvoiceVoiceOptions[1]
            "ko-banyar" -> YelinvoiceVoiceOptions[2]
            "htet-myat" -> YelinvoiceVoiceOptions[3]
            else -> YelinvoiceVoiceOptions.first { it.id == "shoon" }
        }

internal fun yelinvoicePackId(id: String): String = yelinvoiceOption(id).packId
internal fun yelinvoiceDisplayName(id: String): String = yelinvoiceOption(id).displayName
internal fun yelinvoicePitchSemitones(id: String): Float = yelinvoiceOption(id).pitchSemitones
