import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function NotificationsPage() {
  const { refreshNotifications } = useAuth();
  const [notifications, setNotifications] = useState([]);

  const load = async () => {
    const res = await api.get('/notifications');
    setNotifications(res.data.notifications || []);
    refreshNotifications();
  };

  useEffect(() => { load(); }, []);

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    load();
  };

  const markAll = async () => {
    await api.patch('/notifications/read-all');
    load();
  };

  return (
    <div className="container pb-5">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h4 className="fw-bold mb-0"><i className="bi bi-bell me-2 text-primary"></i>Notifications & Dispatch Logs</h4>
        <div className="d-flex gap-2">
          <button onClick={markAll} className="btn btn-outline-primary btn-sm">Mark All Read</button>
          <Link to="/" className="btn btn-secondary btn-sm">Back to Dashboard</Link>
        </div>
      </div>

      <div className="list-group shadow-sm">
        {notifications.length === 0 && (
          <div className="list-group-item text-muted text-center py-4">No notifications yet.</div>
        )}
        {notifications.map(n => (
          <div key={n.id} className={`list-group-item d-flex justify-content-between align-items-start ${!n.readStatus ? 'bg-white border-start border-4 border-primary' : 'bg-light'}`}>
            <div>
              <div className="d-flex align-items-center gap-2">
                <span className={`badge ${n.channel === 'IN_APP' ? 'bg-primary' : n.channel === 'EMAIL_LOG' ? 'bg-info text-dark' : 'bg-success'}`}>
                  {n.channel}
                </span>
                <strong>{n.title}</strong>
                {!n.readStatus && <span className="badge bg-danger">New</span>}
              </div>
              <p className="mb-1 small mt-1">{n.message}</p>
              <small className="text-muted">{new Date(n.createdAt).toLocaleString()}</small>
            </div>
            {!n.readStatus && (
              <button onClick={() => markRead(n.id)} className="btn btn-sm btn-outline-secondary">Mark Read</button>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
