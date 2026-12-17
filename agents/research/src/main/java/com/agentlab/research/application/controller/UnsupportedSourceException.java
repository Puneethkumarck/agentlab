package com.agentlab.research.application.controller;

import com.agentlab.research.domain.report.Source;

public class UnsupportedSourceException extends IllegalStateException {

  public UnsupportedSourceException(Source source) {
    super("No response mapping for source type " + source.getClass().getSimpleName());
  }
}
