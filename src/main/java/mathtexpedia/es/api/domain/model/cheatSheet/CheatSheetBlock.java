package mathtexpedia.es.api.domain.model.cheatSheet;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Bloque de una sección de una chuleta. Es también el formato en que se guarda (jsonb), así que
 * {@code type} es un texto y no el enum: así un valor desconocido llega al servicio y se rechaza con un 400 que dice
 * qué campo falla, en vez de un 400 vacío al leer el JSON.
 */
@Schema(description = "Bloque de una sección de la chuleta")
public record CheatSheetBlock(
        @Schema(description = "Tipo de bloque", allowableValues = {"definition", "theorem", "formula", "procedure", "example", "note"},
                example = "formula") String type,
        @Schema(description = "Título del bloque (opcional, máximo 120 caracteres)", example = "Binomial", nullable = true) String title,
        @Schema(description = "Contenido en Markdown con LaTeX plano (máximo 2.000 caracteres)",
                example = "$P(X=k)=\\binom{n}{k}p^k(1-p)^{n-k}$") String content) {
}
