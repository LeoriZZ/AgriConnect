// Local line icons share one stroke width and a 24 by 24 view box.
const paths = {
  user: '<circle cx="12" cy="7" r="4"/><path d="M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2"/>',
  down: '<path d="m6 9 6 6 6-6"/>',
  cart: '<path d="M2 3h3l3 13h11l3-10H6"/><circle cx="9" cy="20" r="1.3"/><circle cx="18" cy="20" r="1.3"/>',
  store: '<path d="M4 11v10h16V11M2 8l2-5h16l2 5v1a3.33 3.33 0 0 1-6.67 0 3.33 3.33 0 0 1-6.66 0A3.33 3.33 0 0 1 2 9ZM9 21v-6h6v6M9 3l-.33 6M15 3l.33 6"/>',
  sprout: '<path d="M5 21h14M12 21c0-7 1-13 9-18q2 11-9 11M12 18Q1 18 2 7q10 0 10 11"/>',
  arrow: '<path d="M3 12h17m-7-7 7 7-7 7"/>',
  search: '<circle cx="10.5" cy="10.5" r="7.5"/><path d="m16 16 5 5"/>',
  grid: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  Vegetables: '<path d="M3 21Q4 14 10 8a4.24 4.24 0 0 1 6 6Q10 20 3 21ZM8 11l2 2m2 4-1-1m5-8q-2-4 1-6l1 4q3-2 4 1-2 3-6 1Z"/>',
  Fruits: '<path d="M12 8c-8-5-12 3-7 11q2 4 7 2 5 2 7-2c5-8 1-16-7-11Zm0 0Q12 2 9 2M13 6q1-5 6-4-1 4-6 4Z"/>',
  Grains: '<path d="M2 22 18 6M16 8q-1-6 6-6 0 7-6 6Zm-4 4q-6-3-2-9 4 2 2 9 7-2 9 2-6 4-9-2Zm-5 5q-6-3-2-9 4 2 2 9 7-2 9 2-6 4-9-2Z"/>',
  Pulses: '<path d="M4 14C0 11 3 3 11 3s7 8 2 8-4 7-9 3ZM11 21c-4-2-1-7 3-7s2-6 6-5 2 12-5 12Z"/>',
  pin: '<path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="2.5"/>',
  plus: '<path d="M4 12h16M12 4v16"/>',
  minus: '<path d="M4 12h16"/>',
  close: '<path d="m5 5 14 14M5 19 19 5"/>',
  trash: '<path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4 0v-7"/>',
  edit: '<path d="m4 16 13-13 4 4-13 13-5 1ZM14 6l4 4"/>',
  check: '<path d="m4 12 5 5L20 6"/>',
  heart: '<path d="M12 21 3 12C-2 4 8 0 12 7 16 0 26 4 21 12Z"/>',
  hand: '<path d="M2 14h4l4-3h5a2 2 0 0 1 0 4h-4m5 0 4-3q3-1 2 2l-8 6H9l-4-2H2"/><circle cx="12" cy="5" r="3"/>'
};

function icon(name) {
  return '<svg class="icon" viewBox="0 0 24 24" aria-hidden="true">' + paths[name] + '</svg>';
}

document.querySelectorAll('[data-icon]').forEach(el => el.outerHTML = icon(el.dataset.icon));
