# Prototype se Compose tak — naksha

Prototype (`nijatva-ai-prototype.html`, 2,466 lines) hi frontend ka sach hai. Yeh file batati hai ki
uska kaun sa hissa kis screen mein jaata hai, kya ban chuka, aur kya bacha hai.

## Jo prototype se seedha liya gaya

| Cheez | Prototype se | Compose mein |
|---|---|---|
| Palette | `--bg #0b0d13`, `--surface #14171f`, `--text #eef1f7`, light bhi | `ui/Theme.kt` → `Palette` |
| Brand ramp | `#22c55e → #14b8a6 → #3b82f6` | `Palette.Brand1/2/3` |
| Mode colours | study/research/thinking/auto | `Palette.Study/Research/Thinking/Auto` |
| Type scale | `--fs-xs 11.5` se `--fs-lg 16` | `NijatvaTypography` |
| Corner radii | `--r-sm 10` se `--r-xl 26` | `RoundedCornerShape(10/14/20/26)` |
| Composer | "Ask anything…" | `Composer()` |
| Top bar | model chip + menu + new chat | `TopBar()` |
| Mode pills | Auto / Study / Research / Thinking | `ModePills()` |

## Screen-by-screen

| Prototype ka hissa | Compose file | Halat |
|---|---|---|
| Chat shell (top bar, empty state, composer, mode pills) | `ui/Home.kt` | **ban gaya** (preview) |
| Model picker ("Choose a model", 29 models, search) | `ui/ModelPicker.kt` | bacha |
| Gems (name, emoji, instructions list) | `ui/Gems.kt` | bacha |
| Settings sheet | `ui/Settings.kt` | bacha |
| Features list | `ui/Features.kt` | bacha |
| Canvas panel | `ui/Canvas.kt` | bacha |
| Attach strip (camera, photos, files) | `ui/Attach.kt` | bacha |
| Indus toggle + state chip | `ui/Indus.kt` | bacha |
| Language segmented control | `ui/Language.kt` | bacha |

## Update: poora Compose shell adopt ho gaya (0.27.0)

`NijatvaAI-kotlin-project-2.zip` se poora frontend is repo mein aa gaya — 24 Kotlin files, package
`ai.nijatva.app`, wahi app ke andar. Mera pehla chhota shell (`ui/Home.kt`) hata diya gaya; ab ek hi
Compose frontend hai.

| Unka hissa | Hamare repo mein |
|---|---|
| `ui/ChatPane.kt`, `Sidebar.kt`, `Sheets.kt`, `Canvas.kt`, `NijatvaApp.kt` | jaisa tha waisa |
| `ui/Blocks.kt`, `InlineText.kt`, `data/MarkdownBlocks.kt` | markdown blocks |
| `data/I18n.kt`, `ContentEn.kt`, `ContentHi.kt` | Hindi-English strings (demo answers abhi) |
| `data/Engine.kt`, `IndusApi.kt` | **abhi demo**; agla kaam inhe hamare asli engine se jodna |
| `BuildConfig` | hamare namespace (`com.nijatva.ai`) se, aur Indus key **khaali** — key APK mein nahi jaati |

## Kram

1. Chat shell (ho gaya) → 2. Model picker → 3. Composer ke attach actions → 4. Settings sheet →
5. Gems → 6. Indus + language → 7. Canvas.

Har screen port hone ke baad purana Java screen hata diya jaayega. Tab tak dono saath chalte hain:
Settings → "New look (Kotlin, preview)" naya shell kholta hai.

## Abhi kya kaam nahi karta

Shell dikhta hai, par `onSend` khaali hai — koi jawab nahi aata. Yeh jaan-boojh kar: pehle dhaancha,
phir engine. Agla kaam `onSend` ko `CloudAssistant`/`LocalAssistant` se jodna hai, tabhi shell asli
hoga.
