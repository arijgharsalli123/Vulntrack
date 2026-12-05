package tn.vulntrack.report_service.model;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "reports")
public class Report {

    @Id
    private String id;

    @Column(nullable = false)
    private String assetId;

    @Column(nullable = false)
    private Instant generatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "report_severity_counts",
            joinColumns = @JoinColumn(name = "report_id"))
    @MapKeyColumn(name = "severity")
    @Column(name = "total")
    private Map<String, Integer> countsBySeverity = new LinkedHashMap<>();

    private int openTickets;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }
    public Map<String, Integer> getCountsBySeverity() { return countsBySeverity; }
    public void setCountsBySeverity(Map<String, Integer> countsBySeverity) { this.countsBySeverity = countsBySeverity; }
    public int getOpenTickets() { return openTickets; }
    public void setOpenTickets(int openTickets) { this.openTickets = openTickets; }
}