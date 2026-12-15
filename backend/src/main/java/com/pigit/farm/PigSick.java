package com.pigit.farm;

/**
 * Published when farm staff reports sick pigs needing veterinary attention.
 */
public record PigSick(
        Long healthId,
        Long allocationId,
        Long farmId,
        String penName,
        int sickQty,
        String symptoms
) {
}
