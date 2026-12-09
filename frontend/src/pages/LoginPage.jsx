import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const DEMO_ACCOUNTS = [
  { role: 'CUSTOMER', label: 'Customer (Verified)', email: 'dawood@student.nu.edu.pk', pass: 'password123', badge: 'primary' },
  { role: 'BRANCH_STAFF', label: 'Branch Staff (Peshawar)', email: 'staff.peshawar@driveeasy.pk', pass: 'password123', badge: 'info' },
  { role: 'DRIVER', label: 'Driver (Gul Khan)', email: 'driver.khan@driveeasy.pk', pass: 'password123', badge: 'success' },
  { role: 'FLEET_MANAGER', label: 'Fleet Manager', email: 'fleet@driveeasy.pk', pass: 'password123', badge: 'warning' },
  { role: 'ADMIN', label: 'System Admin', email: 'admin@driveeasy.pk', pass: 'password123', badge: 'danger' }
];

export default function LoginPage() {
  const { login, register } = useAuth();
  const navigate = useNavigate();
  const [mode, setMode] = useState('login');
  const [email, setEmail] = useState('dawood@student.nu.edu.pk');
  const [password, setPassword] = useState('password123');
  const [regForm, setRegForm] = useState({
    fullName: '', email: '', password: '', phone: '',
    cnic: '', licenseNumber: '', licenseExpiry: '', dateOfBirth: '', address: ''
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(email, password);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const quickLogin = async (acc) => {
    setError('');
    setLoading(true);
    try {
      await login(acc.email, acc.pass);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Quick login failed');
    } finally {
      setLoading(false);
    }
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await register(regForm);
      navigate('/');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container py-4">
      <div className="row justify-content-center g-4">
        <div className="col-lg-6">
          <div className="card shadow-sm border-0">
            <div className="card-header bg-white border-0 pt-4 px-4">
              <ul className="nav nav-pills nav-fill">
                <li className="nav-item">
                  <button className={`nav-link ${mode === 'login' ? 'active' : ''}`} onClick={() => { setMode('login'); setError(''); }}>
                    Sign In
                  </button>
                </li>
                <li className="nav-item">
                  <button className={`nav-link ${mode === 'register' ? 'active' : ''}`} onClick={() => { setMode('register'); setError(''); }}>
                    Customer Sign Up
                  </button>
                </li>
              </ul>
            </div>

            <div className="card-body p-4">
              {error && <div className="alert alert-danger py-2">{error}</div>}

              {mode === 'login' ? (
                <form onSubmit={handleLogin}>
                  <div className="mb-3">
                    <label className="form-label fw-semibold">Email Address</label>
                    <input type="email" className="form-control" value={email} onChange={e => setEmail(e.target.value)} required />
                  </div>
                  <div className="mb-3">
                    <label className="form-label fw-semibold">Password</label>
                    <input type="password" className="form-control" value={password} onChange={e => setPassword(e.target.value)} required />
                  </div>
                  <button className="btn btn-primary w-100 py-2 fw-semibold" disabled={loading}>
                    {loading ? 'Signing in...' : 'Login to DriveEasy CRFMS'}
                  </button>
                </form>
              ) : (
                <form onSubmit={handleRegister}>
                  <div className="row g-2">
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Full Name</label>
                      <input className="form-control form-control-sm" required value={regForm.fullName} onChange={e => setRegForm({ ...regForm, fullName: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Phone</label>
                      <input className="form-control form-control-sm" required value={regForm.phone} onChange={e => setRegForm({ ...regForm, phone: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Email</label>
                      <input type="email" className="form-control form-control-sm" required value={regForm.email} onChange={e => setRegForm({ ...regForm, email: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Password</label>
                      <input type="password" className="form-control form-control-sm" required value={regForm.password} onChange={e => setRegForm({ ...regForm, password: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">CNIC</label>
                      <input className="form-control form-control-sm" placeholder="17301-XXXXXXX-X" value={regForm.cnic} onChange={e => setRegForm({ ...regForm, cnic: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Driving License #</label>
                      <input className="form-control form-control-sm" value={regForm.licenseNumber} onChange={e => setRegForm({ ...regForm, licenseNumber: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">License Expiry</label>
                      <input type="date" className="form-control form-control-sm" value={regForm.licenseExpiry} onChange={e => setRegForm({ ...regForm, licenseExpiry: e.target.value })} />
                    </div>
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Date of Birth</label>
                      <input type="date" className="form-control form-control-sm" value={regForm.dateOfBirth} onChange={e => setRegForm({ ...regForm, dateOfBirth: e.target.value })} />
                    </div>
                    <div className="col-12">
                      <label className="form-label small fw-semibold">Address</label>
                      <input className="form-control form-control-sm" value={regForm.address} onChange={e => setRegForm({ ...regForm, address: e.target.value })} />
                    </div>
                  </div>
                  <button className="btn btn-success w-100 mt-3 fw-semibold" disabled={loading}>
                    Create Customer Account
                  </button>
                </form>
              )}
            </div>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="card shadow-sm border-0 h-100">
            <div className="card-body p-4">
              <h5 className="fw-bold text-primary mb-2">
                <i className="bi bi-lightning-charge-fill me-1"></i>Quick Role Demo Login
              </h5>
              <p className="text-muted small mb-3">
                DriveEasy Rentals CRFMS — Dawood Shah (25P-0571, FAST NUCES Peshawar, BCS-3A).
                Click any seeded role below to explore its dashboard:
              </p>
              <div className="d-grid gap-2">
                {DEMO_ACCOUNTS.map(acc => (
                  <button
                    key={acc.email}
                    onClick={() => quickLogin(acc)}
                    className="btn btn-outline-secondary text-start d-flex justify-content-between align-items-center"
                    disabled={loading}
                  >
                    <div>
                      <div className="fw-semibold text-dark">{acc.label}</div>
                      <small className="text-muted">{acc.email}</small>
                    </div>
                    <span className={`badge bg-${acc.badge}`}>{acc.role}</span>
                  </button>
                ))}
              </div>
              <div className="alert alert-light border mt-3 mb-0 small">
                <strong>Seeded Demo Tips:</strong><br />
                • Customer <code>underage@example.com</code> (19 yrs) tests the &lt;21 self-drive block.<br />
                • Confirmed booking <code>DE-DEMO3003</code> uses Pickup OTP <code>123456</code>.
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
