package com.kabi.sodium.tracker.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import java.util.Locale

/**
 * One localization entry point for the Compose text surface. It catches both
 * literal labels and data-driven copy (meals, foods, nudges, and status lines)
 * without changing the existing visual components or their animations.
 */
object PinchLocalization {
    private val language: String
        get() = Locale.getDefault().language.lowercase(Locale.ROOT)

    fun resolve(value: String): String {
        val lang = language
        if (lang == "en") return value
        catalog[lang]?.get(value)?.let { return it }
        if (value.endsWith("-day streak")) {
            val number = value.substringBefore('-')
            return if (lang == "ja") "${number}日連続" else "${number}-Tage-Serie"
        }
        if (value.endsWith(" day logging streak")) {
            val number = value.substringBefore(' ')
            return if (lang == "ja") "${number}日間の記録" else "${number} Tage dokumentiert"
        }
        if (value.startsWith("of ") && value.endsWith(" mg")) {
            val amount = value.removePrefix("of ").removeSuffix(" mg")
            return if (lang == "ja") "${amount} mg中" else "von ${amount} mg"
        }
        if (value.endsWith(" mg left")) {
            val amount = value.removeSuffix(" mg left")
            return if (lang == "ja") "残り ${amount} mg" else "${amount} mg übrig"
        }
        if (value.startsWith("No match for “") && value.endsWith("”")) {
            val query = value.removePrefix("No match for “").removeSuffix("”")
            return if (lang == "ja") "「${query}」に一致する食品はありません" else "Keine Treffer für „${query}“"
        }
        if (value.endsWith(" mg sodium.")) {
            val amount = value.removePrefix("That is about ").removeSuffix(" mg sodium.")
            if (amount != value) return if (lang == "ja") "ナトリウム約 ${amount} mgです。" else "Das sind etwa ${amount} mg Natrium."
        }
        if (value.startsWith("Stored as ") && value.endsWith(" mg sodium per serving.")) {
            val amount = value.removePrefix("Stored as ").removeSuffix(" mg sodium per serving.")
            return if (lang == "ja") "1食あたりナトリウム ${amount} mgとして保存します。" else "Als ${amount} mg Natrium pro Portion gespeichert."
        }
        if (value.startsWith("Dinner check-in — ") && value.endsWith(" mg still in the budget. You’ve got this.")) {
            val amount = value.removePrefix("Dinner check-in — ").removeSuffix(" mg still in the budget. You’ve got this.")
            return if (lang == "ja") "夕食リマインダー — あと ${amount} mg。まだ大丈夫です。" else "Abendessen-Erinnerung – noch ${amount} mg im Budget. Du schaffst das."
        }
        if (value.startsWith("vs. ") && value.endsWith(" mg left")) {
            val amount = value.removePrefix("vs. ").removeSuffix(" mg left")
            return if (lang == "ja") "残り ${amount} mgとの比較" else "gegenüber ${amount} mg übrig"
        }
        if (value.endsWith(" mg still in the budget. You’ve got this.")) {
            val amount = value.removeSuffix(" mg still in the budget. You’ve got this.")
            return if (lang == "ja") "あと ${amount} mg。まだ大丈夫です。" else "Noch ${amount} mg im Budget. Du schaffst das."
        }
        if (value.startsWith("per ") && value.endsWith(" mg")) {
            val body = value.removePrefix("per ").removeSuffix(" mg")
            return if (lang == "ja") "1食あたり $body mg" else "pro $body mg"
        }
        if (value.startsWith(" is yours — ") && value.endsWith(" to ")) {
            val body = value.removePrefix(" is yours — ").removeSuffix(" to ")
            val number = body.substringBefore(' ')
            return if (lang == "ja") "あなたのもの — あと${number}日で" else "gehört dir – noch ${number} Tage bis"
        }
        if (value.endsWith(" mg left — a light bite still fits.")) {
            val amount = value.removeSuffix(" mg left — a light bite still fits.")
            return if (lang == "ja") "残り${amount} mg — 軽い食事ならまだ大丈夫です。" else "Noch ${amount} mg – ein leichter Happen passt noch."
        }
        if (value.contains(" mg left — under every usual pick.")) {
            val amount = value.substringBefore(" mg left")
            return if (lang == "ja") "残り${amount} mg —いつもの食品ならどれでも収まります。夕食は新鮮に。" else "Noch ${amount} mg – unter jedem üblichen Essen. Wähle zum Abendessen etwas Frisches."
        }
        if (value.contains(" of your usual picks fit.")) {
            val amount = value.substringBefore(" mg left")
            val fits = value.substringAfter(" mg left — ").removeSuffix(" of your usual picks fit.")
            return if (lang == "ja") "残り${amount} mg — いつもの食品のうち${fits}個が収まります。" else "Noch ${amount} mg – ${fits} deiner üblichen Lebensmittel passen."
        }
        if (value.endsWith(" mg over budget. Ease up tonight — tomorrow resets.")) {
            val amount = value.removeSuffix(" mg over budget. Ease up tonight — tomorrow resets.")
            return if (lang == "ja") "目標を${amount} mg超過。今夜は控えめに。明日リセットされます。" else "${amount} mg über dem Budget. Heute Abend etwas weniger – morgen beginnt neu."
        }
        if (value.startsWith("Finished ") && value.endsWith(" mg over budget.")) {
            val amount = value.removePrefix("Finished ").removeSuffix(" mg over budget.")
            return if (lang == "ja") "${amount} mg目標超過で終了。" else "Mit ${amount} mg über dem Budget abgeschlossen."
        }
        if (value.startsWith("Closed at ") && value.endsWith(" Nice save.")) {
            val body = value.removePrefix("Closed at ").removeSuffix(" Nice save.")
            return if (lang == "ja") "${body}で終了 — いい節約です。" else "Bei ${body} abgeschlossen – gut gespart."
        }
        if (value.contains(" until ") && value.contains(" day")) {
            val number = value.substringBefore(' ')
            val name = value.substringAfter(" until ")
            return if (lang == "ja") "${name}まであと${number}日" else "Noch ${number} Tage bis ${name}"
        }
        if (value.endsWith(" days on the books. Quiet consistency counts.")) {
            val number = value.removeSuffix(" days on the books. Quiet consistency counts.")
            return if (lang == "ja") "${number}日を記録しました。静かな継続が力になります。" else "${number} Tage sind geschafft. Ruhige Beständigkeit zählt."
        }
        if (value.contains("% of your day")) {
            val prefix = value.removeSuffix("% of your day")
            return if (lang == "ja") "${prefix}%の1日分" else "${prefix}% deines Tages"
        }
        if (value.contains(" free shelf spots left. Pinch Plus is unlimited.")) {
            val prefix = value.removeSuffix(" free shelf spots left. Pinch Plus is unlimited.")
            return if (lang == "ja") "無料の食品棚の残り${prefix}件。Pinch Plusは無制限です。" else "Noch ${prefix} kostenlose Regalplätze. Pinch Plus ist unbegrenzt."
        }
        return value
    }

    private val catalog: Map<String, Map<String, String>> = mapOf(
        "de" to mapOf(
            "Today" to "Heute", "Yesterday" to "Gestern", "Breakfast" to "Frühstück", "Lunch" to "Mittagessen", "Dinner" to "Abendessen", "Snacks" to "Snacks",
            "Awards" to "Auszeichnungen", "Trends" to "Trends", "Settings" to "Einstellungen", "Meet Pinch" to "Lerne Pinch kennen",
            "Nice to meet you" to "Schön, dich kennenzulernen", "Skip the tour" to "Rundgang überspringen", "Continue" to "Weiter", "Back" to "Zurück",
            "Why count sodium?" to "Warum Natrium zählen?", "Doctor recommended" to "Vom Arzt empfohlen", "Blood pressure" to "Blutdruck", "Healthy lifestyle" to "Gesunder Lebensstil",
            "Curious" to "Neugierig", "How’s the plate lately?" to "Wie sieht dein Teller gerade aus?", "Could use some work" to "Da geht noch etwas",
            "Somewhere in the middle" to "Irgendwo dazwischen", "Pretty healthy" to "Ziemlich gesund", "Set your salt budget" to "Setze dein Salzbudget",
            "Milligrams of sodium per day. You can change it anytime." to "Milligramm Natrium pro Tag. Du kannst es jederzeit ändern.",
            "Heart & kidney care" to "Herz- und Nierenschutz", "Standard budget" to "Standardbudget", "Custom" to "Benutzerdefiniert", "SUGGESTED" to "EMPFOHLEN",
            "Not medical advice. Ask your doctor what’s right for you." to "Keine medizinische Beratung. Frage deine Ärztin oder deinen Arzt, was für dich passt.",
            "Gentle check-ins?" to "Sanfte Erinnerungen?", "Keep these check-ins" to "Diese Erinnerungen speichern", "You’re all set" to "Alles bereit",
            "Start tracking" to "Tracking starten", "Log a food" to "Lebensmittel protokollieren", "Log again" to "Erneut protokollieren",
            "Nothing logged this day" to "An diesem Tag nichts protokolliert", "USUAL SUSPECTS" to "ÜBLICHE VERDÄCHTIGE", "Logged today" to "HEUTE PROTOKOLLIERT",
            "THE LONG GAME" to "DER LANGE WEG", "Tap any tracked day to revisit its log." to "Tippe auf einen protokollierten Tag, um ihn erneut anzusehen.",
            "Salt calendar" to "Salzkalender", "LAST 4 WEEKS" to "LETZTE 4 WOCHEN", "KEEP SHAKING" to "WEITER SCHÜTTELN",
            "Quiet proof that showing up counts." to "Ein stiller Beweis, dass Dranbleiben zählt.", "day logging streak" to "Tage dokumentiert",
            "First Pinch" to "Erster Pinch", "Hat Trick" to "Hattrick", "Salt Week" to "Salzwoche", "Steady Shaker" to "Ruhiger Schüttler",
            "YOUR SETUP" to "DEIN SETUP", "Pinch Plus" to "Pinch Plus", "Manage plan" to "Abo verwalten", "See what’s inside" to "Mehr erfahren",
            "mg per day" to "mg pro Tag", "Theme" to "Erscheinungsbild", "Palette" to "Farbpalette", "Light" to "Hell", "Dark" to "Dunkel",
            "Export my data" to "Meine Daten exportieren", "Every entry, as a CSV" to "Jeden Eintrag als CSV", "Replay welcome" to "Willkommen erneut ansehen",
            "User ID" to "Benutzer-ID", "Copy" to "Kopieren", "Close" to "Schließen", "Clear" to "Löschen",
            "Search the salt shelf…" to "Salzregal durchsuchen …", "Searching the big shelf…" to "Großes Regal wird durchsucht …",
            "Nothing salty by that name" to "Nichts Salziges mit diesem Namen", "Quick log instead" to "Stattdessen schnell protokollieren", "QUICK ADD" to "SCHNELL HINZUFÜGEN",
            "Powered by FatSecret" to "Powered by FatSecret", "Know the number? Skip the search." to "Kennst du die Zahl? Überspringe die Suche.",
            "Pin to favorites too" to "Auch zu Favoriten hinzufügen", "Goes on your shelf — searchable forever." to "Kommt in dein Regal – dauerhaft durchsuchbar.",
            "Add calories & macros (optional)" to "Kalorien und Makros hinzufügen (optional)", "Hide calories & macros" to "Kalorien und Makros ausblenden",
            "Add to my shelf" to "Zu meinem Regal hinzufügen", "Log it" to "Protokollieren", "Restore purchases" to "Käufe wiederherstellen",
            "Nudges are off" to "Erinnerungen sind aus", "Turn on nudges" to "Erinnerungen einschalten", "BEST VALUE" to "BESTES ANGEBOT",
            "Yearly" to "Jährlich", "Monthly" to "Monatlich", "Four-week trends and calendar" to "Vier-Wochen-Trends und Kalender",
            "Unlimited custom shelf foods" to "Unbegrenzte eigene Regal-Lebensmittel", "Every-entry CSV export" to "CSV-Export jedes Eintrags",
            "Sodium Tracker" to "Natrium-Tracker", "Bacon" to "Speck", "Greek yogurt" to "Griechischer Joghurt", "Plain bagel" to "Bagel natur",
            "Instant ramen" to "Instant-Ramen", "Chicken salad wrap" to "Hähnchen-Salat-Wrap", "Miso soup" to "Misosuppe", "Soy sauce" to "Sojasauce",
            "Dill pickle" to "Gewürzgurke", "Potato chips" to "Kartoffelchips", "French fries" to "Pommes frites", "Cottage cheese" to "Hüttenkäse", "Cheeseburger" to "Cheeseburger",
            "Previous day" to "Vorheriger Tag", "Next day" to "Nächster Tag", "Nudges" to "Erinnerungen", "Remove" to "Entfernen", "Previous week" to "Vorherige Woche", "Next week" to "Nächste Woche", "Favorite" to "Favorit",
            "Nothing logged yet" to "Noch nichts protokolliert", "Every day starts clean. Add a food when you’re ready." to "Jeder Tag beginnt neu. Füge ein Lebensmittel hinzu, wenn du bereit bist.",
            "DAILY SALT BUDGET" to "TÄGLICHES SALZBUDGET", "mg / day" to "mg / Tag", "APPEARANCE" to "ERSCHEINUNGSBILD", "PINCH & NUDGES" to "PINCH & ERINNERUNGEN", "DATA & EXTRAS" to "DATEN & EXTRAS", "ACCOUNT" to "KONTO", "ON" to "AN",
            "The numbers, with the edges softened." to "Die Zahlen, mit sanften Kanten.", "YOUR PATTERN" to "DEIN MUSTER", "RECENT DAYS" to "LETZTE TAGE", "Pinch Plus keeps your full four-week pattern visible and exportable." to "Pinch Plus hält dein vollständiges Vier-Wochen-Muster sichtbar und exportierbar.",
            "SMALL WINS" to "KLEINE ERFOLGE", "YOUR BADGES" to "DEINE ABZEICHEN", "Thirty steady days — Pinch is impressed." to "Dreißig konstante Tage – Pinch ist beeindruckt.",
            "NUTRITION DATABASE" to "NAHRUNGSDATENBANK", "Searching verified servings…" to "Geprüfte Portionen werden gesucht …", "Online search is taking a break. Local results still work." to "Die Online-Suche macht eine Pause. Lokale Ergebnisse funktionieren weiterhin.", "Try soup, pizza or ramen — or enter the mg yourself." to "Versuche Suppe, Pizza oder Ramen – oder gib die mg selbst ein.", "Open" to "Öffnen", "Quick log" to "Schnellprotokoll", "New food" to "Neues Lebensmittel",
            "A gentle wave at the times below" to "Eine sanfte Welle zu den unten angegebenen Zeiten", "Meal check-ins" to "Mahlzeit-Erinnerungen", "1 g salt ≈ 393 mg sodium" to "1 g Salz ≈ 393 mg Natrium", "Choose Sodium mg or Salt g in Quick log and New food. Pinch does the conversion before saving." to "Wähle in Schnellprotokoll und Neuem Lebensmittel Natrium-mg oder Salz-g. Pinch rechnet vor dem Speichern um.", "A clean page, a clear number, and Pinch beside you." to "Eine klare Seite, eine klare Zahl und Pinch an deiner Seite.",
            "Jump to a day" to "Zu einem Tag springen", "Pinch keeps the most recent 14 days close at hand." to "Pinch hält die letzten 14 Tage griffbereit.", "Pinch & nudges" to "Pinch & Erinnerungen", "Gentle reminders. Never guilt." to "Sanfte Erinnerungen. Niemals Schuldgefühle.", "Meal check-ins are off" to "Mahlzeit-Erinnerungen sind aus", "Turn them on for quiet reminders at breakfast, lunch, and dinner." to "Schalte sie für ruhige Erinnerungen zu Frühstück, Mittag- und Abendessen ein.", "Turn on check-ins" to "Erinnerungen einschalten", "TODAY’S CHECK-INS" to "HEUTIGE ERINNERUNGEN", "RECENT" to "ZULETZT", "Dinner check-in" to "Abendessen-Erinnerung", "Streak check" to "Serien-Check", "Google Play handles payment and renewal. Cancel anytime in Play subscriptions." to "Google Play übernimmt Zahlung und Verlängerung. Kündige jederzeit in den Play-Abos.", "Google Play terms" to "Google-Play-Bedingungen", "Manage plans" to "Pläne verwalten",
            "Log a food…" to "Lebensmittel protokollieren …", "Let Pinch check in" to "Pinch darf sich melden", "vs previous week" to "gegenüber der Vorwoche", "Week" to "Woche", "4 weeks" to "4 Wochen", "4 weeks (Plus)" to "4 Wochen (Plus)",
            "The kindest way to watch your sodium. One number a day, a friend who keeps count with you." to "Die freundlichste Art, Natrium im Blick zu behalten. Eine Zahl pro Tag und ein Freund, der mit dir zählt.", "Nutrition search powered by FatSecret" to "Nahrungssuche powered by FatSecret", "Pinch 1.0, made with a pinch of love" to "Pinch 1.0, mit einer Prise Liebe gemacht", "PINCH   ·   6:30 PM" to "PINCH   ·   18:30 Uhr", "Manage subscription" to "Abo verwalten",
            "Fresh page — plenty of room today." to "Frische Seite – heute ist viel Platz.", "Nice pace. Steady shakes." to "Gutes Tempo. Ruhig weiterschütteln.", "Careful — the shaker is getting warm." to "Vorsicht – der Streuer wird warm.", "Over budget. Tomorrow is a clean slate — I kept notes." to "Über dem Budget. Morgen ist ein neuer Anfang – ich habe Notizen gemacht.", "A quiet page in the log book." to "Eine ruhige Seite im Protokoll.", "That day ran salty — all data, no judgment." to "Dieser Tag war salzig – nur Daten, keine Wertung.", "A good day on the books." to "Ein guter Tag im Protokoll.", "Whew — a salty one. Pace the rest." to "Puh – ein salziger Eintrag. Lass es für den Rest ruhiger angehen.", "Noted. Keeping count together." to "Notiert. Wir zählen gemeinsam weiter.", "Light touch. Nice pick." to "Leichte Hand. Gute Wahl.",
            "Active — thanks for keeping Pinch fed." to "Aktiv – danke, dass du Pinch fütterst.", "4-week trends, unlimited shelf foods, and export." to "Vier-Wochen-Trends, unbegrenzte Regal-Lebensmittel und Export.", "Pinch Plus is active" to "Pinch Plus ist aktiv", "Your premium tools are unlocked." to "Deine Premium-Werkzeuge sind freigeschaltet.", "A little more Pinch" to "Ein bisschen mehr Pinch", "Your four-week view, unlimited shelf, and export are ready." to "Deine Vier-Wochen-Ansicht, das unbegrenzte Regal und der Export sind bereit.", "See the longer pattern, save every regular, and take your data with you." to "Sieh das längere Muster, speichere deine Favoriten und nimm deine Daten mit.", "Working…" to "Wird bearbeitet …", "Loading plans…" to "Pläne werden geladen …", "Continue with Plus" to "Mit Plus fortfahren", "Cancel anytime" to "Jederzeit kündbar",
            "Four-week trends and calendar" to "Vier-Wochen-Trends und Kalender", "FatSecret food search and logging" to "FatSecret-Lebensmittelsuche und Protokollierung", "Unlimited custom shelf foods" to "Unbegrenzt eigene Lebensmittel speichern", "CSV export for every logged entry" to "CSV-Export für jeden Eintrag", "Sodium widget for your home screen" to "Natrium-Widget für den Startbildschirm",
        ),
        "ja" to mapOf(
            "Today" to "今日", "Yesterday" to "昨日", "Breakfast" to "朝食", "Lunch" to "昼食", "Dinner" to "夕食", "Snacks" to "間食",
            "Awards" to "アワード", "Trends" to "傾向", "Settings" to "設定", "Meet Pinch" to "Pinchに会おう",
            "Nice to meet you" to "はじめまして", "Skip the tour" to "ツアーをスキップ", "Continue" to "続ける", "Back" to "戻る",
            "Why count sodium?" to "なぜナトリウムを数えるの？", "Doctor recommended" to "医師のすすめ", "Blood pressure" to "血圧", "Healthy lifestyle" to "健康的な生活",
            "Curious" to "気になっている", "How’s the plate lately?" to "最近の食事はどう？", "Could use some work" to "少し見直したい",
            "Somewhere in the middle" to "まあまあ", "Pretty healthy" to "かなり健康的", "Set your salt budget" to "塩分の目標を設定",
            "Milligrams of sodium per day. You can change it anytime." to "1日のナトリウム量（mg）。いつでも変更できます。",
            "Heart & kidney care" to "心臓と腎臓のケア", "Standard budget" to "標準目標", "Custom" to "カスタム", "SUGGESTED" to "おすすめ",
            "Gentle check-ins?" to "やさしいリマインダー？", "Keep these check-ins" to "このリマインダーを保存", "You’re all set" to "準備完了",
            "Start tracking" to "記録を始める", "Log a food" to "食品を記録", "Log again" to "もう一度記録", "Nothing logged this day" to "この日の記録はありません",
            "USUAL SUSPECTS" to "いつもの食品", "THE LONG GAME" to "長期の傾向", "Tap any tracked day to revisit its log." to "記録した日をタップしてログを見直せます。",
            "Salt calendar" to "塩分カレンダー", "LAST 4 WEEKS" to "過去4週間", "KEEP SHAKING" to "続けよう", "Quiet proof that showing up counts." to "続けた証は、静かに積み重なります。",
            "day logging streak" to "日間の記録連続", "First Pinch" to "最初のPinch", "Hat Trick" to "ハットトリック", "Salt Week" to "塩分ウィーク", "Steady Shaker" to "安定した記録",
            "YOUR SETUP" to "設定", "Pinch Plus" to "Pinch Plus", "Manage plan" to "プランを管理", "See what’s inside" to "内容を見る",
            "mg per day" to "mg / 日", "Theme" to "テーマ", "Palette" to "カラー", "Light" to "ライト", "Dark" to "ダーク",
            "Export my data" to "データをエクスポート", "Every entry, as a CSV" to "すべての記録をCSVで", "Replay welcome" to "ウェルカムを再表示",
            "User ID" to "ユーザーID", "Copy" to "コピー", "Close" to "閉じる", "Clear" to "クリア",
            "Search the salt shelf…" to "食品を検索…", "Searching the big shelf…" to "食品を検索中…", "Nothing salty by that name" to "その名前の食品はありません",
            "Quick log instead" to "代わりにクイック記録", "QUICK ADD" to "クイック追加", "Powered by FatSecret" to "FatSecretを利用",
            "Know the number? Skip the search." to "数値がわかる？検索をスキップ。", "Pin to favorites too" to "お気に入りにも追加",
            "Goes on your shelf — searchable forever." to "食品棚に保存。いつでも検索できます。", "Add calories & macros (optional)" to "カロリーと栄養素を追加（任意）",
            "Hide calories & macros" to "カロリーと栄養素を隠す", "Add to my shelf" to "食品棚に追加", "Log it" to "記録する", "Restore purchases" to "購入を復元",
            "Nudges are off" to "リマインダーはオフ", "Turn on nudges" to "リマインダーをオン", "BEST VALUE" to "おすすめ", "Yearly" to "年額", "Monthly" to "月額",
            "Four-week trends and calendar" to "4週間の傾向とカレンダー", "Unlimited custom shelf foods" to "カスタム食品を無制限に保存", "Every-entry CSV export" to "全記録をCSVでエクスポート",
            "Sodium Tracker" to "ナトリウムトラッカー", "Bacon" to "ベーコン", "Greek yogurt" to "ギリシャヨーグルト", "Plain bagel" to "プレーンベーグル",
            "Instant ramen" to "インスタントラーメン", "Chicken salad wrap" to "チキンサラダラップ", "Miso soup" to "味噌汁", "Soy sauce" to "しょうゆ",
            "Dill pickle" to "ディルピクルス", "Potato chips" to "ポテトチップス", "French fries" to "フライドポテト", "Cottage cheese" to "カッテージチーズ", "Cheeseburger" to "チーズバーガー",
            "Previous day" to "前の日", "Next day" to "次の日", "Nudges" to "リマインダー", "Remove" to "削除", "Previous week" to "前の週", "Next week" to "次の週", "Favorite" to "お気に入り",
            "Nothing logged yet" to "まだ記録がありません", "Every day starts clean. Add a food when you’re ready." to "毎日が新しく始まります。準備ができたら食品を追加しましょう。",
            "DAILY SALT BUDGET" to "1日の塩分目標", "mg / day" to "mg / 日", "APPEARANCE" to "表示", "PINCH & NUDGES" to "Pinchとリマインダー", "DATA & EXTRAS" to "データと追加機能", "ACCOUNT" to "アカウント", "ON" to "オン",
            "The numbers, with the edges softened." to "数字を、やさしく見つめる。", "YOUR PATTERN" to "あなたの傾向", "RECENT DAYS" to "最近の日々", "Pinch Plus keeps your full four-week pattern visible and exportable." to "Pinch Plusなら4週間の傾向をすべて表示・エクスポートできます。",
            "SMALL WINS" to "小さな達成", "YOUR BADGES" to "あなたのバッジ", "Thirty steady days — Pinch is impressed." to "30日間の継続。Pinchも感心しています。",
            "NUTRITION DATABASE" to "栄養データベース", "Searching verified servings…" to "確認済みの量を検索中…", "Online search is taking a break. Local results still work." to "オンライン検索はお休み中です。ローカルの結果は利用できます。", "Try soup, pizza or ramen — or enter the mg yourself." to "スープ、ピザ、ラーメンなどを試すか、mgを入力してください。", "Open" to "開く", "Quick log" to "クイック記録", "New food" to "新しい食品",
            "A gentle wave at the times below" to "下記の時間にやさしくお知らせします", "Meal check-ins" to "食事リマインダー", "1 g salt ≈ 393 mg sodium" to "塩1 g ≈ ナトリウム393 mg", "Choose Sodium mg or Salt g in Quick log and New food. Pinch does the conversion before saving." to "クイック記録と新しい食品でナトリウムmgまたは塩gを選べます。保存前にPinchが換算します。", "A clean page, a clear number, and Pinch beside you." to "すっきりした画面、わかりやすい数字、そしてそばにいるPinch。",
            "Jump to a day" to "日に移動", "Pinch keeps the most recent 14 days close at hand." to "Pinchは直近14日分をすぐ確認できるようにします。", "Pinch & nudges" to "Pinchとリマインダー", "Gentle reminders. Never guilt." to "やさしいリマインダー。責めません。", "Meal check-ins are off" to "食事リマインダーはオフ", "Turn them on for quiet reminders at breakfast, lunch, and dinner." to "朝食・昼食・夕食に静かなリマインダーを設定できます。", "Turn on check-ins" to "リマインダーをオン", "TODAY’S CHECK-INS" to "今日のリマインダー", "RECENT" to "最近", "Dinner check-in" to "夕食リマインダー", "Streak check" to "連続記録チェック", "Google Play handles payment and renewal. Cancel anytime in Play subscriptions." to "支払いと更新はGoogle Playが処理します。Playの定期購入からいつでも解約できます。", "Google Play terms" to "Google Play利用規約", "Manage plans" to "プランを管理",
            "Log a food…" to "食品を記録…", "Let Pinch check in" to "Pinchからのお知らせを許可", "vs previous week" to "前週比", "Week" to "週", "4 weeks" to "4週間", "4 weeks (Plus)" to "4週間（Plus）",
            "The kindest way to watch your sodium. One number a day, a friend who keeps count with you." to "ナトリウムをやさしく見守る方法。1日1つの数字を、そばで数えてくれる友だちと一緒に。", "Nutrition search powered by FatSecret" to "FatSecretを利用した食品検索", "Pinch 1.0, made with a pinch of love" to "Pinch 1.0、愛をひとつまみ込めて", "PINCH   ·   6:30 PM" to "PINCH   ·   18:30", "Manage subscription" to "定期購入を管理",
            "Fresh page — plenty of room today." to "すっきりしたページ。今日は余裕があります。", "Nice pace. Steady shakes." to "いいペース。ゆっくり続けよう。", "Careful — the shaker is getting warm." to "少し注意。塩分が増えています。", "Over budget. Tomorrow is a clean slate — I kept notes." to "目標を超えました。明日は新しいスタートです。記録は残っています。", "A quiet page in the log book." to "記録帳の静かな1ページ。", "That day ran salty — all data, no judgment." to "塩分が多かった日。データだけ、責めません。", "A good day on the books." to "記録に残る良い1日。", "Whew — a salty one. Pace the rest." to "ふう、塩分が多め。残りはゆっくりいきましょう。", "Noted. Keeping count together." to "記録しました。一緒に数えていきましょう。", "Light touch. Nice pick." to "軽やかな選択。いいですね。",
            "Active — thanks for keeping Pinch fed." to "利用中です。Pinchを使ってくれてありがとう。", "4-week trends, unlimited shelf foods, and export." to "4週間の傾向、食品の無制限保存、エクスポート。", "Pinch Plus is active" to "Pinch Plusは有効です", "Your premium tools are unlocked." to "プレミアム機能が利用できます。", "A little more Pinch" to "もう少しPinchを", "Your four-week view, unlimited shelf, and export are ready." to "4週間の表示、無制限の食品棚、エクスポートが利用できます。", "See the longer pattern, save every regular, and take your data with you." to "長期の傾向を見て、いつもの食品を保存し、データを持ち出せます。", "Working…" to "処理中…", "Loading plans…" to "プランを読み込み中…", "Continue with Plus" to "Plusで続ける", "Cancel anytime" to "いつでも解約できます",
            "Four-week trends and calendar" to "4週間の傾向とカレンダー", "FatSecret food search and logging" to "FatSecret食品検索と記録", "Unlimited custom shelf foods" to "カスタム食品を無制限に保存", "CSV export for every logged entry" to "全記録をCSVでエクスポート", "Sodium widget for your home screen" to "ホーム画面のナトリウムウィジェット",
        ),
    )
}

@Composable
fun LocalizedText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    // Android's rendered type runs visually larger than the matching iOS
    // faces. Keep system font scaling intact while tightening only our design
    // sizes so the two platforms share the same visual density.
    val compactFontSize = if (fontSize == TextUnit.Unspecified) fontSize else fontSize * 0.92f
    val compactLineHeight = if (lineHeight == TextUnit.Unspecified) lineHeight else lineHeight * 0.92f
    MaterialText(
        text = PinchLocalization.resolve(text), modifier = modifier, color = color,
        fontSize = compactFontSize, fontStyle = fontStyle, fontWeight = fontWeight,
        fontFamily = fontFamily, letterSpacing = letterSpacing, textDecoration = textDecoration,
        textAlign = textAlign, lineHeight = compactLineHeight, overflow = overflow, softWrap = softWrap,
        maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style,
    )
}
