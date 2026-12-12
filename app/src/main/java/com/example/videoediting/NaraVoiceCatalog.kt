package com.example.videoediting

/** Nara-only voices. These IDs are intentionally separate from the four offline packs. */
internal val NaraVoiceOptions = listOf(
    YelinvoiceVoiceOption("u-hla-than", "nara", "U Hla Than · လူအို"),
    YelinvoiceVoiceOption("eaindar", "nara", "Eaindar · ဖွားအို"),
    YelinvoiceVoiceOption("dawdaw", "nara", "DawDaw · ဖွားအို"),
    YelinvoiceVoiceOption("nadi", "nara", "Nadi · မိန်းမပျို"),
    YelinvoiceVoiceOption("nara-thazin", "nara", "Thazin · မိန်းမပျို (Online)"),
    YelinvoiceVoiceOption("thiri", "nara", "Thiri · မိန်းမပျို"),
    YelinvoiceVoiceOption("naidar", "nara", "Naidar · မိန်းမပျို"),
    YelinvoiceVoiceOption("khin", "nara", "Khin · မိန်းမပျို"),
    YelinvoiceVoiceOption("kyaw-zaw", "nara", "Kyaw Zaw · လူလတ်ပိုင်း"),
    YelinvoiceVoiceOption("ko-lwin", "nara", "Ko Lwin · လူလတ်ပိုင်း"),
    YelinvoiceVoiceOption("meemee", "nara", "MeeMee · ကလေး(မ)"),
    YelinvoiceVoiceOption("kyipyar", "nara", "Kyipyar · ကလေး(မ)"),
    YelinvoiceVoiceOption("tharthar", "nara", "TharThar · ကလေး(ကျား)"),
)

internal val NaraVoiceIds = NaraVoiceOptions.map { it.id }
/** Voices returned by GET /api/v1/voices during this app session. */
internal var NaraRemoteVoiceOptions: List<YelinvoiceVoiceOption> = emptyList()
internal val NaraVoiceGroups = listOf(
    "လူအို" to listOf("u-hla-than"),
    "ဖွားအို" to listOf("eaindar", "dawdaw"),
    "မိန်းမပျို" to listOf("nadi", "nara-thazin", "thiri", "naidar", "khin"),
    "လူလတ်ပိုင်း" to listOf("kyaw-zaw", "ko-lwin"),
    "ကလေး(မ)" to listOf("meemee", "kyipyar"),
    "ကလေး(ကျား)" to listOf("tharthar")
)
internal fun naraVoiceOption(id: String): YelinvoiceVoiceOption? =
    (NaraRemoteVoiceOptions + NaraVoiceOptions).firstOrNull { it.id == id }
/** Internal id -> id sent to the Nara API ("nara-thazin" avoids clashing with the offline Thazin pack). */
internal fun naraApiVoiceId(id: String): String = if (id == "nara-thazin") "thazin" else id
internal fun isNaraSelectableVoice(id: String): Boolean =
    id in NaraVoiceIds || NaraRemoteVoiceOptions.any { it.id == id }
/** Online (Nara API) and offline (downloaded packs) voices are usable together. */
internal fun availableVoiceOptions(@Suppress("UNUSED_PARAMETER") online: Boolean = true): List<YelinvoiceVoiceOption> =
    (NaraRemoteVoiceOptions + NaraVoiceOptions).distinctBy { it.id } + YelinvoiceVoiceOptions
internal fun availableVoiceIds(online: Boolean): List<String> =
    availableVoiceOptions(online).map { it.id }
