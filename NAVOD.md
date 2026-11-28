# Návod: WBroadcast na GitHub

## Čo je v balíku

```
WBroadcast-GitHub/
├── NAVOD.md                  tento návod (na GitHub ho nedávaj)
├── WBroadcast-1.0.0.jar      hotový plugin, nahráš ho do Releases
└── WBroadcast/               ← TENTO priečinok ide na GitHub
    ├── README.md             hlavná stránka repozitára (EN, s bannerom)
    ├── CHANGELOG.md          zoznam zmien vo verziách
    ├── LICENSE               licencia (všetky práva vyhradené)
    ├── .gitignore            čo sa na GitHub nenahráva (target/, IDE súbory)
    ├── pom.xml               Maven build
    ├── .github/workflows/
    │   └── build.yml         GitHub sám zbuildí .jar pri každej zmene
    ├── assets/               logo (icon.png, icon.svg) a banner.png
    ├── builtbybit/
    │   └── description-bbcode.txt   popis pre BuiltByBit
    ├── docs/                 dokumentácia (config, broadcasts, placeholdery, preklady)
    └── src/main/             zdrojový kód + config.yml, broadcasts.yml, lang/
```

---

## ⚠️ Najprv sa rozhodni: súkromný alebo verejný repozitár?

Plugin predávaš na BuiltByBit. Keď bude repozitár **verejný**, ktokoľvek si stiahne zdrojáky a zbuildí plugin zadarmo.

- **Odporúčam: Private (súkromný).** Máš všetko na jednom mieste, zálohované, a nikto iný to nevidí.
- Ak chceš verejnú stránku s dokumentáciou, sprav neskôr druhý, verejný repozitár iba s `README.md`, `docs/` a `assets/` (bez `src/` a `pom.xml`).

---

## Spôsob A: GitHub Desktop (najjednoduchší, bez príkazov)

1. Vytvor si účet na **github.com** (ak ho ešte nemáš).
2. Stiahni a nainštaluj **GitHub Desktop**: https://desktop.github.com a prihlás sa.
3. Rozbaľ `WBroadcast-GitHub.zip` napríklad do `Dokumenty`.
4. V GitHub Desktop: **File → Add local repository…** → vyber priečinok `WBroadcast`.
5. Zobrazí sa „This directory does not appear to be a Git repository“ → klikni **create a repository**.
   - Name: `WBroadcast`
   - Git ignore: **None** (už ho máš), License: **None** (už ju máš)
   - klikni **Create repository**.
6. Vľavo dole sa vytvorí prvý commit (ak nie, napíš do Summary `Initial release 1.0.0` a klikni **Commit to main**).
7. Hore klikni **Publish repository**.
   - nechaj zaškrtnuté **Keep this code private** (pozri vyššie)
   - klikni **Publish repository**.

Hotovo, repozitár je na GitHube.

## Spôsob B: cez webový prehliadač

1. Na github.com klikni vpravo hore **+ → New repository**.
2. Repository name: `WBroadcast`, zvoľ **Private**. **Nezaškrtávaj** README, .gitignore ani license (už ich máš).
3. Klikni **Create repository**.
4. Na ďalšej stránke klikni na odkaz **uploading an existing file**.
5. Pretiahni do okna **celý obsah** priečinka `WBroadcast` (nie priečinok samotný, ale to, čo je v ňom).
   - Pozor: priečinok `.github` a súbor `.gitignore` sú skryté. Vo Windows zapni v Prieskumníkovi **Zobraziť → Skryté položky**, na Macu stlač **Cmd + Shift + .** vo Finderi.
6. Dole napíš `Initial release 1.0.0` a klikni **Commit changes**.

## Spôsob C: príkazový riadok (git)

V priečinku `WBroadcast`:
```bash
git init
git add .
git commit -m "Initial release 1.0.0"
git branch -M main
git remote add origin https://github.com/TVOJE-MENO/WBroadcast.git
git push -u origin main
```
(predtým vytvor prázdny repozitár podľa krokov 1–3 zo spôsobu B)

---

## Release: hotový .jar na stiahnutie

Release je „vydanie“ verzie. Na stránke repozitára sa zobrazí vpravo a obsahuje .jar.

1. V repozitári vpravo klikni **Releases → Create a new release**.
2. **Choose a tag** → napíš `v1.0.0` → **Create new tag**.
3. Release title: `WBroadcast 1.0.0`
4. Do popisu skopíruj obsah `CHANGELOG.md`.
5. Do poľa **Attach binaries** pretiahni `WBroadcast-1.0.0.jar` (je v balíku vedľa tohto návodu).
6. Klikni **Publish release**.

---

## Automatický build (bonus)

Súbor `.github/workflows/build.yml` zariadi, že GitHub pri každej zmene sám skompiluje plugin:
- Výsledok nájdeš v záložke **Actions** → klikni na posledný beh → dole **Artifacts → WBroadcast**.
- Ak vytvoríš tag začínajúci na `v` (napr. `v1.0.1`), GitHub sám vytvorí Release a priloží k nemu .jar.

Prvý beh prebehne hneď po nahratí. Ak by svietil na červeno, pošli mi text chyby z Actions.

---

## Nová verzia pluginu (do budúcna)

1. Uprav kód alebo súbory.
2. Zmeň verziu na **troch** miestach:
   - `pom.xml` → `<version>1.0.1</version>`
   - `src/main/java/sk/wbroadcast/WBroadcastExpansion.java` → `getVersion()` vráti `"1.0.1"`
   - `README.md` → odznak `version-1.0.1`
3. Dopíš zmeny na začiatok `CHANGELOG.md`.
4. Commitni a pushni (v GitHub Desktop: Commit → Push origin).
5. Vytvor Release s tagom `v1.0.1` (alebo len tag, build ho vytvorí sám).
6. Nahraj nový .jar aj na BuiltByBit cez **Post update** a vlož tam text z changelogu.

---

## Pred zverejnením skontroluj

- [ ] `README.md`, `LICENSE`: autor je nastavený na **owen**. Ak chceš iné meno, prepíš ho (aj v `src/main/resources/plugin.yml` → `author`).
- [ ] `builtbybit/description-bbcode.txt`: prepíš `discord.gg/yourserver` na svoj Discord.
- [ ] `src/main/resources/broadcasts.yml`: ukážkové odkazy (`discord.gg/yourserver`, `store.yourserver.com`) si zákazníci upravia sami, môžu ostať.
