# STAMonopoly — Official Game Rules

## 1. Introduction

STAMonopoly is a custom, school-themed adaptation of the classic Monopoly board game.

The objective is to become the wealthiest remaining player by purchasing properties, collecting rent, developing property groups, and managing money. Players compete until all but one player have gone bankrupt.

Unless otherwise specified by the project documentation or approved custom rules, STAMonopoly follows the traditional rules of classic Monopoly.

This document serves as the authoritative reference for all gameplay mechanics and rules implemented in the game.

---

# 2. Game Setup

## 2.1 Players

- The game supports 2–6 players.
- Each player selects a player piece.
- Each player piece can only belong to at most one player.
- All players begin on the GO space.
- Players must be assigned a turn order before the game begins.
- Each player begins with $1,500.

## 2.2 Starting Money

Each player receives the following denominations:

| Denomination | Quantity | Total |
|---|---:|---:|
| $500 | 2 | $1,000 |
| $100 | 2 | $200 |
| $50 | 2 | $100 |
| $20 | 6 | $120 |
| $10 | 5 | $50 |
| $5 | 5 | $25 |
| $1 | 5 | $5 |
| **Total** | **27** | **$1,500** |

The game must maintain an accurate balance for every player.

## 2.3 Initial Board State

- All properties begin unowned.
- All houses and hotels begin in the bank's supply.
- Chance cards are shuffled randomly into one deck.
- Community Chest cards are shuffled randomly into one deck.
- All players begin outside of Pygame.
- The bank manages all unowned properties, money transactions, and available buildings.

---

# 3. Turn Structure

## 3.1 Turn Order

Before the game starts, each player rolls two six-sided dice to determine the turn order for the game.

The player turn order is determined by the number that each player rolls, traversing from greatest to least.

The player that rolled the highest number is first in the turn order, and the player that rolled the lowest number is last in the turn order.

This turn order is maintained for the entirety of the game.

## 3.2 Starting a Turn

Players take turns in the established turn order.

At the beginning of a normal turn, the active player rolls two six-sided dice.

The total of both dice determines how many spaces the player moves clockwise around the board.

## 3.3 Rolling Doubles

Doubles occur when both dice display the same number.

When a player rolls doubles:
- The player moves the combined number of spaces.
- The player resolves the space they land on.
- The player receives another roll after resolving the space, unless another rule prevents it.

A player who rolls doubles three consecutive times during the same turn must immediately go to Pygame.

When sent to Pygame this way:
- The player does not move according to the third roll.
- The player's turn ends immediately.
- The player does not receive another roll.

## 3.4 Ending a Turn

A player's turn normally ends after:
- Resolving the space they landed on.
- Completing any required transactions.
- Completing any available optional actions.
- Declining or finishing other available actions.

If the player rolled doubles, their next roll begins another turn segment unless they have been sent to Pygame.

A player in Pygame follows the special Pygame rules instead.

## 3.5 Player Elimination

A player who goes bankrupt is eliminated from the game.

Once a player is eliminated, they are skipped in the turn order.

Eliminated players:
- Cannot take additional turns.
- Cannot purchase properties.
- Cannot collect rent.
- Cannot participate in transactions.

Their assets are handled according to the bankruptcy rules.

---

# 4. Board Movement

## 4.1 General Movement

Players move clockwise around the board according to their dice roll.

The board consists of 40 spaces, beginning with the GO space.

A player's position must always correspond to a valid board-space index.

## 4.2 Passing GO

Whenever a player passes or lands on GO through normal movement, they collect $200 from the bank.

A player only collects this salary once per movement around the board.

## 4.3 Landing on GO

Landing directly on GO also awards the player $200.

## 4.4 Movement Caused by Cards

Some cards instruct players to move to another board space.

These instructions override normal dice movement.

The player must follow the exact movement instruction.

If a card instructs a player to move past GO, they collect $200 unless the card explicitly states otherwise.

## 4.5 Moving to Pygame

When instructed to go directly to Pygame:
- Move the player piece to the Pygame space.
- Do not collect $200 for passing GO.
- End the player's turn immediately.

---

# 5. Board Spaces

The standard Monopoly board contains several categories of spaces.

## 5.1 Properties

Properties are purchasable spaces that players can own.

Each property has:
- A purchase price.
- A base rent value.
- Rent values for different development levels.
- A mortgage value.
- A color group, where applicable.
- A house and hotel construction cost.

When a player lands on an unowned property, they may purchase it.

When a player lands on a property owned by another player, they may be required to pay rent.

## 5.2 Railroads

Railroads are special purchasable properties.

Their rent depends on how many railroads the owner controls.

| Railroads Owned | Rent |
|---|---:|
| 1 | $25 |
| 2 | $50 |
| 3 | $100 |
| 4 | $200 |

Railroads cannot receive houses or hotels.

## 5.3 Utilities

Utilities are purchasable properties with rent based on the dice roll.

| Utilities Owned | Rent |
|---|---|
| 1 | 4 × dice total |
| 2 | 10 × dice total |

The dice total used for the calculation is the roll that caused the player to land on the utility.

Utilities cannot receive houses or hotels.

## 5.4 Tax Spaces

When landing on a tax space, the player must pay the specified amount to the bank.

The amount is determined by the board-space data.

Tax payments cannot be avoided unless a specific rule or card permits it.

## 5.5 Chance and Community Chest

When landing on either card space:
1. Draw the top card from the appropriate deck.
2. Read and execute its instructions.
3. Resolve any resulting movement or financial transactions.
4. Place the card at the bottom of its deck unless it is a retained card.

Card effects must follow the card manifest.

## 5.6 GO

GO is the starting space of the board, located in the bottom-right corner.

Players receive $200 whenever they pass or land on GO through normal movement.

## 5.7 Free Parking

Free Parking is a resting space, located in the top-left corner.

Landing on Free Parking has no financial effect.

No money is awarded for landing on this space.

## 5.8 Just Visiting

The Pygame corner also functions as a Just Visiting space.

Players who land here through normal movement are not considered to be in Pygame.

They may continue playing normally.

## 5.9 Go to Pygame

The Go to Pygame space is located in the top-right corner

When landing on the Go to Pygame space:
- Move directly to Pygame, located in the bottom-left corner.
- Do not collect $200 for passing GO.
- End the turn immediately.

---

# 6. Property Ownership and Purchasing

## 6.1 Purchasing Unowned Properties

When a player lands on an unowned property, they may purchase it for its listed purchase price.

If the player purchases the property:
- The purchase price is paid to the bank.
- Ownership is assigned to the player.
- The property is no longer available for purchase.

A player cannot purchase a property if they cannot afford it.

## 6.2 Declining a Purchase

If a player declines to purchase an unowned property, the bank must auction it.

All players may participate in the auction, including the player who originally landed on the property.

The highest bidder wins the property.

Auction rules:
- Bidding may begin at any amount.
- Players bid in the same order as the established turn order.
- Bids must be higher than the previous bid.
- Players cannot bid more money than they can pay.
- Players may withdraw from bidding.
- The highest remaining bid wins.
- The winning player pays the bank and receives ownership.

If no player is willing to bid, the property remains unowned.

## 6.3 Complete Color Groups

A player owns a complete color group when they own every property belonging to that group.

Owning a complete color group provides benefits:
- Unimproved properties in the group collect double base rent.
- The owner may construct houses and hotels, subject to building restrictions.

A property that is mortgaged does not count toward the complete-group rent bonus.

---

# 7. Rent

## 7.1 General Rent Rules

When a player lands on another player's unmortgaged property, they must pay the appropriate rent to its owner.

Rent is determined by:
- Property type.
- Ownership.
- Complete color-group status.
- Number of houses.
- Whether the property has a hotel.
- Any applicable special rules.

## 7.2 Property Rent

Property rent is determined by its rent schedule.

A property without buildings normally charges its base rent.

If the owner possesses the complete color group and the property has no buildings, its base rent is doubled.

Once houses or hotels have been constructed, the corresponding development rent is used instead of the base rent.

## 7.3 Railroad Rent

Railroad rent depends on the number of unmortgaged railroads owned by the same player.

Use the railroad rent table in Section 5.2.

## 7.4 Utility Rent

Utility rent is calculated using the dice roll that caused the player to land on the utility.

Use the utility rent table in Section 5.3.

## 7.5 Mortgaged Properties

Mortgaged properties cannot collect rent.

If a player lands on a mortgaged property, no rent is paid.

## 7.6 Unpaid Rent

If a player cannot afford rent, they must attempt to raise sufficient funds.

If they cannot satisfy the debt after following the applicable asset liquidation procedures, they go bankrupt.

---

# 8. Houses and Hotels

## 8.1 Building Requirements

A player may construct houses only when:
- They own the complete color group.
- None of the properties in that group are mortgaged.
- Sufficient houses are available in the bank.
- The player can afford the construction cost.

Railroads and utilities cannot receive houses or hotels.

## 8.2 Even Building

Houses must be distributed evenly across properties within a color group.

For example, a player cannot construct three houses on one property while another property in the same group has zero houses.

A property may never have more than one additional house compared with another property in the same group.

## 8.3 House Costs

The construction cost of each house is determined by the property's color group and its corresponding building cost.

The player pays the bank.

## 8.4 Hotels

A hotel may be constructed when a property has four houses.

To construct a hotel:
- The player must own the complete color group.
- Every property in the group must have four houses before the upgrade.
- The player must pay the hotel's construction cost.
- The four houses on the upgraded property are returned to the bank.
- One hotel is placed on the property.

A property cannot have more than one hotel.

## 8.5 Selling Buildings

Players may sell houses and hotels back to the bank for half their original purchase price.

Buildings must be removed evenly across a color group.

Hotels may be sold according to the established hotel liquidation rules, returning the appropriate houses to the bank.

## 8.6 Building Supply

The bank has a limited supply of:
- 32 houses.
- 12 hotels.

If the bank runs out of a particular building type, players must wait until buildings become available.

Players cannot create additional houses or hotels beyond the available supply.

---

# 9. Mortgages

## 9.1 Mortgaging Properties

Players may mortgage eligible properties to raise money.

A mortgage provides the player with the property's listed mortgage value.

When a property is mortgaged:
- The player receives the mortgage value from the bank.
- The property is marked as mortgaged.
- The property cannot collect rent.
- The property cannot be developed.

A property with houses or a hotel cannot be mortgaged until all buildings in its color group have been sold back to the bank.

## 9.2 Unmortgaging Properties

A player may unmortgage a property by paying the bank:
- The original mortgage value.
- An additional 10% interest.

The property then becomes eligible to collect rent again.

## 9.3 Selling or Trading Mortgaged Properties

Mortgaged properties may be transferred through trades or bankruptcy.

When a player receives a mortgaged property, they must immediately pay the bank 10% of its mortgage value as interest.

The new owner may then:
- Pay the remaining mortgage value plus the applicable 10% interest to unmortgage the property; or
- Keep the property mortgaged and follow the required interest payment rules when eventually unmortgaging it.

---

# 10. Chance and Community Chest Cards

## 10.1 Drawing Cards

Players must draw the appropriate card when landing on a Chance or Community Chest space.

The top card is drawn from the corresponding deck.

## 10.2 Resolving Cards

Card effects must be executed according to their instructions.

Possible effects include:
- Receiving money.
- Paying money.
- Moving to another space.
- Moving directly to Pygame.
- Collecting money from other players.
- Paying money to other players.
- Receiving a Get Out of Pygame Free card.

The exact effects are defined in `assets/manifest/cards.json`.

## 10.3 Retained Cards

A Get Out of Pygame Free card may be retained until the player chooses to use it.

When used:
- The card is returned to the bottom of its original deck.
- The player is released from Pygame without paying bail.

A player may trade a retained card to another player.

---

# 11. Pygame

## 11.1 Entering Pygame

A player goes to Pygame when:
- Landing on the Go to Pygame space.
- Drawing a card that sends them to Pygame.
- Rolling doubles three consecutive times during the same turn.

When sent to Pygame:
- The player moves directly to the Pygame space.
- Their turn ends immediately.
- They do not collect $200 for passing GO.

## 11.2 Leaving Pygame

A player in Pygame may leave Pygame by:

1. Paying $50 to the bank before rolling.
2. Using a Get Out of Pygame Free card.
3. Rolling doubles.

## 11.3 Rolling for Doubles

A player in Pygame may attempt to roll doubles on their turn.

If they roll doubles:
- They leave Pygame immediately.
- They move the number of spaces shown by the dice.
- They resolve the space they land on.
- They do not receive an additional roll for rolling doubles during that turn.

If they do not roll doubles, their turn ends.

## 11.4 Maximum Pygame Duration

A player may remain in Pygame for up to three turns.

After failing to roll doubles on the third attempt, the player must pay $50 and move according to the dice roll.

## 11.5 Pygame Restrictions

A player in Pygame:
- Cannot move normally around the board until released.
- May still collect rent.
- May still buy and sell properties.
- May still trade.
- May still mortgage properties.
- May still participate in other permitted financial transactions.

---

# 12. Trading

## 12.1 General Trading Rules

Players may negotiate trades with one another.

Trades may include:
- Properties.
- Money.
- Get Out of Pygame Free cards.

Trades are voluntary.

Both players must agree to the terms before the trade is completed.

## 12.2 Property Transfers

A property may be traded only by its current owner.

The property must be transferred completely and cannot be divided into partial ownership.

Properties with buildings cannot be traded until the buildings have been sold back to the bank.

## 12.3 Trade Validation

Before completing a trade, the game must verify:
- Both players are eligible to participate.
- All properties belong to the players offering them.
- All money payments are affordable.
- All traded cards are currently held by the appropriate player.
- All mortgage-related requirements are satisfied.

Trades must be processed as a single transaction.

---

# 13. Bankruptcy

## 13.1 Definition

A player goes bankrupt when they owe more money than they can raise through available assets and permitted financial actions.

A player cannot simply continue playing with an unpaid debt.

## 13.2 Bankruptcy to Another Player

When a player goes bankrupt because of a debt owed to another player:
- The creditor receives all remaining money.
- The creditor receives the bankrupt player's properties.
- Any retained Get Out of Pygame Free cards are transferred to the creditor.
- Any mortgages are handled according to the mortgage rules.
- The bankrupt player is eliminated.

## 13.3 Bankruptcy to the Bank

When a player goes bankrupt because of a debt owed to the bank:
- The player's remaining properties are returned to the bank.
- The properties are auctioned individually.
- Any remaining assets are handled according to the standard bankruptcy procedure.
- The player is eliminated.

## 13.4 Property Development During Bankruptcy

Before property transfers or auctions, buildings must be sold back to the bank according to the building liquidation rules.

The bank pays half the original building purchase price.

---

# 14. Special Rules and Exceptions

## 14.1 Passing GO Through Card Movement

If a player is instructed to move to another board space and passes GO, they collect $200 unless the card explicitly states otherwise.

## 14.2 Moving Backward

If a card instructs a player to move backward, they must move in the specified direction.

Normal movement-related GO rules do not automatically apply to backward movement.

## 14.3 Multiple Players on the Same Space

Multiple players may occupy the same board space simultaneously.

Player pieces do not block one another.

## 14.4 Unowned Properties

Unowned properties remain available for purchase or auction.

They cannot collect rent until ownership has been assigned.

## 14.5 Eliminated Players

Eliminated players are removed from turn progression.

The game must not allow eliminated players to perform normal gameplay actions.

## 14.6 Negative Balances

Players should not remain with negative balances after completing a transaction.

If a player cannot pay an obligation, the debt must be resolved through the bankruptcy procedure.

---

# 15. Winning the Game

## 15.1 Victory Condition

The standard game ends when only one player remains solvent.

That player is declared the winner.

## 15.2 Game Over

When all but one player have been eliminated:
- Stop normal turn progression.
- Display the winning player's name.
- Display the final game result.
- Prevent additional gameplay actions.

## 15.3 Optional Timed Games

If a timed game mode is implemented, it must use a separately defined end condition and scoring system.

It must not silently replace the standard victory condition.

---

# 16. Technical Rule Implementation Requirements

The following requirements ensure that the game rules are implemented consistently.

## 16.1 Centralized Rule Enforcement

All gameplay rules must be enforced by the game engine.

The UI must not independently calculate:
- Movement.
- Rent.
- Property prices.
- Player balances.
- Mortgage values.
- Building costs.
- Bankruptcy.
- Turn progression.

## 16.2 Financial Accuracy

Every financial transaction must:
- Identify the payer.
- Identify the recipient.
- Specify the amount.
- Validate available funds.
- Update balances correctly.

The bank must be represented as a separate financial entity.

## 16.3 Game State Consistency

The game engine must prevent:
- Multiple owners for the same property.
- Invalid board positions.
- Unauthorized player actions.
- Impossible building configurations.
- Invalid mortgage states.
- Actions by eliminated players.
- Incomplete or duplicated transactions.

## 16.4 Deterministic Testing

Random events, including dice rolls and card draws, must be controllable during automated testing.

Given the same initial game state and sequence of inputs, the engine must produce the same results.

## 16.5 Rule Changes

Any modification to these rules must be documented.

The development agent must not silently change standard Monopoly mechanics to simplify implementation.

---

# 17. Custom STAMonopoly Content

The following information is defined by the project's custom assets and manifests rather than this document:

- Property names.
- Property artwork.
- Color group assignments.
- Purchase prices.
- Rent schedules.
- Mortgage values.
- House and hotel costs.
- Chance card descriptions and effects.
- Community Chest card descriptions and effects.
- Custom currency and player pieces.
- Any school-specific gameplay mechanics.

The development agent must use the appropriate project assets and JSON manifests as the source of truth for this information.

If custom content conflicts with a standard Monopoly rule, the explicit custom project specification takes precedence.

Missing or ambiguous custom information must be documented rather than invented.

---

# 18. Rulebook Authority

This document defines the intended gameplay behavior of STAMonopoly.

All game engine implementations, UI interactions, automated tests, and simulations must remain consistent with these rules.

`Docs/README.md` explains the project and current repository structure.

`.github/copilot-instructions.md` defines shared agent responsibilities and constraints;
specialist instructions are maintained in `.github/agents/`.

`Docs/TASKS.md` is the high-level development roadmap. Active work is assigned through
GitHub issues and tracked using the process in `Docs/WORKFLOW.md`.

This document, `Docs/RULEBOOK.md`, defines how the game itself must be played.
