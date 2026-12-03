# Royal Match Bot — prototyp 1.0
Android 11+, Java, SDK 35. Importuj katalog w Android Studio, użyj JDK 17 i Gradle 8.9, Build APK. Alternatywnie umieść całą zawartość w repozytorium GitHub i uruchom Actions / Build APK. Nie ma wrappera Gradle.
Włącz usługę dostępności aplikacji, otwórz Royal Match i naciśnij BOT START. Wyłączenie: BOT STOP lub wyłącz usługę. Tryb asystenta pokazuje rząd i kolumnę, bez gestów. Obraz nie jest wysyłany do sieci.
Domyślnie auto, normalna szybkość (1400 ms próbkowania), monety 1900, kolejne poziomy. Brak używania ekwipunku. Blokada kolejnego zakupu trwa do rozpoznanej wygranej (bardziej restrykcyjna niż limit na próbę). Wzorzec zakupu jest eksperymentalny: nie jest OCR ani gwarancją ceny; zalecane wyłączenie monet do testów. Nie obsługuje zakupów pieniężnych.
Ograniczenia: stała geometria 9x11 i proporcje dostarczonych zdjęć; nieznane pola są pomijane. Proste dopasowanie wzorców i heurystyka, bez symulacji kaskad, pełnego rozpoznawania celów czy licznika ruchów. Wydarzenia i ponawianie nie są jeszcze automatyczne: zatrzymanie na nieznanym ekranie. Nie testowano na urządzeniu ani nie kompilowano APK. Automatyzacja może naruszać regulamin gry. Najpierw testuj w trybie asystenta, bez monet.

Zakup monetami jest w tym wydaniu celowo zablokowany w kodzie do czasu weryfikacji ceny i ekranu na urządzeniu.
