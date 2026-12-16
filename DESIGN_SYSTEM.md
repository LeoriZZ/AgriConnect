# AgriConnect design system

Use warm, editorial imagery for discovery and compact, legible controls for everyday work. The current shell introduces the marketplace and a produce guide. Its category names and service status come from the API.

## Tokens

The Tailwind theme and component rules live in [styles.css](frontend/src/styles.css). Fontsource packages bundle fonts locally.

| Token | Value | Use |
| --- | --- | --- |
| forest | #103E2C | Hero panel, headings and primary actions |
| green | #268451 | Active navigation, hover, focus and healthy status |
| ivory | #F7F5ED | Page, dialog and hero text |
| gold | #D9A441 | Pending or unavailable marker paired with text |
| charcoal | #17221C | Body text |
| display | DM Serif Display, Georgia, serif | Headings and category captions, regular weight, line-height 1.04 |
| sans | DM Sans Variable, system-ui, sans-serif | Navigation, explanatory copy, controls and data |

Use pale gold #F2CE89 for emphasized hero text on forest. Keep gold accents off light surfaces for small text. Verify a minimum contrast ratio of 4.5 to 1 for regular text and 3 to 1 for large text and essential controls. Pair every status colour with a label. Keep the category caption over the darkened part of the photograph.

## Layout and typography

- Frame width is 91% up to 1380px. Use a 4px spacing increment for controls, fluid section spacing of 2–4rem and body copy up to 59 characters wide.
- Desktop uses a three-part header, a side-by-side hero and four category columns. At 950px and below, switch the grid to two columns. At 740px and below, move navigation to its own row, stack hero text above the portrait and stack the About section. At 380px and below, tighten header type.
- The main headline scales from 3rem to 5.35rem on wide layouts and 2.25rem to 4rem on mobile. Keep one H1 and use H2 for sections and dialog titles.
- Use 20px rounding on the wide hero, 14px on category photos and 16px on dialogs. Group sections using space and fine rules. Reserve pill shapes for actions.

## Components and interaction

| Element | Behavior |
| --- | --- |
| SiteLayout and Brand | Skip link, named navigation, anchor-based active state, region label and reusable brand link |
| Primary action | Minimum height 48px. Use a link for navigation and a button to change state. |
| CategoryGuide | API ordering, photo crops by slug, text fallback for unfamiliar categories and accessible button names |
| Dialog | Native modal, labelled title, close control, Escape and backdrop dismissal, restore focus to the opener |
| Feedback | Announce loading and errors, offer retry on failure and show a separate empty state. The service indicator has its own labelled refresh button. |

Use Lucide icons, hiding decorative symbols from assistive technology. Keep icon buttons 44px square with a visible focus outline. Preserve keyboard access and meaningful source order. CSS transitions take 200ms for controls and 400ms for photo zoom. The intro moves 5px over 350ms. Motion respects the user's reduced-motion setting and CSS removes transitions and smooth scrolling for that preference.

## Future dashboards

Retain the type and palette. Use a labelled side navigation on desktop, collapsible navigation on mobile, short section headings, compact filter rows and aligned numeric columns. Show INR currency, units, date ranges and a clear last-updated time. Provide accessible table summaries for Recharts, explicit loading and empty states, and permission-aware actions. Populate analytics only from real reports.

## Asset provenance

`frontend/src/assets/logo.svg` and `produce.png` reuse the original project artwork. The [original asset notes](legacy/IMAGES.md) describe the generated produce sheet. The new `harvest.png` is an AI-generated illustrative portrait. It does not represent a particular seller or endorsement. Keep the subject's face and produce visible when cropping.

### Harvest image generation prompt

> Use case: photorealistic-natural. A single landscape 3:2 editorial documentary photo for a premium local food cooperative in Karnataka. A smiling middle-aged South Indian farmer with a dark mustache, short salt and pepper hair, wearing a faded olive cotton buttoned shirt and a cream checked traditional towel on one shoulder standing waist deep among very lush green vegetable rows, holding a rustic wicker crate brimming with red tomatoes and fresh leafy greens in both hands. Looking toward camera with quiet pride. Medium portrait, farmer centered in right half of frame, head fully within frame, hands and produce visible, subject fills 80 percent of height. Background is authentic verdant Karnataka farms with distant coconut palms and low foothills softly out of focus, dappled warm early morning sunlight from upper left, luminous soft haze, deep forest green shadows, gorgeous natural skin detail and rich textures, premium cinematic magazine photography, candid, grounded and believable. Leaves out of focus bottom corners. No text, no borders, no graphic overlays.
