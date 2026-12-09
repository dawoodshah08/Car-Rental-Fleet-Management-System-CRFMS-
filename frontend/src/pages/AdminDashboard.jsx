import React, { useEffect, useState } from 'react';
import api from '../api/client';

export default function AdminDashboard() {
  const [tab, setTab] = useState('overview');
  const [analytics, setAnalytics] = useState(null);
  const [branches, setBranches] = useState([]);
  const [pricing, setPricing] = useState([]);
  const [users, setUsers] = useState([]);
  const [newBranch, setNewBranch] = useState({ name: '', city: '', address: '', phone: '', lateFinePerHour: 500, crossBranchReturnFee: 2500 });
  const [msg, setMsg] = useState('');

  const loadAll = async () => {
    const [aRes, bRes, pRes, uRes] = await Promise.all([
      api.get('/reports/dashboard'),
      api.get('/branches'),
      api.get('/pricing'),
      api.get('/users')
    ]);
    setAnalytics(aRes.data);
    setBranches(bRes.data);
    setPricing(pRes.data);
    setUsers(uRes.data);
  };

  useEffect(() => { loadAll(); }, []);

  const addBranch = async (e) => {
    e.preventDefault();
    await api.post('/branches', newBranch);
    setNewBranch({ name: '', city: '', address: '', phone: '', lateFinePerHour: 500, crossBranchReturnFee: 2500 });
    setMsg('Branch created.');
    loadAll();
  };

  const updatePricing = async (p) => {
    const rate = prompt(`New daily rate for ${p.category} (PKR):`, p.defaultDailyRate);
    if (!rate) return;
    await api.put(`/pricing/${p.category}`, { ...p, defaultDailyRate: Number(rate) });
    setMsg(`Updated ${p.category} pricing policy.`);
    loadAll();
  };

  const unlockUser = async (id) => {
    await api.patch(`/users/${id}/unlock`);
    setMsg(`User #${id} unlocked.`);
    loadAll();
  };

  const downloadCsv = async () => {
    const res = await api.get('/reports/export/bookings.csv', { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([res.data]));
    const a = document.createElement('a');
    a.href = url;
    a.download = 'driveeasy-bookings-report.csv';
    a.click();
  };

  return (
    <div className="container pb-5">
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3">
        <h4 className="fw-bold mb-0"><i className="bi bi-shield-lock-fill text-danger me-2"></i>System Admin Dashboard</h4>
        <div className="d-flex gap-2 flex-wrap mt-2 mt-md-0">
          <button onClick={() => setTab('overview')} className={`btn btn-sm ${tab === 'overview' ? 'btn-primary' : 'btn-outline-primary'}`}>Reports & Overview</button>
          <button onClick={() => setTab('branches')} className={`btn btn-sm ${tab === 'branches' ? 'btn-primary' : 'btn-outline-primary'}`}>Branches</button>
          <button onClick={() => setTab('pricing')} className={`btn btn-sm ${tab === 'pricing' ? 'btn-primary' : 'btn-outline-primary'}`}>Pricing Policies</button>
          <button onClick={() => setTab('users')} className={`btn btn-sm ${tab === 'users' ? 'btn-primary' : 'btn-outline-primary'}`}>Users & Roles</button>
          <button onClick={downloadCsv} className="btn btn-sm btn-success"><i className="bi bi-download me-1"></i>Export CSV</button>
        </div>
      </div>

      {msg && <div className="alert alert-success py-2">{msg}</div>}

      {tab === 'overview' && analytics && (
        <>
          <div className="row g-3 mb-4">
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Total Revenue</small><h4 className="fw-bold text-success mb-0">PKR {analytics.totalRevenue}</h4></div></div>
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Total Vehicles</small><h4 className="fw-bold text-primary mb-0">{analytics.totalVehicles}</h4></div></div>
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Active / Late Rentals</small><h4 className="fw-bold text-danger mb-0">{analytics.activeRentals.length} / {analytics.lateRentals.length} Late</h4></div></div>
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Pending Maintenance</small><h4 className="fw-bold text-warning mb-0">{analytics.pendingMaintenanceCount}</h4></div></div>
          </div>

          <div className="row g-3">
            <div className="col-md-6">
              <div className="card border-0 shadow-sm"><div className="card-body">
                <h6 className="fw-bold">Revenue per Branch</h6>
                <table className="table table-sm">
                  <thead><tr><th>Branch</th><th>City</th><th>Revenue (PKR)</th></tr></thead>
                  <tbody>{analytics.revenuePerBranch.map(b => <tr key={b.branchId}><td>{b.branchName}</td><td>{b.city}</td><td className="fw-bold">{b.revenue}</td></tr>)}</tbody>
                </table>
              </div></div>
            </div>
            <div className="col-md-6">
              <div className="card border-0 shadow-sm"><div className="card-body">
                <h6 className="fw-bold">Late Rentals Alert</h6>
                <table className="table table-sm">
                  <thead><tr><th>Booking</th><th>Customer</th><th>Vehicle</th><th>Due At</th></tr></thead>
                  <tbody>
                    {analytics.lateRentals.map(r => <tr key={r.rentalId} className="table-danger"><td>{r.bookingCode}</td><td>{r.customerName}</td><td>{r.vehicle}</td><td>{r.dueAt.slice(0, 16)}</td></tr>)}
                    {analytics.lateRentals.length === 0 && <tr><td colSpan="4" className="text-muted text-center">No late rentals</td></tr>}
                  </tbody>
                </table>
              </div></div>
            </div>
          </div>
        </>
      )}

      {tab === 'branches' && (
        <div className="row g-3">
          <div className="col-md-4">
            <div className="card border-0 shadow-sm"><div className="card-body">
              <h6 className="fw-bold mb-3">Add Branch</h6>
              <form onSubmit={addBranch} className="d-grid gap-2">
                <input className="form-control form-control-sm" placeholder="Branch Name" required value={newBranch.name} onChange={e => setNewBranch({ ...newBranch, name: e.target.value })} />
                <input className="form-control form-control-sm" placeholder="City" required value={newBranch.city} onChange={e => setNewBranch({ ...newBranch, city: e.target.value })} />
                <input className="form-control form-control-sm" placeholder="Address" required value={newBranch.address} onChange={e => setNewBranch({ ...newBranch, address: e.target.value })} />
                <input className="form-control form-control-sm" placeholder="Phone" required value={newBranch.phone} onChange={e => setNewBranch({ ...newBranch, phone: e.target.value })} />
                <button className="btn btn-primary btn-sm">Create Branch</button>
              </form>
            </div></div>
          </div>
          <div className="col-md-8">
            <div className="card border-0 shadow-sm"><div className="card-body table-responsive">
              <table className="table table-sm">
                <thead><tr><th>Branch</th><th>City</th><th>Late Fine/hr</th><th>Cross-Branch Fee</th></tr></thead>
                <tbody>{branches.map(b => <tr key={b.id}><td>{b.name}</td><td>{b.city}</td><td>PKR {b.lateFinePerHour}</td><td>PKR {b.crossBranchReturnFee}</td></tr>)}</tbody>
              </table>
            </div></div>
          </div>
        </div>
      )}

      {tab === 'pricing' && (
        <div className="card border-0 shadow-sm"><div className="card-body table-responsive">
          <table className="table table-sm align-middle">
            <thead><tr><th>Category</th><th>Daily Rate</th><th>Deposit</th><th>Late Fine/hr</th><th>Cross-Branch Fee</th><th>Free km/day</th><th>Action</th></tr></thead>
            <tbody>
              {pricing.map(p => (
                <tr key={p.id}>
                  <td className="fw-bold">{p.category}</td>
                  <td>PKR {p.defaultDailyRate}</td>
                  <td>PKR {p.defaultDepositAmount}</td>
                  <td>PKR {p.lateFinePerHour}</td>
                  <td>PKR {p.crossBranchReturnFee}</td>
                  <td>{p.freeKmPerDay} km</td>
                  <td><button onClick={() => updatePricing(p)} className="btn btn-outline-primary btn-sm">Edit Rate</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div></div>
      )}

      {tab === 'users' && (
        <div className="card border-0 shadow-sm"><div className="card-body table-responsive">
          <table className="table table-sm align-middle">
            <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Verification</th><th>Locked</th><th>Action</th></tr></thead>
            <tbody>
              {users.map(u => (
                <tr key={u.id}>
                  <td>{u.fullName}</td>
                  <td>{u.email}</td>
                  <td><span className="badge bg-primary">{u.role}</span></td>
                  <td>{u.verificationStatus}</td>
                  <td>{u.accountLocked ? <span className="badge bg-danger">LOCKED</span> : 'No'}</td>
                  <td>{u.accountLocked && <button onClick={() => unlockUser(u.id)} className="btn btn-warning btn-sm">Unlock</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div></div>
      )}
    </div>
  );
}
