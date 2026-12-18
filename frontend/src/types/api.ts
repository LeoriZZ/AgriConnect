export type Category = { slug: string; name: string }
export type Page<T> = { items: T[]; page: number; size: number; total: number }
export type Unit = 'KG' | 'BUNCH' | 'PIECE'
export type ProductImage = { storageKey: string; altText: string }
export type Product = {
  crop: string | null
  variety: string | null
  growing: string | null
  storage: string | null
  batch: string | null
  expected: string | null
  averageRating: number | null
  reviewCount: number
  lowStockThreshold: number | null
  id: number
  name: string
  description: string
  category: string
  farmer: string
  price: number
  unit: Unit
  harvestDate: string
  availableQty: number
  available: boolean
  archived: boolean
  published: boolean
  moderated: boolean
  images: ProductImage[]
  createdAt: string
  updatedAt: string
}
export type Farm = {
  publicName: string | null
  latitude: number | null
  longitude: number | null
  categories: string[]
  slug: string
  farmName: string
  district: string
  verified: boolean
  demo: boolean
  description: string | null
  city: string | null
  state: string | null
  specialties: string | null
}
type Line = {
  productId: number
  name: string
  unit: Unit
  quantity: number
  price: number
  subtotal: number
}
export type CartItem = Line & { purchasable: boolean; listing: Pick<Product,'name'|'availableQty'|'available'|'category'|'images'|'farmer'> | null }
export type Cart = { items: CartItem[]; total: number }
export type Delivery = { recipient: string; line1: string; city: string; state: string; pin: string }
export type Address = { id: number; primary: boolean; address: Delivery }
export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'PREPARING' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED'
export type OrderItem = Line & { farmer: string; status: OrderStatus }
export type Order = {
  id: string
  createdAt: string
  items: OrderItem[]
  total: number
  discount: number
  coupon: string | null
  activeTotal: number
  status: OrderStatus
  delivery: Delivery | null
}
export type Season = {crop:string; label:string; months:number[]; source:string; family:string}
