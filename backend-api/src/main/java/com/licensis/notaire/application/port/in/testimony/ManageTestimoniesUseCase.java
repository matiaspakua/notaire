package com.licensis.notaire.application.port.in.testimony;

import com.licensis.notaire.application.port.out.testimony.TestimonyOpsPort.DeleteResult;
import com.licensis.notaire.application.port.out.testimony.TestimonyOpsPort.SaveResult;
import com.licensis.notaire.domain.testimony.TestimonyView;

/**
 * Write-side inbound port for testimonies (issue #1783).
 */
public interface ManageTestimoniesUseCase {

    SaveResult create(TestimonyView dto);

    SaveResult update(Integer id, TestimonyView dto);

    DeleteResult delete(Integer id);

    TestimonyView generate(Integer idDeed);

    TestimonyView verify(Integer id, boolean flagged, String notes);
}
