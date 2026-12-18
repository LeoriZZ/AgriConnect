# AgriConnect design system

Use large, warm images and serif headlines to introduce a harvest. Switch to compact, aligned labels and figures when people compare products, check a bill or manage inventory. The redrawn [leaf and field mark](frontend/src/assets/logo.svg), forest green wordmark and sunrise detail carry through both settings.

## Shared tokens

[styles.css](frontend/src/styles.css) imports Tailwind and the [site layout rules](frontend/src/layouts/site.css). Its `:root` sets the shared CSS custom properties. The [app entry point](frontend/src/main.tsx) bundles DM Sans Variable and DM Serif Display in regular and italic styles through Fontsource. The browser loads these fonts locally.

| Token | Value | Use |
| --- | --- | --- |
| `--forest` | `#103E2C` | Primary buttons, page headings and active controls |
| `--green` | `#217646` | Links, selected navigation and italic headline text |
| `--ivory` | `#F7F5ED` | Seasonal panel and image placeholders |
| `--gold` | `#D9A441` | Accent family for the sun, fine rules and progress indicators |
| `--ink` | `#17221C` | Primary text and table values |
| `--muted` | `#606E65` | Secondary descriptions, dates and units |
| `--line` | `#DFE5DC` | Dividers and light panel borders |
| `--serif` | DM Serif Display, Georgia, serif | Editorial headlines, checkout titles and wordmark |
| `--sans` | DM Sans Variable, system-ui, sans-serif | Body, controls, product names and dashboard data |
| `--space`, `--gutter` | 4px, 5vw | Base spacing increment and standard page edge |
| `--radius`, `--pill` | 16px, 100px | Image corners and primary actions |
| `--elevation` | `0 12px 38px #163D2414, 0 3px 8px #163D2407` | Account dropdown and toast shadows |
| `--ease` | `200ms cubic-bezier(.2,.75,.3,1)` | Shared hover, focus and pressed transitions |

## Page composition

- **[Homepage](frontend/src/pages/home.css)** uses a full-width ivory background (`#FBF7EC`) with the basket fading in from the right. Keep copy on clean space, with one italic line and a gold stroke. The desktop headline scales from 56 to 98px at 1.02 line height. On phones it scales from 37 to 67px at 1.04. A white benefits strip bridges the image and the catalog. The circular farm illustration is decorative. It carries no verification or certification status.
- **[Marketplace](frontend/src/features/catalog/catalog.css)** places the search and sort controls above the results. The [product card](frontend/src/features/catalog/cards.css) uses a 1.37 aspect ratio for the photo, changing to 1.07 at 640px. Keep price and unit together. Separate links to the grower and product from wishlist and basket actions. In the [detail gallery](frontend/src/features/catalog/detail.css), show thumbnails only when the listing has several photos.
- **[Accounts](frontend/src/features/auth/login.css)** pair a field or grower image with a form up to 425px wide. Keep password requirements, labels and validation text close to their fields. Use an explicit role choice during registration.
- **[Customer pages](frontend/src/features/buyer/buyer.css)** use 15px body text, tabular numerals and white panels with 18px corners. The [checkout](frontend/src/features/buyer/checkout.css) groups items by farm against a light field-contour pattern. Give the order summary its own column. Gold marks the active step. The terracotta action (`#B84317`) sits beside the demonstration-order notice.
- **[Farmer and administrator workspaces](frontend/src/features/workspace/workspace.css)** use a pale green canvas (`#F5F7F2`), 14px tabular text, 27–39px sans-serif page headings and 18px section headings. Use lime (`--ws-lime`, `#C6F381`) sparingly with dark text. The red destructive action (`#A22F21`) must name its effect. Align numeric columns and keep a label beside every status.

## Responsive layout

The main page width is `min(90%, 1360px)`. The management workspace uses `min(92%, 1440px)`, and checkout caps its content at 1210px. Each feature owns its CSS breakpoints so dense tables can change layout independently of the hero.

| Maximum width | Layout change |
| --- | --- |
| 1440px | The marketplace with its sidebar uses three product columns. Wider layouts can use four. |
| 1090px and 1040px | Featured produce changes to two columns, then primary navigation moves to the menu dialog. |
| 980px | Marketplace filters open in a left drawer. Farmer and administrator navigation collapses above the workspace. |
| 940px and 900px | The benefits strip changes to two columns, then the customer sidebar becomes a disclosure. |
| 850px | Product details and checkout stack. The order summary returns to normal document flow. |
| 800px | Workspace table rows wrap into labelled sections. Keep semantic table headers available to screen readers. |
| 760px and 745px | Where present, header search moves to its own row. Authentication images become shallow banners. The marketplace switches to two product columns. |
| 720px and 700px | Workspace metrics use two columns. The hero stacks centered text above the basket, and the farm story becomes one column. |
| 520px and 370px | Order timelines become vertical. The narrowest marketplace uses one product column. |

Check the 390, 768, 1024, 1440 and 1920px layouts with realistic long names, stock numbers and validation errors. Check both the full cart page and the right drawer. Cart rows respond to their container width, so their layout can differ at the same viewport width.

## Interaction and accessibility

- **Navigation.** The skip link targets the main region. Use `aria-current` for the active page or stage and `aria-expanded` for disclosure controls. Keep a visible label or accessible name for each Lucide icon action. The default icon button is 44px square. Standard actions have a 46px minimum height, compact actions 38px and desktop hero actions 54px.
- **Focus and contrast.** The standard focus indicator is a 3px green outline (`#27824E`) with 3px offset and white separation. Aim for at least 4.5 to 1 contrast for normal text and 3 to 1 for large text and essential controls. Use dark text on pale gold and lime. Indicate errors, stock, verification and delivery status in words.
- **[Dialogs](frontend/src/components/Dialog.tsx).** Use native `showModal()` with a labelled title, close button, Escape and backdrop handling. Restore focus to the opener on close. Use the same behavior for the navigation, filters, product gallery and cart drawers. Standard dialogs cap width at 500px and height at 92dvh. The cart drawer uses full viewport height and a maximum width of 486px.
- **[Feedback](frontend/src/components/Feedback.tsx).** Distinguish loading, failure, empty results and success. Provide a retry control on resource failures. Announce notifications politely and allow users to dismiss them before their 4.2-second timeout. Keep errors that require user correction in the form.
- **Motion.** The hero rises 6px over 360ms. Product photos enlarge by 5% over 550ms on hover. The cart drawer slides in over 280ms. Reduced-motion CSS minimizes transitions and keyframes, and the revenue chart checks the same preference.
- **[Charts](frontend/src/features/workspace/Analytics.tsx).** Provide period selectors, text legends, tooltips and screen-reader figures by period. Display empty states when reports have no activity. Use delivered sales and actual farm order portions, grouped by placement date in India. Never infer delivery times, ratings or reviews from these figures.

## Asset provenance

The [redrawn logo](frontend/src/assets/logo.svg) and [checkout contour lines](frontend/public/contour.svg) are local SVG artwork. Responsive `-compact.webp` files are scaled encodings of the same project artwork. The calendar reuses the editorial grower illustration. The [WebP library](frontend/public) contains optimized local images. `produce.webp` and `harvest.webp` derive from the existing project artwork in `frontend/src/assets`. See the [original produce notes](legacy/IMAGES.md) and the retained harvest prompt below. The portrait and landscapes are editorial illustrations. Never present them as photographs of a registered seller or a specific farm.

| New AI-generated asset | Prompt summary and intended use |
| --- | --- |
| `hero.webp` | Sunlit Karnataka harvest in a woven basket on ivory stone with a cream checked towel, tomatoes, carrots, greens and pomegranate. Preserve clear space toward the text. |
| `fields.webp` | Panoramic sunrise over curved rows of crops, coconut palms and layered foothills. Use as an atmospheric backdrop with a dark overlay under light text. |
| `category.webp` | Six overhead still lifes of produce and pantry staples on pastel backgrounds, in three columns and two rows. Keep category labels outside the crops. |
| `pantry.webp` | Sixteen close-up illustrations of herbs, spices, fruits, grains and vegetables in a four-by-four grid, lit from the side. Use individual crops for product imagery. |

[ProduceImage](frontend/src/components/ProduceImage.tsx) resolves `produce/tile-1` through `produce/tile-16` from `produce.webp` and tiles 17–32 from `pantry.webp` in reading order. It also recognizes matching product names. Prefer the supplied alt text, falling back to the product name. Show a labelled category illustration when a tile cannot be resolved or loaded. Keep the hero high priority and lazy-load product crops.

### Harvest image generation prompt

> Use case: photorealistic-natural. A single landscape 3:2 editorial documentary photo for a premium local food cooperative in Karnataka. A smiling middle-aged South Indian farmer with a dark mustache, short salt and pepper hair, wearing a faded olive cotton buttoned shirt and a cream checked traditional towel on one shoulder standing waist deep among very lush green vegetable rows, holding a rustic wicker crate brimming with red tomatoes and fresh leafy greens in both hands. Looking toward camera with quiet pride. Medium portrait, farmer centered in right half of frame, head fully within frame, hands and produce visible, subject fills 80 percent of height. Background is authentic verdant Karnataka farms with distant coconut palms and low foothills softly out of focus, dappled warm early morning sunlight from upper left, luminous soft haze, deep forest green shadows, gorgeous natural skin detail and rich textures, premium cinematic magazine photography, candid, grounded and believable. Leaves out of focus bottom corners. No text, no borders, no graphic overlays.
