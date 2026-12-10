package com.coworkhub.common;

import java.time.Instant;

public record ApiError(String error, String codigo, Instant timestamp) {
}
