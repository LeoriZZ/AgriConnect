# AgriConnect in five minutes

On the prepared workstation start PostgreSQL and the writable lab together. Skip startup when the lab is already running.

~~~powershell
Set-Location D:\javam
.\start-api.cmd lab
~~~

Open [the shop](http://127.0.0.1:5175/), [health](http://127.0.0.1:8182/api/v1/health) and [Swagger](http://127.0.0.1:8182/swagger-ui/index.html). Use separate browser profiles for a buyer, grower and administrator. Read the ignored `.local/agri_lab/credentials.json` privately before presenting. Never share the file, mailbox, key material or login forms on screen. Use fictional records only. Sign out after the demo.

The [lab launcher](frontend/lab.mjs) generates unique local passwords. [DemoSeed](backend/src/main/java/in/agriconnect/config/DemoSeed.java) loads six farms, two customers, 36 listings and a separate administrator in a fresh lab. Your lab retains edits and orders. Use the disposable `npm.cmd run e2e` run in `frontend` for repeatable scripted fixtures after packaging Java. No reset of existing user data is necessary.

| Time | Demonstrate | Explain |
| --- | --- | --- |
| 0:00–0:45 | Open the seasonal calendar. Select a month and product. | Regional guidance is distinct from farmer-provided harvest dates and inventory. |
| 0:45–1:30 | Compare Yelakki bananas, follow a farm and save a product. | Unit, variety, stock, seller verification and ratings come from PostgreSQL. Browser-only proximity protects the shopper’s coordinates. |
| 1:30–2:30 | In the buyer profile, order a small quantity of a stocked product with the fictional address. | Java snapshots prices, locks stock, validates coupons and protects retries. No money moves. |
| 2:30–3:25 | In the matching grower profile, confirm, prepare, ship and deliver the demonstration order. Open Analytics. | The seller sees only its portion. The delivery time drives period revenue. A bulk quote is a separate agreement. |
| 3:25–4:15 | Refresh the buyer’s history, show notifications and add a review. Switch to administrator moderation. | Eligibility depends on a delivered purchase. Actions require the right role and a reason. |
| 4:15–5:00 | Show the [architecture](ARCHITECTURE.md), [schema](DATABASE_DESIGN.md), [API](API_SPECIFICATION.md) and [QA](PHASE8_QA.md). | Discuss replay protection, atomic rollback and evidence from a restored backup. |

**Optional recovery demonstration.** Use a newly registered disposable local account. Choose **Forgot password?** and privately open the newest matching file under `.local/agri_lab/mail`. Follow the link, reset the password, try the link again and confirm the earlier session is revoked. This local mailbox sends nothing externally. The seeded administrator is for the isolated lab. Production requires verification and a separately enrolled authenticator.

## Java concepts to point out

| Concept | Source example |
| --- | --- |
| Classes, objects and constructors | [OrderService](backend/src/main/java/in/agriconnect/market/OrderService.java) receives dependencies in its constructor and creates purchase and item objects at checkout. |
| Encapsulation | [AccountService](backend/src/main/java/in/agriconnect/market/AccountService.java) keeps dependencies private and centralizes password validation. [Product](backend/src/main/java/in/agriconnect/market/Product.java) exposes availability and stock restoration behavior. |
| Inheritance and abstraction | [RecordTime](backend/src/main/java/in/agriconnect/market/RecordTime.java) supplies shared timestamps to [Purchase and OrderItem](backend/src/main/java/in/agriconnect/market/Purchase.java). |
| Interfaces and polymorphism | [ImageStorage](backend/src/main/java/in/agriconnect/market/ImageStorage.java) defines write, read and delete. [MediaService](backend/src/main/java/in/agriconnect/market/MediaService.java) calls either disk or cloud implementations through that contract. |
| Collections and exceptions | Purchase holds an ArrayList of lines. [Rules](backend/src/main/java/in/agriconnect/market/Rules.java) validates quantities and transitions. [ApiExceptionHandler](backend/src/main/java/in/agriconnect/exception/ApiExceptionHandler.java) translates failures to safe HTTP responses. |
| Transactions | Order placement writes inventory, snapshots, usage and notifications together. [MarketplaceIT](backend/src/test/java/in/agriconnect/MarketplaceIT.java) and [AgricultureIT](backend/src/test/java/in/agriconnect/AgricultureIT.java) exercise concurrent and failed operations. |
