const STEPS = ['Cart', 'Checkout', 'Payment', 'Place Order'];

/** Four-step progress bar; `current` is 1-based and earlier steps render as done. */
const CheckoutProgress = ({ current }: { current: 3 | 4 }) => (
    <div className="overflow-x-auto scrollbar-hide mb-8 sm:mb-10 pb-2">
        <div className="flex items-center justify-center min-w-[34rem] sm:min-w-0 space-x-3 md:space-x-6">
            {STEPS.map((label, index) => {
                const n = index + 1;
                const reached = n <= current;
                return (
                    <div key={label} className="flex items-center">
                        <div className="flex flex-col items-center">
                            <div className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-bold ${reached ? 'bg-blue-600 text-white' : 'bg-gray-200 text-gray-500'}`}>{n}</div>
                            <span className={`text-xs mt-1 font-semibold whitespace-nowrap ${n === current ? 'text-gray-900 border-b-2 border-gray-900 pb-0.5' : reached ? 'text-blue-600' : 'text-gray-400'}`}>{label}</span>
                        </div>
                        {index < STEPS.length - 1 && <div className={`w-10 md:w-16 h-0.5 mx-1 ${n < current ? 'bg-blue-600' : 'bg-gray-200'}`} />}
                    </div>
                );
            })}
        </div>
    </div>
);

export default CheckoutProgress;
