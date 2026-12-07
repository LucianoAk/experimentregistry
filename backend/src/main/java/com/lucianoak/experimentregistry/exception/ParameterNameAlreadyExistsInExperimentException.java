package com.lucianoak.experimentregistry.exception;

import java.util.UUID;

public class ParameterNameAlreadyExistsInExperimentException extends RuntimeException {

  public ParameterNameAlreadyExistsInExperimentException(String name, UUID experiment_id) {
    super("Parameter name '" + name + "' already exists in experiment: " + experiment_id);
  }
}
