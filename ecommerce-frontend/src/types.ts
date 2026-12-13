// Shapes returned by the Spring Boot API (camelCase JSON).

export type Role = 'customer' | 'admin';
export type OrderStatus = 'placed' | 'processing' | 'shipped' | 'delivered' | 'cancelled';
export type PaymentStatus = 'pending' | 'paid' | 'failed' | 'refunded';
export type PaymentMethodCode = 'stripe' | 'cod';

export interface AuthUser {
  id: number;
  name: string;
  email: string;
  role: Role;
  token: string;
}

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  role: Role;
  createdAt: string;
}

export interface Category {
  id: number;
  name: string;
  description: string | null;
  imageUrl: string | null;
  productCount: number;
}

export interface Product {
  id: number;
  name: string;
  description: string | null;
  price: number;
  stockQuantity: number;
  imageUrl: string | null;
  categoryId: number | null;
  categoryName: string | null;
  rating: number;
  numReviews: number;
  createdAt: string;
}

export interface Review {
  id: number;
  rating: number;
  comment: string | null;
  createdAt: string;
  userId: number;
  userName: string;
}

export interface ProductDetail extends Product {
  reviews: Review[];
}

export interface ProductPage {
  products: Product[];
  page: number;
  pages: number;
  total: number;
}

export interface CartItem {
  /** Product id. */
  id: number;
  name: string;
  price: number;
  imageUrl: string | null;
  stockQuantity: number;
  qty: number;
}

export interface Cart {
  items: CartItem[];
  subtotal: number;
  itemCount: number;
}

export interface Quote {
  subtotal: number;
  shippingCost: number;
  discount: number;
  tax: number;
  total: number;
  promoCode: string | null;
  promoMessage: string | null;
}

export interface ShippingAddress {
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  shippingAddressLine: string;
  shippingCity: string;
  shippingState?: string;
  shippingPostalCode?: string;
  shippingCountry: string;
  shippingMethod: string;
}

/** What the shipping page keeps between steps (address, billing details and the applied promo code). */
export interface CheckoutAddress extends Partial<ShippingAddress> {
  confirmEmail?: string;
  shippingApt?: string;
  billingSameAsShipping?: boolean;
  billingAddressLine?: string;
  billingApt?: string;
  billingCity?: string;
  billingState?: string;
  billingPostalCode?: string;
  billingCountry?: string;
  promoCode?: string | null;
}

export interface OrderItem {
  id: number;
  productId: number | null;
  productName: string;
  productImage: string | null;
  price: number;
  quantity: number;
}

export interface Order {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  subtotal: number;
  shippingCost: number;
  tax: number;
  discount: number;
  total: number;
  promoCode: string | null;
  shippingAddress: ShippingAddress;
  paymentMethod: PaymentMethodCode;
  paymentMethodLabel: string;
  paymentStatus: PaymentStatus;
  createdAt: string;
  userName?: string;
  items: OrderItem[];
}

export interface CheckoutResult {
  order: Order;
  /** Present for card payments: the Stripe-hosted page the browser must be sent to. */
  checkoutUrl?: string;
}

export interface PaymentConfig {
  stripeEnabled: boolean;
  testMode: boolean;
  codEnabled: boolean;
  currency: string;
}

export interface DashboardStats {
  revenue: number;
  totalOrders: number;
  totalUsers: number;
  totalProducts: number;
  recentOrders: Order[];
  ordersByStatus: { status: OrderStatus; count: number }[];
  monthlySales: { month: string; revenue: number; orders: number }[];
  topProducts: { productName: string; totalSold: number; totalRevenue: number }[];
}
