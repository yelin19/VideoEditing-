package com.example.videoediting

/** A selectable voice style. Several NC Voice styles reuse one base model with a pitch offset. */
internal data class YelinvoiceVoiceOption(
    val id: String,
    val packId: String,
    val displayName: String,
    val pitchSemitones: Float = 0f,
)

internal val YelinvoiceVoiceOptions = listOf(
    YelinvoiceVoiceOption("cho-cho", "shoon", "ချိုချို · ကလေးမလေး", 5f),
    YelinvoiceVoiceOption("mya-mya", "thazin", "မြမြ · ကလေး ၇ နှစ်", 5f),
    YelinvoiceVoiceOption("phoe-kyi", "htet-myat", "ဖိုးကြည် · ကလေးယောက်ျားလေး", 5f),
    YelinvoiceVoiceOption("duck", "htet-myat", "ဘဲကလေး · ကာတွန်း", 8f),
    YelinvoiceVoiceOption("bird", "shoon", "ငှက်ကလေး · ကာတွန်း", 8f),
    YelinvoiceVoiceOption("khin-nwe", "shoon", "ခင်နွယ် · အမျိုးသမီး ကြည်လင်"),
    YelinvoiceVoiceOption("thida", "thazin", "သီတာ · အမျိုးသမီး နူးညံ့"),
    YelinvoiceVoiceOption("hnin-si", "shoon", "နှင်းဆီ · မိန်းကလေး ငယ်ရွယ်", 2f),
    YelinvoiceVoiceOption("sandar", "thazin", "စန္ဒာ · အမျိုးသမီး အသံနိမ့်", -2f),
    YelinvoiceVoiceOption("zeya", "htet-myat", "ဇေယျာ · အမျိုးသား"),
    YelinvoiceVoiceOption("thura", "ko-banyar", "သူရ · အမျိုးသား ရင့်ကျက်"),
    YelinvoiceVoiceOption("ko-man", "ko-banyar", "ကိုမာန် · အသက် ၃၅" , 2f),
    YelinvoiceVoiceOption("bhone-myint", "htet-myat", "ဘုန်းမြင့် · အမျိုးသား အသံနက်", -3f),
)

internal val YelinvoiceVoices = YelinvoiceVoiceOptions.map { it.id }
internal fun isYelinvoiceSelectableVoice(id: String): Boolean =
    id in YelinvoiceVoices || YelinvoiceVoicePacks.any { it.id == id }

internal fun yelinvoiceOption(id: String): YelinvoiceVoiceOption =
    YelinvoiceVoiceOptions.firstOrNull { it.id == id }
        ?: when (id) {
            "shoon" -> YelinvoiceVoiceOption(id, id, "Shoon")
            "thazin" -> YelinvoiceVoiceOption(id, id, "Thazin")
            "ko-banyar" -> YelinvoiceVoiceOption(id, id, "Ko Banyar")
            "htet-myat" -> YelinvoiceVoiceOption(id, id, "Htet Myat")
            else -> YelinvoiceVoiceOptions.first { it.id == "khin-nwe" }
        }

internal fun yelinvoicePackId(id: String): String = yelinvoiceOption(id).packId
internal fun yelinvoiceDisplayName(id: String): String = yelinvoiceOption(id).displayName
internal fun yelinvoicePitchSemitones(id: String): Float = yelinvoiceOption(id).pitchSemitones
