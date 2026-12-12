# PantryPal (Android)

Household food inventory app: track what you have, where it is, and when it expires.
Kotlin · XML Views + Fragments · MVVM · Navigation Component · local SQLite.

## Run it
1. Android Studio → File → Open → this folder. Wait for Gradle sync.
2. Pick an emulator/phone → ▶ Run.
3. Tap **New here? Create an account**, sign up, then **Load sample items** on the Dashboard to see everything working.

Run the business-rule tests: `./gradlew test`

## What works
- **Accounts**: register / log in (salted PBKDF2 hashes, no plain-text passwords), session remembered, log out.
- **Dashboard**: live counts (total, expiring soon, expired, running low); tap a card to open the Pantry already filtered; 5 most recent items; quick add.
- **Pantry**: add / edit / delete (with confirmation), quick +/- quantity, search by name, filter by location and status (all usable together).
- **Shopping list**: auto-built from expired, out-of-stock and running-low items, plus your own entries; check an entry to mark it bought (with Undo); search; tap a suggestion to restock it.
- **Profile**: read-only until **Edit profile**, validation, saved confirmation, log out.
- **Rules (SRS)**: Expired = before today · Expiring soon = today..+7 days · Running low = quantity < minimum.
- **Two Activities (data transfer)**: tap the (i) button on a Pantry row → `ItemDetailActivity` receives the item through Intent extras and shows it; its **Use one** button returns the item id with `setResult`, and the Pantry page lowers that quantity by one.
- Data persists between launches; each account only sees its own items.

## Code map
```
data/    PantryDatabase (schema) · PantryRepository (all SQL, parameterised) · ItemRules · PasswordHasher
ui/      login · dashboard · inventory (+ItemEditor dialog) · shoppinglist · profile  (Fragment + ViewModel each)
util/    DateUtils · Format · Event
```
Fragment → ViewModel → PantryRepository → SQLite. Pages share one repository, so a change on one page updates the others.

## Notes
- Storage uses Android's built-in SQLite (`SQLiteOpenHelper`) behind the repository instead of Room. Room needs the KSP plugin, whose version has to match this project's AGP/Kotlin; skipping it removes the most common sync failure. Only `PantryRepository`/`PantryDatabase` would change if you switch later.
- Not built yet: expiry notifications, recipes, multi-device sync.
