
import type { ReactNode } from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export const ProtectedRoute = ({ children }: { children: ReactNode }) => {
    const { user, loading } = useAuth();
    if (loading) return <div className="p-8 text-center">Loading...</div>;
    return user ? children : <Navigate to="/login" />;
};

export const AdminRoute = ({ children }: { children: ReactNode }) => {
    const { user, loading } = useAuth();
    if (loading) return <div className="p-8 text-center">Loading...</div>;
    return user && user.role === 'admin' ? children : <Navigate to="/" />;
};