package com.lucianoak.experimentregistry.service;

import com.lucianoak.experimentregistry.dto.experiment.request.CreateExperimentRequestDTO;
import com.lucianoak.experimentregistry.dto.experiment.request.UpdateExperimentRequestDTO;
import com.lucianoak.experimentregistry.dto.experiment.response.CreateExperimentResponseDTO;
import com.lucianoak.experimentregistry.dto.experiment.response.FindAllExperimentsResponseDTO;
import com.lucianoak.experimentregistry.dto.experiment.response.FindExperimentByIdResponseDTO;
import com.lucianoak.experimentregistry.dto.experiment.response.TitleAvailabilityResponseDTO;
import com.lucianoak.experimentregistry.dto.experiment.response.UpdateExperimentResponseDTO;
import com.lucianoak.experimentregistry.dto.experimentstatus.response.FindExperimentStatusResponseDTO;
import com.lucianoak.experimentregistry.dto.parameter.request.CreateParameterRequestDTO;
import com.lucianoak.experimentregistry.dto.parameter.request.UpdateExperimentParametersRequestDTO;
import com.lucianoak.experimentregistry.dto.parameter.response.CreateParameterResponseDTO;
import com.lucianoak.experimentregistry.dto.parameter.response.FindParameterResponseDTO;
import com.lucianoak.experimentregistry.dto.parameter.response.UpdateExperimentParametersResponseDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.FindResearcherResponseDTO;
import com.lucianoak.experimentregistry.dto.workflow.response.FindWorkflowResponseDTO;
import com.lucianoak.experimentregistry.exception.DuplicateExperimentTitleException;
import com.lucianoak.experimentregistry.exception.ExperimentNotFoundException;
import com.lucianoak.experimentregistry.exception.NoStatusAssociatedWithWorkflowException;
import com.lucianoak.experimentregistry.exception.ParameterNameAlreadyExistsInExperimentException;
import com.lucianoak.experimentregistry.exception.ParameterNotExistsInExperimentException;
import com.lucianoak.experimentregistry.exception.ResearcherNotFoundException;
import com.lucianoak.experimentregistry.exception.WorkflowNotFoundException;
import com.lucianoak.experimentregistry.model.Experiment;
import com.lucianoak.experimentregistry.model.ExperimentStatus;
import com.lucianoak.experimentregistry.model.Parameter;
import com.lucianoak.experimentregistry.model.Researcher;
import com.lucianoak.experimentregistry.model.Workflow;
import com.lucianoak.experimentregistry.repository.ExperimentRepository;
import com.lucianoak.experimentregistry.repository.ResearcherRepository;
import com.lucianoak.experimentregistry.repository.WorkflowRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ExperimentServiceTest {

  @Mock private ExperimentRepository experimentRepository;
  @Mock private ResearcherRepository researcherRepository;
  @Mock private WorkflowRepository workflowRepository;

  @InjectMocks private ExperimentService experimentService;

  @Nested
  class CreateTests {
    @Test
    void givenValidData_whenCreatingExperiment_thenReturnsCreatedExperimentResponseDTO() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();
      UUID experimentId = UUID.randomUUID();
      UUID parameterId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus status = ExperimentStatus.builder().name("Draft").build();
      status.setId(statusId);
      status.setCreatedAt(createdAt);

      workflow.addStatus(status);

      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      Experiment experiment =
          Experiment.builder()
              .title("Experiment 1")
              .startDate(LocalDate.now())
              .workflow(workflow)
              .status(status)
              .researcher(researcher)
              .build();
      experiment.setId(experimentId);
      experiment.setCreatedAt(createdAt);

      Parameter parameter =
          Parameter.builder()
              .name("Parameter 1")
              .measurement(BigDecimal.valueOf(10))
              .unit("m")
              .description("Parameter 1 description")
              .build();
      parameter.setId(parameterId);
      parameter.setCreatedAt(createdAt);

      experiment.addParameter(parameter);

      Mockito.when(experimentRepository.existsByTitle(experiment.getTitle())).thenReturn(false);
      Mockito.when(researcherRepository.findByIdAndActiveTrue(researcherId))
          .thenReturn(Optional.of(researcher));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(workflowId))
          .thenReturn(Optional.of(workflow));
      Mockito.when(experimentRepository.save(Mockito.any(Experiment.class))).thenReturn(experiment);

      CreateExperimentResponseDTO result =
          experimentService.create(
              new CreateExperimentRequestDTO(
                  experiment.getTitle(),
                  experiment.getStartDate(),
                  workflowId,
                  researcherId,
                  List.of(
                      new CreateParameterRequestDTO(
                          parameter.getName(),
                          parameter.getMeasurement(),
                          parameter.getUnit(),
                          parameter.getDescription()))));

      Assertions.assertAll(
          "Created experiment response",
          () ->
              Assertions.assertAll(
                  "Experiment information",
                  () ->
                      Assertions.assertEquals(
                          experimentId, result.id(), "Experiment Id should match"),
                  () ->
                      Assertions.assertEquals(
                          experiment.getTitle(), result.title(), "Experiment title should match"),
                  () ->
                      Assertions.assertEquals(
                          experiment.getStartDate(),
                          result.startDate(),
                          "Experiment start date should match"),
                  () ->
                      Assertions.assertNull(
                          result.finishDate(), "Experiment finish date should be null"),
                  () -> Assertions.assertNull(result.result(), "Experiment result should be null"),
                  () ->
                      Assertions.assertNotNull(
                          result.createdAt(), "Experiment creation date should not be null")),
          () ->
              Assertions.assertAll(
                  "Workflow information",
                  () -> Assertions.assertNotNull(result.workflow(), "Workflow should not be null"),
                  () ->
                      Assertions.assertEquals(
                          workflowId, result.workflow().id(), "Workflow Id should match"),
                  () ->
                      Assertions.assertEquals(
                          workflow.getVersion(),
                          result.workflow().version(),
                          "Workflow version should match"),
                  () ->
                      Assertions.assertNotNull(
                          result.workflow().createdAt(),
                          "Workflow creation date should not be null")),
          () ->
              Assertions.assertAll(
                  "Status information",
                  () ->
                      Assertions.assertNotNull(
                          result.status(), "Experiment status should not be null"),
                  () ->
                      Assertions.assertEquals(
                          statusId, result.status().id(), "Experiment status Id should match"),
                  () ->
                      Assertions.assertEquals(
                          status.getName(),
                          result.status().name(),
                          "Experiment status name should match"),
                  () ->
                      Assertions.assertNotNull(
                          result.status().createdAt(),
                          "Experiment status creation date should not be null")),
          () ->
              Assertions.assertAll(
                  "Researcher information",
                  () ->
                      Assertions.assertNotNull(
                          result.researcher(), "Researcher should not be null"),
                  () ->
                      Assertions.assertEquals(
                          researcherId, result.researcher().id(), "Researcher Id should match"),
                  () ->
                      Assertions.assertEquals(
                          researcher.getName(),
                          result.researcher().name(),
                          "Researcher name should match"),
                  () ->
                      Assertions.assertEquals(
                          researcher.getEmail(),
                          result.researcher().email(),
                          "Researcher email should match"),
                  () ->
                      Assertions.assertNotNull(
                          result.researcher().createdAt(),
                          "Researcher creation date should not be null")),
          () ->
              Assertions.assertAll(
                  "Parameter information",
                  () ->
                      Assertions.assertEquals(
                          1,
                          result.parameters().size(),
                          "Experiment should contain exactly one parameter"),
                  () -> {
                    if (!result.parameters().isEmpty()) {
                      CreateParameterResponseDTO resultParameter = result.parameters().get(0);

                      Assertions.assertAll(
                          "Parameter details",
                          () ->
                              Assertions.assertEquals(
                                  parameterId, resultParameter.id(), "Parameter Id should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getName(),
                                  resultParameter.name(),
                                  "Parameter name should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getMeasurement(),
                                  resultParameter.measurement(),
                                  "Parameter measurement should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getUnit(),
                                  resultParameter.unit(),
                                  "Parameter unit should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getDescription(),
                                  resultParameter.description(),
                                  "Parameter description should match"),
                          () ->
                              Assertions.assertNotNull(
                                  resultParameter.createdAt(),
                                  "Parameter creation date should not be null"));
                    }
                  }));

      ArgumentCaptor<Experiment> captor = ArgumentCaptor.forClass(Experiment.class);
      Mockito.verify(experimentRepository).save(captor.capture());
      Experiment capturedExperiment = captor.getValue();

      Assertions.assertAll(
          "Saved experiment verification",
          () ->
              Assertions.assertAll(
                  "Saved experiment information",
                  () ->
                      Assertions.assertEquals(
                          experiment.getTitle(),
                          capturedExperiment.getTitle(),
                          "Saved experiment title should match"),
                  () ->
                      Assertions.assertEquals(
                          experiment.getStartDate(),
                          capturedExperiment.getStartDate(),
                          "Saved experiment start date should match")),
          () ->
              Assertions.assertAll(
                  "Saved experiment relationships",
                  () ->
                      Assertions.assertEquals(
                          workflowId,
                          capturedExperiment.getWorkflow().getId(),
                          "Saved experiment workflow Id should match"),
                  () ->
                      Assertions.assertEquals(
                          statusId,
                          capturedExperiment.getStatus().getId(),
                          "Saved experiment status Id should match"),
                  () ->
                      Assertions.assertEquals(
                          researcherId,
                          capturedExperiment.getResearcher().getId(),
                          "Saved experiment researcher Id should match")),
          () ->
              Assertions.assertAll(
                  "Saved experiment parameters",
                  () ->
                      Assertions.assertEquals(
                          1,
                          capturedExperiment.getParameters().size(),
                          "Saved experiment should contain exactly one parameter"),
                  () -> {
                    if (!capturedExperiment.getParameters().isEmpty()) {
                      Parameter capturedParameter = capturedExperiment.getParameters().get(0);

                      Assertions.assertAll(
                          "Saved parameter details",
                          () ->
                              Assertions.assertEquals(
                                  parameter.getName(),
                                  capturedParameter.getName(),
                                  "Saved parameter name should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getMeasurement(),
                                  capturedParameter.getMeasurement(),
                                  "Saved parameter measurement should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getUnit(),
                                  capturedParameter.getUnit(),
                                  "Saved parameter unit should match"),
                          () ->
                              Assertions.assertEquals(
                                  parameter.getDescription(),
                                  capturedParameter.getDescription(),
                                  "Saved parameter description should match"));
                    }
                  }));
    }

    @Test
    void givenExistingTitle_whenCreatingExperiment_thenThrowsDuplicateExperimentTitleException() {
      CreateExperimentRequestDTO dto =
          new CreateExperimentRequestDTO(
              "Experiment 1",
              LocalDate.now(),
              UUID.randomUUID(),
              UUID.randomUUID(),
              List.of(
                  new CreateParameterRequestDTO(
                      "Parameter 1", BigDecimal.valueOf(10), "m", "Parameter description")));

      Mockito.when(experimentRepository.existsByTitle(dto.title())).thenReturn(true);

      Assertions.assertThrows(
          DuplicateExperimentTitleException.class,
          () -> experimentService.create(dto),
          "Creating a experiment with a existing title should throw"
              + " DuplicateExperimentTitleException");

      Mockito.verify(experimentRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void givenUnavailableResearcher_whenCreatingExperiment_thenThrowsResearcherNotFoundException() {
      CreateExperimentRequestDTO dto =
          new CreateExperimentRequestDTO(
              "Experiment 1",
              LocalDate.now(),
              UUID.randomUUID(),
              UUID.randomUUID(),
              List.of(
                  new CreateParameterRequestDTO(
                      "Parameter 1", BigDecimal.valueOf(10), "m", "Parameter description")));

      Mockito.when(experimentRepository.existsByTitle(dto.title())).thenReturn(false);
      Mockito.when(researcherRepository.findByIdAndActiveTrue(dto.researcherId()))
          .thenReturn(Optional.empty());

      Assertions.assertThrows(
          ResearcherNotFoundException.class,
          () -> experimentService.create(dto),
          "Creating a experiment with a unavailable researcher should throw"
              + " ResearcherNotFoundException");

      Mockito.verify(experimentRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void givenUnavailableWorkflow_whenCreatingExperiment_thenThrowsWorkflowNotFoundException() {
      CreateExperimentRequestDTO dto =
          new CreateExperimentRequestDTO(
              "Experiment 1",
              LocalDate.now(),
              UUID.randomUUID(),
              UUID.randomUUID(),
              List.of(
                  new CreateParameterRequestDTO(
                      "Parameter 1", BigDecimal.valueOf(10), "m", "Parameter description")));

      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();

      Mockito.when(experimentRepository.existsByTitle(dto.title())).thenReturn(false);
      Mockito.when(researcherRepository.findByIdAndActiveTrue(dto.researcherId()))
          .thenReturn(Optional.of(researcher));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(dto.workflowId()))
          .thenReturn(Optional.empty());

      Assertions.assertThrows(
          WorkflowNotFoundException.class,
          () -> experimentService.create(dto),
          "Creating an experiment with an unavailable workflow should throw "
              + "WorkflowNotFoundException");

      Mockito.verify(experimentRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void
        givenWorkflowWithNoStatus_whenCreatingExperiment_thenThrowsNoStatusAssociatedWithWorkflowException() {
      CreateExperimentRequestDTO dto =
          new CreateExperimentRequestDTO(
              "Experiment 1",
              LocalDate.now(),
              UUID.randomUUID(),
              UUID.randomUUID(),
              List.of(
                  new CreateParameterRequestDTO(
                      "Parameter 1", BigDecimal.valueOf(10), "m", "Parameter description")));

      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      Workflow workflow = Workflow.builder().version(0).build();

      Mockito.when(experimentRepository.existsByTitle(dto.title())).thenReturn(false);
      Mockito.when(researcherRepository.findByIdAndActiveTrue(dto.researcherId()))
          .thenReturn(Optional.of(researcher));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(dto.workflowId()))
          .thenReturn(Optional.of(workflow));

      Assertions.assertThrows(
          NoStatusAssociatedWithWorkflowException.class,
          () -> experimentService.create(dto),
          "Creating an experiment with a workflow that has no status should throw "
              + "NoStatusAssociatedWithWorkflowException");

      Mockito.verify(experimentRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void
        givenDuplicateParameterName_whenCreatingExperiment_thenThrowsParameterNameAlreadyExistsInExperimentException() {
      CreateExperimentRequestDTO dto =
          new CreateExperimentRequestDTO(
              "Experiment 1",
              LocalDate.now(),
              UUID.randomUUID(),
              UUID.randomUUID(),
              List.of(
                  new CreateParameterRequestDTO(
                      "Duplicate Parameter", BigDecimal.valueOf(10), "m", "Parameter description"),
                  new CreateParameterRequestDTO(
                      "Duplicate Parameter",
                      BigDecimal.valueOf(10),
                      "m",
                      "Parameter description")));

      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      Workflow workflow = Workflow.builder().version(0).build();
      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      workflow.addStatus(experimentStatus);

      Mockito.when(experimentRepository.existsByTitle(dto.title())).thenReturn(false);
      Mockito.when(researcherRepository.findByIdAndActiveTrue(dto.researcherId()))
          .thenReturn(Optional.of(researcher));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(dto.workflowId()))
          .thenReturn(Optional.of(workflow));

      Assertions.assertThrows(
          ParameterNameAlreadyExistsInExperimentException.class,
          () -> experimentService.create(dto),
          "Creating an experiment with parameters that have duplicate names should throw "
              + "ParameterNameAlreadyExistsInExperimentException");

      Mockito.verify(experimentRepository, Mockito.never()).save(Mockito.any());
    }
  }

  @Nested
  class CheckTitleAvailabilityTests {
    @Test
    void givenAvailableTitle_whenCheckingTitleAvailability_thenReturnsAvailableTrue() {
      String title = "Experiment 1";
      Mockito.when(experimentRepository.existsByTitle(title)).thenReturn(false);

      TitleAvailabilityResponseDTO result = experimentService.checkTitleAvailability(title);

      Assertions.assertTrue(
          result.available(),
          "Checking title availability with non existing title should return available as true");
    }

    @Test
    void givenUnavailableTitle_whenCheckingTitleAvailability_thenReturnsAvailableFalse() {
      String title = "Experiment 1";
      Mockito.when(experimentRepository.existsByTitle(title)).thenReturn(true);

      TitleAvailabilityResponseDTO result = experimentService.checkTitleAvailability(title);

      Assertions.assertFalse(
          result.available(),
          "Checking title availability with existing title should return available as false");
    }
  }

  @Nested
  class FindAllTests {
    @Test
    void givenOneExperiment_whenFindingAll_thenReturnsCorrectDTO() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      List<Experiment> experiments =
          List.of(
              Experiment.builder()
                  .title("Experiment 1")
                  .startDate(LocalDate.now())
                  .workflow(workflow)
                  .status(experimentStatus)
                  .researcher(researcher)
                  .build());

      Mockito.when(experimentRepository.findAll()).thenReturn(experiments);

      List<FindAllExperimentsResponseDTO> result = experimentService.findAll();

      Assertions.assertEquals(
          experiments.stream()
              .map(e ->
                  new FindAllExperimentsResponseDTO(
                      e.getId(),
                      e.getTitle(),
                      e.getStartDate(),
                      e.getFinishDate(),
                      new FindExperimentStatusResponseDTO(
                          e.getStatus().getId(),
                          e.getStatus().getName(),
                          e.getStatus().getSequenceOrder(),
                          e.getStatus().getCreatedAt()),
                      new FindResearcherResponseDTO(
                          e.getResearcher().getId(),
                          e.getResearcher().getName(),
                          e.getResearcher().getEmail(),
                          e.getResearcher().getCreatedAt())))
              .toList(),
          result,
          "Finding all with a single experiment should return list with the correct dto for the"
              + " experiment");
    }

    @Test
    void givenMultipleExperiments_whenFindingAll_thenReturnsAllDTOs() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      List<Experiment> experiments =
          List.of(
              Experiment.builder()
                  .title("Experiment 1")
                  .startDate(LocalDate.now())
                  .workflow(workflow)
                  .status(experimentStatus)
                  .researcher(researcher)
                  .build(),
              Experiment.builder()
                  .title("Experiment 2")
                  .startDate(LocalDate.now())
                  .workflow(workflow)
                  .status(experimentStatus)
                  .researcher(researcher)
                  .build(),
              Experiment.builder()
                  .title("Experiment 3")
                  .startDate(LocalDate.now())
                  .workflow(workflow)
                  .status(experimentStatus)
                  .researcher(researcher)
                  .build());

      Mockito.when(experimentRepository.findAll()).thenReturn(experiments);

      List<FindAllExperimentsResponseDTO> result = experimentService.findAll();

      Assertions.assertEquals(
          experiments.stream()
              .map(e ->
                  new FindAllExperimentsResponseDTO(
                      e.getId(),
                      e.getTitle(),
                      e.getStartDate(),
                      e.getFinishDate(),
                      new FindExperimentStatusResponseDTO(
                          e.getStatus().getId(),
                          e.getStatus().getName(),
                          e.getStatus().getSequenceOrder(),
                          e.getStatus().getCreatedAt()),
                      new FindResearcherResponseDTO(
                          e.getResearcher().getId(),
                          e.getResearcher().getName(),
                          e.getResearcher().getEmail(),
                          e.getResearcher().getCreatedAt())))
              .toList(),
          result,
          "Finding all with a multiple experiments should return list with the correct dto for the"
              + " experiments");
    }

    @Test
    void givenNoExperiments_whenFindingAll_thenReturnsEmptyList() {
      Mockito.when(experimentRepository.findAll()).thenReturn(List.of());

      List<FindAllExperimentsResponseDTO> result = experimentService.findAll();

      Assertions.assertTrue(
          result.isEmpty(), "Finding all with a no experiments should return empty list");
    }
  }

  @Nested
  class FindByIdTests {
    @Test
    void givenExistingExperiment_whenFindingById_thenReturnsFindExperimentByIdResponseDTO() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();
      UUID experimentId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      Experiment experiment =
          Experiment.builder()
              .title("Experiment 1")
              .startDate(LocalDate.now())
              .workflow(workflow)
              .status(experimentStatus)
              .researcher(researcher)
              .build();
      experiment.setId(experimentId);

      Mockito.when(experimentRepository.findById(experimentId)).thenReturn(Optional.of(experiment));

      FindExperimentByIdResponseDTO result = experimentService.findById(experimentId);

      Assertions.assertEquals(
          new FindExperimentByIdResponseDTO(
              experiment.getId(),
              experiment.getTitle(),
              experiment.getStartDate(),
              experiment.getFinishDate(),
              experiment.getResult(),
              new FindWorkflowResponseDTO(
                  experiment.getWorkflow().getId(),
                  experiment.getWorkflow().getVersion(),
                  experiment.getWorkflow().getStatuses().stream()
                      .map(s ->
                          new FindExperimentStatusResponseDTO(
                              s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
                      .toList(),
                  experiment.getWorkflow().getCreatedAt()),
              new FindExperimentStatusResponseDTO(
                  experiment.getStatus().getId(),
                  experiment.getStatus().getName(),
                  experiment.getStatus().getSequenceOrder(),
                  experiment.getStatus().getCreatedAt()),
              new FindResearcherResponseDTO(
                  experiment.getResearcher().getId(),
                  experiment.getResearcher().getName(),
                  experiment.getResearcher().getEmail(),
                  experiment.getResearcher().getCreatedAt()),
              experiment.getParameters().stream()
                  .map(p ->
                      new FindParameterResponseDTO(
                          p.getId(),
                          p.getName(),
                          p.getMeasurement(),
                          p.getUnit(),
                          p.getDescription(),
                          p.getCreatedAt()))
                  .toList(),
              experiment.getCreatedAt()),
          result,
          "Finding by id with a existing experiment should return FindExperimentByIdResponseDTO");
    }

    @Test
    void givenNonExistingExperiment_whenFindingById_thenThrowsExperimentNotFoundException() {
      UUID experimentId = UUID.randomUUID();

      Mockito.when(experimentRepository.findById(experimentId)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ExperimentNotFoundException.class,
          () -> experimentService.findById(experimentId),
          "Finding by id with a non existing experiment should throw ExperimentNotFoundException");
    }
  }

  @Nested
  class UpdateTests {
    private Experiment experiment;

    @BeforeEach
    void setup() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();
      UUID experimentId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      experiment =
          Experiment.builder()
              .title("Experiment 1")
              .startDate(LocalDate.now())
              .workflow(workflow)
              .status(experimentStatus)
              .researcher(researcher)
              .build();
      experiment.setId(experimentId);
    }

    @Test
    void givenProvidedTitle_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUpdatedTitle() {
      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO("new title", null, null, null, null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          dto.title(),
          result.title(),
          "Updating with a provided title should return dto with updated title");
    }

    @Test
    void
        givenProvidedStartDate_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUpdatedStartDate() {
      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, LocalDate.of(1970, 1, 1), null, null, null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          dto.startDate(),
          result.startDate(),
          "Updating with a provided start date should return dto with updated start date");
    }

    @Test
    void
        givenProvidedFinishDate_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUpdatedFinishDate() {
      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, LocalDate.of(1970, 1, 1), null, null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          dto.finishDate(),
          result.finishDate(),
          "Updating with a provided finish date should return dto with updated finish date");
    }

    @Test
    void
        givenProvidedResult_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUpdatedResult() {
      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, "Success", null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          dto.result(),
          result.result(),
          "Updating with a provided result should return dto with updated result");
    }

    @Test
    void
        givenProvidedWorkflow_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUpdatedWorkflowAndStatus() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, null, newWorkflow.getId(), null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflow.getId()))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertAll(
          "Update experiment response",
          () ->
              Assertions.assertAll(
                  "Workflow information",
                  () ->
                      Assertions.assertEquals(
                          new FindWorkflowResponseDTO(
                              newWorkflow.getId(),
                              newWorkflow.getVersion(),
                              newWorkflow.getStatuses().stream()
                                  .map(s ->
                                      new FindExperimentStatusResponseDTO(
                                          s.getId(),
                                          s.getName(),
                                          s.getSequenceOrder(),
                                          s.getCreatedAt()))
                                  .toList(),
                              newWorkflow.getCreatedAt()),
                          result.workflow(),
                          "Updating with a provided workflow should return dto with updated"
                              + " workflow")),
          () ->
              Assertions.assertAll(
                  "Experiment Status information",
                  () ->
                      Assertions.assertEquals(
                          new FindExperimentStatusResponseDTO(
                              newExperimentStatus.getId(),
                              newExperimentStatus.getName(),
                              newExperimentStatus.getSequenceOrder(),
                              newExperimentStatus.getCreatedAt()),
                          result.status(),
                          "Updating with a provided workflow should return dto with updated"
                              + " experiment status")));
    }

    @Test
    void
        givenProvidedResearcher_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUpdatedResearcher() {
      UUID researcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Researcher newResearcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      newResearcher.setId(researcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, null, null, newResearcher.getId());

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcher.getId()))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          new FindResearcherResponseDTO(
              newResearcher.getId(),
              newResearcher.getName(),
              newResearcher.getEmail(),
              newResearcher.getCreatedAt()),
          result.researcher(),
          "Updating with a provided researcher should return dto with updated researcher");
    }

    @Test
    void givenAllFields_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithAllFieldsUpdated() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              "Success",
              newWorkflowId,
              newResearcherId);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertAll(
          "Update experiment response",
          () ->
              Assertions.assertEquals(
                  dto.title(),
                  result.title(),
                  "Updating with all fields provided should return dto with updated title"),
          () ->
              Assertions.assertEquals(
                  dto.startDate(),
                  result.startDate(),
                  "Updating with all fields provided should return dto with updated start date"),
          () ->
              Assertions.assertEquals(
                  dto.finishDate(),
                  result.finishDate(),
                  "Updating with all fields provided should return dto with updated finish date"),
          () ->
              Assertions.assertEquals(
                  dto.result(),
                  result.result(),
                  "Updating with all fields provided should return dto with updated result"),
          () ->
              Assertions.assertEquals(
                  new FindWorkflowResponseDTO(
                      newWorkflow.getId(),
                      newWorkflow.getVersion(),
                      newWorkflow.getStatuses().stream()
                          .map(s ->
                              new FindExperimentStatusResponseDTO(
                                  s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
                          .toList(),
                      newWorkflow.getCreatedAt()),
                  result.workflow(),
                  "Updating with all fields provided should return dto with updated workflow"),
          () ->
              Assertions.assertEquals(
                  new FindExperimentStatusResponseDTO(
                      newExperimentStatus.getId(),
                      newExperimentStatus.getName(),
                      newExperimentStatus.getSequenceOrder(),
                      newExperimentStatus.getCreatedAt()),
                  result.status(),
                  "Updating with all fields provided should return dto with updated experiment"
                      + " status"),
          () ->
              Assertions.assertEquals(
                  new FindResearcherResponseDTO(
                      newResearcher.getId(),
                      newResearcher.getName(),
                      newResearcher.getEmail(),
                      newResearcher.getCreatedAt()),
                  result.researcher(),
                  "Updating with all fields provided should return dto with updated researcher"));
    }

    @Test
    void givenNullTitle_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedTitle() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              null,
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              "Success",
              newWorkflowId,
              newResearcherId);

      String originalTitle = experiment.getTitle();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          originalTitle,
          result.title(),
          "Updating with a null title should return dto with unchanged title");
    }

    @Test
    void givenBlankTitle_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedTitle() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "",
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              "Success",
              newWorkflowId,
              newResearcherId);

      String originalTitle = experiment.getTitle();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          originalTitle,
          result.title(),
          "Updating with a blank title should return dto with unchanged title");
    }

    @Test
    void
        givenNullStartDate_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedStartDate() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              null,
              LocalDate.of(1970, 2, 1),
              "Success",
              newWorkflowId,
              newResearcherId);

      LocalDate originalStartDate = experiment.getStartDate();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          originalStartDate,
          result.startDate(),
          "Updating with a null start date return dto with unchanged start date");
    }

    @Test
    void
        givenNullFinishDate_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedFinishDate() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              LocalDate.of(1970, 1, 1),
              null,
              "Success",
              newWorkflowId,
              newResearcherId);

      LocalDate originalFinishDate = experiment.getFinishDate();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          originalFinishDate,
          result.finishDate(),
          "Updating with a null finish date return dto with unchanged finish date");
    }

    @Test
    void givenNullResult_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedResult() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              null,
              newWorkflowId,
              newResearcherId);

      String originalResult = experiment.getResult();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          originalResult,
          result.result(),
          "Updating with a null result return dto with unchanged result");
    }

    @Test
    void givenBlankResult_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedResult() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              "",
              newWorkflowId,
              newResearcherId);

      String originalResult = experiment.getResult();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          originalResult,
          result.result(),
          "Updating with a blank result return dto with unchanged result");
    }

    @Test
    void
        givenNullWorkflowId_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedWorkflowAndStatus() {
      UUID newResearcherId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Researcher newResearcher =
          Researcher.builder().name("New Researcher").email("newresearcher@email.com").build();
      newResearcher.setId(newResearcherId);
      newResearcher.setCreatedAt(createdAt);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              "Success",
              null,
              newResearcherId);

      Workflow originalWorkflow = experiment.getWorkflow();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(newResearcherId))
          .thenReturn(Optional.of(newResearcher));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          new FindWorkflowResponseDTO(
              originalWorkflow.getId(),
              originalWorkflow.getVersion(),
              originalWorkflow.getStatuses().stream()
                  .map(s ->
                      new FindExperimentStatusResponseDTO(
                          s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
                  .toList(),
              originalWorkflow.getCreatedAt()),
          result.workflow(),
          "Updating with a null workflowId return dto with unchanged workflow");
      Mockito.verifyNoInteractions(workflowRepository);
    }

    @Test
    void
        givenNullResearcherId_whenUpdating_thenReturnsUpdateExperimentResponseDTOWithUnchangedResearcher() {
      UUID newWorkflowId = UUID.randomUUID();
      UUID newStatusId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      ExperimentStatus newExperimentStatus = ExperimentStatus.builder().name("TO DO").build();
      newExperimentStatus.setId(newStatusId);
      newExperimentStatus.setCreatedAt(createdAt);
      newWorkflow.addStatus(newExperimentStatus);

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(
              "New title",
              LocalDate.of(1970, 1, 1),
              LocalDate.of(1970, 2, 1),
              "Success",
              newWorkflowId,
              null);

      Researcher originalResearcher = experiment.getResearcher();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      UpdateExperimentResponseDTO result = experimentService.update(experiment.getId(), dto);

      Assertions.assertEquals(
          new FindResearcherResponseDTO(
              originalResearcher.getId(),
              originalResearcher.getName(),
              originalResearcher.getEmail(),
              originalResearcher.getCreatedAt()),
          result.researcher(),
          "Updating with a null researcherId return dto with unchanged researcher");
      Mockito.verifyNoInteractions(researcherRepository);
    }

    @Test
    void givenUnavailableExperiment_whenUpdating_thenThrowsExperimentNotFoundException() {
      UUID experimentId = UUID.randomUUID();
      Mockito.when(experimentRepository.findById(experimentId)).thenReturn(Optional.empty());

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, null, null, null);

      Assertions.assertThrows(
          ExperimentNotFoundException.class,
          () -> experimentService.update(experimentId, dto),
          "Updating with unavailable experiment should throw ExperimentNotFoundException");
    }

    @Test
    void givenUnavailableWorkflow_whenUpdating_thenThrowsWorkflowNotFoundException() {
      UUID workflowId = UUID.randomUUID();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(workflowId))
          .thenReturn(Optional.empty());

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, null, workflowId, null);

      Assertions.assertThrows(
          WorkflowNotFoundException.class,
          () -> experimentService.update(experiment.getId(), dto),
          "Updating with unavailable worklfow should throw WorkflowNotFoundException");
    }

    @Test
    void
        givenWorkflowWithoutStatuses_whenUpdating_thenThrowsNoStatusAssociatedWithWorkflowException() {
      UUID newWorkflowId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow newWorkflow = Workflow.builder().version(1).build();
      newWorkflow.setId(newWorkflowId);
      newWorkflow.setCreatedAt(createdAt);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(workflowRepository.findByIdAndActiveTrue(newWorkflowId))
          .thenReturn(Optional.of(newWorkflow));

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, null, newWorkflowId, null);

      Assertions.assertThrows(
          NoStatusAssociatedWithWorkflowException.class,
          () -> experimentService.update(experiment.getId(), dto),
          "Updating with a worklfow that has no status associated should throw"
              + " NoStatusAssociatedWithWorkflowException");
    }

    @Test
    void givenUnavailableResearcher_whenUpdating_thenThrowsResearcherNotFoundException() {
      UUID researcherId = UUID.randomUUID();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(researcherRepository.findByIdAndActiveTrue(researcherId))
          .thenReturn(Optional.empty());

      UpdateExperimentRequestDTO dto =
          new UpdateExperimentRequestDTO(null, null, null, null, null, researcherId);

      Assertions.assertThrows(
          ResearcherNotFoundException.class,
          () -> experimentService.update(experiment.getId(), dto),
          "Updating with unavailable researcher should throw ResearcherNotFoundException");
    }
  }

  @Nested
  class DeleteTests {
    @Test
    void givenExistingExperiment_whenDeleting_thenExperimentIsDeleted() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();
      UUID experimentId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      Experiment experiment =
          Experiment.builder()
              .title("Experiment 1")
              .startDate(LocalDate.now())
              .workflow(workflow)
              .status(experimentStatus)
              .researcher(researcher)
              .build();
      experiment.setId(experimentId);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));

      experimentService.delete(experiment.getId());

      Mockito.verify(experimentRepository).findById(experiment.getId());
      Mockito.verify(experimentRepository).delete(experiment);
    }

    @Test
    void givenNonExistingExperiment_whenDeleting_thenThrowsExperimentNotFoundException() {
      UUID experimentId = UUID.randomUUID();

      Mockito.when(experimentRepository.findById(experimentId)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ExperimentNotFoundException.class,
          () -> experimentService.delete(experimentId),
          "Updating with non existing experiment should throw ExperimentNotFoundException");
    }
  }

  @Nested
  class UpdateParametersTests {
    private Experiment experiment;
    private Parameter parameter;

    @BeforeEach
    void setup() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();
      UUID experimentId = UUID.randomUUID();
      UUID parameterId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      experiment =
          Experiment.builder()
              .title("Experiment 1")
              .startDate(LocalDate.now())
              .workflow(workflow)
              .status(experimentStatus)
              .researcher(researcher)
              .build();
      experiment.setId(experimentId);

      parameter =
          Parameter.builder()
              .name("Temperature")
              .measurement(new BigDecimal("25.5"))
              .unit("Celsius")
              .description("Original description")
              .build();
      parameter.setId(parameterId);

      experiment.addParameter(parameter);
    }

    @Test
    void
        givenProvidedName_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUpdatedName() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(parameter.getId(), "New name", null, null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          dto.name(),
          result.getFirst().name(),
          "Updating with a provided name should return dto with updated name");
    }

    @Test
    void
        givenProvidedMeasurement_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUpdatedMeasurement() {
      BigDecimal newMeasurement = new BigDecimal("30.5");

      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), null, newMeasurement, null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          newMeasurement,
          result.getFirst().measurement(),
          "Updating with a provided measurement should return dto with updated measurement");
    }

    @Test
    void
        givenProvidedUnit_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUpdatedUnit() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(parameter.getId(), null, null, "Kelvin", null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          dto.unit(),
          result.getFirst().unit(),
          "Updating with a provided unit should return dto with updated unit");
    }

    @Test
    void
        givenProvidedDescription_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUpdatedDescription() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), null, null, null, "New description");

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          dto.description(),
          result.getFirst().description(),
          "Updating with a provided description should return dto with updated description");
    }

    @Test
    void
        givenAllFields_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithAllFieldsUpdated() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), "New name", new BigDecimal("30.5"), "Kelvin", "New description");

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertAll(
          "Update experiment parameters response",
          () ->
              Assertions.assertEquals(
                  dto.id(),
                  result.getFirst().id(),
                  "Updating with all fields provided should return dto with the parameter id"),
          () ->
              Assertions.assertEquals(
                  dto.name(),
                  result.getFirst().name(),
                  "Updating with all fields provided should return dto with updated name"),
          () ->
              Assertions.assertEquals(
                  dto.measurement(),
                  result.getFirst().measurement(),
                  "Updating with all fields provided should return dto with updated measurement"),
          () ->
              Assertions.assertEquals(
                  dto.unit(),
                  result.getFirst().unit(),
                  "Updating with all fields provided should return dto with updated unit"),
          () ->
              Assertions.assertEquals(
                  dto.description(),
                  result.getFirst().description(),
                  "Updating with all fields provided should return dto with updated description"));
    }

    @Test
    void
        givenNullName_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedName() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), null, new BigDecimal("30.5"), "Kelvin", "New description");

      String originalName = parameter.getName();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalName,
          result.getFirst().name(),
          "Updating with a null name should return dto with unchanged name");
    }

    @Test
    void
        givenNullMeasurement_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedMeasurement() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), "New name", null, "Kelvin", "New description");

      BigDecimal originalMeasurement = parameter.getMeasurement();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalMeasurement,
          result.getFirst().measurement(),
          "Updating with a null measurement should return dto with unchanged measurement");
    }

    @Test
    void
        givenNullUnit_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedUnit() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), "New name", new BigDecimal("30.5"), null, "New description");

      String originalUnit = parameter.getUnit();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalUnit,
          result.getFirst().unit(),
          "Updating with a null unit should return dto with unchanged unit");
    }

    @Test
    void
        givenNullDescription_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedDescription() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), "New name", new BigDecimal("30.5"), "Kelvin", null);

      String originalDescription = parameter.getDescription();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalDescription,
          result.getFirst().description(),
          "Updating with a null description should return dto with unchanged description");
    }

    @Test
    void
        givenBlankName_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedName() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(parameter.getId(), "", null, null, null);

      String originalName = parameter.getName();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalName,
          result.getFirst().name(),
          "Updating with a blank name should return dto with unchanged name");
    }

    @Test
    void
        givenBlankUnit_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedUnit() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(parameter.getId(), null, null, "", null);

      String originalUnit = parameter.getUnit();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalUnit,
          result.getFirst().unit(),
          "Updating with a blank unit should return dto with unchanged unit");
    }

    @Test
    void
        givenBlankDescription_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithUnchangedDescription() {
      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(parameter.getId(), null, null, null, "");

      String originalDescription = parameter.getDescription();

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(dto));

      Assertions.assertEquals(
          originalDescription,
          result.getFirst().description(),
          "Updating with a blank description should return dto with unchanged description");
    }

    @Test
    void
        givenMultipleParameters_whenUpdatingParameters_thenReturnsUpdateExperimentParametersResponseDTOWithAllParametersUpdated() {
      Parameter secondParameter =
          Parameter.builder()
              .name("Pressure")
              .measurement(new BigDecimal("10.5"))
              .unit("Bar")
              .description("Original pressure description")
              .build();
      secondParameter.setId(UUID.randomUUID());

      experiment.addParameter(secondParameter);

      UpdateExperimentParametersRequestDTO firstDto =
          new UpdateExperimentParametersRequestDTO(
              parameter.getId(), "New temperature", new BigDecimal("35.5"), "Celsius", "New temp");

      UpdateExperimentParametersRequestDTO secondDto =
          new UpdateExperimentParametersRequestDTO(
              secondParameter.getId(),
              "New pressure",
              new BigDecimal("15.5"),
              "PSI",
              "New pressure");

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));
      Mockito.when(experimentRepository.save(experiment)).thenReturn(experiment);

      List<UpdateExperimentParametersResponseDTO> result =
          experimentService.updateParameters(experiment.getId(), List.of(firstDto, secondDto));

      Assertions.assertAll(
          "Updated parameters",
          () ->
              Assertions.assertEquals(
                  2,
                  result.size(),
                  "Updating multiple parameters should return all experiment parameters"),
          () ->
              Assertions.assertEquals(
                  firstDto.name(),
                  result.get(0).name(),
                  "Updating multiple parameters should return the first updated parameter"),
          () ->
              Assertions.assertEquals(
                  secondDto.name(),
                  result.get(1).name(),
                  "Updating multiple parameters should return the second updated parameter"));
    }

    @Test
    void
        givenParameterNotAssociatedWithExperiment_whenUpdatingParameters_thenThrowsParameterNotExistsInExperimentException() {
      UUID parameterId = UUID.randomUUID();

      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(parameterId, "New name", null, null, null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));

      Assertions.assertThrows(
          ParameterNotExistsInExperimentException.class,
          () -> experimentService.updateParameters(experiment.getId(), List.of(dto)),
          "Updating with a parameter not associated with the experiment should throw"
              + " ParameterNotExistsInExperimentException");
    }

    @Test
    void givenUnavailableExperiment_whenUpdatingParameters_thenThrowsExperimentNotFoundException() {
      UUID experimentId = UUID.randomUUID();

      UpdateExperimentParametersRequestDTO dto =
          new UpdateExperimentParametersRequestDTO(UUID.randomUUID(), "New name", null, null, null);

      Mockito.when(experimentRepository.findById(experimentId)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ExperimentNotFoundException.class,
          () -> experimentService.updateParameters(experimentId, List.of(dto)),
          "Updating parameters with an unavailable experiment should throw"
              + " ExperimentNotFoundException");
    }
  }

  @Nested
  class AddParameterTests {
    // TODO:
    // givenExperimentWithExistingParameters_whenAddingParameter_thenReturnsAllParameters
    // givenNonExistingExperiment_whenAddingParameter_thenThrowsExperimentNotFoundException
    // givenAlreadyExistingParameterName_whenAddingParameter_thenThrowsParameterNameAlreadyExistsInExperimentException

    private Experiment experiment;

    @BeforeEach
    void setup() {
      UUID workflowId = UUID.randomUUID();
      UUID statusId = UUID.randomUUID();
      UUID researcherId = UUID.randomUUID();
      UUID experimentId = UUID.randomUUID();

      Instant createdAt = Instant.now();

      Workflow workflow = Workflow.builder().version(0).build();
      workflow.setId(workflowId);
      workflow.setCreatedAt(createdAt);

      ExperimentStatus experimentStatus = ExperimentStatus.builder().name("Draft").build();
      experimentStatus.setId(statusId);
      experimentStatus.setCreatedAt(createdAt);
      workflow.addStatus(experimentStatus);

      Researcher researcher =
          Researcher.builder().name("Researcher").email("researcher@email.com").build();
      researcher.setId(researcherId);
      researcher.setCreatedAt(createdAt);

      experiment =
          Experiment.builder()
              .title("Experiment 1")
              .startDate(LocalDate.now())
              .workflow(workflow)
              .status(experimentStatus)
              .researcher(researcher)
              .build();
      experiment.setId(experimentId);
    }

    @Test
    void
        givenExistingExperimentAndValidParameter_whenAddingParameter_thenReturnsListOfCreateParameterResponseDTOWithNewParameter() {
      CreateParameterRequestDTO dto =
          new CreateParameterRequestDTO("New Parameter", BigDecimal.valueOf(10), "m", null);

      Mockito.when(experimentRepository.findById(experiment.getId()))
          .thenReturn(Optional.of(experiment));

      List<CreateParameterResponseDTO> result =
          experimentService.addParameter(experiment.getId(), dto);

      Assertions.assertAll(
          "Created parameter response",
          () ->
              Assertions.assertNotNull(
                  result.getFirst().id(),
                  "Adding parameter with existing experiment and valid parameter should return a"
                      + " non-null ID"),
          () ->
              Assertions.assertEquals(
                  dto.name(),
                  result.getFirst().name(),
                  "Adding parameter with existing experiment and valid parameter should return the"
                      + " correct name"),
          () ->
              Assertions.assertEquals(
                  dto.measurement(),
                  result.getFirst().measurement(),
                  "Adding parameter with existing experiment and valid parameter should return the"
                      + " correct measurement"),
          () ->
              Assertions.assertEquals(
                  dto.unit(),
                  result.getFirst().unit(),
                  "Adding parameter with existing experiment and valid parameter should return the"
                      + " correct unit"),
          () ->
              Assertions.assertEquals(
                  dto.description(),
                  result.getFirst().description(),
                  "Adding parameter with existing experiment and valid parameter should return the"
                      + " correct description"),
          () ->
              Assertions.assertNotNull(
                  result.getFirst().createdAt(),
                  "Adding parameter with existing experiment and valid parameter should return a"
                      + " non-null creation timestamp"));
    }
  }
}
