import React, { useEffect, useState } from 'react';
import api from '../api/client';

export default function DriverDashboard() {
  const [trips, setTrips] = useState([]);
  const [msg, setMsg] = useState('');

  const loadTrips = async () => {
    const res = await api.get('/drivers/my-trips');
    setTrips(res.data);
  };

  useEffect(() => { loadTrips(); }, []);

  const updateStatus = async (id, status) => {
    await api.patch(`/drivers/assignments/${id}/status`, { status, notes: `Updated to ${status} by driver` });
    setMsg(`Trip #${id} updated to ${status}`);
    loadTrips();
  };

  return (
    <div className="container pb-5">
      <h4 className="fw-bold mb-3"><i className="bi bi-geo-alt-fill text-success me-2"></i>Driver Assigned Trips</h4>
      {msg && <div className="alert alert-success py-2">{msg}</div>}
      <div className="card shadow-sm border-0">
        <div className="card-body table-responsive">
          <table className="table table-hover align-middle">
            <thead className="table-light">
              <tr><th>Trip #</th><th>Status</th><th>Assigned At</th><th>Notes</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {trips.map(t => (
                <tr key={t.id}>
                  <td className="fw-bold">Trip #{t.id}</td>
                  <td><span className={`badge bg-${t.status === 'COMPLETED' ? 'success' : t.status === 'EN_ROUTE' ? 'primary' : 'warning text-dark'}`}>{t.status}</span></td>
                  <td>{t.assignedAt?.slice(0, 16).replace('T', ' ')}</td>
                  <td>{t.tripNotes || '-'}</td>
                  <td className="d-flex gap-2">
                    {t.status === 'ASSIGNED' && (
                      <button onClick={() => updateStatus(t.id, 'EN_ROUTE')} className="btn btn-primary btn-sm">Start Trip (En Route)</button>
                    )}
                    {t.status !== 'COMPLETED' && (
                      <button onClick={() => updateStatus(t.id, 'COMPLETED')} className="btn btn-success btn-sm">Mark Completed</button>
                    )}
                  </td>
                </tr>
              ))}
              {trips.length === 0 && <tr><td colSpan="5" className="text-center text-muted py-4">No trips assigned yet.</td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
