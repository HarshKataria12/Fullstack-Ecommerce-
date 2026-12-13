import { useEffect, useState } from 'react';
import api from '../api';
import { useCart } from '../context/CartContext';
import type { Quote } from '../types';

/** Server-computed totals (shipping, promo, tax) for the saved shipping choice. */
export const useQuote = (): Quote | null => {
  const { shippingAddress, cartTotal } = useCart();
  const [quote, setQuote] = useState<Quote | null>(null);
  const shippingMethod = shippingAddress.shippingMethod || 'Standard';
  const promoCode = shippingAddress.promoCode || undefined;

  useEffect(() => {
    let active = true;
    api
      .get<Quote>('/api/cart/quote', { params: { shippingMethod, promoCode } })
      .then(({ data }) => active && setQuote(data))
      .catch(() => active && setQuote(null));
    return () => {
      active = false;
    };
  }, [shippingMethod, promoCode, cartTotal]);

  return quote;
};
