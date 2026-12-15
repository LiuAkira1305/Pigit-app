package com.pigit.shared.time;

import java.time.LocalDate;

/**
 * Presentation DTO pairing a solar business date with its Vietnamese lunar representation (C6).
 */
public record DualDate(LocalDate solar, String lunar) {
}
