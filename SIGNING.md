# Stały podpis APK od wersji 1.3
W GitHub Settings > Secrets and variables > Actions dodaj repository secret RMB_KEYSTORE z otrzymaną prywatną zawartością Base64 pliku JKS.
Nie dodawaj klucza ani jego Base64 do repozytorium. Zachowaj kopię offline. Klucz używa konwencji podpisu debug Androida (alias androiddebugkey).
Workflow odmawia kompilacji bez klucza lub przy niezgodnym certyfikacie i weryfikuje certyfikat gotowego APK.
Oczekiwany SHA-256 certyfikatu: CC:BE:01:B4:0B:96:C8:27:61:B4:FE:7D:C5:4C:F6:08:01:4E:D3:A8:1B:A1:84:A3:78:0C:C8:26:44:69:F2:1C.
Starsze APK podpisane innym kluczem mogą wymagać jednorazowej reinstalacji. Od 1.3 zachowuj applicationId pl.rmb, nazwę usługi dostępności i klucze SharedPreferences, zwiększaj versionCode. Nie zmieniaj klucza podpisującego. Nie usuwaj danych aplikacji przy aktualizacji.
Silnik gry pozostaje taki jak w wersji 1.2.
