package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.ActDetails;

import org.mapstruct.Mapper;

@Mapper
interface ManifestMapper {

  ActDetails toDetails(Manifest.Entry entry);
}
