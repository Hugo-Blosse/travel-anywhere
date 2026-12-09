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

