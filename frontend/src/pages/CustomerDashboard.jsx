import React, { useEffect, useState } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

const CATEGORIES = [
  { key: '', label: 'All Fleet' },
  { key: 'ECONOMY', label: 'Economy' },
  { key: 'SEDAN', label: 'Sedan' },
  { key: 'SUV', label: 'SUV' },
  { key: 'LUXURY', label: 'Luxury' },
  { key: 'VAN', label: 'Van & Executive' }
];

export default function CustomerDashboard() {
  const { refreshNotifications } = useAuth();
  const [tab, setTab] = useState('search');
  const [branches, setBranches] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [profile, setProfile] = useState(null);
  const [feedbacks, setFeedbacks] = useState([]);
  const [msg, setMsg] = useState({ type: '', text: '' });

  const [filters, setFilters] = useState({
    city: '', branchId: '', category: '', transmission: '', minSeats: '',
    pickupDt: new Date(Date.now() + 86400000).toISOString().slice(0, 16),
    returnDt: new Date(Date.now() + 3 * 86400000).toISOString().slice(0, 16)
  });

  const [selectedVehicle, setSelectedVehicle] = useState(null);
  const [bookForm, setBookForm] = useState({ returnBranchId: '', withDriver: false, paymentMethod: 'CARD' });
  const [quote, setQuote] = useState(null);

  const [kyc, setKyc] = useState({
    cnic: '', licenseNumber: '', licenseExpiry: '', dateOfBirth: '', address: '',
    cnicImageUrl: 'https://placehold.co/400x250?text=CNIC+Front',
    licenseImageUrl: 'https://placehold.co/400x250?text=Driving+License'
  });

  const [fbForm, setFbForm] = useState({ rentalId: '', rating: 5, comment: '', complaint: false });

  const loadAll = async () => {
    try {
      const [bRes, pRes, bkRes, fbRes] = await Promise.all([
        api.get('/branches'),
        api.get('/customers/me'),
        api.get('/bookings/my'),
        api.get('/feedback/my')
      ]);
      setBranches(bRes.data);
      setProfile(pRes.data);
      setBookings(bkRes.data);
      setFeedbacks(fbRes.data);
      setKyc({
        cnic: pRes.data.cnic || '',
        licenseNumber: pRes.data.licenseNumber || '',
        licenseExpiry: pRes.data.licenseExpiry || '',
        dateOfBirth: pRes.data.dateOfBirth || '',
        address: pRes.data.address || '',
        cnicImageUrl: pRes.data.cnicImageUrl || 'https://placehold.co/400x250?text=CNIC+Front',
        licenseImageUrl: pRes.data.licenseImageUrl || 'https://placehold.co/400x250?text=Driving+License'
      });
    } catch (e) {
      console.error(e);
    }
  };

  const searchVehicles = async (overrideCategory) => {
    const params = {};
    const cat = overrideCategory !== undefined ? overrideCategory : filters.category;
    if (filters.city) params.city = filters.city;
    if (filters.branchId) params.branchId = filters.branchId;
    if (cat) params.category = cat;
    if (filters.transmission) params.transmission = filters.transmission;
    if (filters.minSeats) params.minSeats = filters.minSeats;
    if (filters.pickupDt) params.pickupDt = filters.pickupDt + ':00';
    if (filters.returnDt) params.returnDt = filters.returnDt + ':00';
    const res = await api.get('/vehicles/search', { params });
    setVehicles(res.data);
  };

  useEffect(() => {
    loadAll();
    searchVehicles();
  }, []);

  const selectCategoryPill = (catKey) => {
    setFilters(prev => ({ ...prev, category: catKey }));
    searchVehicles(catKey);
  };

  const openBookModal = async (v) => {
    setSelectedVehicle(v);
    setBookForm({ returnBranchId: v.branch.id, withDriver: false, paymentMethod: 'CARD' });
    const days = Math.max(1, Math.ceil((new Date(filters.returnDt) - new Date(filters.pickupDt)) / 86400000));
    const q = await api.get(`/vehicles/${v.id}/quote`, { params: { days, withDriver: false } });
    setQuote(q.data);
  };

  const updateQuote = async (withDriver) => {
    setBookForm({ ...bookForm, withDriver });
    if (!selectedVehicle) return;
    const days = Math.max(1, Math.ceil((new Date(filters.returnDt) - new Date(filters.pickupDt)) / 86400000));
    const q = await api.get(`/vehicles/${selectedVehicle.id}/quote`, { params: { days, withDriver } });
    setQuote(q.data);
  };

  const submitBooking = async (e) => {
    e.preventDefault();
    setMsg({ type: '', text: '' });
    try {
      await api.post('/bookings', {
        vehicleId: selectedVehicle.id,
        pickupBranchId: selectedVehicle.branch.id,
        returnBranchId: Number(bookForm.returnBranchId),
        pickupDateTime: filters.pickupDt + ':00',
        returnDateTime: filters.returnDt + ':00',
        withDriver: bookForm.withDriver,
        paymentMethod: bookForm.paymentMethod
      });
      setSelectedVehicle(null);
      setMsg({ type: 'success', text: 'Booking confirmed! Check My Bookings for your Pickup Agreement OTP.' });
      await loadAll();
      await searchVehicles();
      refreshNotifications();
      setTab('bookings');
    } catch (err) {
      setMsg({ type: 'danger', text: err.response?.data?.message || 'Booking failed' });
    }
  };

  const cancelBooking = async (id) => {
    try {
      await api.post(`/bookings/${id}/cancel`);
      setMsg({ type: 'info', text: 'Booking cancelled and deposit refund initiated.' });
      loadAll();
      searchVehicles();
      refreshNotifications();
    } catch (err) {
      setMsg({ type: 'danger', text: err.response?.data?.message || 'Cancel failed' });
    }
  };

  const submitKyc = async (e) => {
    e.preventDefault();
    try {
      await api.post('/customers/kyc', kyc);
      setMsg({ type: 'success', text: 'KYC documents submitted for branch staff verification.' });
      loadAll();
      refreshNotifications();
    } catch (err) {
      setMsg({ type: 'danger', text: err.response?.data?.message || 'KYC upload failed' });
    }
  };

  const submitFeedback = async (e) => {
    e.preventDefault();
    try {
      await api.post('/feedback', { ...fbForm, rentalId: Number(fbForm.rentalId) });
      setMsg({ type: 'success', text: 'Thank you! Your feedback has been submitted.' });
      setFbForm({ rentalId: '', rating: 5, comment: '', complaint: false });
      loadAll();
    } catch (err) {
      setMsg({ type: 'danger', text: err.response?.data?.message || 'Submission failed' });
    }
  };

  return (
    <div className="pb-5">
      {tab === 'search' && (
        <section className="de-hero">
          <div className="container">
            <span className="de-hero-badge mb-2">
              <i className="bi bi-shield-check"></i> Instant Live Availability
            </span>
            <h1 className="display-6 fw-bold mb-2">
              Book Your Next <span style={{ color: '#FF4D30' }}>DriveEasy</span> Ride
            </h1>
            <p className="text-light opacity-75 mb-0">
              Choose from 28+ Economy, Sedan, SUV, Luxury &amp; Van vehicles across Peshawar, Islamabad, and Lahore.
            </p>
          </div>
        </section>
      )}

      <div className="container" style={{ marginTop: tab === 'search' ? '-2.8rem' : '1.5rem', position: 'relative', zIndex: 10 }}>
        {profile && (
          <div className="bg-white border rounded-4 shadow-sm p-3 d-flex flex-wrap justify-content-between align-items-center mb-4">
            <div>
              <h5 className="mb-1 fw-bold">Welcome, {profile.fullName}</h5>
              <small className="text-muted">
                KYC Status: <span className={`badge bg-${profile.verificationStatus === 'VERIFIED' ? 'success' : profile.verificationStatus === 'REJECTED' ? 'danger' : 'warning text-dark'}`}>{profile.verificationStatus}</span>
                {profile.blacklisted && <span className="badge bg-dark ms-2">BLACKLISTED: {profile.blacklistReason}</span>}
              </small>
            </div>
            <ul className="nav nav-pills mt-2 mt-md-0 gap-1">
              <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'search' ? 'active' : ''}`} onClick={() => setTab('search')}>Search &amp; Book</button></li>
              <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'bookings' ? 'active' : ''}`} onClick={() => setTab('bookings')}>My Bookings ({bookings.length})</button></li>
              <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'kyc' ? 'active' : ''}`} onClick={() => setTab('kyc')}>KYC Documents</button></li>
              <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'feedback' ? 'active' : ''}`} onClick={() => setTab('feedback')}>Feedback &amp; Complaints</button></li>
            </ul>
          </div>
        )}

        {msg.text && <div className={`alert alert-${msg.type} alert-dismissible rounded-3`}>{msg.text}<button className="btn-close" onClick={() => setMsg({ type: '', text: '' })}></button></div>}

        {tab === 'search' && (
          <>
            <div className="p-4 bg-white rounded-4 border shadow-sm mb-4">
              <div className="row g-2 align-items-end">
                <div className="col-md-2">
                  <label className="form-label small fw-semibold">City</label>
                  <select className="form-select form-select-sm" value={filters.city} onChange={e => setFilters({ ...filters, city: e.target.value })}>
                    <option value="">All Cities</option>
                    <option value="Peshawar">Peshawar</option>
                    <option value="Islamabad">Islamabad</option>
                    <option value="Lahore">Lahore</option>
                  </select>
                </div>
                <div className="col-md-2">
                  <label className="form-label small fw-semibold">Category</label>
                  <select className="form-select form-select-sm" value={filters.category} onChange={e => setFilters({ ...filters, category: e.target.value })}>
                    <option value="">All Categories</option>
                    <option value="ECONOMY">Economy</option>
                    <option value="SEDAN">Sedan</option>
                    <option value="SUV">SUV</option>
                    <option value="LUXURY">Luxury</option>
                    <option value="VAN">Van</option>
                  </select>
                </div>
                <div className="col-md-2">
                  <label className="form-label small fw-semibold">Transmission</label>
                  <select className="form-select form-select-sm" value={filters.transmission} onChange={e => setFilters({ ...filters, transmission: e.target.value })}>
                    <option value="">Any</option>
                    <option value="AUTOMATIC">Automatic</option>
                    <option value="MANUAL">Manual</option>
                  </select>
                </div>
                <div className="col-md-2">
                  <label className="form-label small fw-semibold">Pickup</label>
                  <input type="datetime-local" className="form-control form-control-sm" value={filters.pickupDt} onChange={e => setFilters({ ...filters, pickupDt: e.target.value })} />
                </div>
                <div className="col-md-2">
                  <label className="form-label small fw-semibold">Return</label>
                  <input type="datetime-local" className="form-control form-control-sm" value={filters.returnDt} onChange={e => setFilters({ ...filters, returnDt: e.target.value })} />
                </div>
                <div className="col-md-2">
                  <button onClick={() => searchVehicles()} className="btn btn-de-accent btn-sm w-100 py-2">
                    <i className="bi bi-search me-1"></i>Find Cars
                  </button>
                </div>
              </div>

              <div className="d-flex flex-wrap gap-2 mt-3 pt-3 border-top">
                {CATEGORIES.map(c => (
                  <button
                    key={c.key}
                    onClick={() => selectCategoryPill(c.key)}
                    className={`de-cat-pill ${filters.category === c.key ? 'active' : ''}`}
                  >
                    {c.label}
                  </button>
                ))}
                <span className="ms-auto small text-muted align-self-center fw-semibold">
                  Showing {vehicles.length} available vehicle{vehicles.length === 1 ? '' : 's'}
                </span>
              </div>
            </div>

            <div className="row g-4">
              {vehicles.map(v => (
                <div className="col-md-6 col-lg-4" key={v.id}>
                  <div className="de-vehicle-card h-100 d-flex flex-column">
                    <div className="de-vehicle-img-wrap">
                      <img src={v.imageUrl || 'https://placehold.co/600x350?text=Vehicle'} alt={v.model} />
                      <span className="badge position-absolute top-0 start-0 m-3 px-3 py-2 rounded-pill" style={{ backgroundColor: '#0F172A' }}>
                        {v.category}
                      </span>
                      <span className="badge position-absolute top-0 end-0 m-3 px-2 py-1 rounded-pill" style={{ backgroundColor: '#FF4D30' }}>
                        {v.branch?.city}
                      </span>
                    </div>
                    <div className="p-3 d-flex flex-column flex-grow-1">
                      <h5 className="fw-bold mb-1">{v.make} {v.model} <small className="text-muted fw-normal">({v.year})</small></h5>
                      <small className="text-muted mb-3"><i className="bi bi-building me-1"></i>{v.branch?.name}</small>

                      <div className="d-flex flex-wrap gap-2 mb-3">
                        <span className="de-spec-chip"><i className="bi bi-gear-fill"></i>{v.transmission}</span>
                        <span className="de-spec-chip"><i className="bi bi-people-fill"></i>{v.seats} Seats</span>
                        <span className="de-spec-chip"><i className="bi bi-fuel-pump-fill"></i>{v.fuelType}</span>
                      </div>

                      <div className="mt-auto d-flex justify-content-between align-items-center pt-3 border-top">
                        <div>
                          <span className="fs-5 fw-bold" style={{ color: '#0F172A' }}>PKR {v.dailyRate}</span>
                          <small className="text-muted">/day</small>
                          <div className="small text-muted">Deposit: PKR {v.depositAmount}</div>
                        </div>
                        <button onClick={() => openBookModal(v)} className="btn btn-de-accent btn-sm px-3 py-2 rounded-pill">
                          Book Now <i className="bi bi-arrow-right ms-1"></i>
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              ))}
              {vehicles.length === 0 && <div className="col-12 text-center text-muted py-5">No available vehicles match your search criteria.</div>}
            </div>

            {selectedVehicle && (
              <div className="modal show d-block" style={{ backgroundColor: 'rgba(15,23,42,0.65)' }}>
                <div className="modal-dialog">
                  <div className="modal-content rounded-4 border-0">
                    <div className="modal-header">
                      <h5 className="modal-title fw-bold">Book {selectedVehicle.make} {selectedVehicle.model}</h5>
                      <button className="btn-close" onClick={() => setSelectedVehicle(null)}></button>
                    </div>
                    <form onSubmit={submitBooking}>
                      <div className="modal-body">
                        {quote && (
                          <div className="alert alert-info small rounded-3">
                            <strong>Polymorphic Pricing:</strong> {quote.ruleSummary}<br />
                            <strong>Estimated Rent ({quote.days} days):</strong> PKR {quote.estimatedRent}<br />
                            <strong>Security Deposit:</strong> PKR {quote.depositAmount}
                          </div>
                        )}
                        <div className="mb-3">
                          <label className="form-label fw-semibold">Return Branch (Cross-branch adds fee)</label>
                          <select className="form-select" value={bookForm.returnBranchId} onChange={e => setBookForm({ ...bookForm, returnBranchId: e.target.value })}>
                            {branches.map(b => (
                              <option key={b.id} value={b.id}>
                                {b.name} ({b.city}) {b.id !== selectedVehicle.branch.id ? `- Cross-branch +PKR ${b.crossBranchReturnFee}` : '(Same Branch)'}
                              </option>
                            ))}
                          </select>
                        </div>
                        <div className="form-check mb-3">
                          <input className="form-check-input" type="checkbox" checked={bookForm.withDriver} onChange={e => updateQuote(e.target.checked)} id="withDriverCheck" />
                          <label className="form-check-label fw-semibold" htmlFor="withDriverCheck">
                            Include Professional Driver (Recommended if under 21 or no license)
                          </label>
                        </div>
                        <div className="mb-3">
                          <label className="form-label fw-semibold">Deposit Payment Method</label>
                          <select className="form-select" value={bookForm.paymentMethod} onChange={e => setBookForm({ ...bookForm, paymentMethod: e.target.value })}>
                            <option value="CARD">Credit / Debit Card</option>
                            <option value="WALLET">Digital Wallet (JazzCash / EasyPaisa)</option>
                            <option value="CASH">Cash Receipt at Branch</option>
                          </select>
                        </div>
                      </div>
                      <div className="modal-footer">
                        <button type="button" className="btn btn-secondary rounded-pill" onClick={() => setSelectedVehicle(null)}>Close</button>
                        <button type="submit" className="btn btn-de-accent rounded-pill px-4">Confirm &amp; Pay Deposit</button>
                      </div>
                    </form>
                  </div>
                </div>
              </div>
            )}
          </>
        )}

        {tab === 'bookings' && (
          <div className="card shadow-sm border-0 rounded-4">
            <div className="card-body table-responsive">
              <table className="table table-hover align-middle">
                <thead className="table-light">
                  <tr>
                    <th>Code</th><th>Vehicle</th><th>Route</th><th>Dates</th><th>Rent / Deposit</th><th>OTP</th><th>Status</th><th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {bookings.map(b => (
                    <tr key={b.id}>
                      <td className="fw-bold">{b.bookingCode}</td>
                      <td>{b.vehicle?.make} {b.vehicle?.model}<br /><small className="text-muted">{b.vehicle?.registrationNumber}</small></td>
                      <td>{b.pickupBranch?.city} → {b.returnBranch?.city}</td>
                      <td><small>{b.pickupDateTime?.slice(0, 16).replace('T', ' ')}<br />to {b.returnDateTime?.slice(0, 16).replace('T', ' ')}</small></td>
                      <td>PKR {b.estimatedRent}<br /><small className="text-muted">Dep: {b.securityDeposit}</small></td>
                      <td><code>{b.agreement?.otpCode || '-'}</code></td>
                      <td><span className={`badge bg-${b.status === 'CONFIRMED' ? 'primary' : b.status === 'ACTIVE' ? 'success' : b.status === 'COMPLETED' ? 'secondary' : 'danger'}`}>{b.status}</span></td>
                      <td>
                        {b.status === 'CONFIRMED' && (
                          <button onClick={() => cancelBooking(b.id)} className="btn btn-outline-danger btn-sm">Cancel</button>
                        )}
                        {b.rental && b.rental.status === 'COMPLETED' && (
                          <a href={`/api/reports/rentals/${b.rental.id}/invoice`} target="_blank" rel="noreferrer" className="btn btn-outline-primary btn-sm">
                            <i className="bi bi-printer me-1"></i>Invoice
                          </a>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {tab === 'kyc' && (
          <div className="card shadow-sm border-0 rounded-4">
            <div className="card-body p-4">
              <h5 className="fw-bold mb-3">CNIC &amp; Driving License Verification</h5>
              <form onSubmit={submitKyc} className="row g-3">
                <div className="col-md-4"><label className="form-label">CNIC</label><input className="form-control" required value={kyc.cnic} onChange={e => setKyc({ ...kyc, cnic: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">License Number</label><input className="form-control" required value={kyc.licenseNumber} onChange={e => setKyc({ ...kyc, licenseNumber: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">License Expiry</label><input type="date" className="form-control" required value={kyc.licenseExpiry} onChange={e => setKyc({ ...kyc, licenseExpiry: e.target.value })} /></div>
                <div className="col-md-4"><label className="form-label">Date of Birth</label><input type="date" className="form-control" required value={kyc.dateOfBirth} onChange={e => setKyc({ ...kyc, dateOfBirth: e.target.value })} /></div>
                <div className="col-md-8"><label className="form-label">Address</label><input className="form-control" required value={kyc.address} onChange={e => setKyc({ ...kyc, address: e.target.value })} /></div>
                <div className="col-12"><button className="btn btn-de-accent px-4 rounded-pill">Submit / Update KYC Documents</button></div>
              </form>
            </div>
          </div>
        )}

        {tab === 'feedback' && (
          <div className="row g-4">
            <div className="col-md-5">
              <div className="card shadow-sm border-0 rounded-4">
                <div className="card-body p-4">
                  <h5 className="fw-bold mb-3">Submit Rating or Complaint</h5>
                  <form onSubmit={submitFeedback}>
                    <div className="mb-2">
                      <label className="form-label">Select Rental</label>
                      <select className="form-select" required value={fbForm.rentalId} onChange={e => setFbForm({ ...fbForm, rentalId: e.target.value })}>
                        <option value="">Choose rental...</option>
                        {bookings.filter(b => b.rental).map(b => (
                          <option key={b.rental.id} value={b.rental.id}>{b.bookingCode} - {b.vehicle?.make} {b.vehicle?.model}</option>
                        ))}
                      </select>
                    </div>
                    <div className="mb-2">
                      <label className="form-label">Rating (1-5)</label>
                      <input type="number" min="1" max="5" className="form-control" value={fbForm.rating} onChange={e => setFbForm({ ...fbForm, rating: Number(e.target.value) })} />
                    </div>
                    <div className="mb-2">
                      <label className="form-label">Comments / Details</label>
                      <textarea className="form-control" rows="3" required value={fbForm.comment} onChange={e => setFbForm({ ...fbForm, comment: e.target.value })}></textarea>
                    </div>
                    <div className="form-check mb-3">
                      <input className="form-check-input" type="checkbox" checked={fbForm.complaint} onChange={e => setFbForm({ ...fbForm, complaint: e.target.checked })} id="cmpCheck" />
                      <label className="form-check-label" htmlFor="cmpCheck">Flag as Formal Complaint</label>
                    </div>
                    <button className="btn btn-de-accent w-100 rounded-pill">Submit Feedback</button>
                  </form>
                </div>
              </div>
            </div>
            <div className="col-md-7">
              <div className="card shadow-sm border-0 rounded-4">
                <div className="card-body p-4">
                  <h5 className="fw-bold mb-3">My Submitted Feedback</h5>
                  {feedbacks.map(f => (
                    <div key={f.id} className="border-bottom pb-2 mb-2">
                      <div className="d-flex justify-content-between">
                        <strong>Rating: {'★'.repeat(f.rating)}</strong>
                        <span className={`badge bg-${f.status === 'RESOLVED' ? 'success' : 'warning text-dark'}`}>{f.status}</span>
                      </div>
                      <p className="mb-1 small">{f.comment}</p>
                      {f.staffResolution && <small className="text-success">Resolution: {f.staffResolution}</small>}
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
