package com.licensis.notaire.application.port.in.testimony;

import com.licensis.notaire.application.port.out.testimony.TestimonyMovementOpsPort.DeleteResult;
import com.licensis.notaire.application.port.out.testimony.TestimonyMovementOpsPort.SaveResult;
import com.licensis.notaire.application.usecase.testimony.TestimonyReentry;
import com.licensis.notaire.domain.testimony.TestimonyMovementView;

/**
 * Write-side inbound port for testimony movements (issue #1787).
 */
public interface ManageTestimonyMovementsUseCase {

    SaveResult create(TestimonyMovementView dto);

    SaveResult update(Integer id, TestimonyMovementView dto);

    DeleteResult delete(Integer id);

    TestimonyMovementView registerEntry(Integer idTestimony);

    TestimonyMovementView registerInscription(Integer idTestimony);

    TestimonyMovementView withdraw(Integer idTestimony, int cardNumber);

    TestimonyMovementView reenter(Integer idTestimony, TestimonyReentry reentry);
}
