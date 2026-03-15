package com.cereal_management.model; 

import jakarta.persistence.*;

@Entity
@Table(name = "CLIMATE_ZONE")
public class ClimateZone {
    @Id
    @Column(name = "climate_zone_id")
    private Long climateZoneId;

    @Column(name = "zone_code", length = 50)
    private String zoneCode;

    @Column(name = "zone_name")
    private String zoneName;

    @Column(name = "description")
    private String description;

    // Default Constructor
    public ClimateZone() {}

    // --- Getters and Setters ---
    public Long getClimateZoneId() { return climateZoneId; }
    public void setClimateZoneId(Long climateZoneId) { this.climateZoneId = climateZoneId; }

    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }

    public String getZoneName() { return zoneName; }
    public void setZoneName(String zoneName) { this.zoneName = zoneName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}