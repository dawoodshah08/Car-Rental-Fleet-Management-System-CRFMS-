import React from 'react';

export default function Logo({ light = true, size = 38 }) {
  const textColor = light ? '#FFFFFF' : '#0F172A';
  const subColor = light ? '#94A3B8' : '#64748B';

  return (
    <div className="d-inline-flex align-items-center gap-2 user-select-none">
      <svg
        width={size}
        height={size}
        viewBox="0 0 48 48"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-label="DriveEasy Rentals Logo"
      >
        <rect width="48" height="48" rx="12" fill="#FF4D30" />
        {/* Speedometer / Road Arc */}
        <path
          d="M10 31C11.5 22 18.5 16 27.5 16C32.5 16 36.8 18 39.5 21.2"
          stroke="rgba(255,255,255,0.45)"
          strokeWidth="2.5"
          strokeLinecap="round"
        />
        {/* Sleek Car Silhouette */}
        <path
          d="M9 29.5L13.2 23.2C14.1 21.8 15.6 21 17.3 21H29.4C31 21 32.5 21.7 33.4 23L38.2 27.5C39.3 28.2 40 29.4 40 30.8V32.5C40 33.3 39.3 34 38.5 34H36.2C35.8 31.8 33.9 30.2 31.6 30.2C29.3 30.2 27.4 31.8 27 34H20.8C20.4 31.8 18.5 30.2 16.2 30.2C13.9 30.2 12 31.8 11.6 34H9.8C9.2 34 8.7 33.5 8.8 32.9L9 29.5Z"
          fill="#FFFFFF"
        />
        <circle cx="16.2" cy="34.2" r="2.7" fill="#0F172A" stroke="#FFFFFF" strokeWidth="1.5" />
        <circle cx="31.6" cy="34.2" r="2.7" fill="#0F172A" stroke="#FFFFFF" strokeWidth="1.5" />
      </svg>

      <div className="lh-1">
        <div className="fw-extrabold tracking-tight" style={{ fontSize: '1.22rem', color: textColor, fontWeight: 800 }}>
          Drive<span style={{ color: '#FF4D30' }}>Easy</span>
        </div>
        <div style={{ fontSize: '0.62rem', letterSpacing: '0.18em', color: subColor, fontWeight: 700 }}>
          RENTALS · CRFMS
        </div>
      </div>
    </div>
  );
}
