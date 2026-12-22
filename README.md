# Orfeusz Radio Chat

[🌐 **Hivatalos weboldal**](https://szotsy.github.io/Orfeusz-Radio-Chat/) · [⬇️ **Stabil kiadás letöltése (APK)**](https://github.com/szotsy/Orfeusz-Radio-Chat/releases) · [English version](README.en.md)

**Rádiós szöveges üzenetküldés és GPS-pozíció-megosztás Androidra.**

> **Ismerd meg az Orfeuszt!** A hivatalos weboldalon megtalálod a funkciók bemutatását, az alkalmazás képernyőképeit, a passzív VOX-kábel kapcsolási rajzát és a stabil Android-kiadás letöltését: **[szotsy.github.io/Orfeusz-Radio-Chat](https://szotsy.github.io/Orfeusz-Radio-Chat/)**.

Az Orfeusz Radio Chat (OR) az eredeti [Rattlegram](https://github.com/aicodix/rattlegram) hangmodemre épülő, önálló Android-alkalmazás. A cél, hogy a hagyományos Rattlegram szöveges rádiós adatátvitelét praktikus rádiós kezelőfelülettel, háttérvétellel és helyzetmegosztással egészítse ki.

> **Állapot:** az `1.0.0` debug build elkészült a fejlesztési ágon; a `main` ág és a kiadási címke változatlan.

## Képernyőképek

Az alábbi képek az alkalmazás aktuális felületét és fő funkcióit mutatják be.

| Üzenetek és rádiós kommunikáció | Alkalmazásfelület |
|---|---|
| ![Üzenetlista és beszélgetésnézet](docs/Screenshot_20261213_091939_Orfeusz%20Radio%20Chat.jpg) | ![Alkalmazás kezelőfelülete](docs/Screenshot_20261213_091945_Orfeusz%20Radio%20Chat.jpg) |
| ![Alkalmazás képernyő](docs/Screenshot_20261213_091951_Orfeusz%20Radio%20Chat.jpg) | ![Alkalmazás képernyő](docs/Screenshot_20261213_091958_Orfeusz%20Radio%20Chat.jpg) |

### Rádiós képküldés

A képek közvetlenül rádión keresztül is elküldhetők. Egy kép átvitele kedvező vételi viszonyok mellett körülbelül **1 perc**, a tényleges idő a vételi körülményektől függ. A rendszer ellenőrzi a kép adatcsomagjait, és ha valamelyik hiányzik, automatikusan csak a hiányzó csomagokat küldi újra. Így nem kell a teljes képet ismételten továbbítani.

<details open><summary><strong>✨ Helyi AI-képfeljavítás – 5–10 másodperc</strong></summary>

A beérkező képet az Orfeusz a fogadó Android-eszközön, helyben futó mesterséges intelligenciával **5–10 másodperc alatt feljavítja**. A feldolgozás közvetlenül a telefonon történik: **nem kell internetkapcsolat, és a kép nem kerül külső AI-felhőszolgáltatáshoz**.

**AI-modell:** GaterV3 Restore · **formátum:** ONNX · **pontosság:** FP32 (32 bites lebegőpontos) · **modell szerzője:** Philip Hofmann · **modelllicenc:** CC BY 4.0. A GaterV3 architektúra MIT-licencű. [Modell és kiadási információk](https://github.com/Phhofm/models/releases/tag/1xgaterv3_r_restore).

</details>

| Átvitt képek minősége – példák | Átvitel az alkalmazásban |
|---|---|
| ![Első példa a rádión továbbított kép minőségére](docs/Example1.jpg) | ![Második példa a rádión továbbított kép minőségére](docs/Example2.jpg) |

![Képküldés az Orfeusz felületén](docs/Picsendscrshot.jpg)


| Külső alkalmazásba történő átadás | További alkalmazásfunkciók |
|---|---|
| ![Intentválasztó és alkalmazásintegráció](docs/Screenshot_20261213_092008_IntentResolver.jpg) | ![Alkalmazás képernyő](docs/Screenshot_20261213_092017_Orfeusz%20Radio%20Chat.jpg) |
| ![További alkalmazásfunkció](docs/Screenshot_20261213_092023_Orfeusz%20Radio%20Chat.jpg) | |


## Mit ad hozzá az eredeti Rattlegramhoz?

Az eredeti Rattlegram biztosítja a hangfrekvenciás modemes átvitelt. Az Orfeusz Radio Chat erre építve az alábbi alkalmazásszintű funkciókat adja hozzá:

- **Háttérben történő vétel:** előtérben futó Android-szolgáltatás tartja aktívan a vételt akkor is, amikor az alkalmazás nincs a képernyőn. A működéshez állandó Android-értesítés és mikrofonengedély szükséges; a készülék energiatakarékossági beállításai befolyásolhatják.
- **Üzenetnapló:** a vett és elküldött üzenetek, a feladó hívójele és az időpont áttekinthető, buborékos felületen jelenik meg.
- **Privát chat:** lehetőség van két állomás közötti, privát beszélgetésre.
- **Rádiós képküldés és helyi AI-feljavítás:** a kép rádión érkezik meg (kedvező vételnél körülbelül 1 perc), majd a fogadó készülék saját AI-ja **5–10 másodperc alatt, helyben feljavítja**. A feldolgozáshoz nem kell internet, a kép nem kerül külső AI-szolgáltatáshoz. A hiányzó rádiós adatcsomagokat a rendszer automatikusan újraküldi.
- **Üzenetkézbesítési visszaigazolás:** a privát chatben visszajelzés érkezik arról, hogy a címzett készülékére megérkezett az üzenet.
- **Ping:** rövid rádiós tesztüzenet küldése és a beérkező pingek jelzése.
- **GPS-pozíció küldése:** a saját aktuális koordináták kézzel, rádiós adatként továbbíthatók.
- **Beérkező pozíciók kezelése:** a vett koordináták hívójel szerint elmentődnek, és a radaron megjelennek.
- **Offline radar:** hálózati kapcsolat nélkül is használható, saját pozíció köré rendezett radaros nézet a vett állomásokkal.
- **Organic Maps-export:** egyetlen gombnyomással az összes aktuális partnerpont GPX-fájlba kerül, a partnerek hívójelével együtt; az Orfeusz közvetlenül megnyitja az Organic Mapset, telepítés hiányában pedig a Play Áruházat.
- **Iránytű:** északi vagy menetirány szerinti tájolás a radarnézetben.
- **Állomáskezelés:** a vett állomások külön jelölést kapnak; kiválasztható, melyik állomás távolságát és kapcsolatát szeretnéd követni.
- **Rugalmas hangbeállítások:** bemeneti hangforrás, vételi és adási csatorna, mintavételi frekvencia, vivőfrekvencia és adási mód beállítása.
- **Vételi szintjelző:** vizuális visszajelzés a beérkező hang jelszintjéről.
- **Rezgéses értesítés és hang:** a beérkező üzenetekhez állítható rezgésjelzés.
- **Többnyelvű felület:** magyar, angol, német és orosz nyelvi erőforrások.

## Orfeusz és az eredeti Rattlegram

| Funkció | Eredeti Rattlegram | Orfeusz Rattlegram |
|---|---|---|
| Rattlegram hangmodem | Igen | Igen, az eredeti modemre épül |
| Szöveges rádiós üzenet | Igen | Igen |
| Ping | Igen | Igen |
| Üzenetnapló és áttekinthető buborékok | Alapfelület | Bővített kezelőfelület |
| Két állomás közötti privát chat | Nem | Igen |
| Üzenetkézbesítési visszaigazolás privát chatben | Nem | Igen |
| Képek küldése rádión keresztül | Nem | Igen, hiányzó csomagok automatikus újraküldésével |
| Beérkező képek helyi AI-feljavítása | Nem | ✓ 5–10 másodperc, közvetlenül az Android-eszközön |
| Háttérvételi szolgáltatás | Nem része az eredeti alkalmazásnak | Igen |
| GPS-pozíció küldése/fogadása | Nem | Igen |
| Névvel ellátott partnerpontok exportja Organic Mapsbe | Nem | Igen |
| Offline radar | Nem | Igen |
| Távolság és iránytű | Nem | Igen |
| Állomásonkénti jelölés | Nem | Igen |
| Részletes hang- és rezgésbeállítások | Alap modembeállítások | Kibővített beállítások |

A két alkalmazás közötti különbség az alkalmazásfunkciókban van: az OR nem állítja, hogy az eredeti Rattlegram modeménél nagyobb hatótávot, jobb érzékenységet vagy eltérő rádiós teljesítményt biztosítana.

## Fontos korlátozások

- A GPS-pozíció küldése jelenleg **kézi művelet**; automatikus, időzített pozícióküldés nincs.
- A helyzetmegosztás rádiós adatként működik, nem internetes helymeghatározó szolgáltatás.
- Az offline radar nem letölthető térképcsomag: a saját és a partnerpozíciókat, irányokat és távolságokat jeleníti meg.
- Az Organic Maps külön telepítendő alkalmazás; az Orfeusz GPX-formátumban adja át a névvel ellátott partnerpontokat.
- A háttérvételhez mikrofonengedély és az Android által megkövetelt előtér-szolgáltatás szükséges. Egyes gyártói energiatakarékossági korlátozások megszakíthatják.
- Az eredeti Rattlegrammal közös hangmodem nem jelenti azt, hogy az OR saját GPS-adatformátumát a módosítatlan alkalmazások is értelmezni tudják.

## Letöltés

A fejlesztési ág debug APK-ja a [GitHub Actions build](https://github.com/szotsy/Orfeusz-Rattlegram/actions/runs/48234462830) artifactjai között tölthető le. Ez még nem nyilvános kiadás.

## Követelmények

- Android 6.0 (API 23) vagy újabb.
- Mikrofonengedély a rádiós vételhez.
- Helymeghatározási engedély a GPS-funkciókhoz.
- Az Organic Maps telepítése szükséges a pontok importálásához; ha nincs telepítve, az Orfeusz a Play Áruházba irányít.

## Fordítás és build

A projekt Gradle Wrapperrel építhető. Android SDK 36, Android NDK `28.2.13676358` és CMake `3.22.1` szükséges.

Debug APK készítése:

```bash
./gradlew assembleDebug
```

A GitHub Actions munkafolyamat automatikusan készít debug buildet. A kiadási build aláírásához a repository titkai között beállított Android aláírókulcs szükséges.

## Eredeti projekt és licenc

Az Orfeusz Radio Chat az [Ahmet Inan által készített Rattlegram](https://github.com/aicodix/rattlegram) Android/C++ forrására épül.

- Eredeti projekt: [aicodix/rattlegram](https://github.com/aicodix/rattlegram)
- Beemelt upstream verzió: **1.19**
- Beemelt commit: `c850991f74970b382790d87565388adadb3ea95a`
- Az eredeti Rattlegram licenc: **0BSD**
- Az Orfeusz saját, eredeti kiegészítéseinek licencelése: **GNU GPL-3.0-only**

A GPL-3.0 licenc nem írja felül az eredeti Rattlegram 0BSD licencét vagy más külső összetevők saját licencét. A szerzői jogi és licencmegjelöléseket meg kell őrizni. Részletek:

- [LICENSE](LICENSE) – a GPL-3.0 teljes szövege
- [LICENSES.md](LICENSES.md) – a licencek hatóköre
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) – külső összetevők és attribúciók
- [UPSTREAM.md](UPSTREAM.md) – az eredeti forrás pontos verziója és beemelése
- [UPSTREAM_README.md](UPSTREAM_README.md) – az eredeti projekt README-je

## Adatvédelem

A mikrofon hangját az alkalmazás a Rattlegram dekódolásához használja. A vételhez ideiglenes memóriapuffert alkalmaz; a mikrofonhangot nem hangfelvételként menti. A dekódolt üzenetek és a megosztott koordináták helyben, az alkalmazás működéséhez szükséges módon tárolódnak.

## Közreműködés

Hibát vagy fejlesztési javaslatot a [GitHub Issues](https://github.com/szotsy/Orfeusz-Rattlegram/issues) oldalon lehet jelezni.
