package com.example.audio

enum class VoiceEngineMode(val label: String, val description: String) {
    GEMINI_NEURAL(
        label = "Suara AI Natural",
        description = "Suara manusia ekspresif (tidak kaku) dengan 24 pilihan karakter",
    ),
    DEVICE_LOCAL(
        label = "Suara HP Offline",
        description = "Pakai mesin TTS bawaan perangkat tanpa kuota internet",
    ),
}

enum class VoiceGender(val label: String) {
    ALL("Semua"),
    FEMALE("Cewek"),
    MALE("Cowok"),
}

data class GeminiVoiceOption(
    val id: String,
    val displayName: String,
    val gender: VoiceGender,
    val characterNote: String,
    val sampleLine: String,
)

enum class VoiceStylePreset(
    val label: String,
    val stylePrompt: String,
    val pitchMultiplier: Float,
    val rateMultiplier: Float,
) {
    AUTO_BY_EXPRESSION(
        label = "Otomatis",
        stylePrompt = "warm, natural, expressive Indonesian TikTok live host",
        pitchMultiplier = 1.03f,
        rateMultiplier = 1.04f,
    ),
    FRIENDLY_HOST(
        label = "Ramah & Ceria",
        stylePrompt = "cheerful, warm, friendly conversational Indonesian host",
        pitchMultiplier = 1.06f,
        rateMultiplier = 1.05f,
    ),
    EXCITED_PROMO(
        label = "Heboh Jualan",
        stylePrompt = "excited, energetic, fast-paced upbeat live shopping host",
        pitchMultiplier = 1.12f,
        rateMultiplier = 1.14f,
    ),
    CHILL_CASUAL(
        label = "Santai Ngobrol",
        stylePrompt = "casual, relaxed, natural everyday friendly chat",
        pitchMultiplier = 0.98f,
        rateMultiplier = 0.96f,
    ),
    CUTE_PLAYFUL(
        label = "Lucu & Imut",
        stylePrompt = "playful, cute, bright bubbly animated character voice",
        pitchMultiplier = 1.20f,
        rateMultiplier = 1.06f,
    ),
    CALM_SOFT(
        label = "Kalem & Lembut",
        stylePrompt = "gentle, soft, polite, soothing customer service voice",
        pitchMultiplier = 0.96f,
        rateMultiplier = 0.92f,
    ),
    FUNNY_TEASING(
        label = "Kocak & Seru",
        stylePrompt = "lively, humorous, expressive with lighthearted amused tone",
        pitchMultiplier = 1.08f,
        rateMultiplier = 1.08f,
    ),
    WHISPER_SECRET(
        label = "Bisik Promo",
        stylePrompt = "softly whispered, playful secret discount reveal",
        pitchMultiplier = 0.92f,
        rateMultiplier = 0.90f,
    ),
}

data class LocalVoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isHighQuality: Boolean,
)

object VoiceCatalog {
    val geminiVoices: List<GeminiVoiceOption> = listOf(
        // Female voices
        GeminiVoiceOption("Leda", "Leda", VoiceGender.FEMALE, "Muda, manis & ceria", "Halo kak! Stoknya masih ready nih, yuk langsung dicek keranjang kuningnya ya!"),
        GeminiVoiceOption("Sulafat", "Sulafat", VoiceGender.FEMALE, "Hangat, ramah & akrab", "Selamat datang yang baru gabung! Tanya-tanya aja di komentar ya kak."),
        GeminiVoiceOption("Aoede", "Aoede", VoiceGender.FEMALE, "Santai, ringan & natural", "Iya kak, bahannya adem banget dipakai seharian, nggak bikin gerah sama sekali."),
        GeminiVoiceOption("Zephyr", "Zephyr", VoiceGender.FEMALE, "Cerah, lincah & energik", "Wah makasih banget kak udah kirim gift! Semoga rezekinya makin lancar ya!"),
        GeminiVoiceOption("Laomedeia", "Laomedeia", VoiceGender.FEMALE, "Semangat & heboh live", "Jangan sampai kehabisan ya kak, promo spesialnya cuma pas live sekarang aja lho!"),
        GeminiVoiceOption("Despina", "Despina", VoiceGender.FEMALE, "Halus, lembut & nyaman", "Buat ukuran L masih aman banget kok kak, pengirimannya hari ini juga ya."),
        GeminiVoiceOption("Callirrhoe", "Callirrhoe", VoiceGender.FEMALE, "Asik & kayak ngobrol", "Serius deh ini best seller banget minggu ini, warnanya juga cakep-cakep semua."),
        GeminiVoiceOption("Erinome", "Erinome", VoiceGender.FEMALE, "Jernih, rapi & jelas", "Harganya lagi diskon spesial jadi lima puluh sembilan ribu aja kak."),
        GeminiVoiceOption("Kore", "Kore", VoiceGender.FEMALE, "Tegas & meyakinkan", "Bisa bayar di tempat COD ke seluruh Indonesia ya kak, langsung checkout aja."),
        GeminiVoiceOption("Gacrux", "Gacrux", VoiceGender.FEMALE, "Dewasa & elegan", "Kualitas jahitannya rapi banget kak, dijamin puas pas paketnya sampai."),
        GeminiVoiceOption("Vindemiatrix", "Vindemiatrix", VoiceGender.FEMALE, "Kalem & penyabar", "Pelan-pelan aja pilih warnanya ya kak, kalau bingung boleh tanya aku di sini."),
        GeminiVoiceOption("Autonoe", "Autonoe", VoiceGender.FEMALE, "Ceria & bersahabat", "Halo semuanya! Yang baru mampir jangan lupa tap-tap layarnya dulu ya."),
        GeminiVoiceOption("Achernar", "Achernar", VoiceGender.FEMALE, "Pelan, halus & syahdu", "Makasih banyak ya kak udah nemenin live malam ini, sehat selalu."),
        GeminiVoiceOption("Pulcherrima", "Pulcherrima", VoiceGender.FEMALE, "Lugas & percaya diri", "Garansi tukar ukuran kalau kebesaran atau kekecilan ya kak, aman banget."),

        // Male voices
        GeminiVoiceOption("Puck", "Puck", VoiceGender.MALE, "Lincah, kocak & ceria", "Wih rame banget nih! Ayo kak komen mau dispill warna yang mana nih?"),
        GeminiVoiceOption("Achird", "Achird", VoiceGender.MALE, "Ramah, santai & akrab", "Halo bang, ini ready semua ukuran dari M sampai double XL ya!"),
        GeminiVoiceOption("Sadachbia", "Sadachbia", VoiceGender.MALE, "Hidup, seru & antusias", "Mantap! Makasih banyak gift-nya bro, gokil banget dah!"),
        GeminiVoiceOption("Fenrir", "Fenrir", VoiceGender.MALE, "Heboh, bertenaga & seru", "Buruan sikat sekarang kak, stok warna hitam tinggal dikit lagi nih!"),
        GeminiVoiceOption("Algieba", "Algieba", VoiceGender.MALE, "Halus, adem & tenang", "Bahannya katun lembut ya kak, nyaman banget dipakai buat santai maupun keluar."),
        GeminiVoiceOption("Zubenelgenubi", "Zubenelgenubi", VoiceGender.MALE, "Kasual gaya nongkrong", "Santai aja kak, tanya-tanya dulu boleh banget sebelum checkout."),
        GeminiVoiceOption("Charon", "Charon", VoiceGender.MALE, "Informatif & detail", "Untuk detail bahannya tebal tapi tetap ringan dan gampang menyerap keringat."),
        GeminiVoiceOption("Alnilam", "Alnilam", VoiceGender.MALE, "Mantap & berwibawa", "Pastikan cek voucher gratis ongkirnya sebelum bayar ya teman-teman."),
        GeminiVoiceOption("Umbriel", "Umbriel", VoiceGender.MALE, "Rileks & kalem", "Oke siap kak, nanti langsung aku spill dari deket biar kelihatan jelas ya."),
        GeminiVoiceOption("Sadaltager", "Sadaltager", VoiceGender.MALE, "Rapi & meyakinkan", "Semua pesanan yang masuk sebelum jam lima sore kita kirim di hari yang sama."),
    )

    fun findGeminiVoice(voiceId: String): GeminiVoiceOption {
        return geminiVoices.firstOrNull { it.id.equals(voiceId, ignoreCase = true) }
            ?: geminiVoices.first()
    }
}
