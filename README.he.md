# Gnirehtet Auto Disconnect

<p align="center">
  <img src="docs/images/reverse-tethering-overview.png" alt="המחשת שיתוף אינטרנט ממחשב לטלפון ושחזור אוטומטי" width="100%">
</p>

<p align="center">
  <strong>שיתוף אינטרנט יציב ממחשב Windows לטלפון Android, עם סגירה אוטומטית של ה־VPN כאשר כבל ה־USB מתנתק.</strong>
</p>

<p align="center">
  נוצר ופורסם כקוד פתוח על ידי <strong>יעקב מוסרי — Yaakov Mosseri</strong> ·
  <a href="https://github.com/yackov43">@yackov43</a>
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="docs/INSTALLATION.md">מדריך התקנה מפורט</a> ·
  <a href="docs/HOW_IT_WORKS.md">איך המערכת עובדת</a> ·
  <a href="docs/TROUBLESHOOTING.md">פתרון תקלות</a>
</p>

## סרטון הצגת הפרויקט

<p align="center">
  <a href="https://yackov43.github.io/GnirehtetAutoDisconnect/player.html">
    <img src="docs/images/project-demo.gif" alt="תצוגה מונפשת של סרטון Gnirehtet Auto Disconnect" width="90%">
  </a>
</p>

<p align="center">
  <strong>▶ התצוגה המונפשת המלאה מתנגנת אוטומטית למעלה.</strong><br>
  <a href="https://yackov43.github.io/GnirehtetAutoDisconnect/player.html"><strong>פתיחת נגן הסרטון המלא עם שמע</strong></a>
  · <a href="https://github.com/yackov43/GnirehtetAutoDisconnect/releases/download/v1.0.0/GnirehtetAutoDisconnect_Presentation.mp4">קישור MP4 חלופי</a>
</p>

## למה הפרויקט נוצר?

[Gnirehtet](https://github.com/Genymobile/gnirehtet) מאפשר לטלפון Android להשתמש בחיבור האינטרנט של המחשב דרך כבל USB. הוא שימושי במיוחד במקלט, ממ״ד, מרתף, מעבדה או כל מקום שבו אין קליטה סלולרית אבל קיים מחשב המחובר לאינטרנט קווי.

הבעיה מתרחשת כאשר הכבל מתנתק:

1. פרופיל ה־VPN של Gnirehtet עלול להישאר פעיל בטלפון.
2. Android ממשיך לנתב את התעבורה דרך חיבור שכבר אינו קיים.
3. ה־Wi-Fi והנתונים הסלולריים נראים זמינים, אבל הטלפון נשאר ללא אינטרנט.
4. המשתמש נאלץ לסגור את ה־VPN ידנית.

האפליקציה Gnirehtet Auto Disconnect מתחילה מאירוע חיבור המחשב המוקדם ביותר של Android, בלי להמתין לזיהוי ADB האיטי, ומפסיקה מיד את מנהרת ה־VPN בניתוק. היא אינה מעבירה את הטלפון למצב MTP/העברת קבצים; מטען קיר או כבל טעינה בלבד אינם חושפים את פונקציית ADB ולכן אינם מפעילים ניטור או VPN.

עצירה ידנית חלה רק כל עוד אותו כבל נשאר מחובר. ניתוק פיזי מסיים את הסשן, וחיבור USB נתונים חדש למחשב מפעיל מחדש את הניטור אוטומטית. הסרת אפליקציית הליווי עוצרת גם את ה־VPN וגם את תהליך ה־relay במחשב.

## מה כלול במאגר?

| רכיב | תפקיד |
|---|---|
| `Reverse-Tethering.exe` | משגר Windows עצמאי. הסקריפט, קובצי העזר והאייקון מוטמעים בתוך קובץ ה־EXE. |
| `AndroidSourceCode/` | קוד המקור של אפליקציית Android ב־Kotlin וב־Jetpack Compose. |
| `CompiledAssets/GnirehtetAutoDisconnect_app-debug.apk` | קובץ ה־APK שנבדק ומשמש להתקנה אוטומטית. |
| `auto_connect_watcher.ps1` | צופה רקע בעל מנגנון מופע יחיד, המונע תחרות ועומס על ADB. |
| `VideoSourceCode/` | קוד המקור, הקריינות, המוזיקה והנכסים של סרטון ההצגה. |
| `CompiledAssets/GnirehtetAutoDisconnect_Presentation.mp4` | סרטון ההצגה המרונדר. |
| `docs/` | התקנה, הסבר טכני, בנייה, פתרון תקלות והמחשות. |

המאגר אינו מפיץ את Gnirehtet עצמו. יש להוריד את גרסת Rust הרשמית מתוך [עמוד הגרסאות של Genymobile](https://github.com/Genymobile/gnirehtet/releases).

## המחשה למחשב

![מדריך משגר Windows](docs/images/windows-launcher-guide.svg)

## המחשה לטלפון

![מדריך אפליקציית Android](docs/images/android-monitor-guide.svg)

## דרישות

- Windows 10 או Windows 11.
- Android 7.0 ומעלה.
- כבל USB להעברת נתונים, לא כבל טעינה בלבד.
- [Gnirehtet Rust עבור Windows](https://github.com/Genymobile/gnirehtet/releases).
- `adb` עדכני מתוך [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools).
- מצב מפתחים וניפוי באגים ב־USB בטלפון.
- PowerShell 7 (`pwsh.exe`) עבור צופה הרקע השקט.

## מבנה תיקיית Gnirehtet

יש למקם את הקבצים מתחת לתיקיית המשתמש:

```text
%USERPROFILE%\gnirehtet\
├── gnirehtet-rust-win64\
│   ├── gnirehtet.exe
│   └── gnirehtet.apk
├── adb.exe                 # לא נדרש כאן אם adb כבר נמצא ב-PATH
├── AdbWinApi.dll
└── AdbWinUsbApi.dll
```

אפשר לבחור מיקום אחר באמצעות משתנה הסביבה `GNIREHTET_HOME`.

## הכנת הטלפון

1. היכנסו אל **הגדרות ← אודות הטלפון ← פרטי תוכנה**.
2. לחצו שבע פעמים על **מספר גרסה / Build number**.
3. היכנסו אל **אפשרויות למפתחים** והפעילו **ניפוי באגים ב־USB**.
4. חברו את הטלפון בכבל USB להעברת נתונים ואשרו את חלון האמון במחשב.
5. אם ADB אינו מופיע, פתחו את **הגדרות USB** ובחרו **USB controlled by ← This device**.
6. אשרו את בקשת ההרשאה לניפוי באגים מהמחשב. מצב העברת קבצים אינו חובה; חיבור ADB מורשה מספיק.

![הגדרות USB באנגלית — תמונת עזר](docs/images/android-usb-file-transfer-guide.png)

> **חשוב:** הכבל חייב לתמוך בהעברת נתונים והמחשב חייב להיות מורשה לניפוי באגים ב־USB. המשגר אינו כופה עוד **File transfer / Android Auto**, משום ששינוי מצב ה־USB עלול לאפס את החיבור ולעכב את הזיהוי.

## חיבור האינטרנט

1. הורידו את המאגר או שכפלו אותו עם Git.
2. חברו את הטלפון למחשב.
3. הפעילו את `Reverse-Tethering.exe`.
4. בחרו **1 — Connection Settings**.
5. בחרו **1 — Connect Phone to Internet**.
6. אשרו בטלפון את יצירת חיבור ה־VPN של Gnirehtet, אם תופיע בקשה.
7. פתחו את אפליקציית הליווי וודאו ששתי ההרשאות מסומנות כמאושרות.
8. ודאו שמוצג **מצב ניטור: פעיל (USB מחובר)**.

המשגר בודק את ADB, מתקין את האפליקציות הדרושות, מעניק הרשאות, מפעיל את Gnirehtet ומוודא שרץ רק מופע אחד של צופה הרקע.

## ניתוק

בדרך כלל פשוט מנתקים את כבל ה־USB. האפליקציה תסגור את מנהרת ה־VPN התקועה באופן אוטומטי.

כדי לנתק את האינטרנט אך להשאיר את הכבל מחובר:

1. הפעילו את `Reverse-Tethering.exe`.
2. בחרו **1 — Connection Settings**.
3. בחרו **2 — Disconnect Phone from Internet**.

המשגר יוצר דגל ניתוק ידני, כדי שהצופה לא יחבר את הטלפון שוב מיד. בחירה מחודשת ב־Connect מסירה את הדגל.

## תרשים פעולה

```mermaid
flowchart LR
    Internet[אינטרנט קווי במחשב] --> Relay[Gnirehtet במחשב]
    Relay -->|ADB ו-USB| VPN[VPN של Gnirehtet בטלפון]
    VPN --> Phone[אפליקציות Android]
    USB[חיבור USB מוגדר עם ADB] --> Companion[שירות Auto Disconnect]
    Companion -->|פקודת STOP| Recovery[חזרה ל-Wi-Fi ולנתונים סלולריים]
```

## פרטיות ואבטחה

- אין צורך ב־root.
- האפליקציה אינה משתמשת בחשבון, בענן, באנליטיקה או בשרת מרוחק.
- השירות מתחיל רק כאשר קיים חיבור ADB מורשה ומוגדר דרך USB; מתח טעינה לבדו אינו מפעיל אותו.
- `WRITE_SECURE_SETTINGS` היא הרשאת מערכת מוגנת המוענקת באמצעות ADB.
- מומלץ לעיין בקוד המקור לפני התקנה בסביבה רגישה.

## בנייה ובדיקות

הוראות מלאות נמצאות ב־[docs/BUILDING.md](docs/BUILDING.md).

הפרויקט עבר:

- בניית APK בהצלחה.
- בדיקות יחידה של Android בהצלחה.
- Android Lint ללא שגיאות.
- בדיקות Runtime, Layout, Motion וניגודיות של HyperFrames.
- בדיקת משגר Windows עצמאי.
- בדיקת מנגנון מופע יחיד לצופה.

## מחבר

**יעקב מוסרי — Yaakov Mosseri**  
GitHub: [@yackov43](https://github.com/yackov43)

## רישיון

הקוד המקורי במאגר זה מופץ תחת [רישיון MIT](LICENSE).

Gnirehtet הוא פרויקט נפרד של Genymobile המופץ תחת Apache-2.0. המאגר הזה אינו טוען לבעלות עליו ואינו כולל את קובצי ההפצה שלו.
