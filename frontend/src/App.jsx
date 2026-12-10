import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Navbar from './components/Navbar';
import Logo from './components/Logo';
import LoginPage from './pages/LoginPage';
import CustomerDashboard from './pages/CustomerDashboard';
import StaffDashboard from './pages/StaffDashboard';
import DriverDashboard from './pages/DriverDashboard';
import FleetManagerDashboard from './pages/FleetManagerDashboard';
import AdminDashboard from './pages/AdminDashboard';
import NotificationsPage from './pages/NotificationsPage';

function RoleHome() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;

  switch (user.role) {
    case 'CUSTOMER': return <CustomerDashboard />;
    case 'BRANCH_STAFF': return <StaffDashboard />;
    case 'DRIVER': return <DriverDashboard />;
    case 'FLEET_MANAGER': return <FleetManagerDashboard />;
    case 'ADMIN': return <AdminDashboard />;
    default: return <Navigate to="/login" replace />;
  }
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <div className="d-flex flex-column min-vh-100">
          <Navbar />
          <main className="flex-grow-1">
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/notifications" element={<NotificationsPage />} />
              <Route path="/*" element={<RoleHome />} />
            </Routes>
          </main>
          <footer className="de-footer py-4 mt-5">
            <div className="container d-flex flex-wrap justify-content-between align-items-center gap-3">
              <Logo light={true} size={32} />
              <div className="small">
                DriveEasy Rentals (CRFMS) · Dawood Shah (25P-0571) · FAST NUCES Peshawar, BCS-3A
              </div>
            </div>
          </footer>
        </div>
      </BrowserRouter>
    </AuthProvider>
  );
}
