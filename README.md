# Yanosik Patches

Niezależny zestaw **9 łatek do Yanosika** dla Androida, zgodny z [Morphe](https://morphe.software).
Projekt skupia się na aplikacji `pl.neptis.yanosik.mobi.android`. Repozytorium zawiera kod łatek
i profil emulatora Android Auto. Pliki aplikacji i klucze podpisujące pozostają lokalne.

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
| 26.11.0 | 6012229 | Działanie potwierdzone na testowanej kopii aplikacji |
| 26.11.1 | 6012232 | Eksperymentalna. Testowany APKM po podpisaniu otwiera Google Play i kończy pracę podczas startu |

## Zgodność łatek

| Wersja Yanosika | Liczba łatek w katalogu |
| --- | ---: |
| 26.8.1, 26.9.0, 26.10.0 | 6 |
| 26.11.0 | 9 |
| 26.11.1 | 1 eksperymentalna |

[Katalog łatek](patches-list.json) zawiera nazwy, opisy, ustawienia domyślne i kody wersji.
Zgodność w katalogu oznacza dopasowanie kodu łatki do danej wersji. Wyniki prób uruchomienia mapy
opisuje tabela powyżej.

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

Aby zastosować tylko mapę na licznikach, umieść lokalnie Morphe Desktop CLI jako `cli.jar`
oraz zgodny plik aplikacji jako `Yanosik_26.11.0.apk`. Dla wersji projektu 0.1.0 użyj

```powershell
java -jar cli.jar patch --exclusive -p patches/build/libs/patches-0.1.0.mpp -e "Enable Android Auto cluster map" -o Yanosik-cluster.apk Yanosik_26.11.0.apk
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
