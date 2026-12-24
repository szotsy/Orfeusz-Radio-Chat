#!/usr/bin/env python3
"""Generate four-language release notes from the commits since the previous stable tag."""
from __future__ import annotations

import argparse
import html
import os
import re
import subprocess
from pathlib import Path

LANGUAGES = ("hu", "en", "de", "ru")
HEADINGS = {
    "hu": ("🇭🇺", "Magyar"),
    "en": ("🇬🇧", "English"),
    "de": ("🇩🇪", "Deutsch"),
    "ru": ("🇷🇺", "Русский"),
}
INTRO = {
    "hu": "Az előző stabil kiadás ({previous}) óta bekerült fejlesztések összefoglalója.",
    "en": "Summary of changes included since the previous stable release ({previous}).",
    "de": "Zusammenfassung der Änderungen seit der letzten stabilen Version ({previous}).",
    "ru": "Сводка изменений после предыдущего стабильного выпуска ({previous}).",
}
COMPARE = {
    "hu": "Részletes változáslista a GitHubon",
    "en": "Detailed change history on GitHub",
    "de": "Detaillierte Änderungshistorie auf GitHub",
    "ru": "Подробная история изменений на GitHub",
}

RADIO_CHAT_TEXT = {
    "private_chat": {
        "hu": "A privát beszélgetés automatikusan megnyílik az első beérkező privát képadat-csomag érkezésekor.",
        "en": "The private conversation now opens automatically when the first incoming private image packet arrives.",
        "de": "Der private Chat wird jetzt automatisch geöffnet, sobald das erste eingehende private Bilddatenpaket eintrifft.",
        "ru": "Приватный чат теперь автоматически открывается при получении первого пакета личного изображения.",
    },
    "image_retry": {
        "hu": "A privát képküldés újrapróbálkozási időköze 10 másodpercre nőtt, így a sikertelen csomagok kezelése megbízhatóbb.",
        "en": "The private image-transfer retry interval is now 10 seconds for more reliable recovery of missing packets.",
        "de": "Das Wiederholungsintervall für die private Bildübertragung wurde auf 10 Sekunden erhöht, um fehlende Pakete zuverlässiger nachzusenden.",
        "ru": "Интервал повторной отправки личных изображений увеличен до 10 секунд для более надёжной доставки пропущенных пакетов.",
    },
    "chat": {
        "hu": "Továbbfejlesztett privát és csoportos üzenetkezelés.",
        "en": "Improvements to private and group messaging.",
        "de": "Verbesserungen bei privaten und Gruppen-Nachrichten.",
        "ru": "Улучшена обработка личных и групповых сообщений.",
    },
    "image": {
        "hu": "Javult a rádiós képátvitel és a képcsomagok kezelése.",
        "en": "Radio image transfer and image-packet handling have been improved.",
        "de": "Die Funk-Bildübertragung und die Verarbeitung der Bildpakete wurden verbessert.",
        "ru": "Улучшена передача изображений по радио и обработка пакетов изображений.",
    },
    "audio": {
        "hu": "Hangmodemmel és hangfeldolgozással kapcsolatos fejlesztések.",
        "en": "Improvements to audio-modem operation and audio processing.",
        "de": "Verbesserungen am Audiomodem und an der Audioverarbeitung.",
        "ru": "Улучшена работа звукового модема и обработка аудио.",
    },
    "mapping": {
        "hu": "GPS-, térkép- és helyzetmegosztási fejlesztések.",
        "en": "GPS, map and position-sharing improvements.",
        "de": "Verbesserungen bei GPS, Karten und Positionsfreigabe.",
        "ru": "Улучшения GPS, карт и обмена координатами.",
    },
    "background": {
        "hu": "Háttérben futó vételi és értesítési működés fejlesztései.",
        "en": "Improvements to background reception and notifications.",
        "de": "Verbesserungen beim Hintergrundempfang und bei Benachrichtigungen.",
        "ru": "Улучшена работа фонового приёма и уведомлений.",
    },
    "localization": {
        "hu": "Többnyelvű felületi és szövegezési javítások.",
        "en": "Multilingual interface and wording improvements.",
        "de": "Verbesserungen an der mehrsprachigen Oberfläche und den Texten.",
        "ru": "Улучшения многоязычного интерфейса и текстов.",
    },
    "stability": {
        "hu": "Hibajavítások és stabilitási fejlesztések.",
        "en": "Bug fixes and stability improvements.",
        "de": "Fehlerkorrekturen und Stabilitätsverbesserungen.",
        "ru": "Исправления ошибок и повышение стабильности.",
    },
    "general": {
        "hu": "További alkalmazásfejlesztések és hibajavítások.",
        "en": "Additional application improvements and bug fixes.",
        "de": "Weitere Verbesserungen der Anwendung und Fehlerkorrekturen.",
        "ru": "Дополнительные улучшения приложения и исправления ошибок.",
    },
}

VE2DBE_TEXT = {
    "links": {
        "hu": "A linkek megnyitása, mentése, módosítása és részletes lefedettségi jelentéseinek kezelése natív Android-felületen működik. A térképen kiválasztott linkek részletei közvetlenül megnyithatók, a mentési és szerkesztési folyamatok pedig megbízhatóbban követik a VE2DBE webes műveleteit.",
        "en": "Opening, saving and editing links, as well as viewing detailed coverage reports, are handled in the native Android interface. Link details can be opened directly from the map, and save/edit flows follow the VE2DBE web actions more reliably.",
        "de": "Links öffnen, speichern und bearbeiten sowie detaillierte Versorgungsberichte anzeigen – all dies wird jetzt in der nativen Android-Oberfläche unterstützt. Linkdetails lassen sich direkt auf der Karte öffnen; Speichern und Bearbeiten folgen den VE2DBE-Webaktionen zuverlässiger.",
        "ru": "Открытие, сохранение и изменение радиолиний, а также просмотр подробных отчётов покрытия теперь выполняются в нативном интерфейсе Android. Детали линий можно открывать прямо с карты, а сохранение и редактирование точнее соответствуют действиям VE2DBE.",
    },
    "mapping": {
        "hu": "Bővültek a térképes lefedettségi eszközök: több állomás és több művelet kezelése, állomásválasztók, lebegő lefedettségi rétegek, térképháttér-választás és javított térképes navigáció.",
        "en": "Coverage-map tools have been expanded: multiple stations and operations, station selectors, floating coverage layers, map-background selection and improved map navigation.",
        "de": "Die Kartenwerkzeuge für die Abdeckung wurden erweitert: mehrere Standorte und Vorgänge, Standortauswahl, schwebende Abdeckungsebenen, Auswahl des Kartenhintergrunds und verbesserte Kartennavigation.",
        "ru": "Расширены инструменты карт покрытия: поддержка нескольких объектов и операций, выбор станций, плавающие слои покрытия, выбор подложки карты и улучшенная навигация.",
    },
    "forms": {
        "hu": "A natív űrlapkezelés fejlődött: többszörös kijelölés, összetett űrlapbeküldés, egymás melletti frekvenciamezők és a régi JavaScript-gombok kezelése.",
        "en": "Native form handling has improved with multi-select controls, combined form submissions, side-by-side frequency fields and support for legacy JavaScript action buttons.",
        "de": "Die native Formularbedienung wurde verbessert: Mehrfachauswahl, kombinierte Formularübermittlung, nebeneinander angeordnete Frequenzfelder und Unterstützung älterer JavaScript-Aktionsschaltflächen.",
        "ru": "Улучшена работа нативных форм: множественный выбор, отправка составных форм, поля частот рядом друг с другом и поддержка старых JavaScript-кнопок действий.",
    },
    "security": {
        "hu": "Javult a bejelentkezési és ellenőrzési folyamat: a CAPTCHA-adatok megőrzése, az ellenőrzőkód mezőinek megjelenítése és a linkűrlapok biztonságosabb kezelése.",
        "en": "The sign-in and verification flow has improved, including CAPTCHA-field preservation, clearer verification-code inputs and more reliable handling of link forms.",
        "de": "Der Anmelde- und Prüfablauf wurde verbessert: CAPTCHA-Felder bleiben erhalten, Verifizierungscode-Felder werden klarer dargestellt und Linkformulare zuverlässiger verarbeitet.",
        "ru": "Улучшен вход и проверка данных: сохраняются поля CAPTCHA, понятнее отображаются поля кода подтверждения и надёжнее обрабатываются формы радиолиний.",
    },
    "localization": {
        "hu": "Bővültek a magyar, angol, német és orosz fordítások, valamint pontosabbak lettek a térképes súgók és a műveleti feliratok.",
        "en": "Hungarian, English, German and Russian translations have been expanded, with clearer map help and action labels.",
        "de": "Die ungarischen, englischen, deutschen und russischen Übersetzungen wurden erweitert; Kartenhilfen und Aktionsbeschriftungen sind verständlicher.",
        "ru": "Расширены переводы на венгерский, английский, немецкий и русский языки; улучшены подсказки карты и подписи действий.",
    },
    "diagnostics": {
        "hu": "Új diagnosztikai lehetőségek kerültek be a Multi Link részleteinek vizsgálatához, másolható hibakeresési adatokkal.",
        "en": "New diagnostics help inspect Multi Link details and provide copyable troubleshooting information.",
        "de": "Neue Diagnosefunktionen erleichtern die Untersuchung von Multi-Link-Details und stellen kopierbare Informationen zur Fehlersuche bereit.",
        "ru": "Добавлены средства диагностики деталей Multi Link с возможностью копирования данных для поиска неисправностей.",
    },
    "stability": {
        "hu": "Javult a térképes elemek felismerése, a visszanavigálás és a szabályos adatfeldolgozás; több fordítási, reguláriskifejezés- és Kotlin-fordítási hiba javítva lett.",
        "en": "Map-element detection, return navigation and input parsing are more reliable; several localization, regular-expression and Kotlin compilation issues were fixed.",
        "de": "Die Erkennung von Kartenelementen, die Rücknavigation und die Eingabeverarbeitung sind zuverlässiger. Mehrere Übersetzungs-, Regex- und Kotlin-Kompilierungsfehler wurden behoben.",
        "ru": "Повышена надёжность распознавания объектов карты, возврата по навигации и разбора данных; исправлены ошибки переводов, регулярных выражений и компиляции Kotlin.",
    },
    "general": {
        "hu": "További kezelőfelületi és működési finomítások.",
        "en": "Additional interface and workflow refinements.",
        "de": "Weitere Verbesserungen der Oberfläche und Arbeitsabläufe.",
        "ru": "Дополнительные улучшения интерфейса и рабочих процессов.",
    },
}

def radio_category(subject: str) -> str:
    s = subject.casefold()
    if "open private chat on first incoming image packet" in s:
        return "private_chat"
    if "increase private image retry interval" in s:
        return "image_retry"
    if any(x in s for x in ("private chat", "private message", "group chat", "messaging")):
        return "chat"
    if any(x in s for x in ("image", "picture", "photo", "packet retry")):
        return "image"
    if any(x in s for x in ("audio", "modem", "sound", "pcm")):
        return "audio"
    if any(x in s for x in ("gps", "map", "radar", "position")):
        return "mapping"
    if any(x in s for x in ("background", "notification", "service", "wake")):
        return "background"
    if any(x in s for x in ("translat", "localiz", "language", "string")):
        return "localization"
    if any(x in s for x in ("fix", "bug", "crash", "compile", "correct", "stability")):
        return "stability"
    return "general"


def ve2dbe_category(subject: str) -> str:
    s = subject.casefold()
    if any(x in s for x in ("diagnostic", "trace collection", "copyable")):
        return "diagnostics"
    if any(x in s for x in ("translate", "translation", "localiz", "language")):
        return "localization"
    if any(x in s for x in ("captcha", "login", "verification", "security code")):
        return "security"
    if any(x in s for x in ("link", "popup", "save-link", "report", "feature propert")):
        return "links"
    if any(x in s for x in ("map", "coverage", "station", "checkbox", "layer", "multiple site", "multiple coverage")):
        return "mapping"
    if any(x in s for x in ("form", "multi-select", "frequency input", "action button", "scroll", "navigation")):
        return "forms"
    if any(x in s for x in ("fix", "correct", "compil", "regex", "whitespace", "restore")):
        return "stability"
    return "general"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", choices=("radio-chat", "ve2dbe"), required=True)
    parser.add_argument("--from-tag", required=True)
    parser.add_argument("--to-commit", required=True)
    parser.add_argument("--version", required=True)
    parser.add_argument("--output", required=True)
    args = parser.parse_args()

    result = subprocess.run(
        ["git", "log", f"{args.from_tag}..{args.to_commit}", "--format=%s"],
        check=True, text=True, stdout=subprocess.PIPE,
    )
    subjects = [line.strip() for line in result.stdout.splitlines() if line.strip()]
    # Keep release-pipeline maintenance out of user-facing product notes.
    subjects = [
        title for title in subjects
        if not re.search(
            r"(release notes generator|release workflow|release pipeline|version\\s*code|versioncode|build automation)",
            title,
            re.IGNORECASE,
        )
    ]
    if not subjects:
        raise SystemExit("No user-facing changes found between the previous stable release and the selected DEBUG source.")

    if args.project == "radio-chat":
        catalog = RADIO_CHAT_TEXT
        categorizer = radio_category
    else:
        catalog = VE2DBE_TEXT
        categorizer = ve2dbe_category

    used: list[str] = []
    for subject in subjects:
        category = categorizer(subject)
        if category not in used:
            used.append(category)

    previous = html.escape(args.from_tag)
    version = html.escape(args.version)
    repository = os.environ.get("GITHUB_REPOSITORY")
    if not repository:
        origin = subprocess.check_output(["git", "config", "--get", "remote.origin.url"], text=True).strip()
        repository = origin.removesuffix(".git").rsplit("github.com/", 1)[-1].replace(":", "/")
    compare_url = f"https://github.com/{repository}/compare/{args.from_tag}...{args.to_commit}"
    compare_url = html.escape(compare_url, quote=True)

    lines = []
    for lang in LANGUAGES:
        flag, label = HEADINGS[lang]
        intro = INTRO[lang].replace("{previous}", previous)
        count_text = {
            "hu": f"{len(subjects)} alkalmazásváltozást foglal össze.",
            "en": f"It covers {len(subjects)} application changes.",
            "de": f"Sie umfasst {len(subjects)} Änderungen an der Anwendung.",
            "ru": f"Включает {len(subjects)} изменений приложения.",
        }[lang]
        lines.extend([
            "<details>",
            f"<summary><strong>{flag} {label}</strong></summary>",
            "",
            f"<p><strong>{version}</strong> — {intro} {count_text}</p>",
            "<ul>",
        ])
        for category in used:
            lines.append(f"<li>{catalog[category][lang]}</li>")
        lines.extend([
            "</ul>",
            f'<p><a href="{compare_url}">{COMPARE[lang]}</a></p>',
            "",
            "</details>",
            "",
        ])
    Path(args.output).write_text("\n".join(lines).strip() + "\n", encoding="utf-8")
    print(f"Generated four-language notes for {args.version}: {len(subjects)} commits, sections={','.join(used)}")


if __name__ == "__main__":
    main()
