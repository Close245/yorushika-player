import Foundation

public enum CatalogData {
    public static let releases: [YorushikaRelease] = [
        YorushikaRelease(
            id: "dakara-boku-wa",
            title: "だから僕は音楽を辞めた",
            romaji: "Dakara Boku wa Ongaku wo Yameta",
            year: "2019",
            kind: "1st Full Album",
            description: "艾米写给艾尔玛的告别信与十四首旅途记录。",
            coverAssetName: "cover_music",
            tracks: [
                "8/31", "藍二乗", "八月、某、月明かり", "詩書きとコーヒー", "7/13",
                "踊ろうぜ", "六月は雨上がりの街を書く", "五月は花緑青の窓辺から",
                "夜紛い", "5/6", "パレード", "エルマ", "4/10", "だから僕は音楽を辞めた",
            ]
        ),
        YorushikaRelease(
            id: "elma",
            title: "エルマ",
            romaji: "Elma",
            year: "2019",
            kind: "2nd Full Album",
            description: "沿着艾米的足迹，在瑞典旅途中写下的回信与日记。",
            coverAssetName: "cover_elma",
            tracks: [
                "車窓", "憂一乗", "夕凪、某、花惑い", "雨とカプチーノ", "湖の街",
                "神様のダンス", "雨晴るる", "歩く", "心に穴が空いた", "森の教会",
                "声", "エイミー", "海底、月明かり", "ノーチラス",
            ]
        ),
        YorushikaRelease(
            id: "plagiarism",
            title: "盗作",
            romaji: "Tousaku",
            year: "2020",
            kind: "3rd Full Album",
            description: "关于「破坏冲动」与音乐盗窃者的长篇概念专辑。",
            coverAssetName: "cover_plagiarism",
            tracks: [
                "音楽泥棒の自白", "昼鳶", "春ひさぎ", "爆弾魔", "青年期、空き巣",
                "レプリカント", "花人局", "朱夏期、音楽泥棒", "盗作", "思想犯",
                "逃亡", "幼年期、思い出の中", "夜行", "花に亡霊",
            ]
        ),
        YorushikaRelease(
            id: "creation",
            title: "創作",
            romaji: "Sousaku",
            year: "2021",
            kind: "EP",
            description: "以春风与创作为题的五曲短篇集，收录《春泥棒》。",
            coverAssetName: "cover_creation",
            tracks: ["強盗と花束", "春泥棒", "創作", "風を食む", "嘘月"]
        ),
        YorushikaRelease(
            id: "magic-lantern",
            title: "幻燈",
            romaji: "Gentou",
            year: "2023",
            kind: "Music Art Book",
            description: "以文学名篇为灵感的音乐画集，收录《左右盲》《アルジャーノン》《451》。",
            coverAssetName: "cover_magic_lantern",
            tracks: [
                "夏の肖像", "都落ち", "ブレーメン", "チノカテ", "雪国",
                "月に吠える", "451", "パドドゥ", "又三郎", "靴の花火",
                "老人と海", "さよならモルテン", "いさな", "左右盲", "アルジャーノン",
            ]
        ),
        YorushikaRelease(
            id: "second-person",
            title: "二人称",
            romaji: "Nininshou",
            year: "2026",
            kind: "Concept Album",
            description: "以书信与第二人称叙事串联的新篇章。",
            coverAssetName: "cover_second_person",
            tracks: ["晴る", "斜陽", "太陽", "へび", "火星人", "修羅"]
        ),
    ]

    public static func matchReleaseId(for trackTitle: String) -> String? {
        let normalized = trackTitle.lowercased()
        for release in releases {
            if release.tracks.contains(where: { normalized.contains($0.lowercased()) }) {
                return release.id
            }
        }
        return nil
    }
}
