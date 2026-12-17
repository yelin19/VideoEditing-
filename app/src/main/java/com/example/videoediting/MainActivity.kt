@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.videoediting

import android.content.ContentValues
import android.content.ClipData
import android.content.ClipboardManager
import androidx.media3.exoplayer.SeekParameters
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Movie
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaExtractor
import android.media.MediaCodec
import android.media.MediaFormat
import android.view.LayoutInflater
import android.view.TextureView
import android.widget.ImageView
import android.widget.Toast
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.core.view.WindowCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextureOverlay
import androidx.media3.effect.OverlaySettings
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EncoderSelector
import com.google.common.collect.ImmutableList
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteOrder
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Background = Color(0xFF10131B)
private val Panel = Color(0xFF1A1E29)
private val Accent = Color(0xFF9C7BFF)
private const val OUTPUT_WIDTH = 720
private const val OUTPUT_HEIGHT = 1280
private const val OUTPUT_VIDEO_BITRATE = 1_200_000
private const val OUTPUT_AUDIO_BITRATE = 96_000
private const val AUDIO_PART_DURATION_MS = 5 * 60 * 1000L
private const val SCRIPT_TRANSCRIPTION_PROMPT = """ဒီ video ရဲ့ audio ကို အကြိမ်ကြိမ်နားထောင်ပြီး မူရင်းစကားပြောကိုသာ တိတိကျကျ transcription ပြုလုပ်ပေးပါ။ Video ထဲက လှုပ်ရှားမှု၊ action၊ scene description များကို မယူပါနှင့်၊ မရေးပါနှင့်။ မကြားရတာကို မခန့်မှန်းပါနှင့်။ မူရင်း dialogue ကို ဘာသာမပြန်ပါနှင့်။

APK ထဲသို့ တိုက်ရိုက် paste လုပ်ရန် dialogue-only script ပဲ ထုတ်ပေးပါ။
Format ကို အတိအကျလိုက်နာပါ။ စက္ကန့်ကို မပတ်လည်ဘဲ millisecond ၃ လုံးအထိ ရေးပါ—
[MM:SS.mmm - MM:SS.mmm] Speaker: Original dialogue
ဥပမာ— [00:01.250 - 00:02.840] ChildGirl: Let me go.

Speaker label ကို APK က လက်ခံသော အောက်ပါ label များထဲမှသာ သုံးပါ—LeadMan, LeadWoman, SupportingMan, SupportingWoman, Man, Woman, ChildBoy, ChildGirl, Child, Elderly။ လူတစ်ယောက်ချင်းစီ၏ label ကို script တစ်ခုလုံးတွင် တစ်သမတ်တည်းထားပါ။
ဇာတ်ကောင်နှင့် Voice group ခွဲခြားပုံ—
1. အဓိကအမျိုးသားဇာတ်ကောင် (မင်းသား) ကို `LeadMan` ဟု သတ်မှတ်ပါ။
2. အဓိကအမျိုးသမီးဇာတ်ကောင် (မင်းသမီး) ကို `LeadWoman` ဟု သတ်မှတ်ပါ။
3. မင်းသားမဟုတ်သော အမျိုးသားဇာတ်ရံအားလုံးကို `SupportingMan` ဟု သတ်မှတ်ပါ။
4. မင်းသမီးမဟုတ်သော အမျိုးသမီးဇာတ်ရံအားလုံးကို `SupportingWoman` ဟု သတ်မှတ်ပါ။
5. APK တွင် voice style ၁၃ မျိုး ရှိပါသည်—`ချိုချို`, `မြမြ`, `ဖိုးကြည်`, `ဘဲကလေး`, `ငှက်ကလေး`, `ခင်နွယ်`, `သီတာ`, `နှင်းဆီ`, `စန္ဒာ`, `ဇေယျာ`, `သူရ`, `ကိုမာန်`, `ဘုန်းမြင့်`။ Transcription output တွင် voice style အမည်ကို မရေးပါနှင့်။ App ၏ default voice assignment သည် `LeadMan` → သူရ, `SupportingMan` → ဇေယျာ, `LeadWoman` → သီတာ, `SupportingWoman` → ခင်နွယ်, `ChildBoy` → ဖိုးကြည်, `ChildGirl` → ချိုချို, `Child` → မြမြ, `Elderly` → ဘုန်းမြင့် ဖြစ်ပြီး Voice assignment menu မှ နောက်ပိုင်းတွင် ပြောင်းရွေးနိုင်ပါသည်။ Voice အမည်များကို dialogue စာသား သို့မဟုတ် speaker label ထဲ မထည့်ပါနှင့်။
6. အုပ်စုကို ဇာတ်ကောင်၏ ဇာတ်လိုက်/ဇာတ်ရံအခန်းကဏ္ဍနှင့် dialogue ဆက်စပ်မှုအရ ခွဲပါ။ ကျား/မ အသံတူနေသည်ဆိုပြီး lead နှင့် supporting ကို group တစ်ခုတည်း မပေါင်းပါနှင့်။
7. လူနှစ်ယောက် သို့မဟုတ် ထိုထက်ပိုသော အမျိုးသားများ ပြောနေပါက လူတစ်ယောက်ကို `LeadMan`၊ အခြားလူကို `SupportingMan` ဟု ခွဲပါ။ အမျိုးသမီးနှစ်ယောက် သို့မဟုတ် ထိုထက်ပိုသော အမျိုးသမီးများ ပြောနေပါက လူတစ်ယောက်ကို `LeadWoman`၊ အခြားလူကို `SupportingWoman` ဟု ခွဲပါ။ ကလေးယောက်ျားလေးနှင့် ကလေးမလေးကို မရောပါနှင့်—`ChildBoy` နှင့် `ChildGirl` ကို သုံးပါ။ ထို့ကြောင့် ယောက်ျားနှစ်ယောက်၊ မိန်းမနှစ်ယောက်၊ ကလေးယောက်ျားလေးနှင့် ကလေးမလေးတို့အတွက် အသံများ သီးခြားရွေးနိုင်ပါမည်။
8. ဇာတ်ကောင်တစ်ဦးတည်း၏ cue အားလုံးတွင် သက်ဆိုင်ရာ label တစ်ခုတည်းကို တစ်သမတ်တည်းသုံးပါ။ အုပ်စုခွဲရာတွင် audio dialogue/context ကိုသာ အသုံးပြုပြီး visual, action, scene description များကို မသုံးပါနှင့်။ Role ကို dialogue မှ မသတ်မှတ်နိုင်ပြီး လူတစ်ယောက်တည်းသာ ရှိမှသာ အသံအရ `Man`, `Woman`, `Child`, `Elderly` label ကို fallback အဖြစ် သုံးပါ။
ဥပမာ—
[00:01.250 - 00:02.840] LeadMan: မင်းသား၏ မူရင်းစကား
[00:02.900 - 00:04.100] SupportingMan: အမျိုးသားဇာတ်ရံ၏ မူရင်းစကား
[00:04.150 - 00:05.500] LeadWoman: မင်းသမီး၏ မူရင်းစကား
[00:05.600 - 00:06.900] SupportingWoman: အမျိုးသမီးဇာတ်ရံ၏ မူရင်းစကား
ယောက်ျားနှစ်ယောက် ဥပမာ—
[00:01.000 - 00:02.000] LeadMan: ပထမယောက်ျား၏ စကား
[00:02.100 - 00:03.000] SupportingMan: ဒုတိယယောက်ျား၏ စကား
မိန်းမနှစ်ယောက် ဥပမာ—
[00:03.100 - 00:04.000] LeadWoman: ပထမမိန်းမ၏ စကား
[00:04.100 - 00:05.000] SupportingWoman: ဒုတိယမိန်းမ၏ စကား
အရေးကြီးသည်—ဇာတ်ကောင်၏ role ကို အရင်ဆုံးခွဲပါ။ ကလေးယောက်ျားလေးဟု သိသာလျှင် `ChildBoy`၊ ကလေးမလေးဟု သိသာလျှင် `ChildGirl`၊ ကျား/မ မသိနိုင်သော ကလေးကို `Child` ဟု သုံးပါ။ လူကြီး/အသက်ကြီးသူဟု သိသာလျှင် `Elderly` ကို သုံးပါ။ အရွယ်ရောက်သူဖြစ်လျှင် အမျိုးသားအသံကို `Man`၊ အမျိုးသမီးအသံကို `Woman` ဟု သုံးပါ။
မြန်မာ label ပါလာလျှင် APK နှင့်ကိုက်ညီအောင် ဒီ mapping ကို အတိအကျသုံးပါ— ကလေးယောက်ျားလေး/ကောင်လေး → ChildBoy, ကလေးမ/မိန်းကလေးငယ် → ChildGirl, ကျား/မ မသိနိုင်သော ကလေး → Child, ယောက်ျား/ကျား → Man, မိန်းမ/မ → Woman, လူကြီး/အဘိုး/အဘွား → Elderly။ Elderly ကို ကျား/မ မခွဲဘဲ လူကြီးအသံအတွက် voice တစ်မျိုးတည်းအဖြစ်ထားပါ။

အပိုင်း A စည်းမျဉ်းများ—
1. မူရင်းဘာသာစကား၊ မူရင်းစကားလုံး၊ စကားပြောပုံနှင့် အာမေဍိတ်များကို မပြောင်းပါနှင့်။ စကားလုံးမထည့်၊ မဖြုတ်ပါနှင့်။
2. စကားလုံးပထမဆုံးထွက်သည့် audio frame မှ start time၊ စကားသံလုံးဝရပ်သည့် frame မှ end time ကိုယူပါ။ စက္ကန့်ပြည့်သို့ မပတ်လည်ပါနှင့်။
3. Speaker တစ်ယောက်၏ စကားကို တစ်ကြောင်းတည်း မရှည်စေဘဲ speaker ပြောင်းခြင်း၊ pause ရှည်ခြင်း၊ sentence ပြတ်ခြင်းတိုင်း သီးခြား cue ခွဲပါ။
4. တစ်ချိန်တည်း လူ ၂ ယောက်ပြောလျှင် စာကြောင်း ၂ ကြောင်း သီးခြားရေးပြီး timestamp ထပ်ထားပါ။ ဘယ်သူ့ dialogue ကိုမှ မဖျက်ပါနှင့်။
5. အသံမရှင်းသော စကားလုံးတစ်လုံးရှိမှသာ [inaudible] ဟု ထည့်ပါ။ ကျန်စာသားကို မခန့်မှန်းဖြည့်ပါနှင့်။
6. Narrator သို့မဟုတ် စကားပြောသော တိရစ္ဆာန်ဇာတ်ကောင်ရှိလျှင် အသံအရ Man, Woman သို့မဟုတ် Elderly ကိုရွေးပြီး Narrator/Animal/Tiger label မသုံးပါနှင့်။ တိရစ္ဆာန်အမျိုးသားအသံကို Man၊ အမျိုးသမီးအသံကို Woman အဖြစ်သတ်မှတ်ပါ။ တိရစ္ဆာန်အသံတွင်လည်း အသက်ကြီးသည်ဟုသာ မရေးဘဲ အသံအရ ကျား/မ ကို ဦးစားပေးပါ။
7. တိရစ္ဆာန်က မပြောဘဲ လှုပ်ရှားမှုသာရှိလျှင် လုံးဝမရေးပါနှင့်။
8. Music၊ sound effect၊ background noise ကို dialogue အဖြစ် မရေးပါနှင့်။
9. အဆုံးတွင် Action၊ scene description၊ explanation၊ summary၊ translation မထည့်ပါနှင့်။ Timestamped dialogue script ပဲ ထုတ်ပေးပါ။"""
private const val SCRIPT_TRANSLATION_PROMPT = """အောက်ပါ timestamp ပါသော script ကို မြန်မာဘာသာသို့ ဘာသာပြန်ပေးပါ။

အဓိကလိုက်နာရန်—
1. Timestamp ကို လုံးဝမပြောင်းပါနှင့်။ [MM:SS.mmm - MM:SS.mmm] format နှင့် millisecond များကို အတိအကျထိန်းသိမ်းပါ။
2. LeadMan, LeadWoman, SupportingMan, SupportingWoman, Man, Woman, ChildBoy, ChildGirl, Child, Elderly speaker label များကို မပြောင်းပါနှင့်။ Role-specific label များကိုလည်း မူရင်းအတိုင်း ထိန်းသိမ်းပါ။
3. ယောက်ျားနှစ်ယောက် သို့မဟုတ် မိန်းမနှစ်ယောက်၏ dialogue များ ရှိပါက မူရင်း speaker ခွဲခြားမှုကို မပေါင်းပါနှင့်။ ယောက်ျားများအတွက် `LeadMan` နှင့် `SupportingMan`၊ မိန်းမများအတွက် `LeadWoman` နှင့် `SupportingWoman` label များကို မူရင်းအတိုင်း ထိန်းသိမ်းပါ။ ကလေးယောက်ျားလေးနှင့် ကလေးမလေးကိုလည်း မပေါင်းပါနှင့်—`ChildBoy` နှင့် `ChildGirl` ကို အတိုင်းထားပါ။ လူတစ်ယောက်ချင်းစီကို label တစ်ခုတည်းဖြင့် တစ်သမတ်တည်းထားပါ။
4. မြန်မာ speaker label ပါလာလျှင် APK mapping ကို ထိန်းသိမ်းပါ— ကလေးယောက်ျားလေး/ကောင်လေး → ChildBoy, ကလေးမ/မိန်းကလေးငယ် → ChildGirl, ကျား/မ မသိနိုင်သော ကလေး → Child, ယောက်ကျားလေး/ကျား → Man, မ/မိန်းမ → Woman, အဘိုး/အဘွား/လူကြီး → Elderly။ Elderly label ကို ကျား/မ မခွဲဘဲ အတိုင်းထားပါ။
5. Speaker label မည်သို့ပင်ဖြစ်စေ dialogue အားလုံးကို မူရင်းအဓိပ္ပာယ်မပျောက်အောင် မြန်မာလို သဘာဝကျကျ ဘာသာပြန်ပါ။
6. Speaker label များကို APK နှင့်ကိုက်ညီစေရန် လုံးဝမပြောင်းပါနှင့်။ `LeadMan`, `LeadWoman`, `SupportingMan`, `SupportingWoman`, `Man`, `Woman`, `ChildBoy`, `ChildGirl`, `Child`, `Elderly` ကို အတိအကျထားပါ။
7. ဘာသာပြန်စာသားကို သဘာဝကျပြီး အဓိပ္ပာယ်ပြည့်စုံစွာ ရေးပါ။ မလိုအပ်သော စကားလုံးအပိုများ မထည့်ပါနှင့်။ သတ်မှတ် subtitle အချိန်ထက် အသံရှည်လာပါက စာသားကို အတင်းမဖြတ်ဘဲ မူရင်း speed အတိုင်း အဆုံးထိဖတ်နိုင်ရမည်။
8. Timestamp ထပ်နေသော dialogue များကို မဖျက်ပါနှင့်။ စာကြောင်းအားလုံးကို မူရင်းအစီအစဉ်အတိုင်း ထားပါ။
9. Subtitle အချိန်ကျော်လွန်သွားလျှင်လည်း ဘာသာပြန်စာသားကို မဖြတ်ပါနှင့်၊ အသံ speed မမြှင့်ပါနှင့်။ မူရင်းအမြန်နှုန်းအတိုင်း အဆုံးထိဖတ်ပါမည်။
10. အဆုံးတွင် explanation၊ summary၊ English ပြန်စာ မထည့်ပါနှင့်။ Speaker label များမပြောင်းထားသော timestamped script ပဲ ထုတ်ပေးပါ။

ထုတ်ပေးရမည့် format—
[00:00 - 00:01] ChildGirl: မြန်မာဘာသာပြန်စာသား
[00:01 - 00:02] Man: မြန်မာဘာသာပြန်စာသား
[00:02 - 00:03] LeadMan: မြန်မာဘာသာပြန်စာသား
[00:03 - 00:04] SupportingMan: မြန်မာဘာသာပြန်စာသား
[00:02 - 00:05] Woman: မြန်မာဘာသာပြန်စာသား
[00:05 - 00:07] Elderly: မြန်မာဘာသာပြန်စာသား"""
private data class BlurRect(val x: Float = .22f, val y: Float = .70f, val w: Float = .56f, val h: Float = .11f)
private data class LogoPosition(val x: Float = .86f, val y: Float = .92f)
internal enum class SpeakerType(val label: String) {
    LEAD_MALE("LeadMan"), LEAD_FEMALE("LeadWoman"),
    SUPPORTING_MALE("SupportingMan"), SUPPORTING_FEMALE("SupportingWoman"),
    MAN("Man"), WOMAN("Woman"), CHILD_BOY("ChildBoy"), CHILD_GIRL("ChildGirl"), CHILD("Child"), ELDERLY("Elderly"), UNKNOWN("Unknown")
}
internal data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speaker: SpeakerType = SpeakerType.UNKNOWN
)
private data class EditorPreset(
    val mirror: Boolean,
    val zoom: Float,
    val warmEnabled: Boolean,
    val warmAmount: Float,
    val borderColorHex: String,
    val muteOriginal: Boolean,
    val videoAudioVolume: Float,
    val replacementAudioEnabled: Boolean,
    val replacementAudioVolume: Float,
    val blurEnabled: Boolean,
    val blurRect: BlurRect,
    val blurStrength: Float,
    val logoPosition: LogoPosition,
    val logoScale: Float,
    val scrollingCaption: String,
    val subtitleScript: String,
    val subtitleOffsetMs: Float,
    val subtitleFontSp: Float,
    val subtitleColorHex: String,
    val subtitlePositionX: Float,
    val subtitlePositionY: Float
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.rgb(12, 15, 23)
        window.navigationBarColor = AndroidColor.rgb(12, 15, 23)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    onPrimary = Color.White,
                    secondary = Color(0xFF62E8FF),
                    background = Background,
                    onBackground = Color.White,
                    surface = Panel,
                    surfaceVariant = Color(0xFF232938),
                    onSurface = Color.White,
                    onSurfaceVariant = Color(0xFFB7BED0),
                    outline = Color(0xFF3D465A)
                ),
                shapes = Shapes(
                    small = RoundedCornerShape(10.dp),
                    medium = RoundedCornerShape(14.dp),
                    large = RoundedCornerShape(18.dp)
                )
            ) { EditorScreen() }
        }
    }
}

@Composable
@kotlin.OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun EditorScreen() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val screenScope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("video_editing", Context.MODE_PRIVATE) }
    val logoPrefsInitialized = remember(prefs) {
        if (!prefs.getBoolean("china_ai_default_logo_v1", false)) {
            prefs.edit().remove("custom_logo_path").putBoolean("china_ai_default_logo_v1", true).apply()
        }
        true
    }
    var savedLogo by remember(logoPrefsInitialized) { mutableStateOf<File?>(null) }
    LaunchedEffect(logoPrefsInitialized) {
        savedLogo = withContext(Dispatchers.IO) { readValidLogo(prefs) }
    }
    val bundledLogo by produceState<File?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { runCatching { copyBundledLogo(context) }.getOrNull() }
    }
    val activeLogo = savedLogo ?: bundledLogo
    var editingPresets by remember { mutableStateOf(loadEditingPresets(prefs)) }
    val savedDraftSubtitleScript = remember { prefs.getString("draft_subtitle_script", "") ?: "" }
    var selectedPresetName by remember { mutableStateOf<String?>(null) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var videoUri by remember { mutableStateOf(prefs.getString("draft_video_uri", null)?.let(Uri::parse)) }
    var audioUri by remember { mutableStateOf(prefs.getString("draft_audio_uri", null)?.let(Uri::parse)) }
    var mirror by remember { mutableStateOf(prefs.getBoolean("draft_mirror", false)) }
    var zoom by remember { mutableFloatStateOf(prefs.getFloat("draft_zoom", 1.08f)) }
    var warmEnabled by remember { mutableStateOf(prefs.getBoolean("draft_warm_enabled", true)) }
    var warmAmount by remember { mutableFloatStateOf(prefs.getFloat("draft_warm_amount", .30f)) }
    var muteOriginal by remember { mutableStateOf(prefs.getBoolean("draft_mute_original", true)) }
    var videoAudioVolume by remember { mutableFloatStateOf(prefs.getFloat("draft_video_volume", .8f)) }
    var replacementAudioEnabled by remember { mutableStateOf(prefs.getBoolean("draft_audio_enabled", true)) }
    var replacementAudioVolume by remember { mutableFloatStateOf(prefs.getFloat("draft_audio_volume", .9f)) }
    var blurEnabled by remember { mutableStateOf(prefs.getBoolean("draft_blur_enabled", true)) }
    var blurRect by remember { mutableStateOf(BlurRect(
        prefs.getFloat("draft_blur_x", .22f), prefs.getFloat("draft_blur_y", .70f),
        prefs.getFloat("draft_blur_w", .56f), prefs.getFloat("draft_blur_h", .11f)
    )) }
    var blurStrength by remember { mutableFloatStateOf(prefs.getFloat("draft_blur_strength", .92f)) }
    var logoPosition by remember { mutableStateOf(LogoPosition(prefs.getFloat("logo_x", .86f), prefs.getFloat("logo_y", .92f))) }
    var logoScale by remember { mutableFloatStateOf(prefs.getFloat("logo_scale", 1f).coerceIn(.4f, 2.2f)) }
    var borderColorHex by remember { mutableStateOf(prefs.getString("border_color", "#9C7BFF") ?: "#9C7BFF") }
    var scrollingCaption by remember { mutableStateOf(prefs.getString("draft_scrolling_caption", prefs.getString("scrolling_caption", "")) ?: "") }
    var subtitleCues by remember { mutableStateOf(if (savedDraftSubtitleScript.isBlank()) emptyList() else runCatching { parseSubtitleScript(savedDraftSubtitleScript) }.getOrDefault(emptyList())) }
    var subtitleScript by remember { mutableStateOf(savedDraftSubtitleScript) }
    var subtitleOffsetMs by remember { mutableFloatStateOf(prefs.getFloat("draft_subtitle_offset", 0f)) }
    var subtitleFontSp by remember { mutableFloatStateOf(prefs.getFloat("draft_subtitle_font", 12f)) }
    var subtitleColorHex by remember { mutableStateOf(prefs.getString("draft_subtitle_color", prefs.getString("subtitle_color", "#FFFFFF")) ?: "#FFFFFF") }
    var subtitlePositionX by remember { mutableFloatStateOf(prefs.getFloat("draft_subtitle_x", .5f)) }
    var subtitlePositionY by remember { mutableFloatStateOf(prefs.getFloat("draft_subtitle_y", .83f)) }
    var voiceTracks by remember { mutableStateOf(loadVoiceTracks(prefs)) }
    var voiceOffsets by remember { mutableStateOf(loadVoiceOffsets(prefs)) }
    var voiceTrimDurations by remember { mutableStateOf(loadVoiceTrimDurations(prefs)) }
    var voiceTrimStarts by remember { mutableStateOf(loadVoiceTrimStarts(prefs)) }
    var voiceSelections by remember { mutableStateOf(loadVoiceSelections(prefs)) }
    var voiceSpeeds by remember { mutableStateOf(loadVoiceSpeeds(prefs)) }
    var subtitlePreviewRestartKey by remember { mutableIntStateOf(0) }
    var subtitleSeekRequestKey by remember { mutableIntStateOf(0) }
    var showDubbingScreen by remember { mutableStateOf(false) }
    var previewCanvasWidthPx by remember { mutableFloatStateOf(0f) }
    var previewPositionMs by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }
    var tempOutput by remember { mutableStateOf<File?>(null) }
    var extractingAudio by remember { mutableStateOf(false) }
    var audioExtractionProgress by remember { mutableFloatStateOf(0f) }
    var activeAudioTransformer by remember { mutableStateOf<Transformer?>(null) }
    var audioTempOutput by remember { mutableStateOf<File?>(null) }
    var audioExtractionPart by remember { mutableIntStateOf(0) }
    var audioExtractionPartCount by remember { mutableIntStateOf(0) }
    var extractedAudioUris by remember {
        mutableStateOf(
            prefs.getString("extracted_audio_uris", "")
                ?.lineSequence()
                ?.filter(String::isNotBlank)
                ?.map(Uri::parse)
                ?.toList()
                .orEmpty()
        )
    }
    var geminiApiKey by remember { mutableStateOf(prefs.getString("gemini_api_key", "") ?: "") }
    var geminiBusy by remember { mutableStateOf(false) }
    var geminiStage by remember { mutableStateOf("") }

    fun resetEditorAfterExport() {
        videoUri = null
        audioUri = null
        mirror = false
        zoom = 1.08f
        warmEnabled = true
        warmAmount = .30f
        muteOriginal = true
        videoAudioVolume = .8f
        replacementAudioEnabled = true
        replacementAudioVolume = .9f
        blurEnabled = true
        blurRect = BlurRect()
        blurStrength = .92f
        logoPosition = LogoPosition()
        logoScale = 1f
        borderColorHex = "#9C7BFF"
        scrollingCaption = ""
        subtitleScript = ""
        subtitleCues = emptyList()
        subtitleOffsetMs = 0f
        subtitleFontSp = 12f
        subtitleColorHex = "#FFFFFF"
        subtitlePositionX = .5f
        subtitlePositionY = .83f
        voiceTracks = emptyMap()
        voiceOffsets = emptyMap()
        voiceTrimDurations = emptyMap()
        voiceTrimStarts = emptyMap()
        voiceSelections = emptyMap()
        voiceSpeeds = emptyMap()
        extractedAudioUris = emptyList()
        previewPositionMs = 0L
        subtitlePreviewRestartKey++
        showDubbingScreen = false
        selectedPresetName = null
        prefs.edit().apply {
            listOf(
                "draft_video_uri", "draft_audio_uri", "draft_mirror", "draft_zoom",
                "draft_warm_enabled", "draft_warm_amount", "draft_mute_original", "draft_video_volume",
                "draft_audio_enabled", "draft_audio_volume", "draft_blur_enabled", "draft_blur_x",
                "draft_blur_y", "draft_blur_w", "draft_blur_h", "draft_blur_strength",
                "draft_scrolling_caption", "draft_subtitle_script", "draft_subtitle_offset",
                "draft_subtitle_font", "draft_subtitle_color", "draft_subtitle_x", "draft_subtitle_y",
                "draft_voice_tracks", "draft_voice_offsets", "draft_voice_trim_durations",
                "draft_voice_trim_starts", "draft_voice_selections", "draft_voice_speeds",
                "extracted_audio_uris", "gemini_checkpoint_audio_key", "gemini_checkpoint_completed_parts", "gemini_checkpoint_script",
                "border_color", "scrolling_caption", "subtitle_color", "logo_x", "logo_y", "logo_scale"
            ).forEach(::remove)
            apply()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) runCatching { saveLogoPermanently(context, uri) }
            .onSuccess { file ->
                savedLogo = file
                logoPosition = LogoPosition()
                logoScale = 1f
                prefs.edit().putString("custom_logo_path", file.absolutePath).putFloat("logo_x", logoPosition.x).putFloat("logo_y", logoPosition.y).putFloat("logo_scale", 1f)
                    .remove("logo_crop_x").remove("logo_crop_y").remove("logo_crop_w").remove("logo_crop_h").apply()
            }
            .onFailure { message = it.message ?: "Couldn't save that image. Choose a PNG, JPG, or GIF." }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            videoUri = uri; previewPositionMs = 0L; subtitlePreviewRestartKey++
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        audioUri = uri
        if (uri != null) replacementAudioEnabled = true
    }
    fun extractOriginalAudio() {
        val source = videoUri
        if (source == null) { message = "Choose a video first."; return }
        if (exporting || extractingAudio) return
        extractingAudio = true
        audioExtractionProgress = 0f
        audioExtractionPart = 0
        audioExtractionPartCount = 0
        extractedAudioUris = emptyList()
        prefs.edit()
            .remove("extracted_audio_uris")
            .remove("gemini_checkpoint_audio_key")
            .remove("gemini_checkpoint_completed_parts")
            .remove("gemini_checkpoint_script")
            .apply()
        val batchId = UUID.randomUUID().toString().take(8)
        val savedParts = mutableListOf<String>()

        fun startAudioPart(partIndex: Int, durationMs: Long, partCount: Int) {
            val startMs = partIndex * AUDIO_PART_DURATION_MS
            val endMs = minOf(startMs + AUDIO_PART_DURATION_MS, durationMs)
            val temp = File(context.cacheDir, "audio-$batchId-part-${partIndex + 1}.m4a")
            audioTempOutput = temp
            audioExtractionPart = partIndex + 1
            runCatching {
                val clippedMedia = MediaItem.Builder()
                    .setUri(source)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(startMs)
                            .setEndPositionMs(endMs)
                            .build()
                    )
                    .build()
                val audioItem = EditedMediaItem.Builder(clippedMedia)
                    .setRemoveVideo(true)
                    .build()
                val composition = Composition.Builder(EditedMediaItemSequence.Builder(audioItem).build()).build()
                val transformer = Transformer.Builder(context)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            activeAudioTransformer = null
                            screenScope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        saveAudioToMusic(context, temp, batchId, partIndex + 1, partCount)
                                    }
                                }.onSuccess { uri ->
                                    withContext(Dispatchers.IO) { temp.delete() }
                                    savedParts += uri.toString()
                                    audioTempOutput = null
                                    if (partIndex + 1 < partCount) {
                                        startAudioPart(partIndex + 1, durationMs, partCount)
                                    } else {
                                        extractingAudio = false
                                        audioExtractionProgress = 1f
                                        audioExtractionPart = partCount
                                        extractedAudioUris = savedParts.map(Uri::parse)
                                        prefs.edit().putString("extracted_audio_uris", savedParts.joinToString("\n")).apply()
                                        val resultText = savedParts.joinToString("\n")
                                        Toast.makeText(context, "$partCount audio part(s) saved to Documents/yelin/audio", Toast.LENGTH_LONG).show()
                                        message = "Original audio split into $partCount M4A part(s), up to 5 minutes each, and saved to Documents/yelin/audio.\n$resultText"
                                    }
                                }.onFailure {
                                    Log.e("VideoEditing", "Audio part ${partIndex + 1} could not be saved", it)
                                    withContext(Dispatchers.IO) { temp.delete() }
                                    audioTempOutput = null
                                    extractingAudio = false
                                    message = "Audio part ${partIndex + 1}/$partCount could not be saved: ${exportErrorDetail(it)}. ${savedParts.size} earlier part(s), if any, remain saved in Documents/yelin/audio."
                                }
                            }
                        }

                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            Log.e("VideoEditing", "Audio part ${partIndex + 1} extraction failed with code ${exportException.errorCode}", exportException)
                            activeAudioTransformer = null
                            temp.delete()
                            audioTempOutput = null
                            extractingAudio = false
                            message = "Audio part ${partIndex + 1}/$partCount extraction failed (code ${exportException.errorCode}): ${exportErrorDetail(exportException)}"
                        }
                    })
                    .build()
                activeAudioTransformer = transformer
                transformer.start(composition, temp.absolutePath)
            }.onFailure {
                temp.delete()
                audioTempOutput = null
                activeAudioTransformer = null
                extractingAudio = false
                message = "Couldn't extract audio part ${partIndex + 1}/$partCount: ${exportErrorDetail(it)}. ${savedParts.size} earlier part(s), if any, remain saved in Documents/yelin/audio."
            }
        }

        screenScope.launch {
            runCatching {
                check(withContext(Dispatchers.IO) { mediaContainsAudioTrack(context, source) }) {
                    "The selected video does not contain an audio track."
                }
                val durationMs = withContext(Dispatchers.IO) { mediaDurationMs(context, source) }
                check(durationMs > 0L) { "Could not determine the selected video's duration." }
                val partCount = ((durationMs + AUDIO_PART_DURATION_MS - 1L) / AUDIO_PART_DURATION_MS).toInt()
                audioExtractionPartCount = partCount
                startAudioPart(0, durationMs, partCount)
            }.onFailure {
                audioTempOutput?.delete()
                audioTempOutput = null
                activeAudioTransformer = null
                extractingAudio = false
                message = "Couldn't extract audio: ${exportErrorDetail(it)}"
            }
        }
    }
    fun generateGeminiScript() {
        val key = geminiApiKey.trim()
        if (key.isBlank()) { message = "Gemini API key ကို အရင်ထည့်ပြီး Save လုပ်ပါ။"; return }
        val audioUris = extractedAudioUris
        if (audioUris.isEmpty()) {
            message = "အရင်ဆုံး Extract original audio ကိုနှိပ်ပြီး audio သိမ်းပါ။ ပြီးမှ Gemini script ကို ကိုယ်တိုင်နှိပ်ပါ။"
            return
        }
        if (geminiBusy || exporting || extractingAudio) return
        geminiBusy = true; geminiStage = "Gemini script"
        screenScope.launch {
            val audioKey = audioUris.joinToString("|") { it.toString() }
            val savedKey = prefs.getString("gemini_checkpoint_audio_key", null)
            val mergedCues = mutableListOf<SubtitleCue>().apply {
                if (savedKey == audioKey) {
                    prefs.getString("gemini_checkpoint_script", null)?.let { savedScript ->
                        addAll(runCatching { parseSubtitleScript(savedScript) }.getOrDefault(emptyList()))
                    }
                }
            }
            val savedCompleted = if (savedKey == audioKey) {
                prefs.getInt("gemini_checkpoint_completed_parts", 0).coerceIn(0, audioUris.size)
            } else 0
            val formatCues: (List<SubtitleCue>) -> String = { cues ->
                cues.sortedBy { it.startMs }.joinToString("\n") { cue ->
                    val label = cue.speaker.takeUnless { it == SpeakerType.UNKNOWN }?.label
                    "[${formatSubtitleTime(cue.startMs)} - ${formatSubtitleTime(cue.endMs)}] " +
                        (if (label == null) cue.text else "$label: ${cue.text}")
                }
            }
            runCatching {
                for (partIndex in savedCompleted until audioUris.size) {
                    val audioUri = audioUris[partIndex]
                    geminiStage = "Gemini script ${partIndex + 1}/${audioUris.size}"
                    val temp = File(context.cacheDir, "gemini-audio-${UUID.randomUUID()}.m4a")
                    try {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(audioUri)?.use { input ->
                                temp.outputStream().use(input::copyTo)
                            } ?: error("Extracted audio part ${partIndex + 1} could not be opened.")
                        }
                        val segmentOffsetMs = partIndex * AUDIO_PART_DURATION_MS
                        val segmentPrompt = """$SCRIPT_TRANSCRIPTION_PROMPT

This is audio segment ${partIndex + 1} of ${audioUris.size}.
Return timestamps relative to the beginning of this segment (00:00.000), not relative to the full video.
The app will add the segment offset (${formatSubtitleTime(segmentOffsetMs)}) after receiving your response.
Do not omit dialogue at the beginning or end of this segment."""
                        var lastError: Throwable? = null
                        var rawScript: String? = null
                        for (attempt in 1..3) {
                            try {
                                geminiStage = "Gemini part ${partIndex + 1}/${audioUris.size} · attempt $attempt/3"
                                rawScript = GeminiApiClient(key).transcribeAudio(temp, "audio/mp4", segmentPrompt)
                                lastError = null
                                break
                            } catch (error: Throwable) {
                                lastError = error
                                if (attempt < 3) delay(1_000L * (1L shl (attempt - 1)))
                            }
                        }
                        lastError?.let { throw IllegalStateException("Part ${partIndex + 1} failed after 3 retries: ${it.message}", it) }
                        val completedScript = rawScript ?: error("Part ${partIndex + 1} returned no script.")
                        parseSubtitleScript(completedScript).forEach { cue ->
                            mergedCues += cue.copy(
                                startMs = cue.startMs + segmentOffsetMs,
                                endMs = cue.endMs + segmentOffsetMs
                            )
                        }
                        prefs.edit()
                            .putString("gemini_checkpoint_audio_key", audioKey)
                            .putInt("gemini_checkpoint_completed_parts", partIndex + 1)
                            .putString("gemini_checkpoint_script", formatCues(mergedCues))
                            .apply()
                    } finally {
                        temp.delete()
                    }
                }
                mergedCues.sortedBy { it.startMs }
            }.onSuccess { cues ->
                subtitleScript = formatCues(cues)
                subtitleCues = cues
                voiceTracks = emptyMap(); voiceOffsets = emptyMap(); voiceTrimDurations = emptyMap(); voiceTrimStarts = emptyMap()
                message = "Gemini script ပြီးပါပြီ။ ${cues.size} cues ကို ${audioUris.size} audio parts ကနေ ပေါင်းပြီးပါပြီ။ အောက်က Translate ကိုနှိပ်ပါ။"
                prefs.edit().remove("gemini_checkpoint_audio_key").remove("gemini_checkpoint_completed_parts").remove("gemini_checkpoint_script").apply()
            }.onFailure {
                subtitleScript = formatCues(mergedCues)
                subtitleCues = mergedCues.sortedBy { it.startMs }
                message = "Gemini script ရပ်သွားပါပြီ: ${it.message}. Gemini script ကို ပြန်နှိပ်ရင် ကျန်တဲ့ part ကနေ ဆက်လုပ်ပါမယ်။"
            }
            geminiBusy = false
            geminiStage = ""
        }
    }

    fun translateWithGemini() {
        val key = geminiApiKey.trim()
        if (key.isBlank()) { message = "Gemini API key ကို အရင်ထည့်ပြီး Save လုပ်ပါ။"; return }
        if (subtitleScript.isBlank()) { message = "အရင်ဆုံး Gemini script ထုတ်ပါ။"; return }
        if (geminiBusy) return
        geminiBusy = true; geminiStage = "Gemini translation"
        screenScope.launch {
            val sourceCues = runCatching { parseSubtitleScript(subtitleScript) }.getOrElse {
                message = "Translation မလုပ်နိုင်ပါ: ${it.message}"
                geminiBusy = false; geminiStage = ""
                return@launch
            }
            val chunks = sourceCues.chunked(40)
            val sourceKey = subtitleScript.hashCode().toString()
            val savedKey = prefs.getString("gemini_translation_source_key", null)
            val translatedCues = mutableListOf<SubtitleCue>().apply {
                if (savedKey == sourceKey) {
                    prefs.getString("gemini_translation_partial_script", null)?.let { savedScript ->
                        addAll(runCatching { parseSubtitleScript(savedScript) }.getOrDefault(emptyList()))
                    }
                }
            }
            val savedCompleted = if (savedKey == sourceKey) {
                prefs.getInt("gemini_translation_completed_chunks", 0).coerceIn(0, chunks.size)
            } else 0
            val formatCues: (List<SubtitleCue>) -> String = { cues ->
                cues.sortedBy { it.startMs }.joinToString("\n") { cue ->
                    val label = cue.speaker.takeUnless { it == SpeakerType.UNKNOWN }?.label
                    "[${formatSubtitleTime(cue.startMs)} - ${formatSubtitleTime(cue.endMs)}] " +
                        (if (label == null) cue.text else "$label: ${cue.text}")
                }
            }
            runCatching {
                for (chunkIndex in savedCompleted until chunks.size) {
                    val chunk = chunks[chunkIndex]
                    val chunkScript = formatCues(chunk)
                    val translationPrompt = """$SCRIPT_TRANSLATION_PROMPT

This is translation chunk ${chunkIndex + 1} of ${chunks.size}.
Translate every line in SOURCE SCRIPT exactly once.
Keep every timestamp and speaker label unchanged. Return only the timestamped translated script.

SOURCE SCRIPT:
$chunkScript"""
                    var lastError: Throwable? = null
                    var translatedChunk: String? = null
                    for (attempt in 1..3) {
                        try {
                            geminiStage = "Translation ${chunkIndex + 1}/${chunks.size} · attempt $attempt/3"
                            translatedChunk = GeminiApiClient(key).translateScript("", translationPrompt)
                            lastError = null
                            break
                        } catch (error: Throwable) {
                            lastError = error
                            if (attempt < 3) delay(1_000L * (1L shl (attempt - 1)))
                        }
                    }
                    lastError?.let { throw IllegalStateException("Translation chunk ${chunkIndex + 1} failed after 3 retries: ${it.message}", it) }
                    val completedChunk = translatedChunk ?: error("Translation chunk ${chunkIndex + 1} returned no text.")
                    translatedCues += parseSubtitleScript(completedChunk)
                    prefs.edit()
                        .putString("gemini_translation_source_key", sourceKey)
                        .putInt("gemini_translation_completed_chunks", chunkIndex + 1)
                        .putString("gemini_translation_partial_script", formatCues(translatedCues))
                        .apply()
                }
                translatedCues.sortedBy { it.startMs }
            }.onSuccess { cues ->
                subtitleScript = formatCues(cues)
                subtitleCues = cues
                voiceTracks = emptyMap(); voiceOffsets = emptyMap(); voiceTrimDurations = emptyMap(); voiceTrimStarts = emptyMap()
                prefs.edit().remove("gemini_translation_source_key").remove("gemini_translation_completed_chunks").remove("gemini_translation_partial_script").apply()
                message = "ဘာသာပြန်ပြီးပါပြီ။ Voice Dubbing ထဲဝင်ပြီး All Generate voice ကိုနှိပ်ပါ။"
            }.onFailure {
                subtitleScript = formatCues(translatedCues)
                subtitleCues = translatedCues.sortedBy { it.startMs }
                message = "ဘာသာပြန်မှု ရပ်သွားပါပြီ: ${it.message}. Translate ကို ပြန်နှိပ်ရင် ကျန်တဲ့ chunk ကနေ ဆက်လုပ်ပါမယ်။"
            }
            geminiBusy = false; geminiStage = ""
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("Subtitle file could not be opened")
        }.onSuccess { text ->
            runCatching { parseSubtitleScript(text) }
                .onSuccess { cues -> voiceTracks = emptyMap(); voiceOffsets = emptyMap(); voiceTrimDurations = emptyMap(); voiceTrimStarts = emptyMap(); subtitleScript = text; subtitleCues = cues; previewPositionMs = 0L; subtitlePreviewRestartKey++; message = "Loaded ${cues.size} subtitle lines. Adjust the text, timing, size or position below." }
                .onFailure { message = it.message ?: "Could not read this subtitle file." }
        }.onFailure { message = it.message ?: "Could not open this subtitle file." }
    }

    LaunchedEffect(exporting, activeTransformer, extractingAudio, activeAudioTransformer) {
        while (isActive && (exporting || extractingAudio)) {
            activeTransformer?.let { current ->
                val holder = ProgressHolder()
                if (current.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) progress = holder.progress / 100f
            }
            activeAudioTransformer?.let { current ->
                val holder = ProgressHolder()
                if (current.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val totalParts = audioExtractionPartCount.coerceAtLeast(1)
                    audioExtractionProgress = ((audioExtractionPart - 1).coerceAtLeast(0) + holder.progress / 100f) / totalParts
                }
            }
            delay(500)
        }
    }

    LaunchedEffect(videoUri, audioUri, mirror, zoom, warmEnabled, warmAmount, muteOriginal, videoAudioVolume,
        replacementAudioEnabled, replacementAudioVolume, blurEnabled, blurRect, blurStrength, scrollingCaption,
        subtitleScript, subtitleOffsetMs, subtitleFontSp, subtitleColorHex, subtitlePositionX, subtitlePositionY, voiceTracks, voiceOffsets, voiceTrimDurations, voiceTrimStarts, voiceSelections, voiceSpeeds) {
        delay(280)
        withContext(Dispatchers.IO) {
            prefs.edit()
                .putString("draft_video_uri", videoUri?.toString())
                .putString("draft_audio_uri", audioUri?.toString())
                .putBoolean("draft_mirror", mirror).putFloat("draft_zoom", zoom)
                .putBoolean("draft_warm_enabled", warmEnabled).putFloat("draft_warm_amount", warmAmount)
                .putBoolean("draft_mute_original", muteOriginal).putFloat("draft_video_volume", videoAudioVolume)
                .putBoolean("draft_audio_enabled", replacementAudioEnabled).putFloat("draft_audio_volume", replacementAudioVolume)
                .putBoolean("draft_blur_enabled", blurEnabled)
                .putFloat("draft_blur_x", blurRect.x).putFloat("draft_blur_y", blurRect.y)
                .putFloat("draft_blur_w", blurRect.w).putFloat("draft_blur_h", blurRect.h)
                .putFloat("draft_blur_strength", blurStrength)
                .putString("draft_scrolling_caption", scrollingCaption)
                .putString("draft_subtitle_script", subtitleScript).putFloat("draft_subtitle_offset", subtitleOffsetMs)
                .putFloat("draft_subtitle_font", subtitleFontSp).putString("draft_subtitle_color", subtitleColorHex)
                .putFloat("draft_subtitle_x", subtitlePositionX).putFloat("draft_subtitle_y", subtitlePositionY)
                .putString("draft_voice_tracks", voiceTracksToJson(voiceTracks))
                .putString("draft_voice_offsets", voiceOffsetsToJson(voiceOffsets))
                .putString("draft_voice_trim_durations", voiceTrimDurationsToJson(voiceTrimDurations))
                .putString("draft_voice_trim_starts", voiceTrimStartsToJson(voiceTrimStarts))
                .putString("draft_voice_selections", voiceSelectionsToJson(voiceSelections))
                .putString("draft_voice_speeds", voiceSpeedsToJson(voiceSpeeds))
                .apply()
        }
    }

    BackHandler(enabled = showDubbingScreen) { showDubbingScreen = false }
    val imeVisible = WindowInsets.isImeVisible
    var editorTab by rememberSaveable { mutableIntStateOf(0) }
    val settingsScroll = rememberScrollState()
    LaunchedEffect(editorTab) { settingsScroll.scrollTo(0) }

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val (videoBtnInteraction, videoBtnSnappy) = rememberSnappyButton()
            Button(
                onClick = { videoPicker.launch(arrayOf("video/*")) },
                interactionSource = videoBtnInteraction,
                modifier = videoBtnSnappy.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Default.Movie, null); Spacer(Modifier.width(8.dp))
                Text(if (videoUri == null) "Choose a video" else "Change video", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            val (dubbingInteraction, dubbingSnappy) = rememberSnappyButton()
            OutlinedButton(
                onClick = { showDubbingScreen = true },
                interactionSource = dubbingInteraction,
                modifier = dubbingSnappy.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) { Text("Voice Dubbing", color = Color.White, fontSize = 14.sp, maxLines = 1) }
        }
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().weight(if (imeVisible) 0.45f else 0.95f).padding(vertical = 2.dp)) {
            val previewWidth = minOf(maxWidth, maxHeight * 9f / 16f)
            val previewHeight = previewWidth * 16f / 9f
            Box(Modifier.width(previewWidth).aspectRatio(9f / 16f).align(Alignment.Center).onSizeChanged { previewCanvasWidthPx = it.width.toFloat() }.clip(RoundedCornerShape(18.dp)).background(Color(0xFF08090D)).border(1.dp, Color(0xFF30384B), RoundedCornerShape(18.dp))) {
                if (videoUri != null && !exporting) VideoPreview(videoUri!!, audioUri, mirror, zoom, muteOriginal, videoAudioVolume, replacementAudioEnabled, replacementAudioVolume, subtitlePreviewRestartKey, subtitleCues, voiceTracks, voiceOffsets, voiceTrimDurations, voiceTrimStarts, Modifier.fillMaxSize(), seekToMs = previewPositionMs, seekRequestKey = subtitleSeekRequestKey, onPosition = { previewPositionMs = it })
                if (videoUri == null) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Movie, null, tint = Color(0xFF73798C), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp)); Text("Your 9:16 video preview", color = Color(0xFFA7ACBC), fontSize = 12.sp)
                }
                if (warmEnabled && videoUri != null) Box(Modifier.fillMaxSize().background(Color(0xFFFF9F4C).copy(alpha = warmAmount * .48f)))
                activeLogo?.let { file ->
                    val isGif = file.extension.equals("gif", ignoreCase = true)
                    val bitmap by produceState<ImageBitmap?>(initialValue = null, file.absolutePath, isGif) {
                        value = if (isGif) null else withContext(Dispatchers.IO) { decodeLogoPreview(file)?.asImageBitmap() }
                    }
                    val animatedDrawable by produceState<android.graphics.drawable.AnimatedImageDrawable?>(initialValue = null, file.absolutePath, isGif) {
                        value = if (!isGif) null else withContext(Dispatchers.IO) {
                            runCatching {
                                ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) as? android.graphics.drawable.AnimatedImageDrawable
                            }.getOrNull()
                        }
                    }
                    DisposableEffect(animatedDrawable) {
                        animatedDrawable?.apply { repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE; start() }
                        onDispose { animatedDrawable?.stop() }
                    }
                    if (bitmap != null || animatedDrawable != null) DraggableLogo(bitmap, animatedDrawable, logoPosition, logoScale, Modifier.fillMaxSize(), onMove = { next ->
                        logoPosition = next
                        prefs.edit().putFloat("logo_x", next.x).putFloat("logo_y", next.y).apply()
                    }, onScale = { next ->
                        logoScale = next
                        prefs.edit().putFloat("logo_scale", next).apply()
                    })
                }
                if (warmEnabled && videoUri != null) Text("WARM ${ (warmAmount * 100).roundToInt()}%", Modifier.align(Alignment.TopStart).padding(7.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = .55f)).padding(horizontal = 7.dp, vertical = 4.dp), color = Color.White, fontSize = 8.sp)
                if (scrollingCaption.isNotBlank() && videoUri != null) ScrollingCaptionPreview(scrollingCaption, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp))
                val activeCue by remember(subtitleCues, subtitleOffsetMs) {
                    derivedStateOf { activeSubtitleCue(subtitleCues, previewPositionMs, subtitleOffsetMs.toLong()) }
                }
                activeCue?.let { cue ->
                    InteractiveTimedSubtitle(cue.text, subtitleFontSp, subtitleColorHex, subtitlePositionX, subtitlePositionY, blurEnabled, blurStrength, Modifier.fillMaxSize(),
                        onMove = { x, y -> subtitlePositionX = x; subtitlePositionY = y })
                }
                Box(Modifier.fillMaxSize().border(3.dp, Color(AndroidColor.parseColor(borderColorHex)), RoundedCornerShape(18.dp)))
            }
        }
        Spacer(Modifier.height(2.dp))
        TabRow(selectedTabIndex = editorTab, containerColor = Color.Transparent, contentColor = Accent) {
            listOf("ဗီဒီယို", "စာတန်း", "အသံ", "လိုဂို").forEachIndexed { index, label ->
                Tab(
                    selected = editorTab == index,
                    onClick = { editorTab = index },
                    selectedContentColor = Accent,
                    unselectedContentColor = Color(0xFFB7BED0),
                    text = { Text(label, maxLines = 1, fontSize = 14.sp, fontWeight = if (editorTab == index) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }
        Column(Modifier.fillMaxWidth().weight(if (imeVisible) 1.55f else 1.05f).verticalScroll(settingsScroll).animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)).padding(top = 4.dp, bottom = 12.dp)) {
        if (editorTab == 0) {
        SectionTitle("VIDEO")
        SectionTitle("သိမ်းထားသော တည်းဖြတ်မှုအပြင်အဆင်များ")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { presetMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(selectedPresetName ?: "သိမ်းထားသောအမည်ကို ရွေးပါ", maxLines = 1)
                }
                DropdownMenu(expanded = presetMenuExpanded, onDismissRequest = { presetMenuExpanded = false }) {
                    if (editingPresets.isEmpty()) {
                        DropdownMenuItem(text = { Text("သိမ်းထားသောအပြင်အဆင် မရှိသေးပါ") }, onClick = { presetMenuExpanded = false }, enabled = false)
                    }
                    editingPresets.forEach { (name, preset) ->
                        DropdownMenuItem(text = { Text(name, maxLines = 1) }, onClick = {
                            selectedPresetName = name
                            presetMenuExpanded = false
                            mirror = preset.mirror
                            zoom = preset.zoom.coerceIn(1f, 1.18f)
                            warmEnabled = preset.warmEnabled
                            warmAmount = preset.warmAmount.coerceIn(0f, 1f)
                            borderColorHex = preset.borderColorHex
                            muteOriginal = preset.muteOriginal
                            videoAudioVolume = preset.videoAudioVolume.coerceIn(0f, 1f)
                            replacementAudioEnabled = preset.replacementAudioEnabled
                            replacementAudioVolume = preset.replacementAudioVolume.coerceIn(0f, 1f)
                            blurEnabled = preset.blurEnabled
                            blurRect = preset.blurRect.copy(x = preset.blurRect.x.coerceIn(0f, 1f), y = preset.blurRect.y.coerceIn(0f, 1f), w = preset.blurRect.w.coerceIn(.16f, 1f), h = preset.blurRect.h.coerceIn(.06f, .35f))
                            blurStrength = preset.blurStrength.coerceIn(.15f, 1f)
                            logoPosition = preset.logoPosition
                            logoScale = preset.logoScale.coerceIn(.4f, 2.2f)
                            scrollingCaption = preset.scrollingCaption
                            subtitleScript = preset.subtitleScript
                            subtitleCues = if (preset.subtitleScript.isBlank()) emptyList() else runCatching { parseSubtitleScript(preset.subtitleScript) }.getOrDefault(emptyList())
                            subtitleOffsetMs = preset.subtitleOffsetMs.coerceIn(-5000f, 5000f)
                            subtitleFontSp = preset.subtitleFontSp.coerceIn(8f, 28f)
                            subtitleColorHex = preset.subtitleColorHex
                            subtitlePositionX = preset.subtitlePositionX.coerceIn(.08f, .92f)
                            subtitlePositionY = preset.subtitlePositionY.coerceIn(.08f, .92f)
                            prefs.edit().putFloat("logo_x", logoPosition.x).putFloat("logo_y", logoPosition.y).putFloat("logo_scale", logoScale)
                                .putString("border_color", borderColorHex).putString("scrolling_caption", scrollingCaption).putString("subtitle_color", subtitleColorHex).apply()
                            previewPositionMs = 0L
                            subtitlePreviewRestartKey++
                            message = "‘$name’ အပြင်အဆင်ကို ပြန်သုံးထားပါတယ်။"
                        })
                    }
                }
            }
            if (selectedPresetName != null && editingPresets.containsKey(selectedPresetName)) {
                IconButton(onClick = {
                    val updated = LinkedHashMap(editingPresets)
                    updated.remove(selectedPresetName)
                    if (saveEditingPresets(prefs, updated)) {
                        editingPresets = updated
                        selectedPresetName = null
                    } else message = "ဒီအပြင်အဆင်ကို ဖျက်၍မရပါ။ ထပ်ကြိုးစားပါ။"
                }) { Icon(Icons.Default.Close, "ရွေးထားသောအပြင်အဆင်ကို ဖျက်ရန်", tint = Color(0xFFCF9DA6)) }
            }
            OutlinedButton(onClick = { presetNameInput = ""; showSavePresetDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" ထည့်ရန်")
            }
        }
        Text("ဖုန်းထဲမှာ သိမ်းထားပြီး app ပိတ်ဖွင့်ပြီးနောက်လည်း ရှိနေပါမယ်။ Uninstall သို့မဟုတ် Clear data လုပ်ပါက ပျောက်သွားပါမယ်။ Video/Audio ဖိုင်တွေ မပါဝင်ပါ။", color = Color(0xFF858BA0), fontSize = 12.sp)
        SettingSwitch("Mirror horizontally", "Flip the frame left-to-right", mirror) { mirror = it }
        Text("Slight zoom · ${"%.2f".format(zoom)}×", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..1.18f)
        SettingSwitch("Rome-inspired warm look", "Subtle warm tint and contrast", warmEnabled) { warmEnabled = it }
        if (warmEnabled) {
            Text("Filter intensity · ${(warmAmount * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = warmAmount, onValueChange = { warmAmount = it }, valueRange = 0f..1f)
        }
        SectionTitle("VIDEO FRAME")
        Text("Border color", color = Color(0xFFBEC2D0), fontSize = 13.sp)
        ColorSwatchRow(listOf("#9C7BFF", "#FFFFFF", "#FF5252", "#FFD740", "#40C4FF", "#69F0AE"), borderColorHex, Color.White) { hex -> borderColorHex = hex; prefs.edit().putString("border_color", hex).apply() }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(13.dp)) {
            SectionTitle("SAVED SCROLLING TEXT")
            OutlinedTextField(value = scrollingCaption, onValueChange = { text -> scrollingCaption = text; prefs.edit().putString("scrolling_caption", text).apply() }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Text to scroll across the video") }, placeholder = { Text("Type a message for the scrolling caption") }, singleLine = true)
            Spacer(Modifier.height(5.dp))
            Text("Saved separately on this device · automatically used in previews and every export.", color = Color(0xFF858BA0), fontSize = 12.sp)
            if (scrollingCaption.isNotBlank()) TextButton(onClick = { scrollingCaption = ""; prefs.edit().putString("scrolling_caption", "").apply() }, modifier = Modifier.align(Alignment.End)) { Text("Clear saved text", color = Color(0xFFCF9DA6)) }
        }
        }
        if (editorTab == 1) {
        SectionTitle("SUBTITLES · PASTE OR IMPORT TEXT")
        Text("Each line: [MM:SS.mmm - MM:SS.mmm] Speaker: dialogue. Milliseconds are supported.", color = Color(0xFFA7ACBC), fontSize = 13.sp)
        OutlinedTextField(
            value = subtitleScript,
            onValueChange = { subtitleScript = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 170.dp, max = 300.dp),
            label = { Text("Timed subtitle lines") },
            placeholder = { Text("[00:01.250 - 00:02.840] Child: Let me go.\n[00:02.840 - 00:05.125] ကျား: Stay away from her.") },
            minLines = 6,
            maxLines = 14
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                runCatching { parseSubtitleScript(subtitleScript) }
                    .onSuccess { cues -> voiceTracks = emptyMap(); voiceOffsets = emptyMap(); voiceTrimDurations = emptyMap(); voiceTrimStarts = emptyMap(); subtitleCues = cues; previewPositionMs = 0L; subtitlePreviewRestartKey++; message = "Loaded ${cues.size} subtitle lines. Adjust timing, size or position below." }
                    .onFailure { message = it.message ?: "Check the subtitle line format and timing." }
            }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(13.dp)) { Text("Apply subtitles") }
            OutlinedButton(onClick = { subtitlePicker.launch(arrayOf("text/plain", "application/x-subrip", "text/srt", "*/*")) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(13.dp)) { Text("Import .txt / .srt") }
        }
        if (subtitleCues.isNotEmpty()) {
            val speakerSummary = subtitleCues.groupingBy { it.speaker }.eachCount()
                .filter { it.key != SpeakerType.UNKNOWN }
                .entries.joinToString(" · ") { "${it.key.label}: ${it.value}" }
            Text("${subtitleCues.size} subtitle lines loaded · edit the text above, then Apply again", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            Text(if (speakerSummary.isBlank()) "Speaker groups: Unknown" else "Speaker groups · $speakerSummary", color = Accent, fontSize = 12.sp)
            Text("Drag the subtitle text on the preview to move it. Adjust its size with the slider below.", color = Accent, fontSize = 12.sp)
            Text("Timing delay · ${"%+.1f".format(subtitleOffsetMs / 1000f)} sec", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = subtitleOffsetMs, onValueChange = { subtitleOffsetMs = it }, valueRange = -5000f..5000f, steps = 39)
            Text("Subtitle size · ${subtitleFontSp.roundToInt()} sp", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = subtitleFontSp, onValueChange = { subtitleFontSp = it }, valueRange = 8f..28f, steps = 19)
            Text("Subtitle text color", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            ColorSwatchRow(listOf("#FFFFFF", "#000000", "#FFFF00", "#00FFFF", "#FF0000", "#00FF00", "#FF00FF"), subtitleColorHex, Accent, outlined = true) { hex -> subtitleColorHex = hex; prefs.edit().putString("subtitle_color", hex).apply() }
            Text("Horizontal position · ${(subtitlePositionX * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = subtitlePositionX, onValueChange = { subtitlePositionX = it }, valueRange = .08f.. .92f, steps = 41)
            Text("Vertical position · ${(subtitlePositionY * 100).roundToInt()}% from top", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = subtitlePositionY, onValueChange = { subtitlePositionY = it }, valueRange = .08f.. .92f, steps = 41)
            TextButton(onClick = { voiceTracks = emptyMap(); voiceOffsets = emptyMap(); voiceTrimDurations = emptyMap(); voiceTrimStarts = emptyMap(); subtitleScript = ""; subtitleCues = emptyList(); subtitleOffsetMs = 0f }) { Text("Remove subtitles") }
            OutlinedButton(onClick = { showDubbingScreen = true }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.PhotoCamera, null); Spacer(Modifier.width(7.dp)); Text("Record a voice for each subtitle")
            }
        }
        Spacer(Modifier.height(10.dp))
        SectionTitle("SUBTITLE TEXT BLUR")
        SettingSwitch("Blur subtitle text", "Blur appears only while each timed subtitle cue is visible", blurEnabled) { blurEnabled = it }
        Text("Blur strength · ${(blurStrength * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
        Slider(value = blurStrength, onValueChange = { blurStrength = it }, valueRange = .15f..1f)
        Spacer(Modifier.height(10.dp))
        Spacer(Modifier.height(10.dp))
        var promptsExpanded by rememberSaveable { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(13.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { promptsExpanded = !promptsExpanded }, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SectionTitle("VIDEO → SCRIPT AI PROMPT") }
                Icon(if (promptsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = Color(0xFFB7C0D8))
            }
            if (promptsExpanded) {
            Text("Gemini API workflow", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("1. Extract audio manually → 2. Review/edit audio → 3. Gemini script → 4. Translate → voice-only generation", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            OutlinedTextField(
                value = geminiApiKey,
                onValueChange = { geminiApiKey = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Gemini API key") },
                placeholder = { Text("Paste Gemini key here", fontSize = 11.sp) }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    geminiApiKey = geminiApiKey.trim()
                    prefs.edit().putString("gemini_api_key", geminiApiKey).apply()
                    message = "Gemini API key ကို ဖုန်းထဲတွင် သိမ်းပြီးပါပြီ။"
                }, modifier = Modifier.weight(1f)) { Text("Save key", fontSize = 12.sp) }
                Button(onClick = { generateGeminiScript() }, enabled = extractedAudioUris.isNotEmpty() && !geminiBusy, modifier = Modifier.weight(1f)) {
                    Text(if (geminiBusy) geminiStage else "3. Gemini script", fontSize = 12.sp)
                }
            }
            Button(onClick = { translateWithGemini() }, enabled = subtitleScript.isNotBlank() && !geminiBusy, modifier = Modifier.fillMaxWidth()) {
                Text("2. Translate with Gemini → Voice only", fontSize = 12.sp)
            }
            Text("Video တင်ပြီး AI ဆီ script တောင်းတဲ့အခါ ဒီ prompt ကို copy လုပ်သုံးပါ။", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            OutlinedTextField(
                value = SCRIPT_TRANSCRIPTION_PROMPT,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 230.dp),
                label = { Text("Script transcription prompt") },
                maxLines = 10
            )
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Video script prompt", SCRIPT_TRANSCRIPTION_PROMPT))
                    message = "AI script prompt ကို clipboard ထဲ ကူးယူပြီးပါပြီ။"
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(13.dp)
            ) { Text("Copy prompt") }
            Spacer(Modifier.height(10.dp))
            Text("မြန်မာဘာသာပြန် prompt", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Timestamp မပြောင်းဘဲ အချိန်အတွင်းဝင်အောင် ဘာသာပြန်ရန်", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            OutlinedTextField(
                value = SCRIPT_TRANSLATION_PROMPT,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 230.dp),
                label = { Text("Myanmar translation prompt") },
                maxLines = 10
            )
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Myanmar translation prompt", SCRIPT_TRANSLATION_PROMPT))
                    message = "မြန်မာဘာသာပြန် prompt ကို clipboard ထဲ ကူးယူပြီးပါပြီ။"
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(13.dp)
            ) { Text("Copy Myanmar translation prompt") }
            }
        }
        }
        if (editorTab == 2) {
        SectionTitle("AUDIO")
        SettingSwitch("Play original video audio", "Turn off to remove source sound; generated voice and music remain", !muteOriginal) { muteOriginal = !it }
        Text("Video volume · ${(videoAudioVolume * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
        Slider(value = videoAudioVolume, onValueChange = { videoAudioVolume = it }, valueRange = 0f..1f)
        SectionTitle("BACKGROUND MUSIC")
        Text("Generate voice ဖြင့် ဖန်တီးထားသော subtitle အသံများကို နောက်ခံတေးဂီတနှင့်အတူ ဗီဒီယိုထုတ်ရာတွင် ပေါင်းထည့်ပါမည်။ မူရင်းအသံဖယ်ရန် အပေါ်ရှိ ‘Play original video audio’ ကို ပိတ်ထားပါ။ တေးဂီတသည် ဗီဒီယိုထက်တိုပါက အလိုအလျောက်ပြန်ဖွင့်ပြီး၊ ရှည်ပါက ဗီဒီယိုအဆုံးတွင် ဖြတ်ပါမည်။", color = Color(0xFFA7ACBC), fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/wav", "audio/x-wav", "audio/*")) }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Text(if (audioUri == null) "Add background music" else "Change background music")
        }
        if (audioUri != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Background music selected", Modifier.weight(1f), color = Color(0xFF9EA5B6), fontSize = 13.sp)
            TextButton(onClick = { audioUri = null }) { Text("Remove") }
        }
        if (audioUri != null) {
            SettingSwitch("Play background music", "Mix with original video audio when both are enabled", replacementAudioEnabled) { replacementAudioEnabled = it }
            Text("Background music volume · ${(replacementAudioVolume * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = replacementAudioVolume, onValueChange = { replacementAudioVolume = it }, valueRange = 0f..1f)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(13.dp)) {
            SectionTitle("EXTRACT ORIGINAL AUDIO")
            Text("မူရင်းအသံကို Documents/yelin/audio ထဲမှာ သိမ်းပါမယ်။ ၅ မိနစ်ကျော်ရင် ၅ မိနစ်စီ ခွဲပြီး နောက်ဆုံးအပိုင်းမှာ ကျန်တဲ့အသံကို သိမ်းပါမယ်။", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { extractOriginalAudio() },
                enabled = videoUri != null && !exporting && !extractingAudio,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    if (!extractingAudio) "Extract original audio (M4A)"
                    else if (audioExtractionPartCount == 0) "Preparing audio parts…"
                    else "Extracting part $audioExtractionPart/$audioExtractionPartCount · ${(audioExtractionProgress * 100).roundToInt()}%"
                )
            }
            if (extractingAudio) LinearProgressIndicator(progress = { audioExtractionProgress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = Accent)
        }

        }
        if (editorTab == 3) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(13.dp)) {
        SectionTitle("SAVED LOGO WATERMARK")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF292E3B)), contentAlignment = Alignment.Center) {
                val bmp by produceState<ImageBitmap?>(initialValue = null, activeLogo?.absolutePath) {
                    value = activeLogo?.let { withContext(Dispatchers.IO) { decodeLogoPreview(it)?.asImageBitmap() } }
                }
                val bitmap = bmp
                if (bitmap != null) androidx.compose.foundation.Image(bitmap, null, Modifier.fillMaxSize().padding(5.dp), contentScale = ContentScale.Fit)
                else Icon(Icons.Default.AddPhotoAlternate, null, tint = Color(0xFF858BA0))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (savedLogo == null) "Built-in China AI logo" else "Custom logo saved", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(if (savedLogo == null) "Included in the APK · drag and resize in preview" else "Saved on this device · automatically used in previews and exports", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            }
            if (savedLogo != null) IconButton(onClick = { savedLogo?.delete(); prefs.edit().remove("custom_logo_path").apply(); savedLogo = null }) { Icon(Icons.Default.Close, "Use built-in logo", tint = Color(0xFFCF9DA6)) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.PhotoCamera, null); Spacer(Modifier.width(7.dp)); Text(if (savedLogo == null) "Choose another logo" else "Change Logo")
        }
        Text("PNG/JPG are still images. GIF logos animate and loop. Drag the logo in the preview to move; pinch with two fingers to resize.", color = Color(0xFF858BA0), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        if (activeLogo != null) TextButton(onClick = {
            logoPosition = LogoPosition()
            logoScale = 1f
            prefs.edit().putFloat("logo_x", logoPosition.x).putFloat("logo_y", logoPosition.y).putFloat("logo_scale", 1f).apply()
        }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Reset logo position") }
        if (activeLogo != null) {
            Text("Logo size · ${(logoScale * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = logoScale, onValueChange = { logoScale = it; prefs.edit().putFloat("logo_scale", it).apply() }, valueRange = .4f..2.2f)
            Text("Logo left / right · ${(logoPosition.x * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = logoPosition.x.coerceIn(-.30f, 1.30f), onValueChange = { value -> logoPosition = logoPosition.copy(x = value); prefs.edit().putFloat("logo_x", value).apply() }, valueRange = -.30f..1.30f)
            Text("Logo top / bottom · ${(logoPosition.y * 100).roundToInt()}%", color = Color(0xFFBEC2D0), fontSize = 13.sp)
            Slider(value = logoPosition.y.coerceIn(-.20f, 1.20f), onValueChange = { value -> logoPosition = logoPosition.copy(y = value); prefs.edit().putFloat("logo_y", value).apply() }, valueRange = -.20f..1.20f)
            Text("Snap logo to a corner", color = Color(0xFFA7ACBC), fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Top left" to LogoPosition(0f, 0f), "Top right" to LogoPosition(1f, 0f), "Bottom left" to LogoPosition(0f, 1f), "Bottom right" to LogoPosition(1f, 1f)).forEach { (label, target) ->
                    TextButton(onClick = { logoPosition = target; prefs.edit().putFloat("logo_x", target.x).putFloat("logo_y", target.y).apply() }, modifier = Modifier.weight(1f)) { Text(label, fontSize = 12.sp, maxLines = 1) }
                }
            }
        }
        if (savedLogo != null) TextButton(onClick = { savedLogo?.delete(); prefs.edit().remove("custom_logo_path").apply(); savedLogo = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Use built-in logo", color = Color(0xFFCF9DA6)) }
        }
        }
        }
        Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        val (exportInteraction, exportSnappy) = rememberSnappyButton()
        Button(
            enabled = videoUri != null && !exporting && !extractingAudio,
            interactionSource = exportInteraction,
            onClick = {
                val source = videoUri
                if (source == null) { message = "Choose a video first."; return@Button }
                progress = 0f
                exporting = true
                screenScope.launch {
                    runCatching {
                        delay(600L) // let the preview player release its hardware codec first
                        val subtitleRenderScale = if (previewCanvasWidthPx > 0f) OUTPUT_WIDTH / previewCanvasWidthPx else 2f
                        val subtitleRenderFontPx = with(density) { subtitleFontSp.sp.toPx() } * subtitleRenderScale
                        val temp = File(context.cacheDir, "export-${UUID.randomUUID()}.mp4")
                        tempOutput = temp
                        val composition = withContext(Dispatchers.IO) {
                            val outputEffects = buildList {
                                add(ScaleAndRotateTransformation.Builder().setScale(if (mirror) -zoom else zoom, zoom).build())
                                add(Crop(-1f / zoom, 1f / zoom, -1f / zoom, 1f / zoom))
                                add(Presentation.createForWidthAndHeight(OUTPUT_WIDTH, OUTPUT_HEIGHT, Presentation.LAYOUT_SCALE_TO_FIT))
                                // One OverlayEffect for all overlays: a single GL pass instead of up to 6.
                                val overlays = mutableListOf<TextureOverlay>()
                                if (warmEnabled && warmAmount > 0f) overlays += BitmapOverlay.createStaticBitmapOverlay(makeWarmOverlay(warmAmount), fullFrameOverlaySettings())
                                activeLogo?.takeIf { it.isFile }?.let { overlays += createLogoOverlay(it, logoPosition, logoScale) }
                                if (scrollingCaption.isNotBlank()) overlays += ScrollingCaptionOverlay(scrollingCaption)
                                if (subtitleCues.isNotEmpty()) overlays += TimedSubtitleOverlay(
                                    subtitleCues, subtitleOffsetMs.toLong(), subtitleRenderFontPx, subtitleColorHex, subtitlePositionX, subtitlePositionY, blurEnabled, blurStrength
                                )
                                overlays += BitmapOverlay.createStaticBitmapOverlay(makeBorderOverlay(borderColorHex), fullFrameOverlaySettings())
                                add(OverlayEffect(overlays))
                            }
                            val videoEdited = EditedMediaItem.Builder(MediaItem.fromUri(source))
                                .setRemoveAudio(muteOriginal)
                                .setEffects(Effects(if (muteOriginal) emptyList() else listOf(GainAudioProcessor(videoAudioVolume)), outputEffects)).build()
                            val videoSequence = EditedMediaItemSequence.Builder(videoEdited).build()
                            val videoDurationMs = mediaDurationMs(context, source)
                            val audioSequences = mutableListOf<EditedMediaItemSequence>()
                            if (audioUri != null && replacementAudioEnabled) {
                                val audioDurationMs = mediaDurationMs(context, audioUri!!)
                                val audioItem = if (videoDurationMs > 0L && audioDurationMs > videoDurationMs) {
                                    MediaItem.Builder().setUri(audioUri!!).setClippingConfiguration(
                                        MediaItem.ClippingConfiguration.Builder().setStartPositionMs(0L).setEndPositionMs(videoDurationMs).build()
                                    ).build()
                                } else MediaItem.fromUri(audioUri!!)
                                val audioEdited = EditedMediaItem.Builder(audioItem)
                                    .setRemoveVideo(true)
                                    .setEffects(Effects(listOf(GainAudioProcessor(replacementAudioVolume)), emptyList()))
                                    .build()
                                val shouldLoopAudio = videoDurationMs > 0L && audioDurationMs in 1 until videoDurationMs
                                audioSequences += EditedMediaItemSequence.Builder(audioEdited).setIsLooping(shouldLoopAudio).build()
                            }
                            audioSequences += buildRecordedVoiceSequences(
                                context, subtitleCues, voiceTracks, voiceOffsets,
                                voiceTrimDurations, voiceTrimStarts, videoDurationMs
                            )
                            if (audioSequences.isEmpty()) Composition.Builder(videoSequence).build()
                            else Composition.Builder(videoSequence, *audioSequences.toTypedArray()).build()
                        }
                        fun startExport(useSoftwareEncoder: Boolean) {
                            val softwareSelector = EncoderSelector { mimeType ->
                                val all = EncoderSelector.DEFAULT.selectEncoderInfos(mimeType)
                                val soft = all.filter { it.name.startsWith("c2.android.") || it.name.startsWith("OMX.google.") }
                                ImmutableList.copyOf(if (soft.isNotEmpty()) soft else all)
                            }
                            val encoderBuilder = DefaultEncoderFactory.Builder(context)
                                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(OUTPUT_VIDEO_BITRATE).build())
                                .setRequestedAudioEncoderSettings(AudioEncoderSettings.Builder().setBitrate(OUTPUT_AUDIO_BITRATE).build())
                            if (useSoftwareEncoder) encoderBuilder.setVideoEncoderSelector(softwareSelector)
                            val transformer = Transformer.Builder(context).setEncoderFactory(encoderBuilder.build()).addListener(object : Transformer.Listener {
                            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                activeTransformer = null
                                screenScope.launch {
                                    runCatching { withContext(Dispatchers.IO) { saveToGallery(context, temp) } }
                                        .onSuccess { uri ->
                                            withContext(Dispatchers.IO) { temp.delete() }
                                            tempOutput = null
                                            resetEditorAfterExport()
                                            exporting = false
                                            progress = 1f
                                            Toast.makeText(context, "Full video saved to Documents/yelin/video. Editor reset for a new video.", Toast.LENGTH_LONG).show()
                                            message = "Full video exported as one MP4 and saved to Documents/yelin/video.\n$uri\n\nEditor reset. You can start a new video now."
                                        }
                                        .onFailure {
                                            Log.e("VideoEditing", "Rendered MP4 could not be saved to Gallery", it)
                                            withContext(Dispatchers.IO) { temp.delete() }
                                            tempOutput = null
                                            exporting = false
                                            message = "The render finished, but the MP4 could not be saved to Gallery: ${exportErrorDetail(it)}"
                                        }
                                }
                            }
                            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                                Log.e("VideoEditing", "Export failed with code ${exportException.errorCode} (software=$useSoftwareEncoder)", exportException)
                                activeTransformer = null
                                val encoderProblem = exportException.errorCode == ExportException.ERROR_CODE_ENCODER_INIT_FAILED ||
                                    exportException.errorCode == ExportException.ERROR_CODE_ENCODING_FORMAT_UNSUPPORTED ||
                                    exportException.errorCode == ExportException.ERROR_CODE_ENCODING_FAILED
                                if (!useSoftwareEncoder && encoderProblem) {
                                    // Hardware encoder could not start: retry once with the software H.264 encoder.
                                    progress = 0f
                                    runCatching { temp.delete(); startExport(true) }.onFailure {
                                        exporting = false
                                        tempOutput = null
                                        message = "Export failed (code ${exportException.errorCode}): ${exportErrorDetail(exportException)}"
                                    }
                                    return
                                }
                                exporting = false
                                temp.delete()
                                tempOutput = null
                                message = "Export failed (code ${exportException.errorCode}): ${exportErrorDetail(exportException)}"
                            }
}).build()
                            activeTransformer = transformer
                            transformer.start(composition, temp.absolutePath)
                        }
                        startExport(false)
                    }.onFailure {
                        tempOutput?.delete()
                        tempOutput = null
                        exporting = false
                        activeTransformer = null
                        message = "Couldn't start export: ${exportErrorDetail(it)}"
                    }
                }
            },
            modifier = exportSnappy.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
        ) {
            if (exporting) { CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White); Spacer(Modifier.width(10.dp)); Text("Exporting ${(progress * 100).roundToInt()}%") }
            else { Text("Export full MP4 to yelin/video", fontWeight = FontWeight.Bold) }
        }
        if (exporting) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 9.dp), color = Accent)
        Text("720×1280 · 1.2 Mbps · Documents/yelin/video", color = Color(0xFF858BA0), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp).align(Alignment.CenterHorizontally))
        }
    }
    if (showDubbingScreen) {
        DubbingScreen(
            videoUri = videoUri,
            initialCues = subtitleCues,
            initialVoiceTracks = voiceTracks,
            initialVoiceOffsets = voiceOffsets,
            initialVoiceTrimDurations = voiceTrimDurations,
            initialVoiceTrimStarts = voiceTrimStarts,
            initialVoiceSelections = voiceSelections,
            initialVoiceSpeeds = voiceSpeeds,
            initialMuteOriginal = muteOriginal,
            onCuesChange = { cues ->
                subtitleCues = cues
                subtitleScript = cues.joinToString("\n") { cue ->
                    val speakerPrefix = if (cue.speaker == SpeakerType.UNKNOWN) "" else "${cue.speaker.label}: "
                    "[${formatSubtitleTime(cue.startMs)} - ${formatSubtitleTime(cue.endMs)}] $speakerPrefix${cue.text}"
                }
            },
            onVoiceTracksChange = { tracks -> voiceTracks = tracks.filterValues { File(it).isFile && File(it).length() > 0L } },
            onVoiceOffsetsChange = { offsets -> voiceOffsets = offsets },
            onVoiceTrimDurationsChange = { durations -> voiceTrimDurations = durations },
            onVoiceTrimStartsChange = { starts -> voiceTrimStarts = starts },
            onVoiceSelectionsChange = { selections -> voiceSelections = selections },
            onVoiceSpeedsChange = { speeds -> voiceSpeeds = speeds },
            onMuteOriginalChange = { muted -> muteOriginal = muted },
            onBack = { showDubbingScreen = false }
        )
    }
    message?.let { text -> AlertDialog(onDismissRequest = { message = null }, confirmButton = { TextButton(onClick = { message = null }) { Text("အိုကေ") } }, title = { Text(if (text.startsWith("Video exported")) "Export complete" else "အသိပေးချက်") }, text = { Text(text) } ) }
    if (showSavePresetDialog) AlertDialog(
        onDismissRequest = { showSavePresetDialog = false },
        title = { Text("တည်းဖြတ်မှုအပြင်အဆင်ကို သိမ်းရန်") },
        text = {
            Column {
                Text("အမည်ထည့်ပါ။ ရှိပြီးသားအမည်ကို ထပ်သိမ်းပါက အရင်အပြင်အဆင်ကို အစားထိုးပါမယ်။", color = Color(0xFFA7ACBC))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = presetNameInput, onValueChange = { presetNameInput = it }, singleLine = true, label = { Text("အမည်") }, placeholder = { Text("ဥပမာ - အနွေးရောင်") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val name = presetNameInput.trim()
                if (name.isBlank()) {
                    showSavePresetDialog = false
                    message = "သိမ်းရန်အမည်တစ်ခု ထည့်ပါ။"
                } else {
                    val preset = EditorPreset(
                        mirror, zoom, warmEnabled, warmAmount, borderColorHex, muteOriginal, videoAudioVolume,
                        replacementAudioEnabled, replacementAudioVolume, blurEnabled, blurRect, blurStrength,
                        logoPosition, logoScale, scrollingCaption, subtitleScript, subtitleOffsetMs,
                        subtitleFontSp, subtitleColorHex, subtitlePositionX, subtitlePositionY
                    )
                    val updated = LinkedHashMap(editingPresets)
                    updated[name] = preset
                    showSavePresetDialog = false
                    if (saveEditingPresets(prefs, updated)) {
                        editingPresets = updated
                        selectedPresetName = name
                        message = "‘$name’ ကို သိမ်းပြီးပါပြီ။ နောက်တစ်ခါ အမည်ကို ရွေးပြီး အပြင်အဆင်ကို ပြန်သုံးနိုင်ပါတယ်။"
                    } else message = "အပြင်အဆင်ကို ဖုန်းထဲသို့ သိမ်း၍မရပါ။ ထပ်ကြိုးစားပါ။"
                }
            }) { Text("သိမ်းမည်") }
        },
        dismissButton = { TextButton(onClick = { showSavePresetDialog = false }) { Text("မလုပ်တော့ပါ") } }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Color(0xFFB7C0D8), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
}

@Composable
private fun ColorSwatchRow(colors: List<String>, selectedHex: String, ringColor: Color, outlined: Boolean = false, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { hex ->
            val (interaction, snappy) = rememberSnappyButton(targetScale = 0.86f)
            Box(
                snappy.weight(1f).height(44.dp).clickable(interactionSource = interaction, indication = null) { onPick(hex) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(Color(AndroidColor.parseColor(hex)))
                        .then(if (outlined) Modifier.border(1.dp, Color.White.copy(alpha = .45f), RoundedCornerShape(16.dp)) else Modifier)
                        .then(if (hex == selectedHex) Modifier.border(3.dp, ringColor, RoundedCornerShape(16.dp)) else Modifier)
                )
            }
        }
    }
}

@Composable
internal fun rememberSnappyButton(
    targetScale: Float = 0.95f,
    hapticEnabled: Boolean = true
): Pair<MutableInteractionSource, Modifier> {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(isPressed) {
        if (isPressed && hapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "snappy_scale"
    )
    return interactionSource to Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val (switchInteraction, switchSnappy) = rememberSnappyButton(targetScale = 0.92f)
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onChange(!checked) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium); Text(subtitle, color = Color(0xFF9097AB), fontSize = 12.sp) }
        Switch(checked = checked, onCheckedChange = onChange, interactionSource = switchInteraction, modifier = switchSnappy)
    }
}

@Composable
private fun InteractiveBlurBox(rect: BlurRect, blurStrength: Float, modifier: Modifier, onChange: (BlurRect) -> Unit) {
    val latestRect = rememberUpdatedState(rect)
    val latestOnChange = rememberUpdatedState(onChange)
    BoxWithConstraints(modifier) {
        val parentWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val parentHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val boxWidth = maxWidth * rect.w
        val boxHeight = maxHeight * rect.h
        Box(
            Modifier.offset { IntOffset((parentWidth * rect.x).roundToInt(), (parentHeight * rect.y).roundToInt()) }
                .size(boxWidth, boxHeight).clip(RoundedCornerShape(5.dp))
                .background(Color(0xFFB8BEC8).copy(alpha = .2f + blurStrength * .74f)).border(1.dp, Color(0xFFE2D8FF), RoundedCornerShape(5.dp))
                .pointerInput(parentWidth, parentHeight) {
                    var draggedRect: BlurRect? = null
                    detectDragGestures(
                        onDragStart = { draggedRect = latestRect.value },
                        onDragEnd = { draggedRect = null },
                        onDragCancel = { draggedRect = null }
                    ) { change, drag ->
                        change.consume()
                        val current = draggedRect ?: latestRect.value
                        val next = current.copy(
                            x = (current.x + drag.x / parentWidth).coerceIn(0f, 1f - current.w),
                            y = (current.y + drag.y / parentHeight).coerceIn(0f, 1f - current.h)
                        )
                        draggedRect = next
                        latestOnChange.value(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text("BLUR / SUBTITLE COVER", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
            Box(Modifier.align(Alignment.BottomEnd).size(36.dp).background(Accent.copy(alpha = .95f), RoundedCornerShape(topStart = 9.dp)).pointerInput(parentWidth, parentHeight) {
                var draggedRect: BlurRect? = null
                detectDragGestures(
                    onDragStart = { draggedRect = latestRect.value },
                    onDragEnd = { draggedRect = null },
                    onDragCancel = { draggedRect = null }
                ) { change, drag ->
                    change.consume()
                    val current = draggedRect ?: latestRect.value
                    val newW = (current.w + drag.x / parentWidth).coerceIn(.16f, 1f - current.x)
                    val newH = (current.h + drag.y / parentHeight).coerceIn(.06f, .35f)
                    val next = current.copy(w = newW, h = newH, y = current.y.coerceAtMost(1f - newH))
                    draggedRect = next
                    latestOnChange.value(next)
                }
            }, contentAlignment = Alignment.Center) { Text("↘", color = Color.White, fontSize = 18.sp) }
        }
    }
}

@Composable
private fun DraggableLogo(
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    animatedDrawable: android.graphics.drawable.AnimatedImageDrawable?,
    position: LogoPosition,
    scale: Float,
    modifier: Modifier,
    onMove: (LogoPosition) -> Unit,
    onScale: (Float) -> Unit
) {
    val latestScale = rememberUpdatedState(scale)
    val latestOnMove = rememberUpdatedState(onMove)
    val latestOnScale = rememberUpdatedState(onScale)
    BoxWithConstraints(modifier) {
        val parentWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val parentHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val widthFraction = .22f * scale
        val heightFraction = .12f * scale
        val sourceWidth = (bitmap?.width ?: animatedDrawable?.intrinsicWidth ?: 1).coerceAtLeast(1).toFloat()
        val sourceHeight = (bitmap?.height ?: animatedDrawable?.intrinsicHeight ?: 1).coerceAtLeast(1).toFloat()
        val fitScale = minOf(parentWidth * widthFraction / sourceWidth, parentHeight * heightFraction / sourceHeight)
        val visibleWidthFraction = sourceWidth * fitScale / parentWidth
        val visibleHeightFraction = sourceHeight * fitScale / parentHeight
        val minX = visibleWidthFraction / 2f
        val minY = visibleHeightFraction / 2f
        val displayPosition = LogoPosition(
            snapLegacyLogoEdge(position.x, minX),
            snapLegacyLogoEdge(position.y, minY)
        )
        val latestDisplayPosition = rememberUpdatedState(displayPosition)
        val latestMinX = rememberUpdatedState(minX)
        val latestMinY = rememberUpdatedState(minY)
        Box(
            Modifier.offset { IntOffset((parentWidth * (displayPosition.x - widthFraction / 2f)).roundToInt(), (parentHeight * (displayPosition.y - heightFraction / 2f)).roundToInt()) }
                .width(maxWidth * widthFraction).height(maxHeight * heightFraction)
                .pointerInput(parentWidth, parentHeight) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        val current = latestDisplayPosition.value
                        val next = LogoPosition(
                            x = logoPositionFromCenter(current.x + pan.x / parentWidth, latestMinX.value),
                            y = logoPositionFromCenter(current.y + pan.y / parentHeight, latestMinY.value)
                        )
                        latestOnMove.value(next)
                        latestOnScale.value((latestScale.value * zoomChange).coerceIn(.4f, 2.2f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                androidx.compose.foundation.Image(bitmap, "Drag to move logo", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else if (animatedDrawable != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext -> ImageView(viewContext).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageDrawable(animatedDrawable) } },
                    update = { imageView -> if (imageView.drawable !== animatedDrawable) imageView.setImageDrawable(animatedDrawable) }
                )
            }
        }
    }
}

@Composable
internal fun VideoPreview(
    uri: Uri,
    replacementAudioUri: Uri?,
    mirror: Boolean,
    zoom: Float,
    muteVideoAudio: Boolean,
    videoAudioVolume: Float,
    replacementAudioEnabled: Boolean,
    replacementAudioVolume: Float,
    restartToZeroKey: Int,
    subtitleCues: List<SubtitleCue> = emptyList(),
    recordedVoiceTracks: Map<Int, String> = emptyMap(),
    voiceOffsets: Map<Int, Long> = emptyMap(),
    voiceTrimDurations: Map<Int, Long> = emptyMap(),
    voiceTrimStarts: Map<Int, Long> = emptyMap(),
    modifier: Modifier = Modifier,
    fillVideo: Boolean = false,
    seekToMs: Long? = null,
    seekRequestKey: Int = 0,
    // Subtitle cues can be shorter than 250 ms; report playback position at video-frame cadence
    // so millisecond timestamp ranges are not skipped by the Compose overlay.
    positionIntervalMs: Long = 33L,
    onPlayerReady: ((ExoPlayer?) -> Unit)? = null,
    onPosition: (Long) -> Unit
) {
    val context = LocalContext.current
    val latestOnPosition = rememberUpdatedState(onPosition)
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, false)
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = false
        }
    }
    val audioPlayer = remember(replacementAudioUri) {
        replacementAudioUri?.let { audioUri ->
            ExoPlayer.Builder(context).build().apply {
                setAudioAttributes(AudioAttributes.DEFAULT, false)
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(audioUri))
                prepare()
                playWhenReady = false
            }
        }
    }
    DisposableEffect(player) {
        onPlayerReady?.invoke(player)
        onDispose { onPlayerReady?.invoke(null); player.release() }
    }
    DisposableEffect(audioPlayer) { onDispose { audioPlayer?.release() } }
    val lastSeekAt = remember(player) { LongArray(1) }
    val lastHandledRestartKey = remember(player) { mutableIntStateOf(restartToZeroKey) }
    val syncedVoicePlayers = remember(player) { mutableStateMapOf<Int, MediaPlayer>() }
    DisposableEffect(player) {
        onDispose {
            syncedVoicePlayers.values.toList().forEach { voicePlayer ->
                voicePlayer.runCatching { stop() }
                voicePlayer.release()
            }
            syncedVoicePlayers.clear()
        }
    }
    SideEffect {
        player.volume = if (muteVideoAudio) 0f else videoAudioVolume.coerceIn(0f, 1f)
        audioPlayer?.volume = if (replacementAudioEnabled) replacementAudioVolume.coerceIn(0f, 1f) else 0f
    }
    LaunchedEffect(player, audioPlayer, replacementAudioEnabled, restartToZeroKey, subtitleCues, recordedVoiceTracks, voiceOffsets, voiceTrimDurations, voiceTrimStarts) {
        fun releaseSyncedVoices(keep: Set<Int> = emptySet()) {
            syncedVoicePlayers.keys.toList().filterNot { it in keep }.forEach { index ->
                syncedVoicePlayers.remove(index)?.let { voicePlayer ->
                    voicePlayer.runCatching { stop() }
                    voicePlayer.release()
                }
            }
        }
        if (lastHandledRestartKey.intValue != restartToZeroKey) {
            lastHandledRestartKey.intValue = restartToZeroKey
            player.pause()
            audioPlayer?.pause()
            releaseSyncedVoices()
            for (attempt in 0 until 40) {
                if (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED) break
                delay(50)
            }
            player.seekTo(0L)
            audioPlayer?.seekTo(0L)
            for (attempt in 0 until 20) {
                if (player.playbackState == Player.STATE_READY && player.currentPosition <= 100L) break
                delay(25)
            }
            latestOnPosition.value(0L)
        }
        var lastReportMs = 0L
        while (isActive) {
            val nowMs = android.os.SystemClock.uptimeMillis()
            // right after a scrub-seek the player may still report a keyframe position; wait until the exact seek lands
            if (nowMs - lastReportMs >= positionIntervalMs && (player.isPlaying || nowMs - lastSeekAt[0] > 400L)) {
                lastReportMs = nowMs
                latestOnPosition.value(player.currentPosition.coerceAtLeast(0L))
            }
            val addedPlayer = audioPlayer
            if (addedPlayer != null) {
                if (replacementAudioEnabled && player.isPlaying) {
                    val duration = addedPlayer.duration
                    val targetPosition = if (duration > 0) player.currentPosition % duration else player.currentPosition
                    if (abs(addedPlayer.currentPosition - targetPosition) > 500L) addedPlayer.seekTo(targetPosition)
                    if (!addedPlayer.isPlaying) addedPlayer.play()
                } else if (addedPlayer.isPlaying || addedPlayer.playWhenReady) {
                    addedPlayer.pause()
                }
            }
            val activeVoices = if (player.isPlaying) {
                subtitleCues.withIndex().filter { (index, cue) ->
                    val voiceStart = cue.startMs + (voiceOffsets[index] ?: 0L)
                    val voiceDuration = voiceTrimDurations[index] ?: (cue.endMs - cue.startMs)
                    player.currentPosition >= voiceStart && player.currentPosition < voiceStart + voiceDuration &&
                        recordedVoiceTracks[index]?.let { File(it).isFile } == true
                }.toList()
            } else emptyList()
            val activeIndexes = activeVoices.map { it.index }.toSet()
            releaseSyncedVoices(activeIndexes)
            for ((voiceIndex, cue) in activeVoices) {
                val voicePlayer = syncedVoicePlayers[voiceIndex] ?: runCatching {
                    MediaPlayer().apply {
                        setDataSource(requireNotNull(recordedVoiceTracks[voiceIndex]))
                        prepare()
                    }
                }.getOrNull()?.also { syncedVoicePlayers[voiceIndex] = it }
                if (voicePlayer != null) {
                    val relativePosition = (player.currentPosition - cue.startMs - (voiceOffsets[voiceIndex] ?: 0L) + (voiceTrimStarts[voiceIndex] ?: 0L)).coerceAtLeast(0L).toInt()
                    val voiceDuration = voicePlayer.duration
                    if (voiceDuration > 0 && relativePosition >= voiceDuration) {
                        syncedVoicePlayers.remove(voiceIndex)
                        voicePlayer.runCatching { stop() }
                        voicePlayer.release()
                    } else if (voiceDuration > 0) {
                        if (abs(voicePlayer.currentPosition - relativePosition) > 350) voicePlayer.seekTo(relativePosition)
                        if (!voicePlayer.isPlaying) voicePlayer.start()
                    }
                }
            }
            delay(if (player.isPlaying) 40L else 120L)
        }
    }
    LaunchedEffect(player, seekRequestKey) {
        val requestedPosition = (seekToMs ?: return@LaunchedEffect).coerceAtLeast(0L)
        // Instant, keyframe-based seek so scrubbing feels like CapCut; exact seek once the finger rests.
        lastSeekAt[0] = android.os.SystemClock.uptimeMillis()
        player.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        player.seekTo(requestedPosition)
        onPosition(requestedPosition)
        delay(160)
        player.setSeekParameters(SeekParameters.EXACT)
        player.seekTo(requestedPosition)
        lastSeekAt[0] = android.os.SystemClock.uptimeMillis()
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(R.layout.preview_player, android.widget.FrameLayout(ctx), false) as PlayerView).apply {
                this.player = player
                resizeMode = if (fillVideo) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                scaleX = 1f
                scaleY = 1f
                applyVideoTextureTransform(this, mirror, zoom)
                post { applyVideoTextureTransform(this, mirror, zoom) }
            }
        },
        update = { view ->
            if (view.player !== player) view.player = player
            val targetResize = if (fillVideo) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            if (view.resizeMode != targetResize) view.resizeMode = targetResize
            val transformKey = Pair(mirror, zoom)
            if (view.tag != transformKey) {
                view.tag = transformKey
                applyVideoTextureTransform(view, mirror, zoom)
                view.post { applyVideoTextureTransform(view, mirror, zoom) }
            }
        }
    )
}

private fun applyVideoTextureTransform(playerView: PlayerView, mirror: Boolean, zoom: Float) {
    val videoTexture = playerView.videoSurfaceView as? TextureView ?: return
    videoTexture.scaleX = if (mirror) -zoom else zoom
    videoTexture.scaleY = zoom
}

private fun fullFrameOverlaySettings(): OverlaySettings = OverlaySettings.Builder().setBackgroundFrameAnchor(0f, 0f).setOverlayFrameAnchor(0f, 0f).setScale(1f, 1f).build()

@Composable
private fun ScrollingCaptionPreview(text: String, modifier: Modifier = Modifier) {
    Text(
        text = "   $text   •   $text   •   ",
        modifier = modifier.background(Color.Black.copy(alpha = .68f)).basicMarquee(
            iterations = Int.MAX_VALUE,
            initialDelayMillis = 0,
            repeatDelayMillis = 0,
            velocity = 30.dp
        ).padding(horizontal = 8.dp, vertical = 5.dp),
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}

@Composable
private fun InteractiveTimedSubtitle(
    text: String,
    fontSp: Float,
    textColorHex: String,
    positionX: Float,
    positionY: Float,
    blurEnabled: Boolean,
    blurStrength: Float,
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    BoxWithConstraints(modifier) {
        val localDensity = LocalDensity.current
        val canvasWidthPx = with(localDensity) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)
        val fontSizePx = with(localDensity) { fontSp.sp.toPx() }
        val outlineColor = Color(subtitleOutlineColor(textColorHex))
        val outlineBlurPx = with(localDensity) { 2.dp.toPx() }
        val displayText = remember(text, fontSizePx, canvasWidthPx) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = fontSizePx
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            }
            val maxTextWidth = (canvasWidthPx * .78f).coerceAtLeast(1f)
            wrapSubtitleText(text, paint, maxTextWidth).joinToString("\n")
        }
        val currentX = rememberUpdatedState(positionX)
        val currentY = rememberUpdatedState(positionY)
        val moveCallback = rememberUpdatedState(onMove)

        Box(
            Modifier.align(Alignment.Center)
                .offset(x = maxWidth * (positionX - .5f), y = maxHeight * (positionY - .5f))
                .widthIn(max = maxWidth * .78f)
                .pointerInput(canvasWidthPx, canvasHeightPx) {
                    var dragX = 0f
                    var dragY = 0f
                    var startX = positionX
                    var startY = positionY
                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                            startX = currentX.value
                            startY = currentY.value
                        }
                    ) { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                        moveCallback.value(
                            (startX + dragX / canvasWidthPx).coerceIn(.08f, .92f),
                            (startY + dragY / canvasHeightPx).coerceIn(.08f, .92f)
                        )
                    }
                }
        ) {
            // Blur the subtitle glyphs only; leave the video visible underneath.
            Box((if (blurEnabled) Modifier.blur((1.5f + blurStrength.coerceIn(0f, 1f) * 5f).dp) else Modifier).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text = displayText,
                color = Color(AndroidColor.parseColor(textColorHex)),
                fontSize = fontSp.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = (fontSp * 1.18f).sp,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(outlineColor, Offset.Zero, outlineBlurPx)
                ),
                maxLines = 8,
                softWrap = true
            )
            }
        }
    }
}

private fun makeBorderOverlay(colorHex: String): Bitmap {
    val bitmap = Bitmap.createBitmap(OUTPUT_WIDTH, OUTPUT_HEIGHT, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(colorHex)
        style = Paint.Style.STROKE
        strokeWidth = 12f
    }
    Canvas(bitmap).drawRoundRect(RectF(8f, 8f, OUTPUT_WIDTH - 8f, OUTPUT_HEIGHT - 8f), 26f, 26f, paint)
    return bitmap
}

private class ScrollingCaptionOverlay(private val text: String) : BitmapOverlay() {
    private val bitmap = Bitmap.createBitmap(OUTPUT_WIDTH, OUTPUT_HEIGHT, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(176, 0, 0, 0) }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 42f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val message = "   $text   •   "
    private val durationUs = (((OUTPUT_WIDTH + textPaint.measureText(message)) / 90f) * 1_000_000L).roundToLong().coerceAtLeast(1L)

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        bitmap.eraseColor(AndroidColor.TRANSPARENT)
        val bandTop = OUTPUT_HEIGHT - 86f
        canvas.drawRect(0f, bandTop, OUTPUT_WIDTH.toFloat(), OUTPUT_HEIGHT.toFloat(), backgroundPaint)
        val textWidth = textPaint.measureText(message)
        val phase = (presentationTimeUs.coerceAtLeast(0L) % durationUs).toFloat() / durationUs
        canvas.drawText(message, OUTPUT_WIDTH - phase * (OUTPUT_WIDTH + textWidth), OUTPUT_HEIGHT - 29f, textPaint)
        return bitmap
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = fullFrameOverlaySettings()
}

private fun subtitleOutlineColor(textColorHex: String): Int {
    val color = AndroidColor.parseColor(textColorHex)
    val brightness = AndroidColor.red(color) * .299f + AndroidColor.green(color) * .587f + AndroidColor.blue(color) * .114f
    return if (brightness >= 145f) AndroidColor.BLACK else AndroidColor.WHITE
}

private class TimedSubtitleOverlay(
    private val cues: List<SubtitleCue>,
    private val offsetMs: Long,
    fontSizePx: Float,
    textColorHex: String,
    private val horizontalPosition: Float,
    private val verticalPosition: Float,
    private val blurEnabled: Boolean,
    private val blurStrength: Float
) : BitmapOverlay() {
    private val bitmap = Bitmap.createBitmap(OUTPUT_WIDTH, OUTPUT_HEIGHT, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(textColorHex)
        textSize = fontSizePx.coerceAtLeast(1f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = subtitleOutlineColor(textColorHex)
        textSize = fontSizePx.coerceAtLeast(1f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = (textSize * .09f).coerceAtLeast(1f)
    }
    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        bitmap.eraseColor(AndroidColor.TRANSPARENT)
        val timeMs = presentationTimeUs.coerceAtLeast(0L) / 1_000L
        val cue = activeSubtitleCue(cues, timeMs, offsetMs) ?: return bitmap
        val maxTextWidth = OUTPUT_WIDTH * .78f
        val lines = wrapSubtitleText(cue.text, paint, maxTextWidth)
        val lineHeight = paint.textSize * 1.18f
        val centerX = horizontalPosition.coerceIn(.08f, .92f) * OUTPUT_WIDTH
        val centerY = verticalPosition.coerceIn(.1f, .95f) * OUTPUT_HEIGHT
        val textBlockHeight = lines.size * lineHeight
        val top = centerY - textBlockHeight / 2f
        val metrics = paint.fontMetrics
        val firstBaseline = top + (lineHeight - (metrics.descent - metrics.ascent)) / 2f - metrics.ascent
        // The active cue timing gates this overlay. Blur the glyphs only instead of
        // covering the video with the previous large blue subtitle rectangle.
        val blur = if (blurEnabled) BlurMaskFilter((paint.textSize * (.035f + blurStrength.coerceIn(0f, 1f) * .075f)).coerceIn(1.5f, 8f), BlurMaskFilter.Blur.NORMAL) else null
        paint.maskFilter = blur
        outlinePaint.maskFilter = blur
        lines.forEachIndexed { index, line ->
            val baseline = firstBaseline + index * lineHeight
            canvas.drawText(line, centerX, baseline, outlinePaint)
            canvas.drawText(line, centerX, baseline, paint)
        }
        return bitmap
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings = fullFrameOverlaySettings()
}

private fun wrapSubtitleText(text: String, paint: Paint, maxWidth: Float): List<String> {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (paint.measureText(candidate) <= maxWidth) {
            current = candidate
            continue
        }
        if (current.isNotEmpty()) { lines += current; current = "" }
        var piece = ""
        for (character in word) {
            val next = piece + character
            if (piece.isNotEmpty() && paint.measureText(next) > maxWidth) {
                lines += piece
                piece = character.toString()
            } else piece = next
        }
        current = piece
    }
    if (current.isNotEmpty()) lines += current
    return lines
}

private fun makeWarmOverlay(intensity: Float): Bitmap {
    val bitmap = Bitmap.createBitmap(OUTPUT_WIDTH, OUTPUT_HEIGHT, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).drawColor(AndroidColor.argb((intensity.coerceIn(0f, 1f) * 128).roundToInt(), 255, 159, 76))
    return bitmap
}

private fun decodeLogoForExport(file: File, maxWidth: Float, maxHeight: Float): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val widthLimit = maxWidth.toInt().coerceAtLeast(1)
    val heightLimit = maxHeight.toInt().coerceAtLeast(1)
    val largestRequiredSample = maxOf(bounds.outWidth / widthLimit, bounds.outHeight / heightLimit).coerceAtLeast(1)
    var sampleSize = 1
    while (sampleSize <= largestRequiredSample / 2) sampleSize *= 2
    return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sampleSize })
}

private fun makeLogoOverlay(file: File, position: LogoPosition, scale: Float): Bitmap {
    val output = Bitmap.createBitmap(OUTPUT_WIDTH, OUTPUT_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val maxWidth = OUTPUT_WIDTH * .22f * scale.coerceIn(.4f, 2.2f)
    val maxHeight = OUTPUT_HEIGHT * .12f * scale.coerceIn(.4f, 2.2f)
    val source = decodeLogoForExport(file, maxWidth, maxHeight) ?: return output
    try {
        val factor = minOf(maxWidth / source.width, maxHeight / source.height, 1f)
        val width = source.width * factor; val height = source.height * factor
        val centerX = snapLegacyLogoEdge(position.x, width / (2f * OUTPUT_WIDTH))
        val centerY = snapLegacyLogoEdge(position.y, height / (2f * OUTPUT_HEIGHT))
        val left = centerX * OUTPUT_WIDTH - width / 2f
        val top = centerY * OUTPUT_HEIGHT - height / 2f
        canvas.drawBitmap(source, null, RectF(left, top, left + width, top + height), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } finally {
        source.recycle()
    }
    return output
}

private fun snapLegacyLogoEdge(coordinate: Float, visibleHalf: Float): Float {
    val half = visibleHalf.coerceIn(0f, .49f)
    val safeCoordinate = coordinate.coerceIn(-half, 1f + half)
    return when {
        safeCoordinate < 0f -> half + safeCoordinate
        safeCoordinate > 1f -> 1f - half + safeCoordinate - 1f
        else -> half + safeCoordinate * (1f - 2f * half)
    }
}

private fun logoPositionFromCenter(center: Float, visibleHalf: Float): Float {
    val half = visibleHalf.coerceIn(0f, .49f)
    return when {
        center < half -> (center - half).coerceAtLeast(-half)
        center > 1f - half -> (1f + center - (1f - half)).coerceAtMost(1f + half)
        else -> ((center - half) / (1f - 2f * half).coerceAtLeast(.02f)).coerceIn(0f, 1f)
    }
}

private fun createLogoOverlay(file: File, position: LogoPosition, scale: Float): BitmapOverlay {
    return if (file.extension.equals("gif", ignoreCase = true)) {
        LoopingGifBitmapOverlay(file, position, scale)
    } else {
        BitmapOverlay.createStaticBitmapOverlay(makeLogoOverlay(file, position, scale), fullFrameOverlaySettings())
    }
}

private class LoopingGifBitmapOverlay(file: File, private val position: LogoPosition, scale: Float) : BitmapOverlay() {
    private val movie = Movie.decodeFile(file.absolutePath) ?: error("This GIF could not be decoded")
    private val durationMs = movie.duration().coerceAtLeast(100)
    private val maxWidth = OUTPUT_WIDTH * .22f * scale.coerceIn(.4f, 2.2f)
    private val maxHeight = OUTPUT_HEIGHT * .12f * scale.coerceIn(.4f, 2.2f)
    private val bitmapScale = minOf(maxWidth / movie.width().coerceAtLeast(1), maxHeight / movie.height().coerceAtLeast(1), 1f)
    private val frameWidth = (movie.width() * bitmapScale).roundToInt().coerceAtLeast(1)
    private val frameHeight = (movie.height() * bitmapScale).roundToInt().coerceAtLeast(1)
    private val frameBitmap = Bitmap.createBitmap(frameWidth, frameHeight, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(frameBitmap)

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = ((presentationTimeUs.coerceAtLeast(0L) / 1_000L) % durationMs).toInt()
        movie.setTime(timeMs)
        frameBitmap.eraseColor(AndroidColor.TRANSPARENT)
        canvas.save()
        canvas.scale(frameWidth / movie.width().toFloat(), frameHeight / movie.height().toFloat())
        movie.draw(canvas, 0f, 0f)
        canvas.restore()
        // Media3 may cache the overlay texture by Bitmap identity. Return a new snapshot
        // at every presentation timestamp so each GIF frame is uploaded and rendered.
        return frameBitmap.copy(Bitmap.Config.ARGB_8888, false)
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        val centerX = snapLegacyLogoEdge(position.x, frameWidth / (2f * OUTPUT_WIDTH))
        val centerY = snapLegacyLogoEdge(position.y, frameHeight / (2f * OUTPUT_HEIGHT))
        val x = centerX * 2f - 1f
        val y = 1f - centerY * 2f
        return OverlaySettings.Builder()
            .setBackgroundFrameAnchor(x, y)
            .setOverlayFrameAnchor(0f, 0f)
            .setScale(1f, 1f)
            .build()
    }
}

private fun makeBlurCoverOverlay(rect: BlurRect, strength: Float): Bitmap {
    val output = Bitmap.createBitmap(OUTPUT_WIDTH, OUTPUT_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val alpha = (80 + 170 * strength.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 250)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(alpha, 216, 221, 233) }
    val left = rect.x.coerceIn(0f, 1f) * OUTPUT_WIDTH; val top = rect.y.coerceIn(0f, 1f) * OUTPUT_HEIGHT
    canvas.drawRoundRect(RectF(left, top, left + rect.w.coerceIn(.05f, 1f) * OUTPUT_WIDTH, top + rect.h.coerceIn(.03f, 1f) * OUTPUT_HEIGHT), 12f, 12f, paint)
    return output
}

private class GainAudioProcessor(private val gain: Float) : BaseAudioProcessor() {
    private val safeGain = gain.coerceIn(0f, 1f)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != androidx.media3.common.C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != androidx.media3.common.C.ENCODING_PCM_FLOAT
        ) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val outputBuffer = replaceOutputBuffer(inputBuffer.remaining())
        when (inputAudioFormat.encoding) {
            androidx.media3.common.C.ENCODING_PCM_16BIT -> while (inputBuffer.remaining() >= 2) {
                val sample = inputBuffer.short.toInt()
                outputBuffer.putShort((sample * safeGain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            }
            androidx.media3.common.C.ENCODING_PCM_FLOAT -> while (inputBuffer.remaining() >= 4) {
                val sample = inputBuffer.float
                outputBuffer.putFloat((sample * safeGain).coerceIn(-1f, 1f))
            }
        }
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }
}

private fun saveToGallery(context: Context, source: File): Uri {
    return saveMediaFileToYelin(
        context = context,
        source = source,
        displayName = "video-${System.currentTimeMillis()}.mp4",
        mimeType = "video/mp4",
        relativePath = "Documents/yelin/video"
    )
}

private fun exportErrorDetail(error: Throwable): String {
    val messages = generateSequence(error) { it.cause }
        .mapNotNull { it.message?.takeIf(String::isNotBlank) }
        .distinct()
        .toList()
    return messages.joinToString(" — ").ifBlank { error.javaClass.simpleName }
}

private fun mediaContainsAudioTrack(context: Context, uri: Uri): Boolean {
    val extractor = MediaExtractor()
    return try {
        extractor.setDataSource(context, uri, null)
        (0 until extractor.trackCount).any { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }
    } finally {
        extractor.release()
    }
}

private fun saveAudioToMusic(context: Context, source: File, batchId: String, partNumber: Int, partCount: Int): Uri {
    val displayName = if (partCount == 1) {
        "audio-$batchId-part-01.m4a"
    } else {
        "audio-$batchId-part-${partNumber.toString().padStart(2, '0')}-of-${partCount.toString().padStart(2, '0')}.m4a"
    }
    return saveMediaFileToYelin(context, source, displayName, "audio/mp4", "Documents/yelin/audio")
}

private fun saveMediaFileToYelin(
    context: Context,
    source: File,
    displayName: String,
    mimeType: String,
    relativePath: String
): Uri {
    require(source.isFile && source.length() > 0L) { "Export finished without a non-empty media file" }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativePath/")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val collection = MediaStore.Files.getContentUri("external")
    val uri = requireNotNull(context.contentResolver.insert(collection, values)) {
        "MediaStore refused to create Documents/yelin output file"
    }
    try {
        val copiedBytes = context.contentResolver.openOutputStream(uri, "w").use { output ->
            requireNotNull(output) { "Could not open Documents/yelin output" }.use { stream ->
                source.inputStream().use { input -> input.copyTo(stream) }
            }
        }
        check(copiedBytes == source.length()) { "Only $copiedBytes of ${source.length()} bytes were copied" }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        check(context.contentResolver.update(uri, values, null, null) > 0) { "MediaStore could not publish the finished file" }
        return uri
    } catch (error: Throwable) {
        context.contentResolver.delete(uri, null, null)
        throw error
    }
}

private fun mediaDurationMs(context: Context, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        runCatching { retriever.release() }
    }
}

private fun loadVoiceTracks(prefs: android.content.SharedPreferences): Map<Int, String> {
    val raw = prefs.getString("draft_voice_tracks", null) ?: return emptyMap()
    val tracks = linkedMapOf<Int, String>()
    runCatching {
        val json = JSONObject(raw)
        json.keys().forEach { key ->
            val index = key.toIntOrNull() ?: return@forEach
            val path = json.optString(key, "")
            if (path.isNotBlank() && File(path).isFile && File(path).length() > 0L) tracks[index] = path
        }
    }
    return tracks
}

private fun voiceTracksToJson(tracks: Map<Int, String>): String = JSONObject().apply {
    tracks.forEach { (index, path) ->
        if (path.isNotBlank() && File(path).isFile && File(path).length() > 0L) put(index.toString(), path)
    }
}.toString()

private fun loadVoiceOffsets(prefs: android.content.SharedPreferences): Map<Int, Long> {
    val raw = prefs.getString("draft_voice_offsets", null) ?: return emptyMap()
    val offsets = linkedMapOf<Int, Long>()
    runCatching {
        val json = JSONObject(raw)
        json.keys().forEach { key -> key.toIntOrNull()?.let { offsets[it] = json.optLong(key, 0L).coerceIn(-60_000L, 60_000L) } }
    }
    return offsets
}

private fun voiceOffsetsToJson(offsets: Map<Int, Long>): String = JSONObject().apply {
    offsets.forEach { (index, offset) -> put(index.toString(), offset.coerceIn(-60_000L, 60_000L)) }
}.toString()

private fun loadVoiceTrimDurations(prefs: android.content.SharedPreferences): Map<Int, Long> {
    val raw = prefs.getString("draft_voice_trim_durations", null) ?: return emptyMap()
    val durations = linkedMapOf<Int, Long>()
    runCatching {
        val json = JSONObject(raw)
        json.keys().forEach { key -> key.toIntOrNull()?.let { durations[it] = json.optLong(key, 0L).coerceAtLeast(0L) } }
    }
    return durations
}

private fun voiceTrimDurationsToJson(durations: Map<Int, Long>): String = JSONObject().apply {
    durations.forEach { (index, duration) -> put(index.toString(), duration.coerceAtLeast(0L)) }
}.toString()

private fun loadVoiceTrimStarts(prefs: android.content.SharedPreferences): Map<Int, Long> {
    val raw = prefs.getString("draft_voice_trim_starts", null) ?: return emptyMap()
    val starts = linkedMapOf<Int, Long>()
    runCatching {
        val json = JSONObject(raw)
        json.keys().forEach { key -> key.toIntOrNull()?.let { starts[it] = json.optLong(key, 0L).coerceAtLeast(0L) } }
    }
    return starts
}

private fun voiceTrimStartsToJson(starts: Map<Int, Long>): String = JSONObject().apply {
    starts.forEach { (index, start) -> put(index.toString(), start.coerceAtLeast(0L)) }
}.toString()

private fun loadVoiceSelections(prefs: android.content.SharedPreferences): Map<Int, String> {
    val raw = prefs.getString("draft_voice_selections", null) ?: return emptyMap()
    val selections = linkedMapOf<Int, String>()
    runCatching {
        val json = JSONObject(raw)
        json.keys().forEach { key ->
            val index = key.toIntOrNull() ?: return@forEach
            val voice = json.optString(key, "shoon")
            if (isYelinvoiceSelectableVoice(voice)) selections[index] = voice
        }
    }
    return selections
}

private fun voiceSelectionsToJson(selections: Map<Int, String>): String = JSONObject().apply {
    selections.forEach { (index, voice) -> if (isYelinvoiceSelectableVoice(voice)) put(index.toString(), voice) }
}.toString()

private fun loadVoiceSpeeds(prefs: android.content.SharedPreferences): Map<Int, Float> {
    val raw = prefs.getString("draft_voice_speeds", null) ?: return emptyMap()
    val speeds = linkedMapOf<Int, Float>()
    runCatching {
        val json = JSONObject(raw)
        json.keys().forEach { key ->
            key.toIntOrNull()?.let { speeds[it] = json.optDouble(key, 1.0).toFloat().coerceIn(0.75f, 1.5f) }
        }
    }
    return speeds
}

private fun voiceSpeedsToJson(speeds: Map<Int, Float>): String = JSONObject().apply {
    speeds.forEach { (index, speed) -> put(index.toString(), speed.coerceIn(0.75f, 1.5f).toDouble()) }
}.toString()

private fun buildRecordedVoiceSequences(
    context: Context,
    cues: List<SubtitleCue>,
    voiceTracks: Map<Int, String>,
    voiceOffsets: Map<Int, Long>,
    voiceTrimDurations: Map<Int, Long>,
    voiceTrimStarts: Map<Int, Long>,
    videoDurationMs: Long
): List<EditedMediaItemSequence> {
    val validTracks = voiceTracks.filter { (index, path) -> index in cues.indices && File(path).isFile && File(path).length() > 0L }
    if (validTracks.isEmpty()) return emptyList()
    val totalDurationMs = (if (videoDurationMs > 0L) videoDurationMs else cues.maxOfOrNull { it.endMs } ?: 0L).coerceAtLeast(1L)
    // Mix every voice into ONE wav and export it as ONE audio sequence.
    // (One sequence per subtitle opened a decoder + a video-long silence file per voice
    // and crashed the app when there were many voices.)
    val clips = validTracks.mapNotNull { (index, trackPath) ->
        val cue = cues[index]
        val timingOffset = voiceOffsets[index] ?: 0L
        val startMs = (cue.startMs + timingOffset).coerceIn(0L, totalDurationMs)
        if (startMs >= totalDurationMs) return@mapNotNull null
        val voiceFile = File(trackPath)
        val recordedDurationMs = mediaDurationMs(context, Uri.fromFile(voiceFile))
        val trimStartMs = (voiceTrimStarts[index] ?: 0L).coerceIn(0L, (recordedDurationMs - 1L).coerceAtLeast(0L))
        val defaultDuration = (cue.endMs - cue.startMs).coerceAtLeast(1L)
        val trimmedDuration = voiceTrimDurations[index]
        // Natural duration is kept; only the video end (or an explicit trim) stops a clip.
        val availableMs = if (recordedDurationMs > 0L) (recordedDurationMs - trimStartMs).coerceAtLeast(1L) else (trimmedDuration ?: defaultDuration)
        VoiceClip(voiceFile, startMs, trimStartMs, availableMs)
    }
    if (clips.isEmpty()) return emptyList()
    val mixFile = mixVoiceClipsToWav(context, clips, totalDurationMs) ?: return emptyList()
    val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(mixFile))).setRemoveVideo(true).build()
    return listOf(EditedMediaItemSequence.Builder(item).build())
}

private class VoiceClip(val file: File, val startMs: Long, val trimStartMs: Long, val durationMs: Long)
private class PcmClip(val samples: ShortArray, val sampleRate: Int)
private const val MIX_SAMPLE_RATE = 44_100

private fun mixVoiceClipsToWav(context: Context, clips: List<VoiceClip>, totalDurationMs: Long): File? {
    val totalSamples = (totalDurationMs * MIX_SAMPLE_RATE / 1_000L).coerceIn(1L, Int.MAX_VALUE.toLong() - 1024L).toInt()
    val directory = File(context.cacheDir, "subtitle-voice-mix").apply { mkdirs() }
    directory.listFiles()?.forEach { it.delete() }
    val mix = ShortArray(totalSamples)
    var mixed = 0
    for (clip in clips) {
        val pcm = runCatching { decodeVoiceToMonoPcm(clip.file) }.getOrNull() ?: continue
        if (pcm.sampleRate <= 0 || pcm.samples.isEmpty()) continue
        val srcStart = (clip.trimStartMs * pcm.sampleRate / 1_000L).toInt().coerceIn(0, pcm.samples.size)
        val srcEnd = ((clip.trimStartMs + clip.durationMs) * pcm.sampleRate / 1_000L).toInt().coerceIn(srcStart, pcm.samples.size)
        if (srcEnd <= srcStart) continue
        val dstStart = (clip.startMs * MIX_SAMPLE_RATE / 1_000L).toInt()
        val outCount = ((srcEnd - srcStart).toLong() * MIX_SAMPLE_RATE / pcm.sampleRate).toInt()
        val step = pcm.sampleRate.toDouble() / MIX_SAMPLE_RATE
        for (i in 0 until outCount) {
            val dst = dstStart + i
            if (dst >= totalSamples) break
            val pos = srcStart + i * step
            val i0 = pos.toInt().coerceIn(srcStart, srcEnd - 1)
            val i1 = (i0 + 1).coerceAtMost(srcEnd - 1)
            val frac = (pos - i0).toFloat().coerceIn(0f, 1f)
            val value = pcm.samples[i0] * (1f - frac) + pcm.samples[i1] * frac
            mix[dst] = (mix[dst] + value.roundToInt()).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        mixed++
    }
    if (mixed == 0) return null
    val out = File(directory, "voice-mix-${UUID.randomUUID()}.wav")
    val dataSize = totalSamples.toLong() * 2L
    FileOutputStream(out).buffered(64 * 1024).use { output ->
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII)).putInt((36L + dataSize).toInt())
        header.put("WAVE".toByteArray(Charsets.US_ASCII)).put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16).putShort(1).putShort(1).putInt(MIX_SAMPLE_RATE).putInt(MIX_SAMPLE_RATE * 2).putShort(2).putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII)).putInt(dataSize.toInt())
        output.write(header.array())
        val chunk = ByteBuffer.allocate(16 * 1024).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 0
        while (offset < totalSamples) {
            chunk.clear()
            val n = minOf(chunk.capacity() / 2, totalSamples - offset)
            for (k in 0 until n) chunk.putShort(mix[offset + k])
            output.write(chunk.array(), 0, n * 2)
            offset += n
        }
    }
    return out
}

private fun decodeVoiceToMonoPcm(file: File): PcmClip? = readWavToMonoPcm(file) ?: decodeWithMediaCodec(file)

private fun readWavToMonoPcm(file: File): PcmClip? {
    RandomAccessFile(file, "r").use { raf ->
        if (raf.length() < 44L) return null
        val head = ByteArray(12); raf.readFully(head)
        if (String(head, 0, 4, Charsets.US_ASCII) != "RIFF" || String(head, 8, 4, Charsets.US_ASCII) != "WAVE") return null
        var channels = 1; var rate = 0; var bits = 16; var tag = 1
        while (raf.filePointer + 8 <= raf.length()) {
            val idBytes = ByteArray(4); raf.readFully(idBytes)
            val sizeBytes = ByteArray(4); raf.readFully(sizeBytes)
            val size = ByteBuffer.wrap(sizeBytes).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
            when (String(idBytes, Charsets.US_ASCII)) {
                "fmt " -> {
                    val b = ByteArray(minOf(size, 40L).toInt()); raf.readFully(b)
                    val f = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
                    tag = f.short.toInt() and 0xFFFF; channels = f.short.toInt().coerceAtLeast(1); rate = f.int
                    f.int; f.short; bits = f.short.toInt()
                    raf.seek(raf.filePointer + (size - b.size) + (size and 1L))
                }
                "data" -> {
                    if (rate <= 0) return null
                    val remaining = raf.length() - raf.filePointer
                    val len = (if (size == 0L || size > remaining) remaining else size)
                    val bytesPerSample = bits / 8
                    if (bytesPerSample !in 2..4 || (tag != 1 && tag != 3 && tag != 0xFFFE)) return null
                    val frames = (len / (bytesPerSample * channels)).toInt()
                    val out = ShortArray(frames)
                    val buf = ByteArray(bytesPerSample * channels * 4096)
                    var done = 0
                    while (done < frames) {
                        val n = minOf(4096, frames - done)
                        raf.readFully(buf, 0, n * bytesPerSample * channels)
                        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
                        for (k in 0 until n) {
                            var sum = 0f
                            for (c in 0 until channels) {
                                sum += when {
                                    tag == 3 && bits == 32 -> bb.float * 32768f
                                    bits == 16 -> bb.short.toFloat()
                                    bits == 24 -> { val lo = bb.get().toInt() and 0xFF; val mid = bb.get().toInt() and 0xFF; val hi = bb.get().toInt(); (((hi shl 16) or (mid shl 8) or lo) / 256f) }
                                    else -> bb.int / 65536f
                                }
                            }
                            out[done + k] = (sum / channels).roundToInt().coerceIn(-32768, 32767).toShort()
                        }
                        done += n
                    }
                    return PcmClip(out, rate)
                }
                else -> raf.seek(raf.filePointer + size + (size and 1L))
            }
        }
    }
    return null
}

private fun decodeWithMediaCodec(file: File): PcmClip? {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    try {
        extractor.setDataSource(file.absolutePath)
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: return null
        extractor.selectTrack(track)
        val format = extractor.getTrackFormat(track)
        codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        codec.configure(format, null, null, 0); codec.start()
        var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
        var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var out = ShortArray(rate * 10); var size = 0
        val info = MediaCodec.BufferInfo()
        var inputDone = false; var outputDone = false
        while (!outputDone) {
            if (!inputDone) {
                val inIndex = codec.dequeueInputBuffer(10_000)
                if (inIndex >= 0) {
                    val n = extractor.readSampleData(codec.getInputBuffer(inIndex)!!, 0)
                    if (n < 0) { codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true }
                    else { codec.queueInputBuffer(inIndex, 0, n, extractor.sampleTime, 0); extractor.advance() }
                }
            }
            val outIndex = codec.dequeueOutputBuffer(info, 10_000)
            when {
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val f = codec.outputFormat
                    channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1); rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                }
                outIndex >= 0 -> {
                    val shorts = codec.getOutputBuffer(outIndex)!!.order(ByteOrder.nativeOrder()).asShortBuffer()
                    val frames = shorts.remaining() / channels
                    if (size + frames > out.size) out = out.copyOf(maxOf(out.size * 2, size + frames))
                    for (k in 0 until frames) {
                        var sum = 0
                        for (c in 0 until channels) sum += shorts.get()
                        out[size++] = (sum / channels).toShort()
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                }
            }
        }
        return PcmClip(out.copyOf(size), rate)
    } finally {
        runCatching { codec?.stop() }; runCatching { codec?.release() }; runCatching { extractor.release() }
    }
}

private fun createSilenceWav(context: Context, durationMs: Long): File {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val directory = File(context.cacheDir, "subtitle-voice-silence").apply { mkdirs() }
    val file = File(directory, "silence-${safeDuration}ms.wav")
    if (file.isFile && file.length() > 44L) return file
    val sampleRate = 44_100L
    val dataSize = ((safeDuration * sampleRate / 1_000L).coerceAtLeast(1L) * 2L).coerceAtMost(Int.MAX_VALUE.toLong() - 44L)
    FileOutputStream(file).use { output ->
        output.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeLittleEndianInt(output, (36L + dataSize).toInt())
        output.write("WAVE".toByteArray(Charsets.US_ASCII))
        output.write("fmt ".toByteArray(Charsets.US_ASCII))
        writeLittleEndianInt(output, 16)
        writeLittleEndianShort(output, 1)
        writeLittleEndianShort(output, 1)
        writeLittleEndianInt(output, sampleRate.toInt())
        writeLittleEndianInt(output, (sampleRate * 2L).toInt())
        writeLittleEndianShort(output, 2)
        writeLittleEndianShort(output, 16)
        output.write("data".toByteArray(Charsets.US_ASCII))
        writeLittleEndianInt(output, dataSize.toInt())
        val zeros = ByteArray(8_192)
        var remaining = dataSize
        while (remaining > 0L) {
            val count = minOf(remaining, zeros.size.toLong()).toInt()
            output.write(zeros, 0, count)
            remaining -= count
        }
    }
    return file
}

private fun writeLittleEndianInt(output: FileOutputStream, value: Int) {
    output.write(value and 0xFF)
    output.write((value ushr 8) and 0xFF)
    output.write((value ushr 16) and 0xFF)
    output.write((value ushr 24) and 0xFF)
}

private fun writeLittleEndianShort(output: FileOutputStream, value: Int) {
    output.write(value and 0xFF)
    output.write((value ushr 8) and 0xFF)
}

private fun readValidLogo(prefs: android.content.SharedPreferences): File? {
    val path = prefs.getString("custom_logo_path", null) ?: return null
    return File(path).takeIf { it.isFile && it.length() > 0 }
}

private fun copyBundledLogo(context: Context): File {
    val target = File(context.filesDir, "bundled-china-ai-logo.png")
    if (!target.isFile || target.length() == 0L) {
        context.resources.openRawResource(R.raw.bundled_china_ai_logo).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }
    check(target.isFile && target.length() > 0L) { "The built-in logo could not be loaded" }
    return target
}

private fun loadEditingPresets(prefs: android.content.SharedPreferences): LinkedHashMap<String, EditorPreset> {
    val saved = LinkedHashMap<String, EditorPreset>()
    val raw = prefs.getString("editing_presets", null) ?: return saved
    runCatching {
        val array = JSONArray(raw)
        for (index in 0 until array.length()) runCatching {
            val entry = array.getJSONObject(index)
            val name = entry.optString("name", "").trim()
            val settings = entry.optJSONObject("settings") ?: return@runCatching
            if (name.isNotEmpty()) saved[name] = editorPresetFromJson(settings)
        }
    }
    return saved
}

private fun saveEditingPresets(prefs: android.content.SharedPreferences, presets: Map<String, EditorPreset>): Boolean {
    val array = JSONArray()
    presets.forEach { (name, preset) ->
        array.put(JSONObject().put("name", name).put("settings", editorPresetToJson(preset)))
    }
    return prefs.edit().putString("editing_presets", array.toString()).commit()
}

private fun editorPresetToJson(preset: EditorPreset): JSONObject = JSONObject()
    .put("mirror", preset.mirror)
    .put("zoom", preset.zoom)
    .put("warmEnabled", preset.warmEnabled)
    .put("warmAmount", preset.warmAmount)
    .put("borderColorHex", preset.borderColorHex)
    .put("muteOriginal", preset.muteOriginal)
    .put("videoAudioVolume", preset.videoAudioVolume)
    .put("replacementAudioEnabled", preset.replacementAudioEnabled)
    .put("replacementAudioVolume", preset.replacementAudioVolume)
    .put("blurEnabled", preset.blurEnabled)
    .put("blurX", preset.blurRect.x)
    .put("blurY", preset.blurRect.y)
    .put("blurW", preset.blurRect.w)
    .put("blurH", preset.blurRect.h)
    .put("blurStrength", preset.blurStrength)
    .put("logoX", preset.logoPosition.x)
    .put("logoY", preset.logoPosition.y)
    .put("logoScale", preset.logoScale)
    .put("scrollingCaption", preset.scrollingCaption)
    .put("subtitleScript", preset.subtitleScript)
    .put("subtitleOffsetMs", preset.subtitleOffsetMs)
    .put("subtitleFontSp", preset.subtitleFontSp)
    .put("subtitleColorHex", preset.subtitleColorHex)
    .put("subtitlePositionX", preset.subtitlePositionX)
    .put("subtitlePositionY", preset.subtitlePositionY)

private fun editorPresetFromJson(json: JSONObject): EditorPreset = EditorPreset(
    mirror = json.optBoolean("mirror", false),
    zoom = json.optDouble("zoom", 1.08).toFloat().coerceIn(1f, 1.18f),
    warmEnabled = json.optBoolean("warmEnabled", true),
    warmAmount = json.optDouble("warmAmount", .3).toFloat().coerceIn(0f, 1f),
    borderColorHex = json.optString("borderColorHex", "#9C7BFF"),
    muteOriginal = json.optBoolean("muteOriginal", true),
    videoAudioVolume = json.optDouble("videoAudioVolume", .8).toFloat().coerceIn(0f, 1f),
    replacementAudioEnabled = json.optBoolean("replacementAudioEnabled", true),
    replacementAudioVolume = json.optDouble("replacementAudioVolume", .9).toFloat().coerceIn(0f, 1f),
    blurEnabled = json.optBoolean("blurEnabled", true),
    blurRect = BlurRect(
        json.optDouble("blurX", .22).toFloat().coerceIn(0f, 1f),
        json.optDouble("blurY", .70).toFloat().coerceIn(0f, 1f),
        json.optDouble("blurW", .56).toFloat().coerceIn(.16f, 1f),
        json.optDouble("blurH", .11).toFloat().coerceIn(.06f, .35f)
    ),
    blurStrength = json.optDouble("blurStrength", .92).toFloat().coerceIn(.15f, 1f),
    logoPosition = LogoPosition(json.optDouble("logoX", .86).toFloat(), json.optDouble("logoY", .92).toFloat()),
    logoScale = json.optDouble("logoScale", 1.0).toFloat().coerceIn(.4f, 2.2f),
    scrollingCaption = json.optString("scrollingCaption", ""),
    subtitleScript = json.optString("subtitleScript", ""),
    subtitleOffsetMs = json.optDouble("subtitleOffsetMs", 0.0).toFloat().coerceIn(-5000f, 5000f),
    subtitleFontSp = json.optDouble("subtitleFontSp", 12.0).toFloat().coerceIn(8f, 28f),
    subtitleColorHex = json.optString("subtitleColorHex", "#FFFFFF"),
    subtitlePositionX = json.optDouble("subtitlePositionX", .5).toFloat().coerceIn(.08f, .92f),
    subtitlePositionY = json.optDouble("subtitlePositionY", .83).toFloat().coerceIn(.08f, .92f)
)

private fun decodeLogoPreview(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) sample *= 2
    return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
}

private fun saveLogoPermanently(context: Context, uri: Uri): File {
    val mime = context.contentResolver.getType(uri)?.lowercase()
    val extension = when (mime) {
        "image/png" -> ".png"
        "image/jpeg", "image/jpg" -> ".jpg"
        "image/gif" -> ".gif"
        else -> {
            val name = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            when (name?.substringAfterLast('.', "")?.lowercase()) { "png" -> ".png"; "jpg", "jpeg" -> ".jpg"; "gif" -> ".gif"; else -> error("Choose a PNG, JPG, or GIF image") }
        }
    }
    val directory = File(context.filesDir, "custom-logo").apply { mkdirs() }
    val temp = File(directory, "logo-${UUID.randomUUID()}.tmp")
    val finalFile = File(directory, "logo$extension")
    context.contentResolver.openInputStream(uri).use { input -> requireNotNull(input) { "Image could not be opened" }.use { source -> FileOutputStream(temp).use { target -> source.copyTo(target) } } }
    if (temp.length() == 0L) { temp.delete(); error("Empty image") }
    if (finalFile.exists()) finalFile.delete()
    check(temp.renameTo(finalFile)) { "Unable to save image" }
    directory.listFiles()?.filter { it != finalFile }?.forEach { it.delete() }
    return finalFile
}

private fun parseSubtitleScript(raw: String): List<SubtitleCue> {
    val normalized = raw.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
    if (normalized.lineSequence().any { "-->" in it }) return parseSrtText(normalized)
    val linePattern = Regex("^\\s*\\[([^\\]]+)\\]\\s*(.+?)\\s*$")
    val cues = ArrayList<SubtitleCue>()
    normalized.lineSequence().forEachIndexed { index, line ->
        if (line.isBlank()) return@forEachIndexed
        val match = linePattern.matchEntire(line)
            ?: error("Line ${index + 1}: expected [start - end] subtitle text")
        val range = match.groupValues[1].split('-', limit = 2)
        if (range.size != 2) error("Line ${index + 1}: use [start - end] before the subtitle text")
        val start = parseSubtitleTime(range[0].trim())
        val end = parseSubtitleTime(range[1].trim())
        if (end <= start) error("Line ${index + 1}: end time must be later than start time")
        val (speaker, text) = parseSpeakerLabel(match.groupValues[2].trim())
        cues += SubtitleCue(start, end, text, speaker)
    }
    require(cues.isNotEmpty()) { "Add at least one line in [start - end] subtitle text format." }
    require(cues.size <= 20_000) { "Subtitle text contains too many lines." }
    return cues.sortedBy { it.startMs }
}

private fun parseSpeakerLabel(raw: String): Pair<SpeakerType, String> {
    val match = Regex("^\\s*([^:]{1,24})\\s*:\\s*(.+)$", RegexOption.DOT_MATCHES_ALL).matchEntire(raw)
        ?: return SpeakerType.UNKNOWN to raw.trim()
    val originalLabel = match.groupValues[1].trim()
    val burmeseSpeaker = when (originalLabel) {
        "ကလေးမ", "မိန်းကလေးငယ်" -> SpeakerType.CHILD_GIRL
        "ကလေးယောက်ျားလေး", "ကောင်လေး" -> SpeakerType.CHILD_BOY
        "ယောက်ကျားလေး", "ကျား" -> SpeakerType.MAN
        "မ" -> SpeakerType.WOMAN
        else -> null
    }
    if (burmeseSpeaker != null) return burmeseSpeaker to match.groupValues[2].trim()
    val normalized = originalLabel.lowercase()
        .replace(Regex("[^a-z\\u00C0-\\uFFFF]"), "")
    val speaker = when (normalized) {
        "leadman", "protagonistman" -> SpeakerType.LEAD_MALE
        "leadwoman", "protagonistwoman" -> SpeakerType.LEAD_FEMALE
        "supportingman", "supportman", "sidecharacterman" -> SpeakerType.SUPPORTING_MALE
        "supportingwoman", "supportwoman", "sidecharacterwoman" -> SpeakerType.SUPPORTING_FEMALE
        "man", "male", "boy", "ယောက်ကျား", "အမျိုးသား" -> SpeakerType.MAN
        "woman", "female", "girl", "မိန်းမ", "အမျိုးသမီး" -> SpeakerType.WOMAN
        "childboy", "boychild", "malechild", "ကလေးယောက်ျားလေး", "ကောင်လေး" -> SpeakerType.CHILD_BOY
        "childgirl", "girlchild", "femalechild", "ကလေးမ", "မိန်းကလေးငယ်" -> SpeakerType.CHILD_GIRL
        "child", "kid", "ကလေး" -> SpeakerType.CHILD
        "elderly", "oldman", "grandpa", "oldwoman", "grandma", "granny", "အဘိုး", "အဘွား", "လူကြီး", "လူအို" -> SpeakerType.ELDERLY
        else -> SpeakerType.UNKNOWN
    }
    return speaker to match.groupValues[2].trim()
}

private fun parseSubtitleTime(value: String): Long {
    val parts = value.trim().split(':')
    require(parts.size in 1..3) { "Invalid time '$value'. Use mm:ss, hh:mm:ss, or seconds." }
    val secondsPart = parts.last()
    val secondsWhole = secondsPart.substringBefore('.').toLongOrNull()
        ?: error("Invalid seconds in '$value'")
    val fraction = secondsPart.substringAfter('.', "").take(3).padEnd(3, '0').toLongOrNull() ?: 0L
    require(secondsWhole < 60 || parts.size == 1) { "Seconds must be less than 60 in '$value'." }
    val preceding = parts.dropLast(1).map { it.toLongOrNull() ?: error("Invalid time '$value'") }
    if (parts.size == 3) require(preceding.last() < 60) { "Minutes must be less than 60 in '$value'." }
    val wholeSeconds = when (parts.size) {
        1 -> secondsWhole
        2 -> preceding[0] * 60 + secondsWhole
        else -> preceding[0] * 3600 + preceding[1] * 60 + secondsWhole
    }
    return wholeSeconds * 1000 + fraction
}

private fun parseSrtText(raw: String): List<SubtitleCue> {
    val blocks = raw.replace("\r\n", "\n").replace('\r', '\n').split(Regex("\\n\\s*\\n"))
    val timestamp = Regex("(\\d{1,2}:\\d{2}:\\d{2}[,\\.]\\d{1,3})\\s*-->\\s*(\\d{1,2}:\\d{2}:\\d{2}[,\\.]\\d{1,3})")
    val cues = blocks.mapNotNull { block ->
        val lines = block.lines().map(String::trim).filter(String::isNotEmpty)
        val lineIndex = lines.indexOfFirst { timestamp.containsMatchIn(it) }
        if (lineIndex < 0) return@mapNotNull null
        val match = timestamp.find(lines[lineIndex]) ?: return@mapNotNull null
        val start = parseSubtitleTime(match.groupValues[1].replace(',', '.'))
        val end = parseSubtitleTime(match.groupValues[2].replace(',', '.'))
        val text = lines.drop(lineIndex + 1).joinToString(" ").replace(Regex("<[^>]*>"), "").trim()
        if (text.isBlank() || end <= start) null else {
            val (speaker, spokenText) = parseSpeakerLabel(text)
            SubtitleCue(start, end, spokenText, speaker)
        }
    }.sortedBy { it.startMs }
    require(cues.isNotEmpty()) { "No valid SRT subtitle lines were found." }
    require(cues.size <= 20_000) { "Subtitle file contains too many lines." }
    return cues
}

private fun activeSubtitleCue(cues: List<SubtitleCue>, timeMs: Long, offsetMs: Long): SubtitleCue? =
    cues.firstOrNull { timeMs >= it.startMs + offsetMs && timeMs < it.endMs + offsetMs }

private fun formatSubtitleTime(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val minutes = safe / 60_000L
    val seconds = (safe % 60_000L) / 1_000L
    val millis = safe % 1_000L
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
}
