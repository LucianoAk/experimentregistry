package com.lucianoak.experimentregistry.repository;

import com.lucianoak.experimentregistry.model.Experiment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperimentRepository extends JpaRepository<Experiment, UUID> {
  boolean existsByTitle(String title);
}
