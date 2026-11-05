# Potrebne frontend promjene za backend funkcionalnosti

Ovaj dokument je zajedničko mjesto za frontend rad koji proizlazi iz backend izmjena na `chore/backend-fixes`. Sve navedene backend feature grane spojene su na tu granu; frontend kod nije mijenjan.

## Autentifikacija i ovlasti

- U `frontend/src/services/api.ts` dodati Axios request interceptor koji prije poziva pribavlja svjež token putem `getAccessToken()` iz `frontend/src/auth/keycloakClient.ts` i šalje `Authorization: Bearer <token>`.
- Obraditi `401` (istekla/nevaljana sesija: osvježiti token ili ponovo prijaviti korisnika) i `403` (prikazati nedostatak ovlasti). Ne prikazivati admin akcije korisniku bez uloge `admin`.
- U Keycloaku osigurati da token za frontend sadrži audience konfiguriran kao `KEYCLOAK_AUDIENCE` na backendu te ulogu `admin` ili `agent` u `realm_access.roles` ili u `resource_access[KEYCLOAK_AUDIENCE].roles`.
- Ako ElevenLabs alat izravno poziva `POST /api/calls`, treba mu Keycloak service-account token s ulogom `agent`/`admin` i audienceom API-ja, ili zaseban dogovoreni strojni način autentifikacije. Ovo je integracijski zadatak izvan React frontenda.

## Pozivi

- U prikazu poziva prikazati `FAILED` i `MISSED` kao završna stanja. Ako administratori ili agenti ručno označavaju ishod, dodati akciju za `PATCH /api/calls/{id}/status` s `status` (`FAILED` ili `MISSED`), `endedAt`, opcionalnim `durationSeconds`, `summary`, `outcome`. Za konflikt `409` osvježiti podatke.
- ElevenLabs webhook ne zahtijeva promjenu React frontenda; tajnu `ELEVENLABS_WEBHOOK_SECRET` konfigurirati u backend deployu.

## Liječnici

- Na stranici liječnika dodati aktivaciju/deaktivaciju preko `PATCH /api/doctors/{id}/active` s tijelom `{ "active": true|false }`. Nakon promjene osvježiti popis i statističke kartice; neaktivnog liječnika onemogućiti za novo naručivanje. Ako deaktivacija vrati `400` zbog budućih narudžbi, prikazati poruku i ponuditi rješavanje tih narudžbi prije ponovnog pokušaja.

## Naručivanje

- U kalendaru za administratorsku ulogu dodati akciju za promjenu termina postojeće narudžbe: `PATCH /api/appointments/{id}/reschedule` s `doctorId`, `startsAt` i opcionalnim `durationMinutes`. Za `400` prikazati razlog (nedostupnost/neaktivan liječnik/završena narudžba), za `409` osvježiti slobodne termine i narudžbe.
- Dodati administratorsku formu za izmjenu imena, telefona, e-pošte i razloga preko `PUT /api/appointments/{id}/details`. Poslati sva četiri ključa `patientName`, `patientPhone`, `patientEmail`, `reason`; `null` ili prazan tekst briše vrijednost. Novi `patientEmail` na potvrđenoj narudžbi prima potvrdu termina. Nakon uspjeha osvježiti narudžbu i kalendar; obraditi `400` i `404`.
- Pri stvaranju narudžbe slati samo početni `status` `PENDING` ili `CONFIRMED`. Admin može izostaviti `source` (backend postavlja `ADMIN`) ili navesti `ADMIN`/`API`; agent može izostaviti `source` (backend postavlja `AI_CALL`) ili navesti `AI_CALL`. Ostale kombinacije vraćaju `400`.

## Grupe pravila rasporeda

- Dodati preimenovanje grupe preko `PUT /api/doctors/{doctorId}/schedule-rule-groups/{groupId}` s `{ "name": "..." }` te brisanje preko `DELETE` na istoj putanji. Pri brisanju objasniti da pridružena pravila ostaju aktivna i postaju negrupirana; zatim osvježiti grupe i pravila.

## Potvrde i podsjetnici

- Korisnik je odabrao SMTP e-poštu. U formu stvaranja narudžbe dodati opcionalni `patientEmail` i prikazati ga u detaljima. Backend šalje potvrdu, otkazivanje i promjenu termina kada postoji adresa i kada je `EMAIL_ENABLED=true` uz valjan `EMAIL_FROM` i SMTP konfiguraciju.
- U administratorskim detaljima narudžbe dohvatiti `GET /api/appointments/{id}/email-notifications` i prikazati povijest poruka: `type` (`CONFIRMED`, `CANCELLED`, `RESCHEDULED`, `REMINDER`), `recipientEmail`, `status` (`PENDING`, `PROCESSING`, `RETRY`, `SENT`, `FAILED`, `CANCELLED`), `attemptCount`, `nextAttemptAt`, `sentAt` i `lastError`. `CANCELLED` znači da je zakazani podsjetnik zastario nakon promjene ili otkazivanja termina. Endpoint traži ulogu `admin`; ne prikazivati ga agentu. Ponovno dohvatiti podatke nakon promjene narudžbe i po potrebi dok je dostava u tijeku. Za `FAILED` ponuditi obavijest administratoru da provjeri SMTP postavke; ručni retry endpoint zasad ne postoji.
- Podsjetnik se zakazuje za potvrđen termin s adresom pacijenta kada termin uđe u iduća 24 sata. U sučelju prikazati vrijeme termina i status podsjetnika bez obećanja točne minute slanja; backend red se obrađuje periodično.
