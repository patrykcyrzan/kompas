# SDUI – ustalenia MVP (Etap 0)

Dokument architektoniczny: [sdui-architecture-workbench.html](sdui-architecture-workbench.html) (Draft v0.7).
Ten plik zamyka otwarte decyzje z jego tablicy decyzji – w wersji dla Kompasu – i jest punktem wejścia dla kolejnych zadań SDUI.

## 1. Decyzje

| Obszar | Decyzja | Uzasadnienie |
|---|---|---|
| Tryb | Tylko **Embedded Slot** (placements). Pełne ekrany SDUI – Etap 2. | Najmniejszy zakres, który sprawdza cały przepływ BFF → parser → slot → akcja. |
| Miejsce pilotażowe | Home: `home_top_banner` (nad listą) i `home_bottom_info` (pod listą). | Home ma już `LazyColumn` i baner z backendu – porównanie 1:1. |
| Komponenty MVP | `hero_banner`, `info_card`, `shortcut_row`. | `shortcut_row` jedyny z kolekcją – sprawdza izolację błędów w zagnieżdżonych listach. |
| Rich Text | **Poza MVP** (Etap 2). Teksty to zwykłe `String`. | Pilot nie wymaga formatowania ani linków w treści – link do regulaminu to CTA. |
| Ścieżka do Rich Text | Opis w MVP to pole `subtitle` / `body: String`. W Etapie 2 dochodzi **nowe, opcjonalne** pole `description: RichText` + `X-SDUI-Version: 2`. | Zmiana typu istniejącego pola łamie starsze wersje aplikacji; nowe pole jest addytywne (`ignoreUnknownKeys`). |
| Akcje MVP | `navigate`, `open_webview`, `open_external` (`https`, `tel`, `mailto`), `track_event`, `composite`. | Jak w katalogu akcji (§05). |
| Kill switch | Część `sdui` w globalnym `GET /v1/config` (ten sam mechanizm co czat): `enabled` + `disabled_placements`. Ostatnia wartość zapisana lokalnie. | W projekcie nie ma Remote Config; config jest osobnym endpointem niż BFF, więc działa, gdy BFF leży. |
| Domyślny stan kill switcha | Brak części `sdui` w odpowiedzi = **włączone**; wyłączenie tylko jawne (`enabled: false`). | Kill switch to bezpiecznik (opt-out). Stopniowe włączanie treści robi BFF (pusta lista = brak treści). |
| Auth / 401 | Placements działają dla zalogowanych i niezalogowanych. 401 = cichy collapse slotu, nigdy wylogowanie. | Slot nie może sterować sesją aplikacji. |
| Analityka i zgody | Wszystko, co przychodzi z serwera (`impressionId`, `experiments`, parametry `track_event`), to `pseudonymous` – wymaga zgody. Anonimowe są tylko wartości znane klientowi: `placement_id`, `component_type`. Nazwy z `track_event` muszą mieć prefiks `sdui_`. | Domyślnie nigdy anonimowe (§09). |
| Zdarzenia | `sdui_click` (klik CTA / skrótu), `sdui_impression` (≥ 50% widoczne przez ≥ 500 ms, raz na sesję ekranu). | |
| Monitoring | Zdarzenia `sdui_health` przez anonimowy tier analityki (bez zgody, tylko liczniki) + logcat. | W projekcie nie ma Crashlytics; anonimowy tier daje metryki per `app_version`. |
| Właściciel kontraktu | JSON Schema i fixture'y w repo: [`contract/sdui/`](../contract/sdui). Zmiany – PR z review Mobile + BE. | Te same pliki waliduje CI backendu i dekodują testy Androida. |
| Obrazki | Tylko tokeny proporcji (`wide_16_9`, `banner_3_1`, `square_1_1`; domyślnie `wide_16_9`), `darkUrl` wg motywu aplikacji, allowlista hostów CDN. Ładowanie: Coil 3. | Bez surowego `aspectRatio` – „CSS w JSON-ie”. |
| Screenshot testy | Odłożone – w projekcie nie ma jeszcze narzędzia; komponenty mają `@Preview` (Light/Dark, długi tekst, fontScale 1.5). | Decyzja Roborazzi vs Paparazzi osobno. |
| WebView auth | Nie w MVP – `open_webview` otwiera tylko strony z allowlisty WebView, bez sesji. | Osobny projekt bezpieczeństwa tokenów. |

## 2. Kontrakt

- Endpoint: `GET /v1/sdui/placements?ids=home_top_banner,home_bottom_info`
- Nagłówki requestu: `X-Platform: android`, `X-App-Version`, `X-SDUI-Version: 1`, `Accept-Language` (język aplikacji).
- Schemat: [`contract/sdui/placements.schema.json`](../contract/sdui/placements.schema.json)
- Złote fixture'y: [`contract/sdui/fixtures/`](../contract/sdui/fixtures)

| Fixture | Co sprawdza |
|---|---|
| `valid.json` | Wszystkie komponenty i akcje MVP; pusty placement = ukryty slot. |
| `broken_section.json` | Uszkodzona sekcja / zły kafelek – reszta placementu i karuzeli zostaje. |
| `unknown.json` | Nieznany typ komponentu, nieznana akcja (CTA znika), nieznany enum (wartość domyślna), nieznane pole. |
| `future_schema.json` | `schemaVersion` wyższe niż obsługiwane – odpowiedź niekompatybilna, sloty się zwijają. |

Negatywne fixture'y celowo **nie przechodzą** walidacji schematem – CI backendu nie wypuściłby ich, ale klient musi przetrwać, gdyby jednak przyszły (np. z cache CDN albo ręcznej zmiany w configu).

### Limity klienta

| Parametr | Limit | Po przekroczeniu |
|---|---|---|
| Rozmiar odpowiedzi | 512 KB | odrzucenie, collapse |
| Sekcje w placemencie | 50 | obcięcie + log |
| Elementy w kolekcji | 30 | obcięcie + log |
| Timeout | 3 s | collapse, bez retry |

## 3. Kill switch – procedura dla on-calla

Kill switch to część `sdui` w odpowiedzi `GET /v1/config` (ten sam endpoint co konfiguracja czatu, **nie** BFF SDUI):

```json
"sdui": {
  "enabled": true,
  "disabled_placements": ["home_top_banner"]
}
```

| Sytuacja | Co ustawić | Efekt w aplikacji |
|---|---|---|
| Zła treść w jednym slocie (np. błędna kampania) | `disabled_placements: ["home_top_banner"]` | Slot zwija się (0 dp), reszta działa. |
| BFF SDUI leży / zwraca śmieci / crashuje klienta | `enabled: false` | Wszystkie sloty zwinięte, **żadnych requestów** do BFF. |
| Powrót | `enabled: true`, pusta lista | Sloty ładują się same – bez restartu. |

- Aplikacja pobiera config przy każdym powrocie na pierwszy plan; zmiana działa najpóźniej przy następnym otwarciu aplikacji.
- Ostatnia wartość jest zapisana na urządzeniu – wyłączenie przetrwa restart i brak sieci.
- Odpowiedź configu **bez** części `sdui` niczego nie wyłącza; nieudany request configu niczego nie zmienia.
- Samo „wyłączenie treści” (bez awarii klienta) robi BFF: pusta lista `[]` dla placementu.

## 4. Monitoring

Silnik SDUI raportuje przez **anonimowy tier analityki** (bez zgody, same liczniki – `AnonymousMetricsProvider`) i logcat (tag `Sdui`). W projekcie nie ma crash reportera; gdy dojdzie, non-fatale idą tam, gdzie dziś `log`.

| Zdarzenie | Parametry | Kiedy |
|---|---|---|
| `sdui_ttfc` | `duration_ms`, `from_cache`, `app_version` | pierwsza treść ekranu hostującego |
| `sdui_health` | `kind`, `detail`, `placement_id`, `app_version` | problem; treść (parse / mapper) raz na proces, sieć i akcje za każdym razem, błędy obrazków próbkowane 10% |

`kind`: `fetch_timeout`, `fetch_network`, `fetch_unauthorized`, `fetch_http`, `response_too_large`, `parse_*`, `unknown_component`, `unknown_action`, `truncated`, `dropped_section`, `dropped_item`, `dropped_image`, `dead_cta`, `action_link_unsupported`, `action_link_blocked`, `action_external_failed`, `image_error`.

### Zapytania na dashboard (per `app_version`, okno 24 h)

| Metryka | Definicja | Alert |
|---|---|---|
| Odsetek nieudanych ładowań | `count(sdui_health, kind ~ fetch_* \| response_too_large \| parse_malformed_response \| parse_incompatible_schema) / (count(sdui_ttfc) + ta sama liczba)` | > 5% przez 30 min |
| Błędy parsowania | `count(sdui_health, kind ~ parse_*)` | skok × 3 względem dnia poprzedniego |
| Nieznane typy | `count(sdui_health, kind = unknown_component) group by detail` | nowy `detail` na najnowszej wersji aplikacji |
| Cache hit ratio | `count(sdui_ttfc, from_cache = true) / count(sdui_ttfc)` | – |
| TTFC | `p50 / p90(sdui_ttfc.duration_ms, from_cache = false)` | p90 > 2500 ms |

## 5. Slot SDUI w ekranie feature'a

Przykład: Home (`feature/home/impl`) – `home_top_banner` nad listą, `home_bottom_info` pod nią.

1. `build.gradle.kts` – jedyna nowa zależność: `implementation(projects.core.sdui.api)`.
2. ViewModel – wszystkie sloty ekranu z góry (jeden request):
   ```kotlin
   val sduiPlacements = sduiPlacementsFactory.create(viewModelScope, listOf("home_top_banner", "home_bottom_info"))
   ```
   Przy pull-to-refresh ekranu: `sduiPlacements.refresh()`.
3. Ekran – `sduiSlotItems(sduiState, placementId)` w `LazyColumn` albo `SduiSlot(sduiState, placementId)` w `Column`. W `@Preview`: `SduiPlacementsState.Empty`.

Ekran nie zna komponentów ani akcji; bloki nawigują przez `LocalNavigator` aplikacji. Nowy placement trzeba uzgodnić z BFF (id to kontrakt).

### Podgląd lokalnie

- **Skeleton Debug → Mock API** – `GET /v1/sdui/placements` odpowiada `mocks/get/v1/sdui/placements.json` (kopia `valid.json`); `placements.500.json` / `.401.json` = zwinięte sloty.
- **Skeleton Debug → SDUI preview** – wszystkie złote fixture'y z listą odrzuconych elementów.
