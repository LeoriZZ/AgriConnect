import { base } from '../services/api'
import { useState } from 'react'
import type { Product } from '../types/api'

export const tiles = [
  'Farm tomatoes', 'Alphonso mangoes', 'Green capsicum', 'Sona Masoori rice',
  'Red onions', 'Watermelon', 'Toor dal', 'Fresh carrots',
  'Yelakki bananas', 'Whole wheat', 'Green moong', 'Baby spinach',
  'Kabuli chana', 'Pomegranates', 'Finger millet', 'Purple brinjal',
  'Coriander leaves', 'Black pepper', 'Green cardamom', 'Byadgi chilli',
  'Mint leaves', 'Turmeric root', 'Pink guava', 'Tender coconut',
  'Little millet', 'Urad dal', 'Bottle gourd', 'Pearl millet',
  'Horse gram', 'Robusta bananas', 'Broccoli', 'Yellow capsicum',
]
const categories = ['vegetables', 'fruits', 'grains', 'pulses', 'herbs-spices', 'organic']

export function CategoryPhoto({ slug }: { slug: string }) {
  const n = categories.indexOf(slug)
  return <span aria-hidden className="category-photo" style={n < 0 ? { backgroundImage: 'url(/fields-compact.webp)' } : {
    backgroundImage: 'url(/category-compact.webp)', backgroundSize: '300% 200%',
    backgroundPosition: `${n % 3 * 50}% ${Math.floor(n / 3) * 100}%`,
  }} />
}

type Props = { product: Pick<Product,'name'|'images'|'category'>; index?: number; className?: string }
export function ProduceImage({ product, index = 0, className = '' }: Props) {
  const image = product.images[index]
  const match = image?.storageKey.match(/^produce\/tile-(\d+)$/)
  const tile = match ? Number(match[1]) - 1 : tiles.findIndex(name => name.toLowerCase() === product.name.toLowerCase())
  const valid = tile >= 0 && tile < tiles.length
  const [failed, setFailed] = useState<number | null>(null)
  const label = image?.altText || product.name
  const [broken, setBroken] = useState('')
  if (image?.storageKey.startsWith('uploads/') && broken !== image.storageKey) {
    return <span className={'produce-photo ' + className}>
      <img className="real-photo" loading="lazy" crossOrigin="use-credentials" alt={label}
        src={base + '/media/' + encodeURIComponent(image.storageKey.slice(8))}
        onError={() => setBroken(image.storageKey)} />
    </span>
  }
  return <span className={`produce-photo ${className}`}>
    {valid && failed !== tile ? <img src={tile < 16 ? '/produce.webp' : '/pantry.webp'} loading="lazy" alt={label}
      onError={() => setFailed(tile)} style={{ left: '50%', top: '50%',
        transform: `translate(-${tile % 4 * 25 + 12.5}%, -${Math.floor(tile % 16 / 4) * 25 + 12.5}%)` }} />
      : <><span className="sr-only">{product.name} · category illustration</span><CategoryPhoto slug={product.category} /></>}
  </span>
}
