# Yanosik Patches

Niezależny pakiet **7 łatek do Yanosika** dla Androida, zgodny z [Morphe](https://morphe.software).
Pakiet jest przeznaczony dla aplikacji `pl.neptis.yanosik.mobi.android`.

## Dodaj źródło do Morphe

[**Dodaj Yanosik Patches do Morphe**](https://morphe.software/add-source?github=drzamajka/yanosik-patches)
lub wybierz **Źródła → + → Zdalne** i wklej adres repozytorium

```text
https://github.com/drzamajka/yanosik-patches
```

Morphe odczytuje [metadane wydania](https://raw.githubusercontent.com/drzamajka/yanosik-patches/main/patches-bundle.json)
i pobiera aktualny plik `.mpp`. Po dodaniu źródła **Yanosik Patches** wyłącz poprzednie lokalne
źródło **Yanosik Cluster Map**, jeśli zostało wcześniej zaimportowane. Dzięki temu łatka mapy nie pojawi się dwa razy.

[Pobierz pakiet ręcznie z GitHub Releases](https://github.com/drzamajka/yanosik-patches/releases/latest).
Lokalny import pliku nie zapewnia automatycznych aktualizacji.

## Wersje i zawartość pakietu

| Yanosik | Dostępne łatki |
| --- | --- |
| 26.8.1, 26.9.0, 26.10.0 | 4 — ograniczenie telemetrii, ciemny ekran główny, usunięcie reklam i radia |
| 26.11.0 | 7 — powyższe cztery, mapa na licznikach, mniejszy panel mapy i ukrycie przycisku ustawień mapy |
| 26.11.1 | 7 — ten sam zestaw co w 26.11.0, wszystkie łatki eksperymentalne |

W **Morphe 2.12.0** otwórz **Źródła → Yanosik Patches** i włącz **Przedpremierowe modyfikacje**,
a następnie **Eksperymentalne wersje aplikacji**. Po powrocie do wyboru wersji Yanosika zobaczysz
również **26.11.1**. Dla źródła lokalnego wystarczy drugi przełącznik.

[Katalog pakietu](patches-list.json) zawiera dokładne nazwy, ustawienia domyślne i kody wersji.
W repozytorium pozostają też dwa moduły spoza wydania, dotyczące weryfikacji certyfikatów i uprawnień PRO.

## Mapa na licznikach Android Auto

Opcjonalna łatka **Enable Android Auto cluster map** wyświetla mapę na drugim ekranie.
Korzysta z silnika mapy i stanu nawigacji Yanosika. Ekran główny i licznik mają oddzielne
powierzchnie renderowania, rozdzielczości i DPI. Łatka jest domyślnie wyłączona.

[Android Auto](https://developer.android.com/training/cars/apps/navigation#cluster-display)
decyduje o dostępności drugiego ekranu oraz wyświetlaniu manewrów i czasu dojazdu.
Jeżeli samochód udostępnia licznik również poza nawigacją, mapa może śledzić pozycję pojazdu
bez wyznaczonej trasy.

| Wersja ARM64 | Kod wersji | Stan mapy na licznikach |
| --- | --- | --- |
| 26.11.0 | 6012229 | Potwierdzono działanie mapy na licznikach i nawigacji z aktywną trasą |
| 26.11.1 | 6012232 | Eksperymentalna. Sprawdzono nakładanie łatek. Testowana aplikacja z PairIP nie uruchamia się po ponownym podpisaniu |

> [!WARNING]
> **Yanosik 26.11.1 z PairIP** wymaga rozwiązania problemu ze startem aplikacji przed użyciem mapy.
> W testowanej wersji aplikacja otwiera Google Play i kończy pracę w `libpairipcore.so`
> jeszcze przed uruchomieniem Android Auto. Sama łatka mapy nie rozwiązuje tego problemu.
> Pakiet nie zawiera łatki omijającej PairIP. Działanie mapy potwierdzono na wersji **26.11.0**.

## Budowanie

Do budowania potrzebujesz JDK 21, Android SDK i dostępu do GitHub Packages.
Ustaw `gpr.user` i `gpr.key` w pliku `~/.gradle/gradle.properties` użytkownika.
Wtyczka Gradle pobierana z rejestru Morphe wymaga tokenu z uprawnieniem `read:packages`.
W GitHub Actions służy do tego wbudowany `GITHUB_TOKEN`.

Z katalogu głównego projektu w PowerShell uruchom

```powershell
.\gradlew.bat :patches:buildAndroid :patches:generatePatchesList
```

W systemach Linux i macOS użyj `./gradlew` zamiast `.\gradlew.bat`.
Wynikowy pakiet `.mpp` znajdziesz w `patches/build/libs/`.
Po zmianie listy łatek dołącz do commitu wygenerowany `patches-list.json`.

Po opublikowaniu wydania zaktualizuj `patches-bundle.json` na gałęzi `main`.
Numer wersji musi odpowiadać plikowi `.mpp`, a `download_url` wskazywać na załącznik wydania.

Aby zastosować tylko mapę na licznikach w Morphe Desktop CLI,
umieść pobrany lub zbudowany plik `.mpp` w jednym katalogu z `cli.jar` i własną kopią
`Yanosik_26.11.0.apk`, a następnie uruchom

```powershell
java -jar cli.jar patch --exclusive -p patches-0.2.0.mpp -e "Enable Android Auto cluster map" -o Yanosik-cluster.apk Yanosik_26.11.0.apk
```

## Dwa ekrany w emulatorze

Profil [yanosik-cluster.ini](tools/yanosik-cluster.ini) dla
[Desktop Head Unit 2.1](https://developer.android.com/training/cars/testing/dhu)
ustawia ekran główny 1920 × 1080 przy 240 DPI i licznik 800 × 480 przy 160 DPI.
Po połączeniu telefonu z DHU uruchom z katalogu projektu

```powershell
desktop-head-unit -c tools/yanosik-cluster.ini
```

Sprawdź widok przed wyznaczeniem trasy, podczas nawigacji, po jej zakończeniu i po ponownym połączeniu.
Przesunięcie mapy na ekranie głównym powinno pozostawić kamerę licznika przy pojeździe.

## Kod źródłowy

- [Łatki Yanosika](patches/src/main/kotlin/app/polishapps/patches/yanosik)
- [Obsługa licznika](patches/src/main/kotlin/app/polishapps/patches/yanosik/androidauto/EnableClusterMapPatch.kt)
- [Wersje i kody aplikacji](patches/src/main/kotlin/app/polishapps/patches/shared/Constants.kt)
- [Rozszerzenia Androida](extensions/extension/src/main/java/app/polishapps/extension/yanosik)

## Pochodzenie i licencja

Fork [RikoDEV/morphed-pl](https://github.com/RikoDEV/morphed-pl) utrzymywany przez
[drzamajka](https://github.com/drzamajka). Projekt korzysta z
[szablonu Morphe](https://github.com/MorpheApp/morphe-patches-template) i wcześniejszych prac
[crimera/piko](https://github.com/crimera/piko) oraz [ReVanced](https://github.com/ReVanced).

Obowiązuje [GNU GPL v3](LICENSE) z dodatkowymi warunkami opisanymi w [NOTICE](NOTICE).
Projekt jest niezależny od twórców Yanosika, Google i Morphe. Nazwy produktów należą do ich właścicieli.
