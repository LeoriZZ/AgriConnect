export type Verification = 'PENDING' | 'APPROVED' | 'REJECTED'

export type Farm = {
  userId: number
  farmerName: string
  slug: string
  farmName: string
  description: string
  location: string
  city: string
  district: string
  state: string
  specialties: string
  publicName: string | null
  latitude: number | null
  longitude: number | null
  contactPreference: 'NONE' | 'PHONE' | 'EMAIL'
  verification: Verification
  reason: string | null
}

export type Metrics = { accounts: number; pendingFarms: number; listings: number; orders: number; deliveredValue:number; publishedReviews:number; hiddenListings:number; agreements:number; redemptions:number; seasonalCrops:number }
export type Inventory = { listings: number; inStock: number; lowStock: number; outOfStock: number; active:number }
export type Alert = { productId: number; name: string; unit: string; availableQty: number; lowStockThreshold: number }
export type Sales = { deliveredOrders: number; deliveredLines: number; revenue: number }
