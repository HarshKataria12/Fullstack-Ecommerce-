import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import api, { errorMessage } from '../api';
import { useAuth } from './AuthContext';
import type { Cart, CartItem, CheckoutAddress, PaymentMethodCode } from '../types';

interface CartContextValue {
  cartItems: CartItem[];
  cartTotal: number;
  cartCount: number;
  addToCart: (product: { id: number }, qty?: number) => Promise<boolean>;
  removeFromCart: (productId: number) => Promise<void>;
  updateCartQty: (productId: number, qty: number) => Promise<void>;
  clearCart: () => Promise<void>;
  refreshCart: () => Promise<void>;
  shippingAddress: CheckoutAddress;
  saveShippingAddress: (data: CheckoutAddress) => void;
  paymentMethod: PaymentMethodCode | null;
  savePaymentMethod: (method: PaymentMethodCode) => void;
  clearCheckoutData: () => void;
}

export const CartContext = createContext<CartContextValue | undefined>(undefined);

const EMPTY: Cart = { items: [], subtotal: 0, itemCount: 0 };

const readJson = <T,>(key: string, fallback: T): T => {
  try {
    return JSON.parse(localStorage.getItem(key) || 'null') ?? fallback;
  } catch {
    return fallback;
  }
};

/**
 * The cart itself lives on the server (Redis) so it follows the user across devices and prices are never
 * trusted from the browser. Shipping details and the chosen payment method are just local form state.
 */
export const CartProvider = ({ children }: { children: ReactNode }) => {
  const { user } = useAuth();
  const [cart, setCart] = useState<Cart>(EMPTY);
  const [notice, setNotice] = useState('');
  const [shippingAddress, setShippingAddress] = useState<CheckoutAddress>(() => readJson('shippingAddress', {}));
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethodCode | null>(() => readJson('paymentMethod', null));
  const noticeTimer = useRef<number | undefined>(undefined);

  const flash = useCallback((message: string) => {
    setNotice(message);
    window.clearTimeout(noticeTimer.current);
    noticeTimer.current = window.setTimeout(() => setNotice(''), 4000);
  }, []);

  const refreshCart = useCallback(async () => {
    try {
      setCart((await api.get<Cart>('/api/cart')).data);
    } catch {
      setCart(EMPTY);
    }
  }, []);

  // Load the cart on start and whenever the user logs in/out. On login the anonymous cart is merged in.
  const userId = user?.id;
  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const { data } = userId ? await api.post<Cart>('/api/cart/merge') : await api.get<Cart>('/api/cart');
        if (active) setCart(data);
      } catch {
        if (active) setCart(EMPTY);
      }
    };
    load();
    return () => {
      active = false;
    };
  }, [userId]);

  useEffect(() => {
    if (Object.keys(shippingAddress).length > 0) localStorage.setItem('shippingAddress', JSON.stringify(shippingAddress));
  }, [shippingAddress]);

  useEffect(() => {
    if (paymentMethod) localStorage.setItem('paymentMethod', JSON.stringify(paymentMethod));
  }, [paymentMethod]);

  const run = useCallback(
    async (request: () => Promise<{ data: Cart }>): Promise<boolean> => {
      try {
        setCart((await request()).data);
        return true;
      } catch (error) {
        flash(errorMessage(error, 'Could not update your cart'));
        await refreshCart();
        return false;
      }
    },
    [flash, refreshCart],
  );

  const value = useMemo<CartContextValue>(
    () => ({
      cartItems: cart.items,
      cartTotal: cart.subtotal,
      cartCount: cart.itemCount,
      addToCart: (product, qty = 1) => run(() => api.post<Cart>('/api/cart/items', { productId: product.id, qty })),
      removeFromCart: async (id) => {
        await run(() => api.delete<Cart>(`/api/cart/items/${id}`));
      },
      updateCartQty: async (id, qty) => {
        if (qty < 1) return;
        await run(() => api.put<Cart>(`/api/cart/items/${id}`, { qty }));
      },
      clearCart: async () => {
        await run(() => api.delete<Cart>('/api/cart'));
      },
      refreshCart,
      shippingAddress,
      saveShippingAddress: setShippingAddress,
      paymentMethod,
      savePaymentMethod: setPaymentMethod,
      clearCheckoutData: () => {
        setShippingAddress({});
        setPaymentMethod(null);
        localStorage.removeItem('shippingAddress');
        localStorage.removeItem('paymentMethod');
      },
    }),
    [cart, run, refreshCart, shippingAddress, paymentMethod],
  );

  return (
    <CartContext.Provider value={value}>
      {children}
      {notice && (
        <div role="alert" className="fixed bottom-4 right-4 z-50 max-w-sm rounded-xl bg-gray-900 px-4 py-3 text-sm text-white shadow-lg">
          {notice}
        </div>
      )}
    </CartContext.Provider>
  );
};

export const useCart = (): CartContextValue => {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside <CartProvider>');
  return ctx;
};
