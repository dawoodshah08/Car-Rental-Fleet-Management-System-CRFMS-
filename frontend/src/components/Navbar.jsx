import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, logout, unreadCount } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm mb-4">
      <div className="container-fluid px-4">
        <Link className="navbar-brand fw-bold d-flex align-items-center gap-2" to="/">
          <i className="bi bi-car-front-fill fs-4"></i>
          <span>DriveEasy Rentals <small className="fw-normal opacity-75 fs-6">CRFMS</small></span>
        </Link>

        {user && (
          <div className="d-flex align-items-center gap-3 ms-auto">
            <Link to="/notifications" className="btn btn-outline-light btn-sm position-relative">
              <i className="bi bi-bell-fill"></i> Alerts
              {unreadCount > 0 && (
                <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
                  {unreadCount}
                </span>
              )}
            </Link>

            <div className="text-white text-end d-none d-md-block">
              <div className="fw-semibold small">{user.fullName}</div>
              <span className="badge bg-light text-primary">{user.role}</span>
            </div>

            <button onClick={handleLogout} className="btn btn-light btn-sm fw-semibold">
              <i className="bi bi-box-arrow-right me-1"></i>Logout
            </button>
          </div>
        )}
      </div>
    </nav>
  );
}
