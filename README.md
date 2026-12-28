# Accantona — MDO

Applicazione Android offline per il calcolo del 30% da accantonare sugli incassi.

- Calcolo in centesimi interi con arrotondamento commerciale al centesimo; il restante 70% è la differenza.
- Copia dell'importo da accantonare negli appunti.
- Storico locale degli incassi: data, nota/riferimento facoltativo, importo e stato dell'accantonamento.
- Riepilogo annuale: incassi, quota prevista, quota accantonata, quota da accantonare e disponibilità.
- Modifica, eliminazione con conferma, filtro per stato, tema chiaro/scuro di sistema.
- Nessun permesso Internet, nessuna sincronizzazione e nessun collegamento bancario.

Il 30% è una regola di accantonamento personale, non una determinazione delle imposte. I trasferimenti sono manuali. I dati restano nell'archivio privato Android; la disinstallazione o la cancellazione dei dati elimina lo storico.

## Build
Android 8.0+ (API 26), JDK 17, Android SDK 35, Gradle 8.13. Compilazione: `gradle assembleRelease`.
I test aritmetici si eseguono con `javac -d /tmp/accantona-test app/src/main/java/it/mdovideo/accantona/Money.java tests/MoneyTest.java && java -cp /tmp/accantona-test MoneyTest`.

Le release pubbliche sono firmate con una chiave dedicata: il primo rilascio conserva un backup PKCS12 con password casuale di 256 bit protetta dalla chiave pubblica di recupero MDO. Gli aggiornamenti devono mantenere la firma del primo APK tramite il firmatario centrale MDO.
