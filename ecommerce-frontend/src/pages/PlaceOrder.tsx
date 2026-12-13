import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { errorMessage } from '../api';
import CheckoutProgress from '../components/CheckoutProgress';
import OrderSummaryBox from '../components/OrderSummaryBox';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useQuote } from '../hooks/useQuote';
import type { CheckoutResult } from '../types';

const PaymentLabels = { stripe: 'Card (Stripe test mode)', cod: 'Cash on Delivery' } as const;

const PlaceOrder = () => {
    const { cartItems, shippingAddress, paymentMethod, refreshCart, clearCheckoutData } = useCart();
    const { user } = useAuth();
    const quote = useQuote();
    const navigate = useNavigate();
    const [isPlacing, setIsPlacing] = useState(false);
    const [error, setError] = useState('');

    // Wait for the cart to load before deciding it is empty.
    const [cartLoaded, setCartLoaded] = useState(false);
    useEffect(() => {
        void refreshCart().finally(() => setCartLoaded(true));
    }, [refreshCart]);

    useEffect(() => {
        if (!shippingAddress.shippingAddressLine) navigate('/shipping');
        else if (!paymentMethod) navigate('/payment');
        else if (cartLoaded && cartItems.length === 0 && !isPlacing) navigate('/cart');
    }, [shippingAddress.shippingAddressLine, paymentMethod, cartLoaded, cartItems.length, isPlacing, navigate]);

    if (!paymentMethod || !shippingAddress.shippingAddressLine) return null;

    const handlePlaceOrder = async () => {
        setIsPlacing(true);
        setError('');
        try {
            // Only the address, payment method and promo code are sent. Items and every price come from the server.
            const { data } = await api.post<CheckoutResult>('/api/orders', {
                shippingAddress,
                paymentMethod,
                promoCode: shippingAddress.promoCode || null,
            });
            if (data.checkoutUrl) {
                window.location.assign(data.checkoutUrl); // hand over to Stripe's hosted payment page
                return;
            }
            sessionStorage.setItem('lastOrder', JSON.stringify(data.order));
            clearCheckoutData();
            await refreshCart();
            navigate('/order-confirmation', { state: { order: data.order } });
        } catch (err) {
            setError(errorMessage(err, 'Failed to place order. Please try again.'));
            setIsPlacing(false);
            void refreshCart();
        }
    };

    return (
        <div className="max-w-7xl mx-auto px-4 py-6 sm:py-8">
            <CheckoutProgress current={4} />

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 lg:gap-8">
                <div className="lg:col-span-2 space-y-6">
                    <div className="bg-white p-6 rounded-xl border shadow-sm">
                        <div className="flex items-center justify-between gap-3 mb-3">
                            <h2 className="text-lg font-bold">Shipping Details</h2>
                            <Link to="/shipping" className="text-blue-600 text-sm font-semibold hover:underline">Edit</Link>
                        </div>
                        <div className="text-sm text-gray-600 space-y-1">
                            <p><strong>Name:</strong> {shippingAddress.firstName} {shippingAddress.lastName}</p>
                            <p><strong>Email:</strong> {shippingAddress.email}</p>
                            <p><strong>Address:</strong> {shippingAddress.shippingAddressLine}, {shippingAddress.shippingCity}, {shippingAddress.shippingPostalCode}, {shippingAddress.shippingCountry}</p>
                            <p><strong>Method:</strong> {shippingAddress.shippingMethod || 'Standard'}</p>
                        </div>
                    </div>

                    <div className="bg-white p-6 rounded-xl border shadow-sm">
                        <div className="flex items-center justify-between mb-3">
                            <h2 className="text-lg font-bold">Payment Method</h2>
                            <Link to="/payment" className="text-blue-600 text-sm font-semibold hover:underline">Edit</Link>
                        </div>
                        <p className="text-sm text-gray-600">{PaymentLabels[paymentMethod]}</p>
                        {paymentMethod === 'stripe' && (
                            <p className="mt-1 text-xs text-gray-500">After you place the order you will be redirected to Stripe to complete payment.</p>
                        )}
                    </div>

                    <div className="bg-white p-6 rounded-xl border shadow-sm">
                        <h2 className="text-lg font-bold mb-4">Order Items</h2>
                        {cartItems.map((item) => (
                            <div key={item.id} className="flex items-start sm:items-center justify-between gap-3 py-3 border-b last:border-0 min-w-0">
                                <div className="flex items-center gap-3 sm:gap-4 min-w-0">
                                    <img src={item.imageUrl ?? undefined} alt={item.name} className="w-14 h-14 object-cover rounded-lg border" />
                                    <div className="min-w-0">
                                        <Link to={`/product/${item.id}`} className="text-blue-600 hover:underline font-medium text-sm line-clamp-2">{item.name}</Link>
                                        <p className="text-xs text-gray-500">Qty: {item.qty}</p>
                                    </div>
                                </div>
                                <span className="font-bold text-sm whitespace-nowrap">€{(item.qty * item.price).toFixed(2)}</span>
                            </div>
                        ))}
                    </div>
                </div>

                <div className="lg:col-span-1">
                    <OrderSummaryBox items={cartItems} quote={quote} />

                    {error && <div role="alert" className="mt-4 bg-red-50 border border-red-200 p-3 rounded-lg text-sm text-red-600">{error}</div>}

                    {user ? (
                        <div className="mt-4 bg-green-50 border border-green-200 p-3 rounded-lg text-sm text-green-700">Signed in as <strong>{user.name}</strong></div>
                    ) : (
                        <div className="mt-4 bg-blue-50 border border-blue-200 p-4 rounded-lg text-sm text-blue-700">
                            <p className="mb-2">Checking out as <strong>Guest</strong></p>
                            <p className="text-xs text-blue-600">
                                <Link to="/login" className="font-semibold underline">Sign in</Link> to track your orders and view order history.
                            </p>
                        </div>
                    )}

                    <button onClick={() => void handlePlaceOrder()} disabled={isPlacing || !quote}
                        className={`w-full py-4 rounded-xl font-bold mt-6 transition ${isPlacing || !quote ? 'bg-gray-400 cursor-not-allowed text-white' : 'bg-blue-600 hover:bg-blue-700 text-white'}`}>
                        {isPlacing ? 'Processing...' : paymentMethod === 'stripe' ? 'Place Order & Pay' : user ? 'Place Order' : 'Place Order as Guest'}
                    </button>
                </div>
            </div>
        </div>
    );
};

export default PlaceOrder;
