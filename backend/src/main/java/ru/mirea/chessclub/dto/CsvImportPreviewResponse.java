package ru.mirea.chessclub.dto;

import java.util.List;

public record CsvImportPreviewResponse(
        int validRows,
        int invalidRows,
        List<CsvImportRowResult> rows
) {
}
