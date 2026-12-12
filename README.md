# AgriConnect — Digital Marketplace for Local Farmers

A third-semester B.Tech CSE mini project in Core Java. AgriConnect lets a farmer list produce and a customer buy it directly through a local website. All six farmer profiles, Karnataka locations associated with the profiles, prices and stock levels are demonstration records. No real transactions take place.

## Objectives

- Connect local farmers and customers through a simple catalogue and ordering process.
- Demonstrate object-oriented programming through users, products, a shopping cart and orders.
- Keep business rules in Java and presentation in HTML, CSS and vanilla JavaScript.
- Run offline without a database, application framework, package manager or paid service.

## Run on Windows

Use a full **JDK 11 or newer** and a modern browser such as Edge, Chrome or Firefox. A JRE alone does not include the compiler.

1. Open the project folder, initially `D:\javam`.
2. Double-click **start.bat** or run `.\start.bat` in PowerShell. Keep its window open. The script compiles the Java files into `out` and starts the server.
3. Open [http://127.0.0.1:8080/](http://127.0.0.1:8080/). Opening the HTML file directly bypasses the server.
4. Press **Ctrl+C** in the server window to stop. Restart to restore the original demo data.

If the site is already running, open the link directly. Only one process can listen on the same port at a time.

### Manual compilation

Run from the project root. The commands below use Windows paths.

```powershell
if (!(Test-Path out)) { New-Item -ItemType Directory out }
javac -encoding UTF-8 -d out src\*.java
java -cp out Main
```

If port 8080 is occupied, run `java -cp out Main 8090` instead and open [http://127.0.0.1:8090/](http://127.0.0.1:8090/). If Java commands are missing or hang, point `JAVA_HOME` to the installed JDK folder and put its `bin` directory first on PATH. The Windows script looks for an installed JDK under Program Files when JAVA_HOME is unset.

On macOS or Linux, run `mkdir -p out`, then `javac -encoding UTF-8 -d out src/*.java` and `java -cp out Main` from the same directory.

## Five-minute demo

1. Start with a fresh server. Open **Marketplace**, choose **Fruits** and type `mang`. Clear the search and choose **All products**.
2. Add Farm Tomatoes and increase to 2 kg. Add 1 kg of Alphonso Mangoes. Open **Cart**. The server calculates 2 × ₹32 + 1 × ₹120 = **₹184**.
3. Choose **Place order**. The first order is **AG-1001**. Continue shopping and show that tomatoes fell from 45 to 43 kg, mangoes from 28 to 27 kg and the cart is empty.
4. Open **Farmer Dashboard → Received orders**. All farmers together see ₹184. Select **Ramesh Gowda · Kolar** to see only his ₹64 tomato sale. Select **Lakshmi Devi · Ramanagara** for her ₹120 sale.
5. In **My products**, add a new listing with 1 kg of stock. Choose a local product photo or the general farm basket. Edit its price, then use the role menu to return to the customer view. Find it by name and try to buy 2 kg. Java rejects the extra kilogram.
6. Return to the dashboard and delete the test product. Its cart entry disappears. Earlier completed orders stay unchanged.

## Technology and folders

The JDK supplies the Java compiler, Collections, file handling and `com.sun.net.httpserver.HttpServer`. The browser uses HTML5, CSS, vanilla JavaScript, Fetch and native dialogs. All images and icons are local.

```text
AgriConnect/
  src/                 Java classes and interface
  tests/               Plain Java checks
  web/
    index.html         Navigation, hero, views and dialog shell
    style.css          Responsive layouts and interactions
    app.js             Browser events, requests and rendering
    icons.js           SVG line icons
    logo.svg           AgriConnect logo
    images/
      farm.png         Hero and default listing image
      produce.png      4 × 4 product photo sheet
  out/                 Generated class files after compilation
  start.bat            Windows launcher
  IMAGES.md            Artwork prompts and origin
  README.md            This guide
```

## Java classes and OOP

| File or type | Responsibility and concept |
| --- | --- |
| `User.java` | Abstract superclass with private ID and name, a constructor, getters and abstract `getRole()`. |
| `Farmer.java` | Extends User, calls `super`, stores the location and overrides `getRole()`. Each Product refers to one Farmer object. |
| `Customer.java` | Extends User and overrides `getRole()`. A Customer owns a Cart, an example of composition. |
| `Product.java` | Encapsulates product details. The constructor uses `setPrice` and `setStock` to reject invalid values. `checkQuantity` checks purchases. |
| `Cart.java` | A LinkedHashMap stores product IDs and quantities in insertion order. Methods add up quantities, subtotals and the total using current prices. |
| `Order.java` | Holds a unique order ID, customer name and a fixed list of purchased items. Computes the total for all farmers or just one. |
| `Order.Item` | Nested class that copies the name, price, photo and quantity at checkout and retains the immutable farmer details. Later listing edits cannot change the receipt. |
| `MarketplaceOperations.java` | Interface defining search, save, delete and order placement. |
| `Marketplace.java` | Implements the interface. Creates demo objects, manages ArrayLists, finds products, changes cart quantities, validates orders and reduces stock. |
| `Json.java` | Formats Java objects as JSON and escapes text. Its `user(User user)` method calls the overridden role method on different subclasses, demonstrating runtime polymorphism. |
| `Main.java` | Starts the loopback HTTP server, serves files, parses form fields, calls marketplace methods and returns JSON. Catches invalid input and returns a readable error. |
| `tests/MarketplaceTest.java` | Runs checks against a new marketplace in memory. Does not change the running website. |

Constructors initialize objects with `new`. Private fields and controlled setters implement encapsulation. Loops search lists and calculate totals. Conditions reject invalid requests, and a switch selects the requested operation. Exceptions carry validation messages back to the caller. The Java server handles one request at a time for this local demo.

## How a request works

1. The browser sends the chosen action and form values to the Java server. The browser never submits a trusted order total.
2. Main reads the input into a map and calls Marketplace. The product and cart objects enforce the rules.
3. During checkout, Java checks every requested quantity before changing any stock. On success it creates the order, subtracts stock, records the order and clears the cart. On a stock failure, no items are deducted.
4. Json formats the results. The browser uses them to redraw the cards, bill, confirmation or dashboard.

| Request | Purpose |
| --- | --- |
| `GET /api/state` | Returns filtered products, farmers, categories and cart. Supports `q`, `category`, `farmer` and `dashboard`. Dashboard mode also returns received orders. |
| `POST /api/save` | Adds a product when ID is 0 or replaces an existing listing after validation. |
| `POST /api/delete` | Deletes a listing and removes it from the cart. |
| `POST /api/cart` | Increases, decreases, sets or removes a quantity. Decreasing from 1 removes the item. |
| `POST /api/order` | Checks stock and places the current order. |

POST requests use URL-encoded forms and the local app header `X-Demo: AgriConnect`. This header is not an authentication system. Application errors return HTTP 400 with a message.

## Verification

Run the independent tests from the project root with a JDK on PATH.

```powershell
javac -encoding UTF-8 -d out src\*.java tests\*.java
java -ea -cp out MarketplaceTest
```

Expected output is **27 checks passed.** The checks cover search, filters, creation, editing, deletion, invalid input, stock limits, order IDs, cart arithmetic, per-farmer totals and historical order data. For a browser check, repeat the walkthrough above and try an empty search result and an empty cart.

## Limitations

- Everything is in memory. Restarting the server resets products, orders, cart and the order number sequence. Order IDs are unique within a run.
- The role switch is for demonstration. All tabs share one customer cart and any user can manage the demo farmers. Use only on the local machine.
- The cart does not reserve stock or freeze prices. Reopen the cart after editing products to see current values. The confirmation view is temporary. Received orders remain accessible in the dashboard until restart.
- Prices are whole rupees per kilogram and quantities are whole kilograms. Product photos come from a fixed local gallery. There are no uploads, payment gateways, delivery arrangements or external services.
- The first eight listings are featured on Home. Marketplace shows the full catalogue. Sold-out listings remain visible with purchasing disabled.

## Vercel deployment

`Dockerfile.vercel` builds the same Core Java server into a container. Vercel's Container preset routes the public site and API to it. The Java server reads Vercel's `PORT` environment variable and listens on all network interfaces inside the container. Local launches still listen on loopback.

Import the GitHub repository into Vercel with the project root and Container framework preset. The hosted demo is available whenever a visitor opens its URL. Vercel may stop idle containers and start multiple instances. Because this mini project deliberately uses in-memory collections, product edits, carts, stock changes and orders are temporary and may differ between visitors or reset after an idle period. For durable shared transactions, a persistent data store would be required, which is outside this academic project's chosen stack.

## Expected viva questions

**Why use an abstract User class?** It shares fields and methods while requiring each concrete user type to define a role.

**Where is inheritance used?** Farmer and Customer extend User. Both call the superclass constructor with `super`.

**What is polymorphism here?** A User reference can refer to a Farmer or Customer. Java chooses the correct overridden `getRole()` at runtime.

**How does an interface differ from an abstract class here?** MarketplaceOperations specifies the operations a marketplace provides. User also supplies shared fields, a constructor and method implementations.

**Why keep fields private?** Callers use controlled methods. For example, a negative stock value cannot bypass the check in `setStock`.

**Why use ArrayList?** Its size can change as listings and orders are added or removed. A simple loop is sufficient for a small catalogue.

**Why use LinkedHashMap for the cart?** A product ID appears only once, its quantity is easy to update and insertion order is preserved.

**What prevents a partial order?** The first loop validates every item. The second loop reduces stock only after every validation succeeds.

**Why store an Order.Item instead of the Product itself?** A completed order must retain the name and price the customer bought, even if a listing changes.

**How are invalid numbers handled?** Integer parsing can throw NumberFormatException. Main converts this to a readable validation error. Product checks the allowed range.

**Why use long for money totals?** The product of a large price and quantity can exceed the int range. Whole-rupee arithmetic also avoids floating-point rounding.

**How does the browser communicate with Java?** Fetch sends HTTP requests to the built-in server. Java processes them and returns JSON.

**What happens after the server stops?** The objects are discarded. The next launch recreates the sample data.
