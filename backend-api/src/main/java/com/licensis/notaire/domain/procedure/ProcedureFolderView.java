package com.licensis.notaire.domain.procedure;

/**
 * Read/write shape of a procedure folder for the application. Property names match the JSON
 * document.
 */
public record ProcedureFolderView(
        Integer idFolder,
        int number,
        String status,
        String waitReason,
        Integer idManagement,
        Integer idProcedure) {
}
