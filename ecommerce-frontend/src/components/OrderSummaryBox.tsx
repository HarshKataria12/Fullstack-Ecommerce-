import type { CartItem, Quote } from '../types';

const euro = (n: number) => `€${n.toFixed(2)}`;

/** Item list + server-computed totals, shared by the payment and place-order steps. */
const OrderSummaryBox = ({ items, quote }: { items: CartItem[]; quote: Quote | null }) => (
    <div className="bg-gray-50 rounded-xl border border-gray-200 lg:sticky lg:top-24 p-4 sm:p-6">
        <h2 className="text-xl font-extrabold text-gray-900 mb-4">Order Summary</h2>
        <div className="space-y-3 mb-4 max-h-52 overflow-y-auto">
            {items.map((item) => (
                <div key={item.id} className="flex gap-3 min-w-0">
                    <div className="relative flex-shrink-0">
                        <img src={item.imageUrl ?? undefined} alt={item.name} className="w-14 h-14 object-cover rounded-lg border" />
                        <span className="absolute -top-1.5 -right-1.5 bg-gray-700 text-white text-xs font-bold w-5 h-5 flex items-center justify-center rounded-full">{item.qty}</span>
                    </div>
                    <div className="flex-1 min-w-0">
                        <h3 className="text-sm font-bold text-gray-800 truncate">{item.name}</h3>
                        <p className="text-sm text-gray-500">{euro(item.price)}</p>
                    </div>
                </div>
            ))}
        </div>
        {quote ? (
            <>
                <div className="border-t pt-4 space-y-2 text-sm">
                    <div className="flex justify-between gap-4"><span className="text-gray-600">Subtotal</span><span className="font-semibold">{euro(quote.subtotal)}</span></div>
                    {quote.discount > 0 && <div className="flex justify-between gap-4 text-green-600"><span>Discount</span><span>-{euro(quote.discount)}</span></div>}
                    <div className="flex justify-between gap-4"><span className="text-gray-600">Shipping</span><span>{quote.shippingCost === 0 ? 'FREE' : euro(quote.shippingCost)}</span></div>
                    <div className="flex justify-between gap-4"><span className="text-gray-600">Tax (15%)</span><span>{euro(quote.tax)}</span></div>
                </div>
                <div className="border-t pt-4 mt-3 flex justify-between gap-4">
                    <span className="text-lg font-extrabold">Total</span>
                    <span className="text-2xl font-extrabold">{euro(quote.total)}</span>
                </div>
            </>
        ) : (
            <p className="border-t pt-4 text-sm text-gray-500">Calculating totals…</p>
        )}
    </div>
);

export default OrderSummaryBox;
