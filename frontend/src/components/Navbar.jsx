import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Logo from './Logo';

export default function Navbar() {
  const { user, logout, unreadCount } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <header className="sticky-top shadow-sm">
      <div className="de-topbar py-1 d-none d-md-block">
        <div className="container-fluid px-4 d-flex justify-content-between align-items-center">
          <div className="d-flex gap-3">
            <span><i className="bi bi-geo-alt-fill text-danger me-1"></i>Peshawar · Islamabad · Lahore</span>
            <span><i className="bi bi-telephone-fill text-danger me-1"></i>+92-91-5841200</span>
          </div>
          <div>
            <span>24/7 Fleet Support · Transparent Pricing · GPS Monitored</span>
          </div>
        </div>
      </div>

      <nav className="navbar navbar-expand-lg navbar-dark de-navbar py-2">
        <div className="container-fluid px-4">
          <Link className="navbar-brand text-decoration-none" to="/">
            <Logo light={true} size={38} />
          </Link>

          {user ? (
            <div className="d-flex align-items-center gap-3 ms-auto">
              <Link to="/notifications" className="btn btn-outline-light btn-sm position-relative rounded-pill px-3">
                <i className="bi bi-bell-fill me-1"></i>Alerts
                {unreadCount > 0 && (
                  <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
                    {unreadCount}
                  </span>
                )}
              </Link>

              <div className="text-white text-end d-none d-md-block">
                <div className="fw-semibold small">{user.fullName}</div>
                <span className="badge" style={{ backgroundColor: 'rgba(255,77,48,0.2)', color: '#ff8a75', border: '1px solid rgba(255,77,48,0.45)' }}>
                  {user.role}
                </span>
              </div>

              <button onClick={handleLogout} className="btn btn-de-accent btn-sm rounded-pill px-3">
                <i className="bi bi-box-arrow-right me-1"></i>Logout
              </button>
            </div>
          ) : (
            <div className="ms-auto text-light small d-none d-sm-block">
              <span className="opacity-75">Car Rental &amp; Fleet Management System</span>
            </div>
          )}
        </div>
      </nav>
    </header>
  );
}
