package mathtexpedia.es.api.service.keyword;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Normalización de las palabras clave de asignaturas, PDFs y cuestionarios: recorta espacios, descarta las vacías y
 * quita duplicados sin distinguir mayúsculas ni tildes (se conserva la primera tal como se escribió).
 */
public final class Keywords {

    public static final int MAX_KEYWORDS = 20;
    public static final int MAX_KEYWORD_LENGTH = 60;

    private Keywords() {
    }

    /**
     * @param keywords lista recibida; {@code null} significa que no se envió
     * @return la lista normalizada, o {@code null} si {@code keywords} era {@code null} (para que quien la use decida si conserva las actuales)
     * @throws MathtexpediaInvalidException si alguna supera {@link #MAX_KEYWORD_LENGTH} caracteres o quedan más de {@link #MAX_KEYWORDS}
     */
    public static List<String> normalize(List<String> keywords) throws MathtexpediaInvalidException {
        if (keywords == null)
            return null;

        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String raw : keywords) {
            if (raw == null)
                continue;

            String keyword = raw.strip();
            if (keyword.isEmpty())
                continue;
            if (keyword.codePointCount(0, keyword.length()) > MAX_KEYWORD_LENGTH)
                throw new MathtexpediaInvalidException("A keyword can have at most " + MAX_KEYWORD_LENGTH + " characters");

            if (seen.add(comparisonKey(keyword)))
                result.add(keyword);
        }

        if (result.size() > MAX_KEYWORDS)
            throw new MathtexpediaInvalidException("A resource can have at most " + MAX_KEYWORDS + " keywords");
        return result;
    }

    private static String comparisonKey(String keyword) {
        return Normalizer.normalize(keyword, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }
}
