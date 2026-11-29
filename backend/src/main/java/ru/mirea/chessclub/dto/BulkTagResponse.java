package ru.mirea.chessclub.dto;

import java.util.List;

public record BulkTagResponse(
        int successCount,
        int failureCount,
        List<BulkTagResultItem> results
) {
}
