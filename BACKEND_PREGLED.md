# Pregled backenda — 5. 11. 2026.

> Ovaj pregled bilježi početno stanje prije rada na grani `chore/backend-fixes`. Dolje navedeni nalazi ostaju kao povijesni zapis. Završno stanje i preostali koraci navedeni su u odjeljku „Stanje nakon popravaka”.

## Stanje nakon popravaka

Na `chore/backend-fixes` implementirani su JWT zaštita i provjera uloga, provjera ElevenLabs potpisa i idempotentni webhook, statusi neuspjelih/propuštenih poziva, aktivacija liječnika uz zaštitu budućih narudžbi, promjena termina i podataka narudžbe, upravljanje grupama pravila, zaštita postojećih narudžbi pri regeneraciji rasporeda te ograničenje izvora i početnog statusa narudžbe. Idempotentno stvaranje narudžbe zadržava izvorni odgovor i nakon naknadnih izmjena narudžbe. Dodana je SMTP e-pošta za potvrdu, otkazivanje, promjenu termina i podsjetnik prije termina. Trajni red sprema poruke u transakciji, ponavlja neuspjelo slanje i izlaže status administratoru. Naknadni pregled ispravio je zastarjele obavijesti, utrku isteka outbox leasea, noćne termine, regeneraciju dostupnosti preko granice datuma, DST raspon dana i izolaciju greške po liječniku u zakazanom poslu. Na spojenoj grani prolazi 71 backend test bez grešaka, uključujući PostgreSQL Testcontainers i stvarno potpisane JWT tokene; Flyway je primijenio migracije do V16 u testnom kontejneru. Backend testovi pokreću se na PR-u preko GitHub Actions.

Preostaje konfigurirati Keycloak issuer/audience, ElevenLabs webhook tajnu i SMTP u stvarnom okruženju. Podsjetnik se zakazuje kada potvrđen termin s adresom pacijenta uđe u iduća 24 sata; slanje je periodično. SMTP ne jamči točno jednu isporuku: pad procesa nakon što poslužitelj prihvati poruku, a prije oznake `SENT`, može proizvesti duplikat. Nakon osam neuspjelih pokušaja poruka ostaje `FAILED` bez ručnog retry endpointa. `CallStatus.CREATED` ostaje rezervirana vrijednost bez zasebnog tijeka stvaranja poziva. Promjene React aplikacije popisane su u [FRONTEND_POTREBNE_PROMJENE.md](FRONTEND_POTREBNE_PROMJENE.md); frontend kod nije mijenjan.

Za kasnije mjerenje ostaje učinkovitost upita dostupnih liječnika na velikom broju liječnika i termina: trenutačna implementacija generira sve slotove u traženom rasponu prije ograničavanja rezultata. Nije uvedena nova biblioteka za ElevenLabs HMAC ili e-mail outbox jer postojeća Java/Spring rješenja već pokrivaju potrebna pravila. Promjena formata API grešaka na Spring `ProblemDetail` zahtijevala bi usklađivanje s frontendom i nije dio ove grane.

Aktualna lokalna provjera: iz `backend/` pokrenuti `./mvnw test` uz dostupan Docker. Testcontainers sam pokreće privremeni PostgreSQL; `DB_URL`, `DB_USERNAME` i `DB_PASSWORD` nisu potrebni za testove.

## Pokretanje i provjera

Backend je pokrenut lokalno na `http://127.0.0.1:18080` s privremenom PostgreSQL 18 bazom na portu `55432`. Flyway je uspješno primijenio svih 11 migracija. `./mvnw -o -q test` prolazi uz dostupnu bazu (jedini test je podizanje Spring konteksta). Provjereni odgovori: `/api/health` → 200/UP, `/api/specializations/count` → 200/5, `/api/doctors/count` → 200/0, `/api/calls/count` → 200/0 i `/v3/api-docs` → 200. Testni neautentificirani `POST /api/calls` → 201; podaci su upisani isključivo u privremenu bazu.

U projektu nisu pronađeni detaljni funkcionalni zahtjevi pa su stavke niže potvrđene praznine u postojećim tokovima, a ne tvrdnja da je svaka planirana za proizvod.

## Neimplementirano ili nedovršeno

| Prioritet | Funkcionalnost | Nalaz i dokaz |
| --- | --- | --- |
| Kritično | Zaštita backend API-ja | Backend nema Spring Security ni JWT/resource-server konfiguraciju u `backend/pom.xml` i `backend/src/main/java`. Svi kontroleri su dostupni bez identiteta ili uloga. Testni neautentificirani upis poziva vratio je 201. Frontend ima Keycloak prijavu (`frontend/src/auth/keycloakClient.ts`), ali `frontend/src/services/api.ts` ne šalje token. |
| Visoko | Provjera autentičnosti ElevenLabs webhooka | `POST /api/calls/messages` prima JSON i traži postojeći `conversationId`, bez provjere potpisa ili tajne (`CallController.java:43–49`, `CallMessageService.java:48–59`). Poznavanje ID-ja razgovora dovoljno je za pokušaj završavanja poziva. |
| Srednje | Neuspjeli i propušteni pozivi | `CallStatus` sadrži `CREATED`, `FAILED` i `MISSED`, ali `Call` se stvara kao `IN_PROGRESS` i ima samo prijelaz u `COMPLETED` (`Call.java:58–79`). Nema endpointa ili servisa za bilježenje neuspjelog ili propuštenog poziva. |
| Srednje | Aktivacija i deaktivacija liječnika | Model ima `isActive`, no konstruktor ga uvijek postavlja na `true`, a metoda `update` ga ne mijenja (`Doctor.java:63–98`). `DoctorController` nudi CRUD bez operacije promjene aktivnosti; kartica „Inactive Doctors” na frontendu zato nema upravljački tok. |
| Srednje | Promjena termina narudžbe | `AppointmentController` podržava stvaranje, dohvat, popis i promjenu statusa, uključujući otkazivanje (`AppointmentController.java:28–54`). Nema izmjene vremena, trajanja, liječnika ili podataka pacijenta, pa promjena termina zahtijeva otkazivanje i novu narudžbu. |
| Nisko | Uređivanje i brisanje grupa pravila rasporeda | `SchedulingController` za grupe pravila nudi samo `GET` i `POST` (`SchedulingController.java:28–42`); za pojedinačna pravila postoje `PUT` i `DELETE`. |
| Nisko | Obavijesti pacijentima | U backendu nema slanja potvrde, podsjetnika ili obavijesti o otkazivanju narudžbe. Postoje samo podaci o telefonu/e-pošti i CRUD/status narudžbi. Ovo treba potvrditi kao proizvodni zahtjev. |

## Dodatni rizici za dovršetak

- Testovi ne pokrivaju API, pravila rasporeda, preklapanja termina ni webhook. Jedini test je `BackendApplicationTests.contextLoads` (`backend/src/test/java/com/terminko/backend/BackendApplicationTests.java`). Bez baze pada već pri podizanju konteksta, zato za lokalni test treba pripremiti PostgreSQL ili testnu bazu.
- `AppointmentCreateRequest` dopušta klijentu proizvoljan `source` i početni `status`, uključujući `COMPLETED` ili `CANCELLED` (`AppointmentCreateRequest.java:11–22`, `AppointmentService.java:120–135`). Nakon uvođenja autentifikacije te vrijednosti treba ograničiti po ulozi/toku.
- Promjena rasporeda regenerira dostupnost (`ScheduleRuleService.java:86–87`, `ScheduleOverrideService.java:59–60`), ali u tim tokovima nema provjere postojećih potvrđenih narudžbi. Moguće je zatvoriti vrijeme s već rezerviranim terminom; potrebno je definirati treba li blokirati promjenu ili upozoriti/obraditi postojeće narudžbe.

## Već implementirano

Postoje CRUD specijalizacija i liječnika; pohrana poziva i transkripta; statistika poziva; ponavljajuća pravila rasporeda, iznimke i generiranje dostupnosti; pretraga slobodnih termina; stvaranje narudžbi s provjerom preklapanja i idempotencijskim ključem; promjena statusa narudžbe. Migracije i osnovno podizanje aplikacije prolaze.
