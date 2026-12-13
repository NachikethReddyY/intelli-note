# Intelli Note — Architecture & Build Plan

Intelli Note is a notes app where every line can also be a calculation, inspired by
[Numi](https://numi.app). Numi itself is closed source, so the calculation engine here is a
clean-room reimplementation of its *behaviour*, written in pure Kotlin.

## Modules

| Module    | Type               | Purpose                                                                 |
|-----------|--------------------|-------------------------------------------------------------------------|
| `:engine` | Kotlin/JVM library | Natural-language calculator. No Android deps → fast unit tests.        |
| `:app`    | Android app        | Jetpack Compose UI, Room storage (FTS search), DataStore settings.     |

## Engine (`com.intellinote.engine`)

```
Engine(registry: UnitRegistry, clock: java.time.Clock)
  fun evaluate(document: String): List<LineResult>   // one LineResult per '\n'-separated line
```

* `units/UnitDef.kt` — `Dimension`, `UnitDef` (factor/offset to base unit, names).
* `units/UnitCatalog.kt` — `object UnitCatalog { val all: List<UnitDef> }` every non-currency unit.
* `currency/CurrencyCatalog.kt` — currencies as `UnitDef`s built from USD rates; bundled default
  rates; parser for the open.er-api.com JSON payload.
* `currency/ZoneCatalog.kt` — city / abbreviation → `ZoneId` for `time in Tokyo`.
* `Lexer`, `Parser`, `Evaluator`, `Formatter` — core language.

Base units: LENGTH=meter, MASS=kilogram, TIME=second, TEMPERATURE=kelvin, AREA=m², VOLUME=liter,
DATA=byte, SPEED=m/s, ANGLE=radian, ENERGY=joule, POWER=watt, PRESSURE=pascal, FREQUENCY=hertz,
CSS=px (1em = 16px, 1pt = 4/3 px), CURRENCY=USD.

### Language (supported line forms)

* Arithmetic: `+ - * / ^ ( )`, `×  ÷`, words `plus minus times multiplied by divided by mod`.
* Numbers: `1,234.5`, `1 000`, `1e3`, `0x1F`, `0b101`, `0o17`, scales `5k 2M 3 million 1.2bn`.
* Percent: `20% of 50`, `5% on 100`, `5% off 100`, `100 + 5%`, `100 - 5%`, `50 as a % of 200`.
* Units: `5 km in miles`, `72 F to C`, `3 GB in MB`, `1 m + 20 cm`, `10 km / 2 h`.
* Currency: `$20 in EUR`, `20 usd to inr`, `€5 + £3`.
* Dates: `today`, `now`, `tomorrow + 2 weeks`, `time in Tokyo`, `(next friday)` *not supported*.
* Variables: `rent = 1200`, then `rent * 12`.
* Tokens: `prev`, `sum`/`total`, `avg`/`average` (sum/avg run over the block above, stopping at
  an empty line or header).
* Functions: `sqrt cbrt abs round ceil floor sin cos tan asin acos atan ln log fact`, `pi`, `e`.
* Conversions of format: `255 in hex`, `in binary`, `in octal`, `in sci`.
* Notes: `# Header`, `// comment`, `Label: 12 + 3` (text before `:` is ignored),
  leading words are ignored (`Coffee 4.50`).

## App (`com.intellinote.app`)

```
app/
  IntelliNoteApp.kt          Application + AppContainer (manual DI)
  MainActivity.kt            edge-to-edge, splash, NavHost
  data/                      Room: PadEntity, PadFts, PadDao, AppDatabase, PadRepository
  settings/                  DataStore: SettingsRepository, AppSettings
  rates/                     RatesRepository (fetch + cache exchange rates)
  ui/theme/                  Color, Type, Shape, Theme
  ui/components/             shared composables
  ui/home/                   pad list + search
  ui/editor/                 the calc/note editor
  ui/settings/               settings screen
```

## Orchestration

Planned by Opus; well-specified tasks (unit catalog, currency/zone data, Room layer, design system, Home and Settings screens, HIG restyle) were delegated to Haiku subagents, then reviewed and integrated.
system, home & settings screens) were delegated to Haiku subagents, then reviewed and integrated.
The engine core and editor were written and reviewed directly.
