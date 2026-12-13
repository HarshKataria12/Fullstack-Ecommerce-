import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle, Clock } from 'lucide-react';
import api, { errorMessage } from '../api';
import { useCart } from '../context/CartContext';
import type { Order } from '../types';

const readStoredOrder = (): Order | null => {
    try {
        return JSON.parse(sessionStorage.getItem('lastOrder') || 'null');
    } catch {
        return null;
    }
};

const OrderConfirmation = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const [params] = useSearchParams();
    const sessionId = params.get('session_id');
    const { refreshCart, clearCheckoutData } = useCart();

    const [order, setOrder] = useState<Order | null>((location.state as { order?: Order } | null)?.order ?? null);
    const [error, setError] = useState('');

    const confirm = useCallback(async () => {
        if (!sessionId) return;
        setError('');
        try {
            // Coming back from Stripe: ask the server for the real payment state (it checks with Stripe).
            const { data } = await api.get<Order>('/api/payments/confirm', { params: { session_id: sessionId } });
            setOrder(data);
            if (data.paymentStatus === 'paid') {
                sessionStorage.setItem('lastOrder', JSON.stringify(data));
                clearCheckoutData();
            }
            await refreshCart();
        } catch (err) {
            setError(errorMessage(err, 'We could not confirm your payment yet.'));
        }
    }, [sessionId, refreshCart, clearCheckoutData]);

    useEffect(() => {
        if (sessionId) {
            void confirm();
        } else if (!order) {
            const stored = readStoredOrder();
            if (stored) setOrder(stored);
            else navigate('/');
        }
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [sessionId]);

    if (error) return (
        <div className="max-w-xl mx-auto px-4 py-12 text-center">
            <p role="alert" className="text-red-600 mb-4">{error}</p>
            <button onClick={() => void confirm()} className="bg-blue-600 text-white px-5 py-2.5 rounded-xl font-semibold">Try again</button>
        </div>
    );

    if (!order) return (
        <div className="flex justify-center items-center h-64">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
        </div>
    );

    const awaitingPayment = order.paymentMethod === 'stripe' && order.paymentStatus === 'pending';
    const paymentFailed = order.paymentStatus === 'failed';

    return (
        <div className="max-w-3xl mx-auto px-4 py-6 sm:py-8">
            <div className="text-center mb-8">
                <div className={`inline-flex items-center justify-center w-20 h-20 rounded-full mb-4 ${awaitingPayment ? 'bg-amber-100' : paymentFailed ? 'bg-red-100' : 'bg-green-100'}`}>
                    {awaitingPayment ? <Clock className="w-10 h-10 text-amber-600" /> : <CheckCircle className={`w-10 h-10 ${paymentFailed ? 'text-red-600' : 'text-green-600'}`} />}
                </div>
                <h1 className="text-2xl sm:text-3xl font-extrabold text-gray-900 mb-2">
                    {awaitingPayment ? 'Waiting for payment' : paymentFailed ? 'Payment not completed' : 'Order Confirmed!'}
                </h1>
                {!awaitingPayment && !paymentFailed && <p className="text-gray-600 text-lg">Thank you for your purchase</p>}
                <p className="text-gray-500 mt-1">Order #: <strong className="text-blue-600">{order.orderNumber}</strong></p>
                <p className="text-sm text-gray-400 mt-1">
                    {new Date(order.createdAt).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' })}
                </p>
                {awaitingPayment && (
                    <button onClick={() => void confirm()} className="mt-4 bg-blue-600 text-white px-5 py-2.5 rounded-xl font-semibold hover:bg-blue-700">Check payment status</button>
                )}
            </div>

            <div className="bg-white rounded-xl border p-6 mb-6">
                <h2 className="text-lg font-bold mb-4">Order Summary</h2>
                <div className="space-y-3 mb-4 pb-4 border-b">
                    {order.items.map((item) => (
                        <div key={item.id} className="flex justify-between items-center">
                            <div className="flex items-center gap-3">
                                <span className="text-gray-500 text-sm">{item.quantity}x</span>
                                <span className="font-medium text-sm">{item.productName}</span>
                            </div>
                            <span className="text-sm">€{(item.quantity * item.price).toFixed(2)}</span>
                        </div>
                    ))}
                </div>
                <div className="space-y-2 text-sm">
                    <div className="flex justify-between text-gray-600"><span>Subtotal</span><span>€{order.subtotal.toFixed(2)}</span></div>
                    <div className="flex justify-between text-gray-600"><span>Shipping</span><span>{order.shippingCost === 0 ? 'FREE' : `€${order.shippingCost.toFixed(2)}`}</span></div>
                    {order.tax > 0 && <div className="flex justify-between text-gray-600"><span>Tax</span><span>€{order.tax.toFixed(2)}</span></div>}
                    {order.discount > 0 && <div className="flex justify-between text-green-600"><span>Discount</span><span>-€{order.discount.toFixed(2)}</span></div>}
                    <div className="flex justify-between font-bold text-xl pt-2 border-t"><span>Total</span><span className="text-blue-600">€{order.total.toFixed(2)}</span></div>
                </div>
            </div>

            <div className="bg-white rounded-xl border p-6 mb-6">
                <h2 className="text-lg font-bold mb-3">Shipping To</h2>
                <div className="text-sm text-gray-600 space-y-1">
                    <p className="font-medium text-gray-900">{order.shippingAddress.firstName} {order.shippingAddress.lastName}</p>
                    <p>{order.shippingAddress.shippingAddressLine}</p>
                    <p>{order.shippingAddress.shippingCity}, {order.shippingAddress.shippingState} {order.shippingAddress.shippingPostalCode}</p>
                    <p>{order.shippingAddress.shippingCountry}</p>
                </div>
            </div>

            <div className="bg-white rounded-xl border p-6 mb-6">
                <h2 className="text-lg font-bold mb-3">Payment</h2>
                <p className="text-sm text-gray-600">
                    {order.paymentMethodLabel}
                    {order.paymentMethod === 'stripe' && ' — Stripe test mode, no real money charged'}
                </p>
                <p className={`mt-2 text-sm font-semibold ${order.paymentStatus === 'paid' ? 'text-green-700' : paymentFailed ? 'text-red-600' : 'text-amber-700'}`}>
                    Status: {order.paymentStatus}
                </p>
            </div>

            <div className="flex flex-col sm:flex-row gap-3 sm:gap-4">
                <Link to="/my-orders" className="flex-1 text-center bg-white border border-gray-200 text-gray-700 py-3.5 rounded-xl font-bold hover:bg-gray-50 transition">View My Orders</Link>
                <Link to="/" className="flex-1 text-center bg-blue-600 text-white py-3.5 rounded-xl font-bold hover:bg-blue-700 transition">Continue Shopping</Link>
            </div>
        </div>
    );
};

export default OrderConfirmation;
