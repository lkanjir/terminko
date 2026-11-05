# Potrebne frontend promjene za backend funkcionalnosti

Ovaj dokument je zajedničko mjesto za frontend rad koji proizlazi iz backend izmjena na `chore/backend-fixes`. Frontend kod nije mijenjan u tom radu. API ugovore provjeriti nakon završnog spajanja svih feature grana.

## Autentifikacija i ovlasti

- U `frontend/src/services/api.ts` dodati Axios request interceptor koji prije poziva pribavlja svjež token putem `getAccessToken()` iz `frontend/src/auth/keycloakClient.ts` i šalje `Authorization: Bearer <token>`.
- Obraditi `401` (istekla/nevaljana sesija: osvježiti token ili ponovo prijaviti korisnika) i `403` (prikazati nedostatak ovlasti). Ne prikazivati admin akcije korisniku bez uloge `admin`.
- U Keycloaku osigurati da token za frontend sadrži audience konfiguriran kao `KEYCLOAK_AUDIENCE` na backendu te ulogu `admin` ili `agent` u `realm_access.roles` ili u `resource_access[KEYCLOAK_AUDIENCE].roles`.
- Ako ElevenLabs alat izravno poziva `POST /api/calls`, treba mu Keycloak service-account token s ulogom `agent`/`admin` i audienceom API-ja, ili zaseban dogovoreni strojni način autentifikacije. Ovo je integracijski zadatak izvan React frontenda.

## Pozivi

- U prikazu poziva prikazati `FAILED` i `MISSED` kao završna stanja. Ako administratori ručno označavaju ishod, dodati akciju za `PATCH /api/calls/{id}/status` s `status` (`FAILED` ili `MISSED`), `endedAt`, opcionalnim `durationSeconds`, `summary`, `outcome`. Za konflikt `409` osvježiti podatke.
- ElevenLabs webhook ne zahtijeva promjenu React frontenda; tajnu `ELEVENLABS_WEBHOOK_SECRET` konfigurirati u backend deployu.

## Liječnici

- Na stranici liječnika dodati aktivaciju/deaktivaciju preko `PATCH /api/doctors/{id}/active` s tijelom `{ "active": true|false }`. Nakon promjene osvježiti popis i statističke kartice; neaktivnog liječnika onemogućiti za novo naručivanje.

## Naručivanje

- U kalendaru dodati akciju za promjenu termina postojeće narudžbe: `PATCH /api/appointments/{id}/reschedule` s `doctorId`, `startsAt` i opcionalnim `durationMinutes`. Za `400` prikazati razlog (nedostupnost/neaktivan liječnik/završena narudžba), za `409` osvježiti slobodne termine i narudžbe.
- Ako se doda uređivanje podataka pacijenta, povezati zasebni endpoint nakon dovršetka te feature grane.

## Grupe pravila rasporeda

- Nakon dovršetka backend endpointa dodati preimenovanje i brisanje grupe u uređivaču kalendara. Pri brisanju jasno prikazati što se događa s pravilima u toj grupi.

## Potvrde i podsjetnici

- Ako se uključi slanje obavijesti pacijentima, u UI-ju prikazati status isporuke i greške samo ako ih backend izloži; trenutni API ih ne izlaže. Točan kanal (SMS/e-pošta) i predloške potrebno je dogovoriti prije frontend implementacije.
