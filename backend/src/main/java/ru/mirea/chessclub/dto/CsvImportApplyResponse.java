package ru.mirea.chessclub.dto;

import java.util.List;

public record CsvImportApplyResponse(
        int created,
        int updated,
        int skipped,
        List<CsvImportRowResult> rows
) {
}
