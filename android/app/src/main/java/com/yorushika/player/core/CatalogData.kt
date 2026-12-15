package com.yorushika.player.core

object CatalogData {
    val releases: List<YorushikaRelease> = listOf(
        YorushikaRelease(
            id = "second-person",
            title = "二人称",
            romaji = "Nininshou",
            year = "2026",
            kind = "Concept Album",
            category = ReleaseCategory.BAND,
            description = "以书信与第二人称叙事串联的新篇章，收录《晴る》《太陽》《火星人》《修羅》等。",
            coverKey = "second_person",
            tracks = listOf(
                "早朝、郵便受け", "雲になる", "花も騒めく", "魔性", "プレイシック",
                "ポスト春", "太陽", "晴る", "忘れてください", "修羅", "火星人",
                "ルバート", "火葬", "アポリア", "へび", "うめき", "啄木鳥",
                "ヒッチコック", "月光浴", "千鳥", "櫂", "海へ",
            ),
        ),
        YorushikaRelease(
            id = "magic-lantern",
            title = "幻燈",
            romaji = "Gentou",
            year = "2023",
            kind = "Music Art Book",
            category = ReleaseCategory.BAND,
            description = "以文学名篇为灵感的音乐画集，收录《左右盲》《アルジャーノン》《451》《又三郎》。",
            coverKey = "magic_lantern",
            tracks = listOf(
                "夏の肖像", "都落ち", "ブレーメン", "チノカテ", "雪国",
                "月に吠える", "451", "パドドゥ", "又三郎", "靴の花火",
                "老人と海", "さよならモルテン", "いさな", "左右盲", "アルジャーノン",
            ),
        ),
        YorushikaRelease(
            id = "creation",
            title = "創作",
            romaji = "Sousaku",
            year = "2021",
            kind = "EP",
            category = ReleaseCategory.BAND,
            description = "以春风与创作为题的五曲短篇集，收录《春泥棒》《風を食む》《嘘月》。",
            coverKey = "creation",
            tracks = listOf("強盗と花束", "春泥棒", "創作", "風を食む", "嘘月"),
        ),
        YorushikaRelease(
            id = "plagiarism",
            title = "盗作",
            romaji = "Tousaku",
            year = "2020",
            kind = "3rd Full Album",
            category = ReleaseCategory.BAND,
            description = "关于「破坏冲动」与音乐盗窃者的长篇概念专辑，收录《思想犯》《夜行》《花に亡霊》。",
            coverKey = "plagiarism",
            tracks = listOf(
                "音楽泥棒の自白", "昼鳶", "春ひさぎ", "爆弾魔", "青年期、空き巣",
                "レプリカント", "花人局", "朱夏期、音楽泥棒", "盗作", "思想犯",
                "逃亡", "幼年期、思い出の中", "夜行", "花に亡霊",
            ),
        ),
        YorushikaRelease(
            id = "elma",
            title = "エルマ",
            romaji = "Elma",
            year = "2019",
            kind = "2nd Full Album",
            category = ReleaseCategory.BAND,
            description = "沿着艾米的足迹，在瑞典旅途中写下的回信与日记，收录《雨とカプチーノ》《ノーチラス》。",
            coverKey = "elma",
            tracks = listOf(
                "車窓", "憂一乗", "夕凪、某、花惑い", "雨とカプチーノ", "湖の街",
                "神様のダンス", "雨晴るる", "歩く", "心に穴が空いた", "森の教会",
                "声", "エイミー", "海底、月明かり", "ノーチラス",
            ),
        ),
        YorushikaRelease(
            id = "dakara-boku-wa",
            title = "だから僕は音楽を辞めた",
            romaji = "Dakara Boku wa Ongaku wo Yameta",
            year = "2019",
            kind = "1st Full Album",
            category = ReleaseCategory.BAND,
            description = "艾米写给艾尔玛的告别信与十四首旅途记录，收录《藍二乗》《パレード》。",
            coverKey = "music",
            tracks = listOf(
                "8/31", "藍二乗", "八月、某、月明かり", "詩書きとコーヒー", "7/13",
                "踊ろうぜ", "六月は雨上がりの街を書く", "五月は花緑青の窓辺から",
                "夜紛い", "5/6", "パレード", "エルマ", "4/10", "だから僕は音楽を辞めた",
            ),
        ),
        YorushikaRelease(
            id = "makeinu",
            title = "負け犬にアンコールはいらない",
            romaji = "Makeinu ni Encore wa Iranai",
            year = "2018",
            kind = "2nd Mini Album",
            category = ReleaseCategory.BAND,
            description = "夜鹿第二张迷你专辑，收录《ヒッチコック》《ただ君に晴れ》《冬眠》。",
            coverKey = "music",
            tracks = listOf(
                "前世", "負け犬にアンコールはいらない", "爆弾魔", "ヒッチコック",
                "落下", "準透明少年", "ただ君に晴れ", "冬眠", "夏、バス停、君を待つ",
            ),
        ),
        YorushikaRelease(
            id = "natsukusa",
            title = "夏草が邪魔をする",
            romaji = "Natsukusa ga Jama wo Suru",
            year = "2017",
            kind = "1st Mini Album",
            category = ReleaseCategory.BAND,
            description = "夜鹿出道首张迷你专辑，收录《言って。》《雲と幽霊》《靴の花火》。",
            coverKey = "elma",
            tracks = listOf("夏陰、ピアノを弾く", "カトレア", "言って。", "あの夏に咲け", "飛行", "靴の花火", "雲と幽霊"),
        ),
        YorushikaRelease(
            id = "tsuki-wo-aruiteiru",
            title = "月を歩いている",
            romaji = "Tsuki wo Aruiteiru",
            year = "2016",
            kind = "n-buna 2nd Album",
            category = ReleaseCategory.NBUNA,
            description = "n-buna 以童话为题材的个人概念专辑，收录《白ゆき》《ラプンツェル》《花降らし》。",
            coverKey = "magic_lantern",
            tracks = listOf(
                "モノローグ", "ルラ", "三月と狼少年", "歌う睡蓮", "花降らし", "落花",
                "泣いた振りをした", "白ゆき", "ラプンツェル", "落陽", "白ゆきの独白",
                "セロ弾き群青", "それでもいいよ。", "かぐや", "エピローグ",
            ),
        ),
        YorushikaRelease(
            id = "hana-to-mizuame",
            title = "花と水飴、最終電車",
            romaji = "Hana to Mizuame, Saishuu Densha",
            year = "2015",
            kind = "n-buna 1st Album",
            category = ReleaseCategory.NBUNA,
            description = "n-buna 个人首张正式专辑，收录《ウミユリ海底譚》《透明エレジー》《夜明けと蛍》。",
            coverKey = "creation",
            tracks = listOf(
                "もうじき夏が終わるから", "無人駅", "始発カフカ", "ウミユリ海底譚", "昼青",
                "拝啓、夏に溺れる", "ヒグレギ", "透明エレジー", "夜祭前に", "メリュー",
                "着火、カウントダウン", "敬具", "ずっと空を見ていた", "夜明けと蛍", "花と水飴、最終電車",
            ),
        ),
        YorushikaRelease(
            id = "suis-solo",
            title = "suis 个人单曲选",
            romaji = "suis Solo Works",
            year = "2021–2026",
            kind = "suis Solo",
            category = ReleaseCategory.SUIS,
            description = "suis 个人演唱单曲与翻唱合集，收录《若者のすべて》《星めぐる詩》《少年時代》。",
            coverKey = "second_person",
            tracks = listOf("猫日", "紙ひこうき", "若者のすべて", "星めぐる詩", "Travelers", "サンサーラ", "少年時代"),
        ),
        YorushikaRelease(
            id = "collab-works",
            title = "合作与联动作品",
            romaji = "Collaborations",
            year = "2016–2026",
            kind = "Collaborations",
            category = ReleaseCategory.COLLAB,
            description = "n-buna / suis 参与创作、Remix 与客座演唱的代表合作曲目。",
            coverKey = "plagiarism",
            tracks = listOf(
                "花に夕景", "青春なんていらないわ", "永遠はきらい", "unravel",
                "風のアンセム", "Synchrome", "ソウルズ", "vous", "ナイトルーティーン", "宇宙の季節",
            ),
        ),
    )

    fun releasesByCategory(category: ReleaseCategory): List<YorushikaRelease> {
        if (category == ReleaseCategory.ALL) return releases
        return releases.filter { it.category == category }
    }

    fun matchReleaseId(trackTitle: String): String? {
        val normalized = trackTitle.lowercase()
        for (release in releases) {
            if (release.tracks.any { candidate -> normalized.contains(candidate.lowercase()) }) {
                return release.id
            }
        }
        return null
    }
}
