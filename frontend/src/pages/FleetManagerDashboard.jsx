import React, { useEffect, useState } from 'react';
import api from '../api/client';

export default function FleetManagerDashboard() {
  const [tab, setTab] = useState('analytics');
  const [analytics, setAnalytics] = useState(null);
  const [vehicles, setVehicles] = useState([]);
  const [branches, setBranches] = useState([]);
  const [maintenance, setMaintenance] = useState([]);
  const [gpsList, setGpsList] = useState([]);
  const [msg, setMsg] = useState('');

  const [newVehicle, setNewVehicle] = useState({
    category: 'SEDAN', registrationNumber: '', make: '', model: '', year: 2025,
    branchId: 1, dailyRate: 7000, depositAmount: 22000, transmission: 'AUTOMATIC',
    seats: 5, fuelType: 'PETROL', mileage: 1000, imageUrl: ''
  });

  const [newMaint, setNewMaint] = useState({
    vehicleId: '', scheduledDate: new Date().toISOString().slice(0, 10),
    dueMileage: 30000, tasksDescription: '', estimatedCost: 8000, startImmediately: true
  });

  const loadAll = async () => {
    const [aRes, vRes, bRes, mRes, gRes] = await Promise.all([
      api.get('/reports/dashboard'),
      api.get('/vehicles'),
      api.get('/branches'),
      api.get('/maintenance'),
      api.get('/vehicles/gps/all')
    ]);
    setAnalytics(aRes.data);
    setVehicles(vRes.data);
    setBranches(bRes.data);
    setMaintenance(mRes.data);
    setGpsList(gRes.data);
  };

  useEffect(() => { loadAll(); }, []);

  const addVehicle = async (e) => {
    e.preventDefault();
    await api.post('/vehicles', { ...newVehicle, branchId: Number(newVehicle.branchId) });
    setMsg('Vehicle added to fleet with GPS telemetry attached.');
    loadAll();
  };

  const transferVehicle = async (id, targetBranchId) => {
    await api.patch(`/vehicles/${id}/transfer?targetBranchId=${targetBranchId}`);
    setMsg('Vehicle transferred to new branch.');
    loadAll();
  };

  const deactivateVehicle = async (id) => {
    await api.delete(`/vehicles/${id}`);
    setMsg('Vehicle deactivated (OUT_OF_SERVICE).');
    loadAll();
  };

  const scheduleMaint = async (e) => {
    e.preventDefault();
    await api.post('/maintenance', { ...newMaint, vehicleId: Number(newMaint.vehicleId) });
    setMsg('Maintenance scheduled.');
    loadAll();
  };

  const completeMaint = async (id) => {
    await api.patch(`/maintenance/${id}/complete`, { finalCost: 10000, notes: 'Inspected and cleared' });
    setMsg('Maintenance completed; vehicle is now AVAILABLE.');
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
        <h4 className="fw-bold mb-0"><i className="bi bi-speedometer2 text-warning me-2"></i>Fleet Manager Dashboard</h4>
        <div className="d-flex gap-2 flex-wrap mt-2 mt-md-0">
          <button onClick={() => setTab('analytics')} className={`btn btn-sm ${tab === 'analytics' ? 'btn-primary' : 'btn-outline-primary'}`}>Analytics</button>
          <button onClick={() => setTab('fleet')} className={`btn btn-sm ${tab === 'fleet' ? 'btn-primary' : 'btn-outline-primary'}`}>Fleet Inventory</button>
          <button onClick={() => setTab('maintenance')} className={`btn btn-sm ${tab === 'maintenance' ? 'btn-primary' : 'btn-outline-primary'}`}>Maintenance</button>
          <button onClick={() => setTab('gps')} className={`btn btn-sm ${tab === 'gps' ? 'btn-primary' : 'btn-outline-primary'}`}>GPS Telemetry</button>
          <button onClick={downloadCsv} className="btn btn-sm btn-success"><i className="bi bi-file-earmark-spreadsheet me-1"></i>Export CSV</button>
        </div>
      </div>

      {msg && <div className="alert alert-success py-2">{msg}</div>}

      {tab === 'analytics' && analytics && (
        <>
          <div className="row g-3 mb-4">
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Total Revenue</small><h4 className="fw-bold text-success mb-0">PKR {analytics.totalRevenue}</h4></div></div>
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Fleet Utilization</small><h4 className="fw-bold text-primary mb-0">{analytics.utilizationPercent}%</h4></div></div>
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Active / Late Rentals</small><h4 className="fw-bold text-danger mb-0">{analytics.activeRentals.length} / {analytics.lateRentals.length} Late</h4></div></div>
            <div className="col-md-3"><div className="card border-0 shadow-sm p-3"><small className="text-muted">Pending Maintenance</small><h4 className="fw-bold text-warning mb-0">{analytics.pendingMaintenanceCount}</h4></div></div>
          </div>

          <div className="row g-3">
            <div className="col-md-6">
              <div className="card border-0 shadow-sm h-100"><div className="card-body">
                <h6 className="fw-bold">Revenue per Branch</h6>
                <table className="table table-sm mt-2">
                  <thead><tr><th>Branch</th><th>City</th><th>Revenue (PKR)</th></tr></thead>
                  <tbody>{analytics.revenuePerBranch.map(b => <tr key={b.branchId}><td>{b.branchName}</td><td>{b.city}</td><td className="fw-semibold">{b.revenue}</td></tr>)}</tbody>
                </table>
              </div></div>
            </div>
            <div className="col-md-6">
              <div className="card border-0 shadow-sm h-100"><div className="card-body">
                <h6 className="fw-bold">Most Rented Vehicles</h6>
                <table className="table table-sm mt-2">
                  <thead><tr><th>Vehicle</th><th>Category</th><th>Rentals</th></tr></thead>
                  <tbody>{analytics.mostRentedVehicles.map(v => <tr key={v.vehicleId}><td>{v.name} ({v.registration})</td><td>{v.category}</td><td className="fw-bold">{v.rentalCount}</td></tr>)}</tbody>
                </table>
              </div></div>
            </div>
          </div>
        </>
      )}

      {tab === 'fleet' && (
        <div className="row g-3">
          <div className="col-lg-4">
            <div className="card border-0 shadow-sm"><div className="card-body">
              <h6 className="fw-bold mb-3">Add New Fleet Vehicle</h6>
              <form onSubmit={addVehicle} className="row g-2">
                <div className="col-6"><select className="form-select form-select-sm" value={newVehicle.category} onChange={e => setNewVehicle({ ...newVehicle, category: e.target.value })}><option>ECONOMY</option><option>SEDAN</option><option>SUV</option><option>LUXURY</option><option>VAN</option></select></div>
                <div className="col-6"><input className="form-control form-control-sm" placeholder="Reg #" required value={newVehicle.registrationNumber} onChange={e => setNewVehicle({ ...newVehicle, registrationNumber: e.target.value })} /></div>
                <div className="col-6"><input className="form-control form-control-sm" placeholder="Make" required value={newVehicle.make} onChange={e => setNewVehicle({ ...newVehicle, make: e.target.value })} /></div>
                <div className="col-6"><input className="form-control form-control-sm" placeholder="Model" required value={newVehicle.model} onChange={e => setNewVehicle({ ...newVehicle, model: e.target.value })} /></div>
                <div className="col-6"><input type="number" className="form-control form-control-sm" placeholder="Daily Rate" value={newVehicle.dailyRate} onChange={e => setNewVehicle({ ...newVehicle, dailyRate: Number(e.target.value) })} /></div>
                <div className="col-6"><select className="form-select form-select-sm" value={newVehicle.branchId} onChange={e => setNewVehicle({ ...newVehicle, branchId: e.target.value })}>{branches.map(b => <option key={b.id} value={b.id}>{b.name}</option>)}</select></div>
                <div className="col-12"><button className="btn btn-primary btn-sm w-100">Add Vehicle</button></div>
              </form>
            </div></div>
          </div>
          <div className="col-lg-8">
            <div className="card border-0 shadow-sm"><div className="card-body table-responsive">
              <table className="table table-sm align-middle">
                <thead><tr><th>Vehicle</th><th>Branch</th><th>Rate</th><th>Status</th><th>Transfer / Actions</th></tr></thead>
                <tbody>
                  {vehicles.map(v => (
                    <tr key={v.id}>
                      <td><strong>{v.make} {v.model}</strong><br /><small>{v.registrationNumber} • {v.category}</small></td>
                      <td>{v.branch?.city}</td>
                      <td>PKR {v.dailyRate}</td>
                      <td><span className={`badge bg-${v.status === 'AVAILABLE' ? 'success' : v.status === 'UNDER_MAINTENANCE' ? 'warning text-dark' : 'secondary'}`}>{v.status}</span></td>
                      <td className="d-flex gap-1">
                        <select className="form-select form-select-sm" style={{ width: '120px' }} onChange={e => e.target.value && transferVehicle(v.id, e.target.value)} defaultValue="">
                          <option value="">Transfer...</option>
                          {branches.map(b => <option key={b.id} value={b.id}>{b.city}</option>)}
                        </select>
                        {v.active && <button onClick={() => deactivateVehicle(v.id)} className="btn btn-outline-danger btn-sm">Deactivate</button>}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div></div>
          </div>
        </div>
      )}

      {tab === 'maintenance' && (
        <div className="row g-3">
          <div className="col-md-4">
            <div className="card border-0 shadow-sm"><div className="card-body">
              <h6 className="fw-bold mb-3">Schedule Maintenance</h6>
              <form onSubmit={scheduleMaint} className="d-grid gap-2">
                <select className="form-select form-select-sm" required value={newMaint.vehicleId} onChange={e => setNewMaint({ ...newMaint, vehicleId: e.target.value })}>
                  <option value="">Select Vehicle...</option>
                  {vehicles.map(v => <option key={v.id} value={v.id}>{v.registrationNumber} - {v.make} {v.model}</option>)}
                </select>
                <input type="date" className="form-control form-control-sm" value={newMaint.scheduledDate} onChange={e => setNewMaint({ ...newMaint, scheduledDate: e.target.value })} />
                <input type="number" className="form-control form-control-sm" placeholder="Due Mileage" value={newMaint.dueMileage} onChange={e => setNewMaint({ ...newMaint, dueMileage: Number(e.target.value) })} />
                <input className="form-control form-control-sm" placeholder="Tasks Description" required value={newMaint.tasksDescription} onChange={e => setNewMaint({ ...newMaint, tasksDescription: e.target.value })} />
                <div className="form-check"><input type="checkbox" className="form-check-input" checked={newMaint.startImmediately} onChange={e => setNewMaint({ ...newMaint, startImmediately: e.target.checked })} /><label className="form-check-label small">Flag UNDER_MAINTENANCE now</label></div>
                <button className="btn btn-warning btn-sm fw-semibold">Schedule Service</button>
              </form>
            </div></div>
          </div>
          <div className="col-md-8">
            <div className="card border-0 shadow-sm"><div className="card-body table-responsive">
              <table className="table table-sm align-middle">
                <thead><tr><th>Vehicle</th><th>Tasks</th><th>Due</th><th>Cost</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  {maintenance.map(m => (
                    <tr key={m.id}>
                      <td>{m.vehicle?.registrationNumber}</td>
                      <td>{m.tasksDescription} {m.alertTriggered && <span className="badge bg-danger">ALERT</span>}</td>
                      <td>{m.scheduledDate} / {m.dueMileage} km</td>
                      <td>PKR {m.cost}</td>
                      <td><span className="badge bg-info text-dark">{m.status}</span></td>
                      <td>{m.status !== 'COMPLETED' && <button onClick={() => completeMaint(m.id)} className="btn btn-success btn-sm">Complete</button>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div></div>
          </div>
        </div>
      )}

      {tab === 'gps' && (
        <div className="card border-0 shadow-sm"><div className="card-body table-responsive">
          <h6 className="fw-bold mb-3">Live GPS Telemetry Devices</h6>
          <table className="table table-sm">
            <thead><tr><th>Device Serial</th><th>Vehicle</th><th>Coordinates</th><th>Speed</th><th>Ignition</th><th>Last Ping</th></tr></thead>
            <tbody>
              {gpsList.map(g => (
                <tr key={g.id}>
                  <td><code>{g.deviceSerial}</code></td>
                  <td>{g.vehicle?.make} {g.vehicle?.model} ({g.vehicle?.registrationNumber})</td>
                  <td>{g.latitude.toFixed(4)}, {g.longitude.toFixed(4)}</td>
                  <td>{g.speedKmh} km/h</td>
                  <td><span className={`badge bg-${g.ignitionOn ? 'success' : 'secondary'}`}>{g.ignitionOn ? 'ON' : 'OFF'}</span></td>
                  <td>{g.lastPingAt?.slice(0, 16).replace('T', ' ')}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div></div>
      )}
    </div>
  );
}
