package com.pigit.farm;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Farm module published API for other modules (no cross-table SQL outside farm ownership).
 */
public interface FarmApi {

    record FarmView(Long farmId, String farmName, String address, boolean active) {
    }

    List<FarmView> listActiveFarms();

    Optional<FarmView> findFarm(Long farmId);

    List<String> listFarmNamesForUser(Long userId);

    List<Long> listFarmIdsForUser(Long userId);

    Map<Long, List<Long>> listAllUserFarmIds();

    /** Replace all farm assignments for a user (validates active farms). */
    List<Long> replaceFarmsForUser(Long userId, List<Long> farmIds);
}
