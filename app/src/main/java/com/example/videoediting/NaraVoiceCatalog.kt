package com.example.videoediting

/** Nara-only voices. These IDs are intentionally separate from the four offline packs. */
internal val NaraVoiceOptions = listOf(
    YelinvoiceVoiceOption("u-hla-than", "nara", "U Hla Than · လူအို"),
    YelinvoiceVoiceOption("eaindar", "nara", "Eaindar · ဖွားအို"),
    YelinvoiceVoiceOption("nadi", "nara", "Nadi · မိန်းမပျို"),
    YelinvoiceVoiceOption("thazin", "nara", "Thazin · မိန်းမပျို"),
    YelinvoiceVoiceOption("thiri", "nara", "Thiri · မိန်းမပျို"),
    YelinvoiceVoiceOption("naidar", "nara", "Naidar · မိန်းမပျို"),
    YelinvoiceVoiceOption("khin", "nara", "Khin · မိန်းမပျို"),
    YelinvoiceVoiceOption("kyipyar", "nara", "KyiPyar · မိန်းမပျို"),
    YelinvoiceVoiceOption("kyaw-zaw", "nara", "Kyaw Zaw · လူလတ်ပိုင်း"),
    YelinvoiceVoiceOption("ko-lwin", "nara", "Ko Lwin · လူလတ်ပိုင်း"),
    YelinvoiceVoiceOption("tharthar", "nara", "TharThar · ကလေးငယ်"),
    YelinvoiceVoiceOption("meemee", "nara", "MeeMee · ကလေးငယ်"),
    YelinvoiceVoiceOption("dawdaw", "nara", "DawDaw · ဖွားအို / လူအို"),
)

internal val NaraVoiceIds = NaraVoiceOptions.map { it.id }
internal val NaraVoiceGroups = listOf(
    "လူအို / ဖွားအို" to listOf("u-hla-than", "dawdaw", "eaindar"),
    "မိန်းမပျို" to listOf("nadi", "thazin", "thiri", "naidar", "khin", "kyipyar"),
    "လူလတ်ပိုင်း" to listOf("kyaw-zaw", "ko-lwin"),
    "ကလေးငယ်" to listOf("tharthar", "meemee")
)
internal fun naraVoiceOption(id: String): YelinvoiceVoiceOption? = NaraVoiceOptions.firstOrNull { it.id == id }
internal fun isNaraSelectableVoice(id: String): Boolean = id in NaraVoiceIds
internal fun availableVoiceOptions(online: Boolean): List<YelinvoiceVoiceOption> =
    if (online) NaraVoiceOptions else YelinvoiceVoiceOptions
internal fun availableVoiceIds(online: Boolean): List<String> =
    availableVoiceOptions(online).map { it.id }
