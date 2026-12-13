import type { ReactNode } from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { CartProvider } from './context/CartContext';
import Navbar from './components/Navbar';
import Footer from './components/Footer';
import { ProtectedRoute, AdminRoute } from './components/ProtectedRoute';

import { useAuth } from './context/AuthContext';

import HomePage from './pages/HomePage';
import ProductPage from './pages/ProductPage';
import CartPage from './pages/CartPage';
import CategoriesPage from './pages/CategoriesPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ProfilePage from './pages/ProfilePage';
import MyOrdersPage from './pages/MyOrdersPage';
import ShippingPage from './pages/ShippingPage';
import PaymentPage from './pages/PaymentPage';
import PlaceOrder from './pages/PlaceOrder';
import OrderConfirmation from './pages/OrderConfirmation';
import AdminDashboard from './pages/AdminDashboard';

// Wrapper to redirect admin from customer pages
const CustomerOnly = ({ children }: { children: ReactNode }) => {
    const { user } = useAuth();
    if (user?.role === 'admin') return <Navigate to="/admin" />;
    return children;
};

function AppRoutes() {
    return (
        <Routes>
            {/* Customer pages — admin gets redirected to dashboard */}
            <Route path="/" element={<CustomerOnly><HomePage /></CustomerOnly>} />
            <Route path="/product/:id" element={<CustomerOnly><ProductPage /></CustomerOnly>} />
            <Route path="/cart" element={<CustomerOnly><CartPage /></CustomerOnly>} />
            <Route path="/categories" element={<CustomerOnly><CategoriesPage /></CustomerOnly>} />
            <Route path="/shipping" element={<CustomerOnly><ShippingPage /></CustomerOnly>} />
            <Route path="/payment" element={<CustomerOnly><PaymentPage /></CustomerOnly>} />
            <Route path="/place-order" element={<CustomerOnly><PlaceOrder /></CustomerOnly>} />
            <Route path="/order-confirmation" element={<CustomerOnly><OrderConfirmation /></CustomerOnly>} />

            {/* Auth pages */}
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            {/* Protected — any logged in user */}
            <Route path="/profile" element={<ProtectedRoute><ProfilePage /></ProtectedRoute>} />
            <Route path="/my-orders" element={<ProtectedRoute><MyOrdersPage /></ProtectedRoute>} />

            {/* Admin only */}
            <Route path="/admin" element={<AdminRoute><AdminDashboard /></AdminRoute>} />
        </Routes>
    );
}

function App() {
    return (
        <Router>
            <AuthProvider>
                <CartProvider>
                    <div className="min-h-screen min-w-0 overflow-x-hidden flex flex-col bg-gray-50">
                        <Navbar />
                        <main className="flex-grow min-w-0">
                            <AppRoutes />
                        </main>
                        <Footer />
                    </div>
                </CartProvider>
            </AuthProvider>
        </Router>
    );
}

export default App;
