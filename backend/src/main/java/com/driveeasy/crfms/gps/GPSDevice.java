package com.driveeasy.crfms.gps;

import com.driveeasy.crfms.vehicle.Vehicle;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * GPS telemetry device attached to a Vehicle.
 */
@Entity
@Table(name = "gps_devices")
public class GPSDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String deviceSerial;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vehicle_id", nullable = false, unique = true)
    private Vehicle vehicle;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false)
    private double speedKmh = 0.0;

    @Column(nullable = false)
    private boolean ignitionOn = false;

    @Column(nullable = false)
    private LocalDateTime lastPingAt = LocalDateTime.now();

    public GPSDevice() {}

    public GPSDevice(String deviceSerial, Vehicle vehicle, double latitude, double longitude,
                     double speedKmh, boolean ignitionOn) {
        this.deviceSerial = deviceSerial;
        this.vehicle = vehicle;
        this.latitude = latitude;
        this.longitude = longitude;
        this.speedKmh = speedKmh;
        this.ignitionOn = ignitionOn;
        this.lastPingAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDeviceSerial() { return deviceSerial; }
    public void setDeviceSerial(String deviceSerial) { this.deviceSerial = deviceSerial; }

    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getSpeedKmh() { return speedKmh; }
    public void setSpeedKmh(double speedKmh) { this.speedKmh = speedKmh; }

    public boolean isIgnitionOn() { return ignitionOn; }
    public void setIgnitionOn(boolean ignitionOn) { this.ignitionOn = ignitionOn; }

    public LocalDateTime getLastPingAt() { return lastPingAt; }
    public void setLastPingAt(LocalDateTime lastPingAt) { this.lastPingAt = lastPingAt; }
}
