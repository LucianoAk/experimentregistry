package com.lucianoak.experimentregistry.service;

import com.lucianoak.experimentregistry.dto.experimentstatus.request.CreateExperimentStatusRequestDTO;
import com.lucianoak.experimentregistry.dto.experimentstatus.request.UpdateExperimentStatusesRequestDTO;
import com.lucianoak.experimentregistry.dto.experimentstatus.response.CreateExperimentStatuesResponseDTO;
import com.lucianoak.experimentregistry.dto.experimentstatus.response.FindExperimentStatusResponseDTO;
import com.lucianoak.experimentregistry.dto.experimentstatus.response.UpdateExperimentStatusesResponseDTO;
import com.lucianoak.experimentregistry.dto.workflow.request.CreateWorkflowRequestDTO;
import com.lucianoak.experimentregistry.dto.workflow.response.CreateWorkflowResponseDTO;
import com.lucianoak.experimentregistry.dto.workflow.response.FindAllWorkflowResponseDTO;
import com.lucianoak.experimentregistry.dto.workflow.response.FindWorkflowResponseDTO;
import com.lucianoak.experimentregistry.dto.workflow.response.ToggleWorkflowActivationResponseDTO;
import com.lucianoak.experimentregistry.exception.StatusNotAssociatedWithWorkflowException;
import com.lucianoak.experimentregistry.exception.WorkflowHasAssociatedExperimentsException;
import com.lucianoak.experimentregistry.exception.WorkflowNotFoundException;
import com.lucianoak.experimentregistry.model.ExperimentStatus;
import com.lucianoak.experimentregistry.model.Workflow;
import com.lucianoak.experimentregistry.repository.WorkflowRepository;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.endpoint.InvalidEndpointRequestException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkflowService {

  private final WorkflowRepository workflowRepository;

  @Transactional
  public CreateWorkflowResponseDTO create(CreateWorkflowRequestDTO dto) {
    Integer nextVersion =
        workflowRepository
            .findTopByOrderByVersionDesc()
            .map(workflow -> workflow.getVersion() + 1)
            .orElse(0);

    Workflow workflow = Workflow.builder().version(nextVersion).build();

    dto.statuses()
        .forEach(s -> workflow.addStatus(ExperimentStatus.builder().name(s.name()).build()));

    Workflow savedWorkflow = workflowRepository.save(workflow);

    return new CreateWorkflowResponseDTO(
        savedWorkflow.getId(),
        savedWorkflow.getVersion(),
        savedWorkflow.getStatuses().stream()
            .map(s ->
                new CreateExperimentStatuesResponseDTO(
                    s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
            .toList(),
        savedWorkflow.getCreatedAt());
  }

  public List<FindAllWorkflowResponseDTO> findAll() {
    return workflowRepository.findAllByActiveTrueOrderByVersionDesc().stream()
        .map(w -> new FindAllWorkflowResponseDTO(w.getId(), w.getVersion(), w.getCreatedAt()))
        .toList();
  }

  public FindWorkflowResponseDTO findById(UUID id) {
    Workflow workflow =
        workflowRepository.findById(id).orElseThrow(() -> new WorkflowNotFoundException(id));

    return new FindWorkflowResponseDTO(
        workflow.getId(),
        workflow.getVersion(),
        workflow.getStatuses().stream()
            .map(s ->
                new FindExperimentStatusResponseDTO(
                    s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
            .toList(),
        workflow.getCreatedAt());
  }

  @Transactional
  public void delete(UUID id) {
    Workflow workflow =
        workflowRepository.findById(id).orElseThrow(() -> new WorkflowNotFoundException(id));

    if (!workflow.getExperiments().isEmpty()) {
      throw new WorkflowHasAssociatedExperimentsException(id);
    }

    workflowRepository.delete(workflow);
  }

  @Transactional
  public ToggleWorkflowActivationResponseDTO toggleWorkflowActivation(UUID id) {
    Workflow workflow =
        workflowRepository.findById(id).orElseThrow(() -> new WorkflowNotFoundException(id));

    workflow.setActive(!workflow.isActive());
    workflowRepository.save(workflow);

    return new ToggleWorkflowActivationResponseDTO(
        workflow.getId(),
        workflow.getVersion(),
        workflow.getStatuses().stream()
            .map(s ->
                new FindExperimentStatusResponseDTO(
                    s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
            .toList(),
        workflow.isActive());
  }

  @Transactional
  public List<UpdateExperimentStatusesResponseDTO> updateExperimentStatuses(
      UUID id, List<UpdateExperimentStatusesRequestDTO> dtos) {

    Set<Integer> seenOrders = new HashSet<>();
    for (UpdateExperimentStatusesRequestDTO dto : dtos) {
      if (dto.sequenceOrder() != null) {
        if (!seenOrders.add(dto.sequenceOrder())) {
          throw new InvalidEndpointRequestException(
              "Invalid experiment status request", "Duplicate sequence order found in request");
        }
      }
    }

    Workflow workflow =
        workflowRepository.findById(id).orElseThrow(() -> new WorkflowNotFoundException(id));

    List<ExperimentStatus> statuses = new ArrayList<>(workflow.getStatuses());
    statuses.sort(Comparator.comparing(ExperimentStatus::getSequenceOrder));

    for (UpdateExperimentStatusesRequestDTO statusDTO : dtos) {
      ExperimentStatus status =
          statuses.stream()
              .filter(s -> s.getId().equals(statusDTO.id()))
              .findFirst()
              .orElseThrow(() ->
                  new StatusNotAssociatedWithWorkflowException(statusDTO.id(), workflow.getId()));

      status.setName(statusDTO.name());

      if (statusDTO.sequenceOrder() != null
          && !statusDTO.sequenceOrder().equals(status.getSequenceOrder())) {
        int newOrder = statusDTO.sequenceOrder();

        if (newOrder < 0 || newOrder >= statuses.size()) {
          throw new InvalidEndpointRequestException(
              "Invalid experiment status request", "Sequence order out of bounds: " + newOrder);
        }

        int oldIndex = statuses.indexOf(status);

        if (oldIndex != newOrder) {
          statuses.remove(oldIndex);
          statuses.add(newOrder, status);
        }
      }
    }

    for (int i = 0; i < statuses.size(); i++) {
      statuses.get(i).setSequenceOrder(i);
    }

    workflowRepository.save(workflow);

    return workflow.getStatuses().stream()
        .map(s ->
            new UpdateExperimentStatusesResponseDTO(s.getId(), s.getName(), s.getSequenceOrder()))
        .toList();
  }

  @Transactional
  public List<CreateExperimentStatuesResponseDTO> addExperimentStatus(
      UUID id, Integer position, CreateExperimentStatusRequestDTO dto) {
    Workflow workflow =
        workflowRepository.findById(id).orElseThrow(() -> new WorkflowNotFoundException(id));

    workflow.addStatus(ExperimentStatus.builder().name(dto.name()).build(), position);

    Workflow savedWorkflow = workflowRepository.save(workflow);

    return savedWorkflow.getStatuses().stream()
        .map(s ->
            new CreateExperimentStatuesResponseDTO(
                s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
        .toList();
  }

  @Transactional
  public List<FindExperimentStatusResponseDTO> removeExperimentStatus(
      UUID workflowId, UUID statusId) {
    Workflow workflow =
        workflowRepository
            .findById(workflowId)
            .orElseThrow(() -> new WorkflowNotFoundException(workflowId));

    workflow.removeStatus(statusId);

    Workflow savedWorkflow = workflowRepository.save(workflow);

    return savedWorkflow.getStatuses().stream()
        .map(s ->
            new FindExperimentStatusResponseDTO(
                s.getId(), s.getName(), s.getSequenceOrder(), s.getCreatedAt()))
        .toList();
  }
}
