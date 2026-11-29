package ru.mirea.chessclub.dto;

public record CsvImportRowResult(int row, boolean valid, String message) {
}
