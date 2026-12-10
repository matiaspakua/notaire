package com.licensis.notaire.application.port.in.testimony;

import java.util.List;
import java.util.Optional;

import com.licensis.notaire.domain.testimony.TestimonyView;

/**
 * Read-side inbound port for testimonies (issue #1783).
 */
public interface QueryTestimoniesUseCase {

    List<TestimonyView> findAll();

    Optional<TestimonyView> findById(Integer id);
}
