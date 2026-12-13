import { useEffect, useState, type ChangeEventHandler, type FormEvent, type InputHTMLAttributes } from 'react';
import { useNavigate } from 'react-router-dom';
import api, { errorMessage } from '../api';
import { useCart } from '../context/CartContext';
import type { Quote } from '../types';

interface InputFieldProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'onChange'> {
    label: string;
    value: string;
    onChange: ChangeEventHandler<HTMLInputElement>;
    error?: string;
}

// Defined outside the page component so inputs keep focus while typing.
const InputField = ({ label, value, onChange, error, type = 'text', ...rest }: InputFieldProps) => (
    <div>
        <label className="block text-gray-700 font-semibold mb-2 text-sm">{label} *</label>
        <input type={type} value={value} onChange={onChange}
            className={`w-full p-3 border rounded-xl focus:ring-2 focus:ring-blue-600 outline-none text-sm transition ${error ? 'border-red-500 bg-red-50' : 'border-gray-300'}`} {...rest} />
        {error && <p className="text-red-500 text-xs mt-1">{error}</p>}
    </div>
);

const ShippingPage = () => {
    const { shippingAddress, saveShippingAddress, cartItems, cartTotal } = useCart();
    const navigate = useNavigate();

    // Contact
    const [firstName, setFirstName] = useState(shippingAddress.firstName || '');
    const [lastName, setLastName] = useState(shippingAddress.lastName || '');
    const [email, setEmail] = useState(shippingAddress.email || '');
    const [confirmEmail, setConfirmEmail] = useState(shippingAddress.confirmEmail || '');
    const [phone, setPhone] = useState(shippingAddress.phone || '');

    // Shipping Address
    const [shippingAddressLine, setShippingAddressLine] = useState(shippingAddress.shippingAddressLine || '');
    const [shippingApt, setShippingApt] = useState(shippingAddress.shippingApt || '');
    const [shippingCity, setShippingCity] = useState(shippingAddress.shippingCity || '');
    const [shippingState, setShippingState] = useState(shippingAddress.shippingState || '');
    const [shippingPostalCode, setShippingPostalCode] = useState(shippingAddress.shippingPostalCode || '');
    const [shippingCountry, setShippingCountry] = useState(shippingAddress.shippingCountry || '');

    // Billing Address
    const [billingSameAsShipping, setBillingSameAsShipping] = useState(
        shippingAddress.billingSameAsShipping !== undefined ? shippingAddress.billingSameAsShipping : true
    );
    const [billingAddressLine, setBillingAddressLine] = useState(shippingAddress.billingAddressLine || '');
    const [billingApt, setBillingApt] = useState(shippingAddress.billingApt || '');
    const [billingCity, setBillingCity] = useState(shippingAddress.billingCity || '');
    const [billingState, setBillingState] = useState(shippingAddress.billingState || '');
    const [billingPostalCode, setBillingPostalCode] = useState(shippingAddress.billingPostalCode || '');
    const [billingCountry, setBillingCountry] = useState(shippingAddress.billingCountry || '');

    // Shipping Method
    const [shippingMethod, setShippingMethod] = useState(shippingAddress.shippingMethod || 'Standard');

    // Promo + totals. Every number comes from the server (GET /api/cart/quote) so the browser cannot set prices.
    const [promoInput, setPromoInput] = useState(shippingAddress.promoCode || '');
    const [appliedPromo, setAppliedPromo] = useState<string | null>(shippingAddress.promoCode || null);
    const [promoMessage, setPromoMessage] = useState('');
    const [quote, setQuote] = useState<Quote | null>(null);

    // Errors
    const [errors, setErrors] = useState<Record<string, string>>({});

    useEffect(() => {
        let active = true;
        api.get<Quote>('/api/cart/quote', { params: { shippingMethod, promoCode: appliedPromo || undefined } })
            .then(({ data }) => active && setQuote(data))
            .catch(() => active && setQuote(null));
        return () => {
            active = false;
        };
    }, [shippingMethod, appliedPromo, cartTotal]);

    const applyPromoCode = async () => {
        const code = promoInput.trim();
        if (!code) {
            setAppliedPromo(null);
            setPromoMessage('');
            return;
        }
        try {
            const { data } = await api.get<Quote>('/api/cart/quote', { params: { shippingMethod, promoCode: code } });
            setAppliedPromo(data.promoCode);
            setPromoMessage(data.promoMessage || 'Promo applied');
            setQuote(data);
        } catch (error) {
            setAppliedPromo(null);
            setPromoMessage(errorMessage(error, 'Invalid promo code'));
        }
    };

    const discountAmount = quote?.discount ?? 0;
    const finalShippingCost = quote?.shippingCost ?? 0;
    const finalTotal = quote?.total ?? cartTotal;
    const promoApplied = appliedPromo !== null;

    const getDeliveryEstimate = (method: string) => {
        const today = new Date();
        let min: number, max: number;
        if (method === 'Expedited') { min = 1; max = 2; }
        else if (method === 'Economy') { min = 5; max = 8; }
        else { min = 3; max = 5; }
        const start = new Date(today); start.setDate(today.getDate() + min);
        const end = new Date(today); end.setDate(today.getDate() + max);
        return `${start.toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })} - ${end.toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })}`;
    };

    const handleBillingSameToggle = (checked: boolean) => {
        setBillingSameAsShipping(checked);
        if (checked) {
            setBillingAddressLine(shippingAddressLine);
            setBillingApt(shippingApt);
            setBillingCity(shippingCity);
            setBillingState(shippingState);
            setBillingPostalCode(shippingPostalCode);
            setBillingCountry(shippingCountry);
        }
    };

    const validateForm = () => {
        const e: Record<string, string> = {};
        if (!firstName.trim()) e.firstName = 'Required';
        if (!lastName.trim()) e.lastName = 'Required';
        if (!email.trim() || !/\S+@\S+\.\S+/.test(email)) e.email = 'Valid email required';
        if (email !== confirmEmail) e.confirmEmail = 'Emails do not match';
        if (!phone.trim()) e.phone = 'Required';
        if (!shippingAddressLine.trim()) e.shippingAddressLine = 'Required';
        if (!shippingCity.trim()) e.shippingCity = 'Required';
        if (!shippingState.trim()) e.shippingState = 'Required';
        if (!shippingPostalCode.trim()) e.shippingPostalCode = 'Required';
        if (!shippingCountry.trim()) e.shippingCountry = 'Required';

        if (!billingSameAsShipping) {
            if (!billingAddressLine.trim()) e.billingAddressLine = 'Required';
            if (!billingCity.trim()) e.billingCity = 'Required';
            if (!billingState.trim()) e.billingState = 'Required';
            if (!billingPostalCode.trim()) e.billingPostalCode = 'Required';
            if (!billingCountry.trim()) e.billingCountry = 'Required';
        }

        setErrors(e);
        return Object.keys(e).length === 0;
    };

    const submitHandler = (e: FormEvent) => {
        e.preventDefault();
        if (validateForm()) {
            saveShippingAddress({
                firstName, lastName, email, phone,
                shippingAddressLine, shippingApt, shippingCity, shippingState, shippingPostalCode, shippingCountry,
                billingSameAsShipping,
                billingAddressLine: billingSameAsShipping ? shippingAddressLine : billingAddressLine,
                billingApt: billingSameAsShipping ? shippingApt : billingApt,
                billingCity: billingSameAsShipping ? shippingCity : billingCity,
                billingState: billingSameAsShipping ? shippingState : billingState,
                billingPostalCode: billingSameAsShipping ? shippingPostalCode : billingPostalCode,
                billingCountry: billingSameAsShipping ? shippingCountry : billingCountry,
                shippingMethod,
                promoCode: appliedPromo
            });
            navigate('/payment');
        } else {
            window.scrollTo(0, 0);
        }
    };

    const europeanCountries = ['Germany', 'United Kingdom', 'France', 'Italy', 'Spain', 'Netherlands', 'Ireland', 'Sweden', 'Austria', 'Belgium'];

    return (
        <div className="max-w-7xl mx-auto px-4 py-6 sm:py-8">
            {/* Progress */}
            <div className="overflow-x-auto scrollbar-hide mb-8 sm:mb-10 pb-2">
                <div className="flex items-center justify-center min-w-[34rem] sm:min-w-0 space-x-3 md:space-x-6">
                    {[{ n: 1, label: 'Cart', done: true }, { n: 2, label: 'Checkout', active: true }, { n: 3, label: 'Payment' }, { n: 4, label: 'Place Order' }].map((step, idx) => (
                        <div key={step.n} className="flex items-center">
                            <div className="flex flex-col items-center">
                                <div className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-bold ${step.done || step.active ? 'bg-blue-600 text-white' : 'bg-gray-200 text-gray-500'}`}>{step.n}</div>
                                <span className={`text-xs mt-1 font-semibold whitespace-nowrap ${step.active ? 'text-gray-900 border-b-2 border-gray-900 pb-0.5' : step.done ? 'text-blue-600' : 'text-gray-400'}`}>{step.label}</span>
                            </div>
                            {idx < 3 && <div className={`w-10 md:w-16 h-0.5 mx-1 ${step.done ? 'bg-blue-600' : 'bg-gray-200'}`} />}
                        </div>
                    ))}
                </div>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 lg:gap-8">
                {/* Form */}
                <div className="lg:col-span-2">
                    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 mb-6">
                        <h1 className="text-2xl md:text-3xl font-extrabold text-gray-900">Checkout</h1>
                        <div className="w-fit bg-green-50 text-green-700 text-sm font-semibold px-4 py-2 rounded-full flex items-center gap-2">
                            <svg className="w-4 h-4" fill="currentColor" viewBox="0 0 20 20">
                                <path fillRule="evenodd" d="M10 9a3 3 0 100-6 3 3 0 000 6zm-7 9a7 7 0 1114 0H3z" clipRule="evenodd" />
                            </svg>
                            Guest checkout available
                        </div>
                    </div>

                    <form onSubmit={submitHandler} className="space-y-8">
                        {/* Contact Information */}
                        <div className="bg-white rounded-xl border border-gray-200 p-4 sm:p-6 shadow-sm">
                            <h2 className="text-lg font-extrabold text-gray-900 mb-4">Contact Information</h2>
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <InputField label="First Name" value={firstName} onChange={(e) => setFirstName(e.target.value)} error={errors.firstName} />
                                <InputField label="Last Name" value={lastName} onChange={(e) => setLastName(e.target.value)} error={errors.lastName} />
                                <InputField label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} error={errors.email} />
                                <InputField label="Confirm Email" type="email" value={confirmEmail} onChange={(e) => setConfirmEmail(e.target.value)} error={errors.confirmEmail} />
                                <div className="md:col-span-2">
                                    <InputField label="Phone" type="tel" value={phone} onChange={(e) => setPhone(e.target.value)} error={errors.phone} />
                                </div>
                            </div>
                        </div>

                        {/* Shipping Address */}
                        <div className="bg-white rounded-xl border border-gray-200 p-4 sm:p-6 shadow-sm">
                            <h2 className="text-lg font-extrabold text-gray-900 mb-4">Shipping Address</h2>
                            <div className="space-y-4">
                                <InputField label="Street Address" value={shippingAddressLine} onChange={(e) => setShippingAddressLine(e.target.value)} error={errors.shippingAddressLine} />
                                <div>
                                    <label className="block text-gray-700 font-semibold mb-2 text-sm">Apt / Suite / Floor (Optional)</label>
                                    <input type="text" value={shippingApt} onChange={(e) => setShippingApt(e.target.value)}
                                        className="w-full p-3 border border-gray-300 rounded-xl focus:ring-2 focus:ring-blue-600 outline-none text-sm" />
                                </div>
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                    <InputField label="City" value={shippingCity} onChange={(e) => setShippingCity(e.target.value)} error={errors.shippingCity} />
                                    <InputField label="State/Province" value={shippingState} onChange={(e) => setShippingState(e.target.value)} error={errors.shippingState} />
                                </div>
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                    <InputField label="Postal Code" value={shippingPostalCode} onChange={(e) => setShippingPostalCode(e.target.value)} error={errors.shippingPostalCode} />
                                    <div>
                                        <label className="block text-gray-700 font-semibold mb-2 text-sm">Country *</label>
                                        <select value={shippingCountry} onChange={(e) => setShippingCountry(e.target.value)}
                                            className={`w-full p-3 border rounded-xl focus:ring-2 focus:ring-blue-600 outline-none text-sm ${errors.shippingCountry ? 'border-red-500 bg-red-50' : 'border-gray-300'}`}>
                                            <option value="">Select Country</option>
                                            {europeanCountries.map(c => <option key={c} value={c}>{c}</option>)}
                                        </select>
                                        {errors.shippingCountry && <p className="text-red-500 text-xs mt-1">{errors.shippingCountry}</p>}
                                    </div>
                                </div>
                            </div>
                        </div>

                        {/* Billing Address */}
                        <div className="bg-white rounded-xl border border-gray-200 p-4 sm:p-6 shadow-sm">
                            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 mb-4">
                                <h2 className="text-lg font-extrabold text-gray-900">Billing Address</h2>
                                <label className="flex items-center gap-2 cursor-pointer">
                                    <input
                                        type="checkbox"
                                        checked={billingSameAsShipping}
                                        onChange={(e) => handleBillingSameToggle(e.target.checked)}
                                        className="w-5 h-5 text-blue-600 rounded focus:ring-blue-500"
                                    />
                                    <span className="text-sm text-gray-700 font-medium">Same as shipping</span>
                                </label>
                            </div>

                            {!billingSameAsShipping && (
                                <div className="space-y-4 mt-4">
                                    <InputField label="Street Address" value={billingAddressLine} onChange={(e) => setBillingAddressLine(e.target.value)} error={errors.billingAddressLine} />
                                    <div>
                                        <label className="block text-gray-700 font-semibold mb-2 text-sm">Apt / Suite / Floor (Optional)</label>
                                        <input type="text" value={billingApt} onChange={(e) => setBillingApt(e.target.value)}
                                            className="w-full p-3 border border-gray-300 rounded-xl focus:ring-2 focus:ring-blue-600 outline-none text-sm" />
                                    </div>
                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        <InputField label="City" value={billingCity} onChange={(e) => setBillingCity(e.target.value)} error={errors.billingCity} />
                                        <InputField label="State/Province" value={billingState} onChange={(e) => setBillingState(e.target.value)} error={errors.billingState} />
                                    </div>
                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        <InputField label="Postal Code" value={billingPostalCode} onChange={(e) => setBillingPostalCode(e.target.value)} error={errors.billingPostalCode} />
                                        <div>
                                            <label className="block text-gray-700 font-semibold mb-2 text-sm">Country *</label>
                                            <select value={billingCountry} onChange={(e) => setBillingCountry(e.target.value)}
                                                className={`w-full p-3 border rounded-xl focus:ring-2 focus:ring-blue-600 outline-none text-sm ${errors.billingCountry ? 'border-red-500 bg-red-50' : 'border-gray-300'}`}>
                                                <option value="">Select Country</option>
                                                {europeanCountries.map(c => <option key={c} value={c}>{c}</option>)}
                                            </select>
                                            {errors.billingCountry && <p className="text-red-500 text-xs mt-1">{errors.billingCountry}</p>}
                                        </div>
                                    </div>
                                </div>
                            )}
                        </div>

                        {/* Shipping Method */}
                        <div className="bg-white rounded-xl border border-gray-200 p-4 sm:p-6 shadow-sm">
                            <h2 className="text-lg font-extrabold text-gray-900 mb-4">Delivery Method</h2>
                            <div className="space-y-3">
                                {[
                                    { method: 'Standard', price: 5, label: 'Standard Shipping' },
                                    { method: 'Expedited', price: 15, label: 'Expedited Shipping' },
                                    { method: 'Economy', price: 0, label: 'Economy (Free)' }
                                ].map(({ method, price, label }) => (
                                    <label key={method} className={`flex items-center justify-between p-4 border rounded-xl cursor-pointer transition ${shippingMethod === method ? 'border-blue-600 bg-blue-50' : 'border-gray-200 hover:border-blue-300'}`}>
                                        <div className="flex items-center gap-3">
                                            <input type="radio" checked={shippingMethod === method}
                                                onChange={() => setShippingMethod(method)}
                                                className="w-4 h-4 text-blue-600" />
                                            <div>
                                                <span className="block font-bold text-gray-900 text-sm">{label}</span>
                                                <span className="block text-xs text-gray-500">Arrives {getDeliveryEstimate(method)}</span>
                                            </div>
                                        </div>
                                        <span className={`font-bold text-sm ${price === 0 ? 'text-green-600' : ''}`}>
                                            {price === 0 ? 'FREE' : `€${price.toFixed(2)}`}
                                        </span>
                                    </label>
                                ))}
                            </div>
                        </div>

                        {/* Promo Code */}
                        <div className="bg-white rounded-xl border border-gray-200 p-4 sm:p-6 shadow-sm">
                            <h2 className="text-lg font-extrabold text-gray-900 mb-4">Promo Code</h2>
                            <div className="flex flex-col sm:flex-row gap-3">
                                <input type="text" value={promoInput} onChange={(e) => setPromoInput(e.target.value)}
                                    className="flex-1 p-3 border border-gray-300 rounded-xl text-sm focus:ring-2 focus:ring-blue-600 outline-none" placeholder="WELCOME10, SAVE20, FREESHIP" />
                                <button type="button" onClick={() => void applyPromoCode()} className="px-6 py-3 bg-gray-800 text-white rounded-xl font-semibold text-sm hover:bg-gray-900 transition">Apply</button>
                            </div>
                            {promoMessage && <p className={`text-sm mt-2 ${promoApplied ? 'text-green-600' : 'text-red-500'}`}>{promoMessage}</p>}
                        </div>

                        <button type="submit" className="w-full bg-blue-600 text-white py-4 rounded-xl font-extrabold text-lg hover:bg-blue-700 transition shadow-md flex items-center justify-center gap-2">
                            Continue to Payment
                            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 5l7 7-7 7" />
                            </svg>
                        </button>
                    </form>
                </div>

                {/* Order Summary Sidebar */}
                <div className="lg:col-span-1">
                    <div className="bg-gray-50 rounded-xl border border-gray-200 lg:sticky lg:top-24 p-4 sm:p-6">
                        <h2 className="text-xl font-extrabold text-gray-900 mb-4">Order Summary</h2>
                        <div className="space-y-3 mb-6 max-h-60 overflow-y-auto">
                            {cartItems.map((item) => (
                                <div key={item.id} className="flex gap-3">
                                    <div className="relative flex-shrink-0">
                                        <img src={item.imageUrl ?? undefined} alt={item.name} className="w-14 h-14 object-cover rounded-lg border" />
                                        <span className="absolute -top-1.5 -right-1.5 bg-gray-700 text-white text-xs font-bold w-5 h-5 flex items-center justify-center rounded-full">{item.qty || 1}</span>
                                    </div>
                                    <div className="flex-1 min-w-0">
                                        <h3 className="text-sm font-bold text-gray-800 truncate">{item.name}</h3>
                                        <p className="text-sm text-gray-500">€{Number(item.price).toFixed(2)}</p>
                                    </div>
                                </div>
                            ))}
                        </div>
                        <div className="border-t pt-4 space-y-2 text-sm">
                            <div className="flex justify-between"><span className="text-gray-600">Subtotal</span><span className="font-semibold">€{cartTotal.toFixed(2)}</span></div>
                            {discountAmount > 0 && <div className="flex justify-between text-green-600"><span>Discount</span><span>-€{discountAmount.toFixed(2)}</span></div>}
                            <div className="flex justify-between"><span className="text-gray-600">Shipping</span><span className={`font-semibold ${finalShippingCost === 0 ? 'text-green-600' : ''}`}>{finalShippingCost === 0 ? 'FREE' : `€${finalShippingCost.toFixed(2)}`}</span></div>
                            {quote && <div className="flex justify-between"><span className="text-gray-600">Tax (15%)</span><span className="font-semibold">€{quote.tax.toFixed(2)}</span></div>}
                        </div>
                        <div className="border-t pt-4 mt-3 flex justify-between">
                            <span className="text-lg font-extrabold">Total</span>
                            <span className="text-2xl font-extrabold">€{finalTotal.toFixed(2)}</span>
                        </div>

                        {/* Trust Badges */}
                        <div className="mt-6 pt-4 border-t border-gray-200">
                            <div className="flex justify-center gap-6 text-gray-400 text-sm">
                                <div className="flex flex-col items-center gap-1">
                                    <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
                                    </svg>
                                    <span className="text-xs">Secure</span>
                                </div>
                                <div className="flex flex-col items-center gap-1">
                                    <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M3 10h18M7 15h1m4 0h1m-7 4h12a3 3 0 003-3V8a3 3 0 00-3-3H6a3 3 0 00-3 3v8a3 3 0 003 3z" />
                                    </svg>
                                    <span className="text-xs">Encrypted</span>
                                </div>
                                <div className="flex flex-col items-center gap-1">
                                    <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
                                    </svg>
                                    <span className="text-xs">Protected</span>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default ShippingPage;
