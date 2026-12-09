import React, { useEffect, useState } from 'react';
import api from '../api/client';

export default function StaffDashboard() {
  const [tab, setTab] = useState('kyc');
  const [customers, setCustomers] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [rentals, setRentals] = useState([]);
  const [feedbacks, setFeedbacks] = useState([]);
  const [drivers, setDrivers] = useState([]);
  const [msg, setMsg] = useState({ type: '', text: '' });

  // Pickup modal
  const [pickupBooking, setPickupBooking] = useState(null);
  const [pickupForm, setPickupForm] = useState({ otpCode: '', fuelLevelPercent: 100, odometerKm: 18500, checklistNotes: 'Exterior clean, spare tire OK', photoUrls: 'https://placehold.co/300x200?text=Pickup+Photo' });

  // Return modal
  const [returnRental, setReturnRental] = useState(null);
  const [returnForm, setReturnForm] = useState({
    fuelLevelPercent: 90, odometerKm: 18800, checklistNotes: 'Normal wear',
    photoUrls: 'https://placehold.co/300x200?text=Return+Photo',
    damageReported: false, damageCost: 0, disputed: false, disputeNotes: '', settlementMethod: 'CARD'
  });

  const loadAll = async () => {
    const [cRes, bRes, rRes, fRes] = await Promise.all([
      api.get('/customers'),
      api.get('/bookings'),
      api.get('/rentals'),
      api.get('/feedback')
    ]);
    setCustomers(cRes.data);
    setBookings(bRes.data);
    setRentals(rRes.data);
    setFeedbacks(fRes.data);
  };

  useEffect(() => { loadAll(); }, []);

  const verifyCustomer = async (id, approved) => {
    const notes = approved ? 'Verified by branch staff' : prompt('Enter rejection reason:') || 'Invalid documents';
    await api.patch(`/customers/${id}/verify`, { approved, notes });
    setMsg({ type: 'success', text: `Customer #${id} ${approved ? 'APPROVED' : 'REJECTED'}.` });
    loadAll();
  };

  const toggleBlacklist = async (c) => {
    const reason = !c.blacklisted ? (prompt('Reason for blacklisting:') || 'Policy violation') : '';
    await api.patch(`/customers/${c.id}/blacklist`, { blacklisted: !c.blacklisted, reason });
    setMsg({ type: 'info', text: `Customer ${c.fullName} blacklist updated.` });
    loadAll();
  };

  const loadDriversForBooking = async (b) => {
    const res = await api.get('/drivers/available', { params: { pickupDt: b.pickupDateTime, returnDt: b.returnDateTime } });
    setDrivers(res.data);
  };

  const assignDriver = async (bookingId, driverId) => {
    await api.post('/drivers/assign', { bookingId, driverId: Number(driverId) });
    setMsg({ type: 'success', text: 'Driver assigned successfully!' });
    loadAll();
  };

  const submitPickup = async (e) => {
    e.preventDefault();
    try {
      await api.post('/rentals/pickup', { ...pickupForm, bookingId: pickupBooking.id });
      setPickupBooking(null);
      setMsg({ type: 'success', text: 'Pickup processed! Agreement signed and vehicle is now RENTED.' });
      loadAll();
    } catch (err) {
      setMsg({ type: 'danger', text: err.response?.data?.message || 'Pickup failed' });
    }
  };

  const submitReturn = async (e) => {
    e.preventDefault();
    try {
      const res = await api.post(`/rentals/${returnRental.id}/return`, returnForm);
      setReturnRental(null);
      const net = res.data.netRefundOrDue;
      setMsg({ type: 'success', text: `Return settled! Invoice ${res.data.invoiceNumber}. ${net >= 0 ? `Refund: PKR ${net}` : `Due: PKR ${Math.abs(net)}`}` });
      loadAll();
    } catch (err) {
      setMsg({ type: 'danger', text: err.response?.data?.message || 'Return failed' });
    }
  };

  const resolveFeedback = async (id) => {
    const resolution = prompt('Enter resolution notes:') || 'Resolved by branch staff';
    await api.patch(`/feedback/${id}/resolve`, { status: 'RESOLVED', resolution });
    setMsg({ type: 'success', text: 'Complaint marked RESOLVED.' });
    loadAll();
  };

  return (
    <div className="container pb-5">
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3">
        <h4 className="fw-bold mb-0"><i className="bi bi-person-badge text-info me-2"></i>Branch Staff Operations</h4>
        <ul className="nav nav-pills mt-2 mt-md-0">
          <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'kyc' ? 'active' : ''}`} onClick={() => setTab('kyc')}>Customer Verification</button></li>
          <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'pickup' ? 'active' : ''}`} onClick={() => setTab('pickup')}>Pickups & Drivers</button></li>
          <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'returns' ? 'active' : ''}`} onClick={() => setTab('returns')}>Returns & Billing</button></li>
          <li className="nav-item"><button className={`nav-link btn-sm ${tab === 'complaints' ? 'active' : ''}`} onClick={() => setTab('complaints')}>Complaints</button></li>
        </ul>
      </div>

      {msg.text && <div className={`alert alert-${msg.type}`}>{msg.text}</div>}

      {tab === 'kyc' && (
        <div className="card shadow-sm border-0">
          <div className="card-body table-responsive">
            <table className="table table-hover align-middle">
              <thead className="table-light">
                <tr><th>Customer</th><th>CNIC & License</th><th>DOB / Expiry</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {customers.map(c => (
                  <tr key={c.id}>
                    <td><strong>{c.fullName}</strong><br /><small className="text-muted">{c.email}</small></td>
                    <td>CNIC: {c.cnic || '-'}<br /><small>DL: {c.licenseNumber || '-'}</small></td>
                    <td><small>DOB: {c.dateOfBirth || '-'}<br />Exp: {c.licenseExpiry || '-'}</small></td>
                    <td>
                      <span className={`badge bg-${c.verificationStatus === 'VERIFIED' ? 'success' : c.verificationStatus === 'REJECTED' ? 'danger' : 'warning text-dark'}`}>{c.verificationStatus}</span>
                      {c.blacklisted && <span className="badge bg-dark ms-1">BLACKLISTED</span>}
                    </td>
                    <td className="d-flex gap-1 flex-wrap">
                      <button onClick={() => verifyCustomer(c.id, true)} className="btn btn-success btn-sm">Approve</button>
                      <button onClick={() => verifyCustomer(c.id, false)} className="btn btn-outline-danger btn-sm">Reject</button>
                      <button onClick={() => toggleBlacklist(c)} className="btn btn-outline-dark btn-sm">{c.blacklisted ? 'Unblacklist' : 'Blacklist'}</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'pickup' && (
        <div className="card shadow-sm border-0">
          <div className="card-body table-responsive">
            <table className="table table-hover align-middle">
              <thead className="table-light">
                <tr><th>Code</th><th>Customer</th><th>Vehicle</th><th>Driver</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {bookings.map(b => (
                  <tr key={b.id}>
                    <td className="fw-bold">{b.bookingCode}</td>
                    <td>{b.customer?.fullName}</td>
                    <td>{b.vehicle?.make} {b.vehicle?.model} ({b.vehicle?.registrationNumber})</td>
                    <td>
                      {b.withDriver ? (
                        b.driverAssignment ? <span className="badge bg-success">{b.driverAssignment.driver?.fullName}</span> : (
                          <div className="d-flex gap-1">
                            <button onClick={() => loadDriversForBooking(b)} className="btn btn-outline-secondary btn-sm">Find Drivers</button>
                            {drivers.length > 0 && (
                              <select className="form-select form-select-sm" onChange={e => e.target.value && assignDriver(b.id, e.target.value)}>
                                <option value="">Assign...</option>
                                {drivers.map(d => <option key={d.id} value={d.id}>{d.fullName}</option>)}
                              </select>
                            )}
                          </div>
                        )
                      ) : <span className="text-muted small">Self-Drive</span>}
                    </td>
                    <td><span className="badge bg-primary">{b.status}</span></td>
                    <td>
                      {b.status === 'CONFIRMED' && (
                        <button onClick={() => { setPickupBooking(b); setPickupForm({ ...pickupForm, otpCode: b.agreement?.otpCode || '', odometerKm: b.vehicle?.mileage || 10000 }); }} className="btn btn-primary btn-sm">
                          Process Pickup
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'returns' && (
        <div className="card shadow-sm border-0">
          <div className="card-body table-responsive">
            <table className="table table-hover align-middle">
              <thead className="table-light">
                <tr><th>Rental #</th><th>Pickup At</th><th>Base Rent</th><th>Deposit</th><th>Net Settlement</th><th>Status</th><th>Action</th></tr>
              </thead>
              <tbody>
                {rentals.map(r => (
                  <tr key={r.id}>
                    <td className="fw-bold">#{r.id}</td>
                    <td>{r.actualPickupAt?.slice(0, 16).replace('T', ' ')}</td>
                    <td>PKR {r.baseRent}</td>
                    <td>PKR {r.depositHeld}</td>
                    <td>{r.status === 'COMPLETED' ? `PKR ${r.netRefundOrDue}` : '-'}</td>
                    <td><span className={`badge bg-${r.status === 'COMPLETED' ? 'secondary' : 'success'}`}>{r.status}</span></td>
                    <td>
                      {r.status !== 'COMPLETED' ? (
                        <button onClick={() => setReturnRental(r)} className="btn btn-warning btn-sm fw-semibold">Process Return & Bill</button>
                      ) : (
                        <a href={`/api/reports/rentals/${r.id}/invoice`} target="_blank" rel="noreferrer" className="btn btn-outline-primary btn-sm">Invoice</a>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'complaints' && (
        <div className="card shadow-sm border-0">
          <div className="card-body">
            {feedbacks.map(f => (
              <div key={f.id} className="border-bottom py-2 d-flex justify-content-between align-items-center">
                <div>
                  <strong>{f.customer?.fullName}</strong> — {'★'.repeat(f.rating)} {f.complaint && <span className="badge bg-danger ms-1">COMPLAINT</span>}
                  <p className="mb-0 small">{f.comment}</p>
                  {f.staffResolution && <small className="text-success">Resolution: {f.staffResolution}</small>}
                </div>
                <div>
                  {f.status !== 'RESOLVED' ? (
                    <button onClick={() => resolveFeedback(f.id)} className="btn btn-success btn-sm">Resolve</button>
                  ) : <span className="badge bg-success">RESOLVED</span>}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {pickupBooking && (
        <div className="modal show d-block" style={{ backgroundColor: 'rgba(0,0,0,0.5)' }}>
          <div className="modal-dialog"><div className="modal-content">
            <div className="modal-header"><h5 className="modal-title">Pickup Inspection & Digital Agreement ({pickupBooking.bookingCode})</h5><button className="btn-close" onClick={() => setPickupBooking(null)}></button></div>
            <form onSubmit={submitPickup}>
              <div className="modal-body row g-2">
                <div className="col-6"><label className="form-label small">Agreement OTP</label><input className="form-control" required value={pickupForm.otpCode} onChange={e => setPickupForm({ ...pickupForm, otpCode: e.target.value })} /></div>
                <div className="col-6"><label className="form-label small">Fuel %</label><input type="number" className="form-control" value={pickupForm.fuelLevelPercent} onChange={e => setPickupForm({ ...pickupForm, fuelLevelPercent: Number(e.target.value) })} /></div>
                <div className="col-6"><label className="form-label small">Odometer (km)</label><input type="number" className="form-control" value={pickupForm.odometerKm} onChange={e => setPickupForm({ ...pickupForm, odometerKm: Number(e.target.value) })} /></div>
                <div className="col-6"><label className="form-label small">Photo URL</label><input className="form-control" value={pickupForm.photoUrls} onChange={e => setPickupForm({ ...pickupForm, photoUrls: e.target.value })} /></div>
                <div className="col-12"><label className="form-label small">Checklist Notes</label><textarea className="form-control" value={pickupForm.checklistNotes} onChange={e => setPickupForm({ ...pickupForm, checklistNotes: e.target.value })} /></div>
              </div>
              <div className="modal-footer"><button className="btn btn-primary">Confirm Agreement & Release Vehicle</button></div>
            </form>
          </div></div>
        </div>
      )}

      {returnRental && (
        <div className="modal show d-block" style={{ backgroundColor: 'rgba(0,0,0,0.5)' }}>
          <div className="modal-dialog"><div className="modal-content">
            <div className="modal-header"><h5 className="modal-title">Return Inspection & Final Billing (Rental #{returnRental.id})</h5><button className="btn-close" onClick={() => setReturnRental(null)}></button></div>
            <form onSubmit={submitReturn}>
              <div className="modal-body row g-2">
                <div className="col-6"><label className="form-label small">Return Fuel %</label><input type="number" className="form-control" value={returnForm.fuelLevelPercent} onChange={e => setReturnForm({ ...returnForm, fuelLevelPercent: Number(e.target.value) })} /></div>
                <div className="col-6"><label className="form-label small">Return Odometer (km)</label><input type="number" className="form-control" value={returnForm.odometerKm} onChange={e => setReturnForm({ ...returnForm, odometerKm: Number(e.target.value) })} /></div>
                <div className="col-6"><label className="form-label small">Damage Cost (PKR)</label><input type="number" className="form-control" value={returnForm.damageCost} onChange={e => setReturnForm({ ...returnForm, damageCost: Number(e.target.value), damageReported: Number(e.target.value) > 0 })} /></div>
                <div className="col-6"><label className="form-label small">Settlement Method</label>
                  <select className="form-select" value={returnForm.settlementMethod} onChange={e => setReturnForm({ ...returnForm, settlementMethod: e.target.value })}>
                    <option value="CARD">CARD</option><option value="WALLET">WALLET</option><option value="CASH">CASH</option>
                  </select>
                </div>
                <div className="col-12"><label className="form-label small">Return Notes</label><input className="form-control" value={returnForm.checklistNotes} onChange={e => setReturnForm({ ...returnForm, checklistNotes: e.target.value })} /></div>
                <div className="col-12 form-check ms-2"><input className="form-check-input" type="checkbox" checked={returnForm.disputed} onChange={e => setReturnForm({ ...returnForm, disputed: e.target.checked })} /><label className="form-check-label small">Customer Disputes Damage Assessment</label></div>
              </div>
              <div className="modal-footer"><button className="btn btn-warning fw-semibold">Settle Deposit & Generate Invoice</button></div>
            </form>
          </div></div>
        </div>
      )}
    </div>
  );
}
