package tn.vulntrack.report_service.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.vulntrack.report_service.model.Report;

public interface ReportRepository extends JpaRepository<Report, String> {

    List<Report> findAllByOrderByGeneratedAtDesc();

    List<Report> findByAssetIdOrderByGeneratedAtDesc(String assetId);
}