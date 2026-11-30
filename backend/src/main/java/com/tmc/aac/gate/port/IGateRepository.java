package com.tmc.aac.gate.port;

import com.tmc.aac.gate.domain.GateStation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IGateRepository {

	List<GateStation> findAll();

	Optional<GateStation> findById(UUID id);

	Optional<GateStation> findByCode(String code);

	GateStation save(GateStation gate);
}
