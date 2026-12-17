# AgriConnect 2.0 · Phase 4 review

**17 December 2026 · Local verification on Windows · Branch `v2`**

The public shop and three account workspaces use the existing Spring Boot and PostgreSQL application. The frontend calls [49 of 51 operations](FRONTEND_INTEGRATION.md#connected-operations). The remaining reads are a health probe and an alternative account lookup. The [design guide](DESIGN_SYSTEM.md) covers type, imagery, breakpoints, interaction and accessibility. The [Windows quick start](README.md#windows-quick-start-on-the-prepared-workstation) explains how to run both modes.

## Screenshot gallery

These are browser captures from an isolated development database. All people, addresses, products, transactions and totals shown here are test records. The browser received the data from Java. The screenshots show different moments during testing, including two different cart states. The seven disposable accounts and their test schema were removed after verification.

![AgriConnect homepage at desktop width](docs/phase4/home.jpg)

| Area | Open a capture |
| --- | --- |
| Home | [Desktop](docs/phase4/home.jpg) · [Tablet](docs/phase4/home-tablet.jpg) · [Mobile](docs/phase4/home-mobile.jpg) · [Wide desktop](docs/phase4/home-wide.jpg) |
| Marketplace | [Desktop](docs/phase4/marketplace.jpg) · [Mobile](docs/phase4/shop-mobile.jpg) · [Filter drawer](docs/phase4/filters-mobile.jpg) |
| Product details | [Desktop](docs/phase4/product.jpg) · [Mobile](docs/phase4/product-mobile.jpg) |
| Growers | [Directory](docs/phase4/directory.jpg) · [Storefront](docs/phase4/storefront.jpg) |
| Account entry | [Login](docs/phase4/login-default.jpg) · [Customer registration](docs/phase4/register.jpg) · [Farmer registration on mobile](docs/phase4/farmer-signup-mobile.jpg) |
| Customer | [Overview](docs/phase4/customer.jpg) · [Cart](docs/phase4/cart.jpg) · [Checkout](docs/phase4/checkout.jpg) · [Checkout on mobile](docs/phase4/checkout-mobile.jpg) |
| Orders | [Confirmation](docs/phase4/confirmation.jpg) · [Tracking on mobile](docs/phase4/order-mobile.jpg) |
| Farmer | [Overview](docs/phase4/farmer.jpg) · [Mobile](docs/phase4/farmer-mobile.jpg) · [Products](docs/phase4/seller-products.jpg) · [Product editor](docs/phase4/editor.jpg) · [Order details on tablet](docs/phase4/seller-order-tablet.jpg) |
| Administration | [Overview and farm review queue](docs/phase4/admin.jpg) |

## Automated checks

Reproduce with the [verification commands](README.md#verify). The explicit Maven test pattern includes integration tests. Packaging alone misses those suites.

| Check | Result |
| --- | --- |
| Oxlint with React and JSX accessibility rules, warnings denied | Pass |
| TypeScript with no emit | Pass |
| [Frontend tests](frontend/tests) | 22 passed, 0 failed, 0 skipped |
| Vite production build | Pass. Catalog, buyer and workspace code split into separate chunks |
| [Java unit, integration and security tests](backend/src/test) | 37 passed, 0 failures, 0 errors, 0 skipped |

The Java suites were AccountIT (12), MarketplaceIT (14), FoundationIT (2), RestartIT (2), ProductionIT (2), DemoAccessTest (2) and RulesTest (3). They include credential handling, session and CSRF rotation, role checks, ownership, inventory and transaction behavior, restart persistence and production safeguards.

Frontend coverage includes component rendering, route permissions and URL parsing, catalog filters, checkout grouping and retries, order actions, publication status and analytics. These are component and logic tests. The following browser exercises were performed separately.

## Workflows observed in the browser

| Area | What was checked | Result |
| --- | --- | --- |
| Navigation and discovery | Used the catalog, category filter, tomato search and pagination. Opened a product and its farm. | 16 products narrowed to 6 and then 1. The unfiltered second page had 4 products. |
| Identity | Registered a test customer, refreshed the session, checked empty account views, signed out and back in and attempted administrator access as a customer. | Session restored on refresh. The customer saw access denied on the protected administrator page. |
| Shopping | Saved a product, checked it after navigation, added and removed items, dismissed the cart with Escape and changed quantities. Added a default delivery address. | Two half-kilogram changes to tomatoes at ₹38/kg changed the server total from ₹194 to ₹213 and then ₹232. |
| Checkout | Reviewed an order across two farms, placed it and compared confirmation, order history and available stock. | The backend recorded ₹232, and tomato stock went from 27 kg to 25 kg. No payment was taken. |
| Fulfilment | Opened the order from one farm and confirmed its portion. | The seller saw its own ₹102 portion. The other farm remained pending. |
| Listing management | Created a broccoli listing with a local photo, edited its price, changed stock and archived it. | Price changed from ₹72 to ₹75. Stock of 1.5 kg triggered the 2 kg low-stock threshold. |
| Administration | Compared marketplace counts with the fixture state, reviewed a pending farm and submitted an approval reason. | The overview showed 7 accounts, 16 products, 2 orders and 1 pending review before approval. The approved list updated. |

## Responsive and visual review

The browser was resized to **390, 768, 1024, 1440 and 1920 CSS pixels**. Scrollbars and capture scaling can make saved JPEG dimensions smaller than the selected viewport. The measured document width stayed within the viewport for the primary layouts at all five widths.

- Public checks covered the homepage, marketplace, product, farm directory, storefront, how it works, sign-in and both registration paths.
- Account checks covered the customer, farmer and administrator overviews, cart, checkout and farmer product table. Additional spot checks included wishlist, settings, analytics, account management and verification.
- Review passes adjusted the mobile hero, tablet wordmark spacing and image fade, portrait framing, duplicate search controls, checkout addresses, chart labels and the application review queue. Rechecked the changed layouts. The final inspection tab showed no console warnings or errors.
- After cleanup, the normal and demo homepages both responded with HTTP 200 and their Java health endpoints reported UP. The public database had four categories and no listings. The read-only demo had six categories and 36 products. Its cards showed the demo label.

## Phase 5 handoff

The local frontend is ready for [Phase 5 integration testing](ROADMAP.md#phase-5-priorities). The browser review sampled real journeys. It did not exercise every mutation or failure path. Automated multi-session browser coverage should include password rotation, suspension, rejection and resubmission, moderation restoration, lost responses, cancellation and full delivery. Physical devices, multiple browser engines and a formal WCAG audit remain unverified.

See the [integration limitations](FRONTEND_INTEGRATION.md#integration-boundaries-and-limitations) for image uploads, reviews, reports, stock thresholds, administrator search and recovery of hidden listings. Checkout saves a demonstration order only. No money or delivery is arranged. No public release was performed.
