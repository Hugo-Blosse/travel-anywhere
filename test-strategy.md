# Strategia testowania aplikacji webowej (UI)





Zastosowano trzy poziomy testów:

| Poziom | Co jest testowane | Co jest prawdziwe | Co jest zamockowane | Narzędzia |
|---|---|---|---|---|
| Jednostkowe | Pojedyncze komponenty React | Kod komponentu | Callbacki (`vi.fn()`), brak sieci | Vitest, React Testing Library, user-event |
| Integracyjne | UI w prawdziwej przeglądarce wraz z logiką komponentów i warstwą HTTP | Frontend, przeglądarka | Odpowiedzi backendu (`page.route`) | Playwright (Java), TestNG |
| Systemowe | Cała aplikacja od UI do backendu | Frontend i backend | Tylko dane opisu hotelu (zewnętrzne API) | Playwright (Java), TestNG |

## 3. Testy jednostkowe (Vitest + React Testing Library)

### 3.1 `HotelReservationForm.test.tsx`

| Test | Typ przypadku | Opis |
|---|---|---|
| Wysyła formularz, gdy wszystkie pola są poprawne | Ścieżka pozytywna | Wypełnia wszystkie pola i sprawdza, że `onSubmit` wywołano raz z poprawnymi danymi . |
| Pokazuje błędy walidacji dla wartości granicznych | Brzegowy / negatywny | 41 znaków w imieniu (limit 40), 11 gości (limit 10), data urodzenia w przyszłości, niepoprawny e-mail. `onSubmit` nie może zostać wywołany. |
| Błąd, gdy data końca jest przed datą początku | Brzegowy / negatywny | Reguła zależna od dwóch pól, blokuje wysyłkę. |

### 3.2 `ResultList.test.tsx`

| Test | Typ przypadku | Opis |
|---|---|---|
| Renderuje tylko markery z wybranych kategorii | Filtrowanie | Przy filtrze `CAR` widoczna jest wypożyczalnia, a hotel nie. |
| Pusty stan przy braku markerów | Brzegowy | Pusta tablica wyświetla komunikat „No results found...". |
| Zero lokalizacji, gdy wszystkie filtry są wyłączone | Brzegowy | Pusta lista kategorii: brak kart i brak komunikatu o braku wyników. |

### 3.3 `Location.test.tsx`

| Test | Typ przypadku | Opis |
|---|---|---|
| Renderuje szczegóły hotelu, link „Order" i wywołuje `setSelected` | Ścieżka pozytywna | Sprawdza dystans, adres, kategorię, `href="/form/H1"`, klasę `selected` i kliknięcie. |
| Pomija opcjonalne pola `Distance` i `Street` | Brzegowy | Brak pól nie psuje renderowania ani nie wyświetla pustych etykiet. |

## 4. Testy integracyjne (Playwright + TestNG, backend zamockowany)

Backend jest podmieniany przez `page.route(...)`, więc testy są deterministyczne i nie zależą od środowiska. Dane testowe i pomocnicze metody znajdują się w `UiMockData`.

| Test | Scenariusz | Weryfikacja |
|---|---|---|
| `shouldDisplayAllCategoriesAndOrderButtonOnlyForHotelsWhenGeoSearchSucceeds` | Sukces: backend zwraca po jednym wyniku na kategorię | UI wysyła dokładnie 4 zapytania (HOTEL, AIR, RAIL, CAR). Przycisk „Order" jest tylko przy hotelu. Kliknięcie przenosi na `/form/H1`. |
| `shouldDisplayNoLocationsAndNoErrorWhenGeoSearchReturnsEmptyList` | Brzegowy: poprawna odpowiedź 200 z pustą listą | UI odpytuje wszystkie kategorie, nie pokazuje lokalizacji ani błędu, tylko komunikat o braku wyników. |
| `shouldDisplayErrorAlertAndNoLocationsWhenGeoSearchFailsWithUnauthorized` | Negatywny: HTTP 401 | Widoczny alert „Failed to fetch locations. You may not be logged in." i brak lokalizacji. |
| `shouldDisplayErrorAlertAndSendFormDataWhenBookingCreationFails` | Negatywny: HTTP 500 przy tworzeniu rezerwacji | Wyświetla się alert błędu, użytkownik zostaje na `/form/H1`, wysłano dokładnie jedno żądanie POST, a jego JSON zawiera wszystkie wpisane dane (imię, nazwisko, e-mail, data urodzenia, liczba gości, daty). |

## 5. Testy systemowe (Playwright + TestNG, prawdziwy backend)

| Test | Scenariusz | Weryfikacja |
|---|---|---|
| `shouldShowErrorAlertOnInvalidCredentialsLogin` | Negatywny: błędne dane logowania | Alert „Error! log in failed!" i brak przekierowania z `/login`. |
| `shouldLoginWithAtkAndSignOutSuccessfully` | Pozytywny: logowanie tokenem ATK i wylogowanie | Po zalogowaniu widoczny „Sign out", po wylogowaniu powrót na `/login` i widoczny „Login". |
| `shouldCreateBookingAndDisplayItOnBookingsPageE2E` | Pozytywny E2E: logowanie, rezerwacja, lista rezerwacji | Po wysłaniu formularza przekierowanie na `/bookings.  |
| `shouldPreventBookingWhenUserIsNotLoggedIn` | Negatywny: rezerwacja bez logowania | Żądanie POST `/booking` zwraca HTTP 401, a użytkownik nadal jest niezalogowany. |

# Strategia testowania — część backendowa (`travel-anywhere`)

## 1. Podział odpowiedzialności pomiędzy repozytoria i typy testów

| Typ testu | Repozytorium | Narzędzia | Co jest testowane i dlaczego |
|---|---|---|---|
| **Testy jednostkowe (Unit tests)** | `travel-anywhere-be` (`src/test/java`) | JUnit 5 (`spring-boot-starter-test`) | Pojedyncze klasy walidatorów w izolacji (bez uruchamiania Springa i serwera HTTP): `FutureDateValidator`, `EndDateAfterStartDateValidator`, `BookingValidator`. Wymagają bezpośredniego dostępu do klas domenowych, dlatego muszą znajdować się w repozytorium `travel-anywhere-be`. |
| **Testy integracyjne (Integration tests)** | `travel-anywhere-be-qa` (`src/test/java/.../scenarios`) | TestNG + REST Assured | Pojedyncze żądania HTTP (`POST /booking`, `GET /booking`) weryfikujące integrację kontrolera `BookingController`, deserializacji JSON, adnotacji Bean Validation (`@Valid` na `CreateBookingRequest`) oraz reguł `BookingValidator` (ścieżki pozytywne i przypadki brzegowe). |
| **Testy systemowe (System tests)** | `travel-anywhere-be-qa` (`src/test/java/.../scenarios`) | TestNG + REST Assured | Wieloetapowe scenariusze biznesowe ze stanem na działającym serwerze (`http://localhost:8080/booking`): `POST` a następnie `GET` (weryfikacja utrwalenia danych) lub sekwencje kolejnych żądań `POST` sprawdzające wykrywanie konfliktów terminów. |

---

## 2. Dobór przypadków testowych i testy celowo czerwone
* **Dobór przypadków:** zastosowano elementy analizy wartości brzegowych (BVA) oraz podział na klasy równoważności na różnych poziomach testów:
  * **poziom jednostkowy:** granice dat (`startDate == today`, `startDate < today`, `startDate > today` oraz `endDate == startDate`, `endDate < startDate`, `endDate > startDate`),
  * **poziom integracyjny (HTTP):** klasa niepoprawna dla dat (`startDate < today`, `endDate < startDate`, przyszła `birthDate`) oraz pierwsza wartość spoza zakresu dla liczby gości (`11` przy maksimum `10`),
  * **poziom systemowy (HTTP):** klasy równoważności dla konfliktów rezerwacji (nakładające się daty tego samego użytkownika vs terminy rozłączne vs różni użytkownicy w tym samym terminie).
* **Testy celowo czerwone:** część testów kończy się niepowodzeniem celowo, ponieważ weryfikuje wymagania niespełnione przez aktualną implementację backendu i stanowi dowód dla defektów opisanych w `errors.txt`:
  * `BookingValidatorUnitTests.bookingValidatorThrowsConflictForCaseInsensitiveEmail` (`BUG-BE-02`),
  * `BookingApiTests.testCreateBookingWithFutureBirthDateShouldBeRejected` (`BUG-BE-01`).

---

## 3. Zaimplementowane przypadki testowe

### A. Testy jednostkowe — `travel-anywhere-be`
Plik: `travel-anywhere-be/src/test/java/com/sabre/travelanywherebe/validators/BookingValidatorUnitTests.java` (4 testy)
1. `futureDateValidatorAcceptsOnlyStrictlyFutureDates` — akceptacja daty przyszłej, odrzucenie daty dzisiejszej, przeszłej oraz błędnego formatu.
2. `endDateAfterStartDateValidatorRequiresEndDateStrictlyAfterStartDate` — wymaganie `endDate > startDate` (odrzucenie `endDate == startDate` i `endDate < startDate`).
3. `bookingValidatorThrowsConflictWhenDatesOverlapForSameEmail` — weryfikacja wyjątku `409 CONFLICT` dla nakładających się terminów tego samego e-maila.
4. `bookingValidatorThrowsConflictForCaseInsensitiveEmail` — weryfikacja wyjątku `409 CONFLICT` dla tego samego adresu e-mail z inną wielkością liter (`BUG-BE-02`).

### B. Testy integracyjne — `travel-anywhere-be-qa`
Plik: `travel-anywhere-be-qa/src/test/java/com/sabre/travelanywherebe/scenarios/BookingApiTests.java` (2 testy bazowe + 4 nowe testy)
* **Testy bazowe (oryginalne):**
  * `testCreateBookingHappyPath` — poprawne utworzenie rezerwacji (`200 OK`).
  * `testGetBookings` — pobranie listy rezerwacji (`200 OK`).
* **Nowe testy integracyjne (w tym przypadki brzegowe):**
  1. `testCreateBookingWithPastStartDateReturnsBadRequest` — odrzucenie daty rozpoczęcia w przeszłości (`400 Bad Request`).
  2. `testCreateBookingWithFutureBirthDateShouldBeRejected` — przypadek brzegowy/defekt: data urodzenia w przyszłości powinna zostać odrzucona (`400 Bad Request`, `BUG-BE-01`).
  3. `testCreateBookingWithEndDateBeforeStartDateReturnsBadRequest` — odrzucenie `endDate < startDate` (`400 Bad Request`).
  4. `testCreateBookingWithExcessiveGuestsReturnsBadRequest` — przekroczenie limitu gości (`numberOfGuests = 11` > max `10`, `400 Bad Request`).

### C. Testy systemowe — `travel-anywhere-be-qa`
Plik: `travel-anywhere-be-qa/src/test/java/com/sabre/travelanywherebe/scenarios/BookingSystemTests.java` (4 testy)
1. `testCreateBookingAndVerifyPersistedInGetBookings` — utworzenie rezerwacji (`POST /booking`) i weryfikacja wszystkich zapisanych pól w `GET /booking`.
2. `testOverlappingBookingSameEmailReturnsConflict` — próba utworzenia nakładającej się rezerwacji dla tego samego adresu e-mail zwraca `409 Conflict`.
3. `testDifferentEmailsSameDatesBothSucceed` — dwóch różnych użytkowników rezerwuje ten sam hotel w tym samym terminie (`200 OK` dla obu + weryfikacja obecności w `GET /booking`).
4. `testNonOverlappingBookingsSameEmailBothSucceed` — utworzenie dwóch rezerwacji dla tego samego adresu e-mail w rozłącznych terminach (`200 OK` dla obu + weryfikacja liczby rekordów w `GET /booking`).

---

## 4. Uruchamianie testów
* **Testy jednostkowe (`travel-anywhere-be`):** `mvn test` w katalogu `travel-anywhere-be` (nie wymaga uruchomionego serwera).
* **Testy integracyjne i systemowe (`travel-anywhere-be-qa`):** wymaga uruchomionej aplikacji `TravelAnywhereBeApplication` na porcie `8080`, a następnie wykonania `mvn test` w katalogu `travel-anywhere-be-qa`.
* Wszystkie testy API generują unikalne adresy e-mail (`UUID`) oraz dynamiczne daty względem `LocalDate.now()`, dzięki czemu są powtarzalne między uruchomieniami.
