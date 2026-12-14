# STAMonopoly Backend

The backend uses Java 25, Maven, and Spring Boot. Game-domain types and setup
logic are kept independent of Spring; no HTTP endpoints or persistence are
configured in this foundation.

From the repository root:

```powershell
mvn -f backend/pom.xml clean verify
mvn -f backend/pom.xml spring-boot:run
```

Game setup accepts 2–6 named players, each with a unique configured piece identifier.
It assigns unique internal IDs, the documented $1,500 starting balance, and GO position.
For turn order, the caller requests a roll for a player; the backend generates both
six-sided dice values and stores them with their total. Turn-order groups are available
only after every player has rolled. Non-tied totals are ordered descending; ties remain
explicit unresolved groups and are never broken automatically. Tests can inject a
controlled die-value source; normal operation uses random values.

The approved inventory is defined by `PieceInventory.approved()` and contains only
`mouse` (Mouse), `keyboard` (Keyboard), `speaker` (Speaker), `headphones` (Headphones),
`usb_stick` (USB Stick), and `controller` (Controller). Setup uses this inventory
directly and rejects other identifiers. Piece identifiers and display names are
independent of artwork paths; no reference images are used as game content.

The domain board contains 40 owner-approved ordered spaces. The engine's deterministic
movement operation accepts a validated two-die total from 2 through 12; gameplay dice
generation remains separate. Passing or landing on GO credits the player $200 without
tracking or debiting a bank balance. Landing on Go to Pygame moves the player to the
Pygame corner, marks them in Pygame, and reports that the turn ends; a normal landing
there is Just Visiting. Pygame release rules, general turn management, and resolution
of properties, taxes, and cards are not implemented.
