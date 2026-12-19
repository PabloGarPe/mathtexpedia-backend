package mathtexpedia.es.api.domain.model.cheatSheet;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Tipos de bloque de una chuleta. En el JSON van en minúsculas ({@code "formula"}). */
public enum CheatSheetBlockType {
    DEFINITION,
    THEOREM,
    FORMULA,
    PROCEDURE,
    EXAMPLE,
    NOTE;

    public String jsonValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<CheatSheetBlockType> fromJson(String value) {
        if (value == null)
            return Optional.empty();
        return Arrays.stream(values()).filter(type -> type.jsonValue().equals(value.trim().toLowerCase(Locale.ROOT))).findFirst();
    }

    /** Valores aceptados, para los mensajes de error. */
    public static String allowedValues() {
        return String.join(" | ", Arrays.stream(values()).map(CheatSheetBlockType::jsonValue).toList());
    }
}
