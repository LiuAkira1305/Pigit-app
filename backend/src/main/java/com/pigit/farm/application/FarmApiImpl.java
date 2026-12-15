package com.pigit.farm.application;

import com.pigit.farm.FarmApi;
import com.pigit.farm.infrastructure.FarmRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.ports.EmployeeFarmPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class FarmApiImpl implements FarmApi, EmployeeFarmPort {

    private final FarmRepository farmRepository;

    public FarmApiImpl(FarmRepository farmRepository) {
        this.farmRepository = farmRepository;
    }

    @Override
    public List<FarmView> listActiveFarms() {
        return farmRepository.listAllActiveFarms().stream()
                .map(FarmApiImpl::toView)
                .toList();
    }

    @Override
    public Optional<FarmView> findFarm(Long farmId) {
        if (farmId == null || !farmRepository.farmExists(farmId)) {
            return Optional.empty();
        }
        return farmRepository.listAllActiveFarms().stream()
                .filter(f -> farmId.equals(((Number) f.get("farm_id")).longValue()))
                .findFirst()
                .map(FarmApiImpl::toView);
    }

    @Override
    public List<String> listFarmNamesForUser(Long userId) {
        return farmRepository.listFarmsForStaff(userId).stream()
                .map(f -> (String) f.get("farm_name"))
                .toList();
    }

    @Override
    public List<Long> listFarmIdsForUser(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return farmRepository.listFarmIdsForUser(userId);
    }

    @Override
    public Map<Long, List<Long>> listAllUserFarmIds() {
        return farmRepository.listAllUserFarmIds();
    }

    @Override
    @Transactional
    public List<Long> replaceFarmsForUser(Long userId, List<Long> farmIds) {
        if (userId == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Thiếu mã tài khoản.");
        }
        List<Long> distinct = farmIds == null
                ? List.of()
                : farmIds.stream().filter(Objects::nonNull).distinct().sorted().toList();
        for (Long farmId : distinct) {
            if (!farmRepository.farmExists(farmId)) {
                throw BusinessException.badRequest(
                        ErrorCode.NOT_FOUND,
                        "Trang trại #" + farmId + " không tồn tại hoặc đã ngừng hoạt động."
                );
            }
        }
        farmRepository.clearFarmsForUser(userId);
        for (Long farmId : distinct) {
            farmRepository.assignEmployee(userId, farmId);
        }
        return distinct;
    }

    private static FarmView toView(Map<String, Object> row) {
        Object active = row.get("is_active");
        boolean ok = active instanceof Boolean b ? b : active != null && ((Number) active).intValue() == 1;
        return new FarmView(
                ((Number) row.get("farm_id")).longValue(),
                (String) row.get("farm_name"),
                (String) row.get("address"),
                ok
        );
    }
}
