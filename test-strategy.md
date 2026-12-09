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
