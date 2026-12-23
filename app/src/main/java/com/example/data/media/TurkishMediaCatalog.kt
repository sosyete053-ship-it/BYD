package com.example.data.media

import com.example.R
import com.example.data.model.EntertainmentChannel
import com.example.data.model.MediaModuleType
import com.example.data.model.RadioCategory
import com.example.data.model.StreamHealthStatus
import com.example.data.model.TvCategory

/**
 * Curated official & legally accessible Turkish radio & live TV catalog.
 * IMPORTANT: No station is assumed online at startup — StreamHealthChecker verifies
 * every stream URL live and marks unreachable streams OFFLINE automatically.
 */
object TurkishMediaCatalog {

    val radioStations: List<EntertainmentChannel> = listOf(
        // TRT Resmi Radyolar (official live.trt.com.tr HLS)
        EntertainmentChannel(
            id = "radio_trt_radyo1",
            title = "TRT Radyo 1",
            subtitle = "Resmî TRT Yayını • Haber & Kültür",
            module = MediaModuleType.RADIO,
            streamUrl = "https://radio-trtradyo1.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtdinle.com/canli/trt-radyo-1",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Haber",
            radioCategory = RadioCategory.NEWS,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_trt_fm",
            title = "TRT FM",
            subtitle = "Resmî TRT Yayını • Türkçe Pop",
            module = MediaModuleType.RADIO,
            streamUrl = "https://radio-trtfm.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtdinle.com/canli/trt-fm",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Türkçe Pop",
            radioCategory = RadioCategory.TURKISH_POP,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_trt_nagme",
            title = "TRT Nağme",
            subtitle = "Resmî TRT Yayını • Türk Sanat Müziği",
            module = MediaModuleType.RADIO,
            streamUrl = "https://radio-trtnagme.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtdinle.com/canli/trt-nagme",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Türk Sanat Müziği",
            radioCategory = RadioCategory.TSM,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_trt_turku",
            title = "TRT Türkü",
            subtitle = "Resmî TRT Yayını • Türk Halk Müziği",
            module = MediaModuleType.RADIO,
            streamUrl = "https://radio-trtturku.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtdinle.com/canli/trt-turku",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Türk Halk Müziği",
            radioCategory = RadioCategory.THM,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_trt_radyo3",
            title = "TRT Radyo 3",
            subtitle = "Resmî TRT Yayını • Klasik & Caz",
            module = MediaModuleType.RADIO,
            streamUrl = "https://radio-trtradyo3.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtdinle.com/canli/trt-radyo-3",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Klasik Müzik",
            radioCategory = RadioCategory.CLASSICAL,
            qualityLabel = "HLS",
            isLive = true
        ),
        // PowerApp Resmi HLS Yayınları
        EntertainmentChannel(
            id = "radio_power_turk",
            title = "Power Türk",
            subtitle = "PowerApp Resmi Yayın • Türkçe Pop",
            module = MediaModuleType.RADIO,
            streamUrl = "https://listen.powerapp.com.tr/powerturk/abr/powerturk/128/playlist.m3u8",
            officialWebUrl = "https://www.powerapp.com.tr/powerturk",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Türkçe Pop",
            radioCategory = RadioCategory.TURKISH_POP,
            qualityLabel = "128k HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_power_fm",
            title = "Power FM",
            subtitle = "PowerApp Resmi Yayın • Yabancı Hit",
            module = MediaModuleType.RADIO,
            streamUrl = "https://listen.powerapp.com.tr/powerfm/abr/powerfm/128/playlist.m3u8",
            officialWebUrl = "https://www.powerapp.com.tr/powerfm",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Yabancı Pop",
            radioCategory = RadioCategory.FOREIGN_POP,
            qualityLabel = "128k HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_power_love",
            title = "Power Love",
            subtitle = "PowerApp Resmi Yayın • Slow & Aşk",
            module = MediaModuleType.RADIO,
            streamUrl = "https://listen.powerapp.com.tr/powerlove/abr/powerlove/128/playlist.m3u8",
            officialWebUrl = "https://www.powerapp.com.tr/powerlove",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Slow",
            radioCategory = RadioCategory.SLOW,
            qualityLabel = "128k HLS",
            isLive = true
        ),
        // Kral Grubu
        EntertainmentChannel(
            id = "radio_kral_fm",
            title = "Kral FM",
            subtitle = "Doğuş Yayın • Arabesk & Fantazi",
            module = MediaModuleType.RADIO,
            streamUrl = "https://dygedge2.radyotvonline.net/kralfm/playlist.m3u8",
            officialWebUrl = "https://www.kralmuzik.com.tr/radyo/kral-fm",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Arabesk",
            radioCategory = RadioCategory.ARABESK,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_kral_pop",
            title = "Kral Pop",
            subtitle = "Doğuş Yayın • Türkçe Pop",
            module = MediaModuleType.RADIO,
            streamUrl = "http://46.20.3.201:80/",
            officialWebUrl = "https://www.kralmuzik.com.tr/radyo/kral-pop",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Türkçe Pop",
            radioCategory = RadioCategory.TURKISH_POP,
            qualityLabel = "Icecast",
            isLive = true
        ),
        // Karnaval / StreamTheWorld
        EntertainmentChannel(
            id = "radio_joyturk",
            title = "JoyTürk",
            subtitle = "Karnaval Yayın • Türkçe Slow",
            module = MediaModuleType.RADIO,
            streamUrl = "http://provisioning.streamtheworld.com/pls/JOY_TURKAAC.pls",
            officialWebUrl = "https://karnaval.com/radyolar/joyturk",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Slow",
            radioCategory = RadioCategory.SLOW,
            qualityLabel = "AAC",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_joy_fm",
            title = "Joy FM",
            subtitle = "Karnaval Yayın • Yabancı Slow",
            module = MediaModuleType.RADIO,
            streamUrl = "http://playerservices.streamtheworld.com/api/livestream-redirect/JOY_FM.mp3",
            officialWebUrl = "https://karnaval.com/radyolar/joyfm",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Slow",
            radioCategory = RadioCategory.SLOW,
            qualityLabel = "MP3",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_metro_fm",
            title = "Metro FM",
            subtitle = "Karnaval Yayın • Yabancı Hit",
            module = MediaModuleType.RADIO,
            streamUrl = "http://playerservices.streamtheworld.com/api/livestream-redirect/METRO_FM.mp3",
            officialWebUrl = "https://karnaval.com/radyolar/metrofm",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Yabancı Pop",
            radioCategory = RadioCategory.FOREIGN_POP,
            qualityLabel = "MP3",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_super_fm",
            title = "Süper FM",
            subtitle = "Karnaval Yayın • Türkçe Pop",
            module = MediaModuleType.RADIO,
            streamUrl = "https://provisioning.streamtheworld.com/pls/SUPER_FMAAC.pls",
            officialWebUrl = "https://karnaval.com/radyolar/superfm",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Türkçe Pop",
            radioCategory = RadioCategory.TURKISH_POP,
            qualityLabel = "AAC",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_virgin_tr",
            title = "Virgin Radio Türkiye",
            subtitle = "Karnaval Yayın • Yabancı Pop & Rock",
            module = MediaModuleType.RADIO,
            streamUrl = "https://playerservices.streamtheworld.com/api/livestream-redirect/VIRGIN_RADIO.mp3",
            officialWebUrl = "https://karnaval.com/radyolar/virginradioturkiye",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Yabancı Pop",
            radioCategory = RadioCategory.FOREIGN_POP,
            qualityLabel = "MP3",
            isLive = true
        ),
        // Number1, Radyo D, NTV Radyo, Fenomen, Slow Türk
        EntertainmentChannel(
            id = "radio_number1_fm",
            title = "Number1 FM",
            subtitle = "Number1 Medya • Dans & Yabancı Hit",
            module = MediaModuleType.RADIO,
            streamUrl = "https://n10101m.mediatriple.net/numberone",
            officialWebUrl = "https://www.numberone.com.tr/muzik/number1-fm/",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Elektronik",
            radioCategory = RadioCategory.ELECTRONIC,
            qualityLabel = "AAC/MP3",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_radyo_d",
            title = "Radyo D",
            subtitle = "Demirören Medya • Türkçe Pop",
            module = MediaModuleType.RADIO,
            streamUrl = "https://ssldyg.radyotvonline.com/dyg/radyod.smil/playlist.m3u8",
            officialWebUrl = "https://www.radyod.com/",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Türkçe Pop",
            radioCategory = RadioCategory.TURKISH_POP,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_ntv_radyo",
            title = "NTV Radyo",
            subtitle = "Doğuş Yayın • Haber & Caz",
            module = MediaModuleType.RADIO,
            streamUrl = "https://ssldyg.radyotvonline.com/dyg/ntvradyo.smil/playlist.m3u8",
            officialWebUrl = "https://www.ntvradyo.com.tr/",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Haber",
            radioCategory = RadioCategory.NEWS,
            qualityLabel = "HLS",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_fenomen",
            title = "Radyo Fenomen",
            subtitle = "Resmî Icecast • Dance & Hit",
            module = MediaModuleType.RADIO,
            streamUrl = "https://live.radyofenomen.com/fenomen/128/icecast.audio",
            officialWebUrl = "https://www.radyofenomen.com/",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Elektronik",
            radioCategory = RadioCategory.ELECTRONIC,
            qualityLabel = "128k ICY",
            isLive = true
        ),
        EntertainmentChannel(
            id = "radio_slow_turk",
            title = "Slow Türk",
            subtitle = "Türkçe Slow & Romantik",
            module = MediaModuleType.RADIO,
            streamUrl = "https://ssldyg.radyotvonline.com/dyg/slowturk.smil/playlist.m3u8",
            officialWebUrl = "https://www.slowturk.com.tr/",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Slow",
            radioCategory = RadioCategory.SLOW,
            qualityLabel = "HLS",
            isLive = true
        ),
        // Extra verified open electronic/jazz fallback stream
        EntertainmentChannel(
            id = "radio_soma_groovesalad",
            title = "SomaFM Groove Salad",
            subtitle = "Uluslararası • Ambient & Chillout",
            module = MediaModuleType.RADIO,
            streamUrl = "https://ice1.somafm.com/groovesalad-128-mp3",
            officialWebUrl = "https://somafm.com/groovesalad/",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Elektronik",
            radioCategory = RadioCategory.ELECTRONIC,
            qualityLabel = "128k MP3",
            isLive = true
        )
    )

    val tvChannels: List<EntertainmentChannel> = listOf(
        // Official TRT HLS Live TV Streams
        EntertainmentChannel(
            id = "tv_trt1",
            title = "TRT 1",
            subtitle = "Resmî TRT HD • Park Hâlinde Video",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trt1.medya.trt.com.tr/master_720.m3u8",
            officialWebUrl = "https://www.tabii.com/tr/watch/live/trt1",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Ulusal TV",
            tvCategory = TvCategory.NATIONAL,
            qualityLabel = "720p HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_haber",
            title = "TRT Haber",
            subtitle = "Resmî TRT Haber • Canlı Yayın",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trthaber.medya.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trthaber.com/canli-yayin-izle.html",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Haber",
            tvCategory = TvCategory.NEWS,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_spor",
            title = "TRT Spor",
            subtitle = "Resmî TRT Spor • Canlı Yayın",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trtspor1.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtspor.com.tr/canli-yayin-izle/trt-spor",
            artRes = R.drawable.img_byd_seal_u,
            categoryLabel = "Spor",
            tvCategory = TvCategory.SPORTS,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_belgesel",
            title = "TRT Belgesel",
            subtitle = "Resmî TRT Belgesel • Canlı",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trtbelgesel.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.tabii.com/tr/watch/live/trtbelgesel",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Belgesel",
            tvCategory = TvCategory.DOCUMENTARY,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_muzik",
            title = "TRT Müzik",
            subtitle = "Resmî TRT Müzik • Canlı Yayın",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trtmuzik.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.tabii.com/tr/watch/live/trtmuzik",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Müzik TV",
            tvCategory = TvCategory.MUSIC_TV,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_avaz",
            title = "TRT Avaz",
            subtitle = "Türk Dünyası • Kültür & Sanat",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trtavaz.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtavaz.com.tr/canli-yayin",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Kültür & Sanat",
            tvCategory = TvCategory.CULTURE,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_kurdi",
            title = "TRT Kurdî",
            subtitle = "Resmî TRT • Kültür & Haber",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trtkurdi.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtkurdi.com.tr/zindi",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Kültür & Sanat",
            tvCategory = TvCategory.CULTURE,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        EntertainmentChannel(
            id = "tv_trt_world",
            title = "TRT World",
            subtitle = "Uluslararası İngilizce Haber",
            module = MediaModuleType.LIVE_TV,
            streamUrl = "https://tv-trtworld.live.trt.com.tr/master.m3u8",
            officialWebUrl = "https://www.trtworld.com/live",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Uluslararası",
            tvCategory = TvCategory.INTERNATIONAL,
            qualityLabel = "HD HLS",
            isVideo = true,
            isLive = true
        ),
        // Honest official-web-player channels (DRM / dynamic token rotation prevents direct third-party HLS)
        EntertainmentChannel(
            id = "tv_web_ntv",
            title = "NTV",
            subtitle = "Resmî Web Oynatıcı (Token Korumalı)",
            module = MediaModuleType.LIVE_TV,
            streamUrl = null,
            officialWebUrl = "https://www.ntv.com.tr/canli-yayin/ntv",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Haber",
            tvCategory = TvCategory.NEWS,
            qualityLabel = "Resmî Web",
            isVideo = true,
            isLive = true,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY,
            healthDetail = "Yayıncı token koruması nedeniyle resmî sitede açılır."
        ),
        EntertainmentChannel(
            id = "tv_web_haberturk",
            title = "Habertürk TV",
            subtitle = "Resmî Web Oynatıcı (Token Korumalı)",
            module = MediaModuleType.LIVE_TV,
            streamUrl = null,
            officialWebUrl = "https://www.haberturk.com/canliyayin",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Haber",
            tvCategory = TvCategory.NEWS,
            qualityLabel = "Resmî Web",
            isVideo = true,
            isLive = true,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY,
            healthDetail = "Yayıncı token koruması nedeniyle resmî sitede açılır."
        ),
        EntertainmentChannel(
            id = "tv_web_bloomberght",
            title = "Bloomberg HT",
            subtitle = "Ekonomi & Finans • Resmî Web Yayını",
            module = MediaModuleType.LIVE_TV,
            streamUrl = null,
            officialWebUrl = "https://www.bloomberght.com/tv",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Haber",
            tvCategory = TvCategory.NEWS,
            qualityLabel = "Resmî Web",
            isVideo = true,
            isLive = true,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY,
            healthDetail = "Yayıncı token koruması nedeniyle resmî sitede açılır."
        ),
        EntertainmentChannel(
            id = "tv_web_ahaber",
            title = "A Haber",
            subtitle = "Canlı Haber • Resmî Web Yayını",
            module = MediaModuleType.LIVE_TV,
            streamUrl = null,
            officialWebUrl = "https://www.ahaber.com.tr/canli-yayin",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Haber",
            tvCategory = TvCategory.NEWS,
            qualityLabel = "Resmî Web",
            isVideo = true,
            isLive = true,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY,
            healthDetail = "Yayıncı token koruması nedeniyle resmî sitede açılır."
        )
    )

    val youtubeMusicShortcuts: List<EntertainmentChannel> = listOf(
        EntertainmentChannel(
            id = "ytm_home",
            title = "YouTube Music Ana Sayfa",
            subtitle = "Resmî hesap ve önerilenler",
            module = MediaModuleType.YOUTUBE_MUSIC,
            streamUrl = null,
            externalPackage = "com.google.android.apps.youtube.music",
            externalUrl = "https://music.youtube.com/",
            artRes = R.drawable.img_album_night_drive,
            categoryLabel = "Uygulama",
            isVideo = false,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY
        ),
        EntertainmentChannel(
            id = "ytm_library",
            title = "Kitaplığım & Çalma Listelerim",
            subtitle = "Kayıtlı albümler ve beğenilen şarkılar",
            module = MediaModuleType.YOUTUBE_MUSIC,
            streamUrl = null,
            externalPackage = "com.google.android.apps.youtube.music",
            externalUrl = "https://music.youtube.com/library",
            artRes = R.drawable.img_album_anatolian,
            categoryLabel = "Kitaplık",
            isVideo = false,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY
        ),
        EntertainmentChannel(
            id = "ytm_explore",
            title = "Keşfet & Listeler",
            subtitle = "Yeni çıkanlar ve ruh hâli listeleri",
            module = MediaModuleType.YOUTUBE_MUSIC,
            streamUrl = null,
            externalPackage = "com.google.android.apps.youtube.music",
            externalUrl = "https://music.youtube.com/explore",
            artRes = R.drawable.img_album_live_radio,
            categoryLabel = "Keşfet",
            isVideo = false,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY
        ),
        EntertainmentChannel(
            id = "ytm_liked",
            title = "Beğendiğim Müzikler",
            subtitle = "Favori şarkılarınız",
            module = MediaModuleType.YOUTUBE_MUSIC,
            streamUrl = null,
            externalPackage = "com.google.android.apps.youtube.music",
            externalUrl = "https://music.youtube.com/playlist?list=LM",
            artRes = R.drawable.img_byd_seal_u,
            categoryLabel = "Favoriler",
            isVideo = false,
            healthStatus = StreamHealthStatus.EXTERNAL_ONLY
        )
    )

    val allDirectAndExternal: List<EntertainmentChannel>
        get() = radioStations + tvChannels + youtubeMusicShortcuts
}
