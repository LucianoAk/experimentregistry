package com.lucianoak.experimentregistry.service;

import com.lucianoak.experimentregistry.dto.researcher.request.CreateResearcherRequestDTO;
import com.lucianoak.experimentregistry.dto.researcher.request.UpdateResearcherRequestDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.CreateResearcherResponseDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.EmailAvailabilityResponseDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.FindResearcherResponseDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.SearchResearcherResponseDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.ToggleResearcherActivationResponseDTO;
import com.lucianoak.experimentregistry.dto.researcher.response.UpdateResearcherResponseDTO;
import com.lucianoak.experimentregistry.exception.EmailAlreadyExistsException;
import com.lucianoak.experimentregistry.exception.ResearcherCannotBeDeletedException;
import com.lucianoak.experimentregistry.exception.ResearcherNotFoundException;
import com.lucianoak.experimentregistry.model.Experiment;
import com.lucianoak.experimentregistry.model.Researcher;
import com.lucianoak.experimentregistry.repository.ResearcherRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResearcherServiceTest {

  @Mock private ResearcherRepository researcherRepository;

  @InjectMocks private ResearcherService researcherService;

  @Nested
  class CreateTests {
    @Test
    void givenValidData_whenCreatingResearcher_thenSavesResearcherAndReturnsResponse() {
      CreateResearcherRequestDTO dto =
          new CreateResearcherRequestDTO("John Doe", "john@example.com");

      UUID id = UUID.randomUUID();

      Researcher researcher = Researcher.builder().name(dto.name()).email(dto.email()).build();

      researcher.setId(id);

      Mockito.when(researcherRepository.existsByEmail(dto.email())).thenReturn(false);
      Mockito.when(researcherRepository.save(Mockito.any(Researcher.class))).thenReturn(researcher);

      CreateResearcherResponseDTO result = researcherService.create(dto);

      Assertions.assertAll(
          "Created researcher response",
          () -> Assertions.assertEquals(id, result.id(), "Researcher Id should match"),
          () -> Assertions.assertEquals(dto.name(), result.name(), "Researcher name should match"),
          () ->
              Assertions.assertEquals(
                  dto.email(), result.email(), "Researcher email should match"));

      ArgumentCaptor<Researcher> captor = ArgumentCaptor.forClass(Researcher.class);
      Mockito.verify(researcherRepository).save(captor.capture());

      Researcher capturedResearcher = captor.getValue();

      Assertions.assertAll(
          "Captured saved researcher",
          () ->
              Assertions.assertEquals(
                  dto.name(), capturedResearcher.getName(), "Saved researcher name should match"),
          () ->
              Assertions.assertEquals(
                  dto.email(),
                  capturedResearcher.getEmail(),
                  "Saved researcher email should match"));
    }

    @Test
    void givenExistingEmail_whenCreatingResearcher_thenThrowsEmailAlreadyExistsException() {
      CreateResearcherRequestDTO dto =
          new CreateResearcherRequestDTO("John Doe", "john@example.com");

      Mockito.when(researcherRepository.existsByEmail(dto.email())).thenReturn(true);

      Assertions.assertThrows(
          EmailAlreadyExistsException.class,
          () -> researcherService.create(dto),
          "Creating a researcher with an existing email should throw EmailAlreadyExistsException");

      Mockito.verify(researcherRepository, Mockito.never()).save(Mockito.any(Researcher.class));
    }
  }

  @Nested
  class SearchByNameTests {
    @Test
    void givenResearchersFound_whenSearchingByName_thenReturnsResearchers() {
      UUID id1 = UUID.randomUUID();
      UUID id2 = UUID.randomUUID();

      Researcher researcher1 =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher1.setId(id1);
      Researcher researcher2 =
          Researcher.builder().name("Jane Doe").email("jane@example.com").build();
      researcher2.setId(id2);

      Mockito.when(researcherRepository.searchByName("Doe"))
          .thenReturn(List.of(researcher1, researcher2));

      List<SearchResearcherResponseDTO> expected =
          List.of(
              new SearchResearcherResponseDTO(
                  researcher1.getId(), researcher1.getName(), researcher1.getEmail()),
              new SearchResearcherResponseDTO(
                  researcher2.getId(), researcher2.getName(), researcher2.getEmail()));

      List<SearchResearcherResponseDTO> result = researcherService.searchByName("Doe");

      Assertions.assertEquals(
          expected,
          result,
          "Search by name should return all researchers matching the search term");
    }

    @Test
    void givenNoResearchersFound_whenSearchingByName_thenReturnEmptyList() {
      Mockito.when(researcherRepository.searchByName("Unknown")).thenReturn(List.<Researcher>of());

      List<SearchResearcherResponseDTO> result = researcherService.searchByName("Unknown");

      Assertions.assertTrue(
          result.isEmpty(),
          "Search by name should return an empty list when no researchers match the search term");

      Mockito.verify(researcherRepository).searchByName("Unknown");
    }
  }

  @Nested
  class FindByIdTests {
    @Test
    void givenExistingResearcher_whenFindingById_thenReturnResearcherResponse() {
      UUID id = UUID.randomUUID();

      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));

      FindResearcherResponseDTO result = researcherService.findById(id);

      Assertions.assertAll(
          "Found researcher response",
          () ->
              Assertions.assertEquals(
                  researcher.getId(), result.id(), "Researcher Id should match"),
          () ->
              Assertions.assertEquals(
                  researcher.getName(), result.name(), "Researcher name should match"),
          () ->
              Assertions.assertEquals(
                  researcher.getEmail(), result.email(), "Researcher email should match"));

      Mockito.verify(researcherRepository).findById(id);
    }

    @Test
    void givenNonExistingResearcher_whenFindingById_thenThrowsResearcherNotFoundException() {
      UUID id = UUID.randomUUID();

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ResearcherNotFoundException.class,
          () -> researcherService.findById(id),
          "Finding a researcher with a non-existing Id should throw ResearcherNotFoundException");

      Mockito.verify(researcherRepository).findById(id);

      Mockito.verify(researcherRepository).findById(id);
    }
  }

  @Nested
  class DeleteTests {
    @Test
    void givenExistingResearcher_whenDeleting_thenResearcherIsDeleted() {
      UUID id = UUID.randomUUID();
      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));

      researcherService.delete(id);

      Mockito.verify(researcherRepository).findById(id);
      Mockito.verify(researcherRepository).delete(researcher);
    }

    @Test
    void givenNonExistingResearcher_whenDeleting_thenThrowsResearcherNotFoundException() {
      UUID id = UUID.randomUUID();
      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ResearcherNotFoundException.class,
          () -> researcherService.delete(id),
          "Deleting a researcher with a non-existing Id should throw ResearcherNotFoundException");

      Mockito.verify(researcherRepository).findById(id);
      Mockito.verify(researcherRepository, Mockito.never()).delete(Mockito.any(Researcher.class));
    }

    @Test
    void
        givenResearcherWithExperiments_whenDeleting_thenThrowsResearcherCannotBeDeletedException() {
      UUID id = UUID.randomUUID();
      Researcher researcher = Mockito.mock(Researcher.class);

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));
      Mockito.when(researcher.getExperiments()).thenReturn(List.of(Mockito.mock(Experiment.class)));

      ResearcherCannotBeDeletedException exception =
          Assertions.assertThrows(
              ResearcherCannotBeDeletedException.class,
              () -> researcherService.delete(id),
              "Deleting a researcher with associated experiments should throw"
                  + " ResearcherCannotBeDeletedException");

      Assertions.assertAll(
          "Researcher deletion exception validation",
          () ->
              Assertions.assertTrue(
                  exception.getErrors().containsKey("experiments"),
                  "Exception should contain an 'experiments' error"),
          () ->
              Assertions.assertEquals(
                  "Researcher has experiments associated with them",
                  exception.getErrors().get("experiments"),
                  "Exception should contain the expected experiments error message"));

      Mockito.verify(researcherRepository).findById(id);
      Mockito.verify(researcherRepository, Mockito.never()).delete(Mockito.any());
    }
  }

  @Nested
  class CheckEmailAvailabilityTests {
    @Test
    void givenAvailableEmail_whenCheckingEmailAvailability_thenReturnsAvailableTrue() {
      String email = "john@example.com";

      Mockito.when(researcherRepository.existsByEmail(email)).thenReturn(false);

      EmailAvailabilityResponseDTO result = researcherService.checkEmailAvailability(email);

      Assertions.assertTrue(
          result.available(), "Checking email availability with existing email shoulg return true");
    }

    @Test
    void givenUnavailableEmail_whenCheckingEmailAvailability_thenReturnsAvailableFalse() {
      String email = "john@example.com";

      Mockito.when(researcherRepository.existsByEmail(email)).thenReturn(true);

      EmailAvailabilityResponseDTO result = researcherService.checkEmailAvailability(email);

      Assertions.assertFalse(
          result.available(),
          "Checking email availability with non existing email shoulg return false");
    }
  }

  @Nested
  class ToggleResearcherActivationTests {
    @Test
    void givenActiveResearcher_whenTogglingActivation_thenReturnsInactiveResearcher() {
      UUID id = UUID.randomUUID();
      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);
      researcher.setActive(true);

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));

      ToggleResearcherActivationResponseDTO result =
          researcherService.toggleResearcherActivation(id);

      Assertions.assertFalse(
          result.active(), "Toggling an active researcher should return an inactive researcher");

      Mockito.verify(researcherRepository).save(researcher);
    }

    @Test
    void givenInactiveResearcher_whenTogglingActivation_thenReturnsActiveResearcher() {
      UUID id = UUID.randomUUID();
      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);
      researcher.setActive(false);

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));

      ToggleResearcherActivationResponseDTO result =
          researcherService.toggleResearcherActivation(id);

      Assertions.assertTrue(
          result.active(), "Toggling an inactive researcher should return an active researcher");

      Mockito.verify(researcherRepository).save(researcher);
    }

    @Test
    void givenNonExistingResearcher_whenTogglingActivation_thenThrowsResearcherNotFoundException() {
      UUID id = UUID.randomUUID();

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ResearcherNotFoundException.class,
          () -> researcherService.toggleResearcherActivation(id),
          "Toggling activation for a non-existing researcher should throw"
              + " ResearcherNotFoundException");

      Mockito.verify(researcherRepository).findById(id);
      Mockito.verify(researcherRepository, Mockito.never()).save(Mockito.any(Researcher.class));
    }
  }

  @Nested
  class UpdateTest {
    @Test
    void givenNonExistingResearcher_whenUpdatingResearcher_thenThrowsResearcherNotFoundException() {
      UUID id = UUID.randomUUID();
      UpdateResearcherRequestDTO dto =
          new UpdateResearcherRequestDTO("Updated Name", "updated@example.com");

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.empty());

      Assertions.assertThrows(
          ResearcherNotFoundException.class,
          () -> researcherService.update(id, dto),
          "Updating a non-existing researcher should throw ResearcherNotFoundException");

      Mockito.verify(researcherRepository, Mockito.never()).save(Mockito.any(Researcher.class));
    }

    @Test
    void givenPresentNameAndEmail_whenUpdatingResearcher_thenReturnsResearcherWithUpdatedFields() {
      UUID id = UUID.randomUUID();
      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);

      UpdateResearcherRequestDTO dto =
          new UpdateResearcherRequestDTO("Updated Name", "updated@example.com");

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));
      Mockito.when(researcherRepository.save(Mockito.any(Researcher.class)))
          .thenAnswer(invocation -> invocation.getArgument(0));

      UpdateResearcherResponseDTO result = researcherService.update(id, dto);

      Assertions.assertAll(
          "Updated researcher response",
          () ->
              Assertions.assertEquals(
                  dto.name(), result.name(), "Researcher name should be updated"),
          () ->
              Assertions.assertEquals(
                  dto.email(), result.email(), "Researcher email should be updated"));

      ArgumentCaptor<Researcher> captor = ArgumentCaptor.forClass(Researcher.class);
      Mockito.verify(researcherRepository).save(captor.capture());
      Researcher capturedResearcher = captor.getValue();

      Assertions.assertAll(
          "Saved researcher verification",
          () ->
              Assertions.assertEquals(
                  dto.name(),
                  capturedResearcher.getName(),
                  "Saved researcher name should be updated"),
          () ->
              Assertions.assertEquals(
                  dto.email(),
                  capturedResearcher.getEmail(),
                  "Saved researcher email should be updated"));
    }

    @Test
    void
        givenPresentNameAndBlankEmail_whenUpdatingResearcher_thenReturnsResearcherWithUpdatedNameOnly() {
      UUID id = UUID.randomUUID();
      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);

      UpdateResearcherRequestDTO dto = new UpdateResearcherRequestDTO("Updated Name", "");

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));
      Mockito.when(researcherRepository.save(Mockito.any(Researcher.class)))
          .thenAnswer(invocation -> invocation.getArgument(0));

      UpdateResearcherResponseDTO result = researcherService.update(id, dto);

      Assertions.assertAll(
          "Updated researcher response",
          () ->
              Assertions.assertEquals(
                  dto.name(), result.name(), "Researcher name should be updated"),
          () ->
              Assertions.assertEquals(
                  researcher.getEmail(),
                  result.email(),
                  "Researcher email should remain unchanged when the provided email is blank"));

      ArgumentCaptor<Researcher> captor = ArgumentCaptor.forClass(Researcher.class);
      Mockito.verify(researcherRepository).save(captor.capture());
      Researcher capturedResearcher = captor.getValue();

      Assertions.assertAll(
          "Saved researcher verification",
          () ->
              Assertions.assertEquals(
                  dto.name(),
                  capturedResearcher.getName(),
                  "Saved researcher name should be updated"),
          () ->
              Assertions.assertEquals(
                  researcher.getEmail(),
                  capturedResearcher.getEmail(),
                  "Saved researcher email should remain unchanged"));
    }

    @Test
    void
        givenBlankNameAndPresentEmail_whenUpdatingResearcher_thenReturnsResearcherWithUpdatedEmailOnly() {
      UUID id = UUID.randomUUID();
      Researcher researcher =
          Researcher.builder().name("John Doe").email("john@example.com").build();
      researcher.setId(id);

      UpdateResearcherRequestDTO dto = new UpdateResearcherRequestDTO("", "updated@example.com");

      Mockito.when(researcherRepository.findById(id)).thenReturn(Optional.of(researcher));
      Mockito.when(researcherRepository.save(Mockito.any(Researcher.class)))
          .thenAnswer(invocation -> invocation.getArgument(0));

      UpdateResearcherResponseDTO result = researcherService.update(id, dto);

      Assertions.assertAll(
          "Updated researcher response",
          () ->
              Assertions.assertEquals(
                  researcher.getName(),
                  result.name(),
                  "Researcher name should remain unchanged when the provided name is blank"),
          () ->
              Assertions.assertEquals(
                  dto.email(), result.email(), "Researcher email should be updated"));

      ArgumentCaptor<Researcher> captor = ArgumentCaptor.forClass(Researcher.class);
      Mockito.verify(researcherRepository).save(captor.capture());
      Researcher capturedResearcher = captor.getValue();

      Assertions.assertAll(
          "Saved researcher verification",
          () ->
              Assertions.assertEquals(
                  researcher.getName(),
                  capturedResearcher.getName(),
                  "Saved researcher name should remain unchanged"),
          () ->
              Assertions.assertEquals(
                  dto.email(),
                  capturedResearcher.getEmail(),
                  "Saved researcher email should be updated"));
    }
  }
}
