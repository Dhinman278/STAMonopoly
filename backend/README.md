# STAMonopoly Backend

The backend uses Java 25, Maven, and Spring Boot. Game-domain types and setup
logic are kept independent of Spring; no HTTP endpoints or persistence are
configured in this foundation.

From the repository root:

```powershell
mvn -f backend/pom.xml clean verify
mvn -f backend/pom.xml spring-boot:run
```

The initial game setup behavior is limited to the documented 2–6 player range,
$1,500 starting balance, and GO starting position. It does not yet model player-piece
selection or the dice-based turn-order assignment required before a playable game begins.
