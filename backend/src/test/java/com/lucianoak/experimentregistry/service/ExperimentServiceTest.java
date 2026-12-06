package com.lucianoak.experimentregistry.service;

import com.lucianoak.experimentregistry.repository.ExperimentRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ExperimentServiceTest {

  @Mock private ExperimentRepository experimentRepository;

  @InjectMocks private ExperimentService experimentService;
}
