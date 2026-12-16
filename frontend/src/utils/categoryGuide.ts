type Guide = { position: string; examples: string; tip: string }

const guides: Record<string, Guide> = {
  vegetables: {
    position: '0% 0%', examples: 'Tomatoes, carrots and green capsicum',
    tip: 'For a salad today, choose tomatoes that give a little under gentle pressure. Firmer ones can ripen on your counter.',
  },
  fruits: {
    position: '33.33% 0%', examples: 'Mangoes, bananas and pomegranates',
    tip: 'A ripe mango usually has a sweet scent near the stem. Its colour depends on the variety.',
  },
  grains: {
    position: '33.33% 66.67%', examples: 'Wheat, rice and finger millet',
    tip: 'Ask when the grain was milled. For wholegrain flour, choose a quantity you can use while it is fresh.',
  },
  pulses: {
    position: '66.67% 66.67%', examples: 'Green moong, toor dal and chickpeas',
    tip: 'Choose whole pulses for soaking and split dal when you want a quicker cook.',
  },
}

export function categoryGuide(slug: string) {
  return Object.hasOwn(guides, slug) ? guides[slug] : undefined
}
