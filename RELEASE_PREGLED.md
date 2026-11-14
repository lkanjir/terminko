# Release hardening — 14. 11. 2026.

Polazište: `main` / `8b74ee0` (backend PR #20 i frontend PR #21).
Radna grana: `feat/release-hardening`.

## Riješeno

- Spring Boot 4.0.6 podignut je na stabilni 4.1.2, a Springdoc na 3.1.1. Spring Boot BOM upravlja pratećim Spring, Tomcat, Jackson, PostgreSQL i ostalim verzijama.
- SMTP zahtijeva STARTTLS i provjerava identitet poslužitelja. Test s lokalnim SMTP poslužiteljem bez STARTTLS-a potvrđuje odbijanje veze prije slanja AUTH ili MAIL naredbi, čak i kada je STARTTLS enable postavka isključena.
- Nadograđene su frontend ovisnosti i lockfile. Vite/Vitest i pripadajući build alati pripadaju devDependencies. Scoped minimatch override uklanja ranjivu tranzitivnu verziju koju trenutačni TypeScript ESLint još koristi.
- Dohvaćaju se sve stranice liječnika i specijalizacija, uključujući zapise za izbornike u kalendaru. Povijest poziva koristi serversku paginaciju s ukupnim brojem zapisa; ne učitava cijelu povijest u memoriju.
- Stvaranje termina odbija nepostojeće lokalno vrijeme tijekom proljetne promjene sata. Kod jesenskog dvostrukog vremena korisnik bira UTC offset, a odabir u kalendaru čuva točnu vremensku pojavu.
- Stvaranje i promjena termina usklađeni su s backend pravilom početka svakih 15 minuta; trajanje ostaje u koracima od 5 minuta.
- Odbijene izmjene pravila, overridea, liječnika i specijalizacija prikazuju backend poruku i zadržavaju unesene podatke. Pogreške učitavanja kalendara jasno upozoravaju na nepotpun prikaz.
- Ako inicijalizacija Keycloaka ne uspije, prikazuju se poruka i ponovni pokušaj bez otvaranja zaštićenog sadržaja.
- Dodan je frontend CI: Node 24, npm ci, testovi, lint, build i npm audit.

## Potvrđena provjera

- Backend: 72 testa, 0 failures, 0 errors, 0 skipped, uključujući PostgreSQL Testcontainers, potpisane JWT-ove i novi SMTP transport test.
- Frontend: 41 test, svi prolaze, uključujući više API stranica, serversku paginaciju tablice, DST, greške formi, odbijenu promjenu rasporeda i neuspjelo pokretanje prijave.
- Čista npm ci instalacija, lint i produkcijski frontend build prolaze.
- Produkcijski Spring Boot JAR uspješno je zapakiran.
- npm audit: 0 ranjivosti nakon nadogradnje i scoped overridea.
- OSV: 129 backend runtime koordinata, 0 podudaranja s poznatim ranjivostima u trenutku provjere.

## Tajne i deploy

Korisnik je potvrdio da su povijesno commitane vjerodajnice rotirane. Git povijest nije prepisivana. U ranijem pregledu aktualnih praćenih datoteka nije pronađena potvrđena tajna; Keycloak JDBC URL bio je lažno pozitivan nalaz skenera.

SMTP ostaje isključen dok se u deployu ne postave EMAIL_ENABLED=true, valjan EMAIL_FROM i SMTP vjerodajnice. Za Resend SMTP koristi se smtp.resend.com:587 uz korisnika resend i API ključ kao lozinku. API ključ se postavlja u Dokploy backend okruženje.

Interni HTTP iza Traefik HTTPS terminacije odgovara dogovorenoj topologiji. Stvarni Keycloak, Dokploy i Resend deploy nisu dostupni ovom testnom okruženju: prije produkcije još treba provesti prijavu admin/agent korisnika, stvaranje/promjenu/otkazivanje termina i provjeru stvarne e-pošte. Testovi ne jamče dostavu u inbox. SMTP outbox i dalje ima semantiku barem jedne isporuke pri padu procesa nakon prihvaćanja poruke.

Build prijavljuje velik zajednički JS bundle; to je preostala optimizacija učitavanja, nije greška builda.

## Izvori za odabir verzija i sigurnosne postavke

- [Spring Boot 4.1.2 stable release](https://spring.io/blog/2026/10/23/spring-boot-4-1-2-available-now/)
- [Spring SMTP hostname verification advisory](https://spring.io/security/cve-2026-40992/)
- [Angus Mail SMTP properties](https://eclipse-ee4j.github.io/angus-mail/docs/api/org.eclipse.angus.mail/org/eclipse/angus/mail/smtp/package-summary.html)
