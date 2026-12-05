package com.lucianoak.experimentregistry.repository;

import com.lucianoak.experimentregistry.configuration.JpaConfig;
import com.lucianoak.experimentregistry.model.Experiment;
import com.lucianoak.experimentregistry.model.ExperimentStatus;
import com.lucianoak.experimentregistry.model.Researcher;
import com.lucianoak.experimentregistry.model.Workflow;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
@Import(JpaConfig.class)
public class ExperimentRepositoryTest {

  @Container @ServiceConnection
  private static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Autowired private ExperimentRepository experimentRepository;

  @Autowired private TestEntityManager entityManager;

  @Test
  void givenExistingTitle_whenCheckingIfTitleExists_thenReturnsTrue() {
    Workflow workflow = Workflow.builder().version(0).build();
    entityManager.persist(workflow);
    ExperimentStatus status = ExperimentStatus.builder().name("Draft").build();
    workflow.addStatus(status);
    entityManager.persist(status);

    Researcher researcher = Researcher.builder().name("John Doe").email("john@example.com").build();
    entityManager.persist(researcher);

    Experiment experiment =
        Experiment.builder()
            .title("Experiment A")
            .startDate(LocalDate.now())
            .workflow(workflow)
            .status(status)
            .researcher(researcher)
            .build();

    entityManager.persistFlushFind(experiment);

    boolean existsByTitle = experimentRepository.existsByTitle(experiment.getTitle());

    Assertions.assertTrue(existsByTitle);
  }

  @Test
  void givenNonExistingTitle_whenCheckingIfTitleExists_thenReturnsFalse() {
    boolean existsByTitle = experimentRepository.existsByTitle("Experiment A");
    Assertions.assertFalse(existsByTitle);
  }

  @AfterEach
  void tearDown() {
    experimentRepository.deleteAll();
    entityManager.clear();
  }
}
