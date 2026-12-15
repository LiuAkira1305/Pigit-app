package com.pigit.shared.ports;

import java.util.List;
import java.util.Map;

/**
 * Port for employee↔farm assignments owned by the farm module.
 * Identity (and others) depend on this shared port — not on farm internals.
 */
public interface EmployeeFarmPort {

    List<Long> listFarmIdsForUser(Long userId);

    Map<Long, List<Long>> listAllUserFarmIds();

    /**
     * Replace all farm assignments for a user. Validates farms exist and are active.
     * @return sorted distinct farm ids after replace
     */
    List<Long> replaceFarmsForUser(Long userId, List<Long> farmIds);
}
