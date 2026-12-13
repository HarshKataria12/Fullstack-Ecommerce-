import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import api from '../api';
import CheckoutProgress from '../components/CheckoutProgress';
import OrderSummaryBox from '../components/OrderSummaryBox';
import { useCart } from '../context/CartContext';
import { useQuote } from '../hooks/useQuote';
import type { PaymentConfig, PaymentMethodCode } from '../types';

const PaymentPage = () => {
    const { shippingAddress, savePaymentMethod, cartItems, refreshCart } = useCart();
    const quote = useQuote();
    const navigate = useNavigate();
    const [params] = useSearchParams();
    const canceledSession = params.get('canceled') ? params.get('session_id') : null;

    const [config, setConfig] = useState<PaymentConfig | null>(null);
    const [configError, setConfigError] = useState('');
    const [selected, setSelected] = useState<PaymentMethodCode | ''>('');
    const [canceledNotice, setCanceledNotice] = useState('');

    useEffect(() => {
        if (!shippingAddress.shippingAddressLine) {
            navigate('/shipping');
            return;
        }
        let active = true;
        api.get<PaymentConfig>('/api/payments/config')
            .then(({ data }) => {
                if (!active) return;
                setConfig(data);
                setSelected(data.stripeEnabled ? 'stripe' : 'cod');
            })
            .catch(() => active && setConfigError('Could not load payment options. Check that the backend is running.'));
        return () => {
            active = false;
        };
    }, [shippingAddress.shippingAddressLine, navigate]);

    // Back from Stripe via "Cancel": release the reserved stock; the cart is still saved.
    useEffect(() => {
        if (!canceledSession) return;
        let active = true;
        api.post<{ message: string }>('/api/payments/cancel', null, { params: { session_id: canceledSession } })
            .then(({ data }) => active && setCanceledNotice(data.message))
            .catch(() => active && setCanceledNotice('Payment was cancelled.'))
            .finally(() => void refreshCart());
        return () => {
            active = false;
        };
    }, [canceledSession, refreshCart]);

    const handleSubmit = (event: FormEvent) => {
        event.preventDefault();
        if (!selected) return;
        savePaymentMethod(selected);
        navigate('/place-order');
    };

    const option = (code: PaymentMethodCode, disabled: boolean) =>
        `flex items-start p-4 sm:p-5 border rounded-xl transition ${disabled ? 'border-gray-200 bg-gray-50 opacity-60 cursor-not-allowed' : `cursor-pointer ${selected === code ? 'border-blue-600 bg-blue-50' : 'border-gray-200 hover:border-blue-300'}`}`;

    return (
        <div className="max-w-7xl mx-auto px-4 py-6 sm:py-8">
            <CheckoutProgress current={3} />

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 lg:gap-8">
                <div className="lg:col-span-2 min-w-0">
                    <h1 className="text-2xl md:text-3xl font-extrabold text-gray-900 mb-6">Payment Method</h1>
                    <div className="bg-white rounded-xl border border-gray-200 p-4 sm:p-6 shadow-sm">
                        {canceledNotice && (
                            <div role="status" className="mb-5 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">{canceledNotice}</div>
                        )}
                        {configError && (
                            <div role="alert" className="mb-5 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">{configError}</div>
                        )}

                        {!config && !configError ? (
                            <p className="text-sm text-gray-500">Loading payment options…</p>
                        ) : config && (
                            <form onSubmit={handleSubmit} className="space-y-5">
                                <label className={option('stripe', !config.stripeEnabled)}>
                                    <input type="radio" name="paymentMethod" checked={selected === 'stripe'} disabled={!config.stripeEnabled}
                                        onChange={() => setSelected('stripe')} className="w-5 h-5 mt-1 text-blue-600" />
                                    <div className="ml-4 min-w-0">
                                        <span className="font-bold text-gray-900 text-lg">Pay by card</span>
                                        {config.testMode && <span className="ml-2 inline-flex rounded-full bg-amber-100 px-2 py-0.5 text-xs font-bold text-amber-800">STRIPE TEST MODE</span>}
                                        <p className="text-sm text-gray-600 mt-1">
                                            {config.stripeEnabled
                                                ? 'You will be sent to Stripe\'s secure page to pay. Card details never touch this site.'
                                                : 'Card payments are unavailable: the server has no Stripe test key configured.'}
                                        </p>
                                        {config.stripeEnabled && selected === 'stripe' && (
                                            <div role="note" className="mt-3 rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
                                                <strong>Test mode only. No real money is charged.</strong> On the Stripe page use card{' '}
                                                <code className="font-bold">4242 4242 4242 4242</code>, any future expiry date and any 3-digit CVC.
                                            </div>
                                        )}
                                    </div>
                                </label>

                                {config.codEnabled && (
                                    <label className={option('cod', false)}>
                                        <input type="radio" name="paymentMethod" checked={selected === 'cod'}
                                            onChange={() => setSelected('cod')} className="w-5 h-5 mt-1 text-blue-600" />
                                        <div className="ml-4">
                                            <span className="font-bold text-gray-900 text-lg">Cash on Delivery</span>
                                            <p className="text-sm text-gray-600 mt-1">Payment remains pending until the order is delivered.</p>
                                        </div>
                                    </label>
                                )}

                                <Link to="/shipping" className="text-blue-600 hover:text-blue-700 text-sm font-semibold inline-block">← Back to shipping</Link>

                                <button type="submit" disabled={!selected || cartItems.length === 0}
                                    className={`w-full py-3.5 sm:py-4 rounded-xl font-extrabold text-base sm:text-lg transition shadow-md ${!selected || cartItems.length === 0 ? 'bg-gray-400 cursor-not-allowed text-white' : 'bg-blue-600 hover:bg-blue-700 text-white'}`}>
                                    Continue to Place Order →
                                </button>
                            </form>
                        )}
                    </div>
                </div>

                <div className="lg:col-span-1 min-w-0">
                    <OrderSummaryBox items={cartItems} quote={quote} />
                </div>
            </div>
        </div>
    );
};

export default PaymentPage;
