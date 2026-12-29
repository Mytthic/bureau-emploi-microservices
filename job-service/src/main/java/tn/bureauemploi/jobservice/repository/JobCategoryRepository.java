package tn.bureauemploi.jobservice.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.jobservice.entity.JobCategory;

public interface JobCategoryRepository extends JpaRepository<JobCategory, UUID> {
	boolean existsByName(String name);
}
