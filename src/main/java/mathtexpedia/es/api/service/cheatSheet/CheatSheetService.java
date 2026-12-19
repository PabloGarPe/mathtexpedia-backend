package mathtexpedia.es.api.service.cheatSheet;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.ImportCheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.UpdateCheatSheetDto;
import mathtexpedia.es.api.domain.security.UserProfile;

import java.util.List;

public interface CheatSheetService {

    /** Chuletas visibles, solo metadatos. Los filtros son opcionales. */
    List<CheatSheetDto> getPublicList(Long subjectId, Long subjectUnitId);

    /** Todas, también las ocultas. Los filtros son opcionales. */
    List<CheatSheetDto> getAllForAdmin(Long subjectId, Long subjectUnitId);

    /** Ficha pública: metadatos e índice. 404 si no existe o está oculta. */
    CheatSheetDto getPublicSheet(long id) throws MathtexpediaNotFoundException;

    /**
     * Chuleta completa según su nivel de acceso. Un administrador ve también las ocultas; para el resto una oculta es un 404.
     *
     * @param user usuario autenticado o {@code null} si la petición es anónima
     */
    CheatSheetDto getFullSheet(long id, UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException;

    /** Valida con errores por campo y crea la chuleta oculta, salvo {@code publish = true}. */
    CheatSheetDto importSheet(ImportCheatSheetDto dto) throws MathtexpediaInvalidException, MathtexpediaNotFoundException;

    CheatSheetDto update(long id, UpdateCheatSheetDto dto) throws MathtexpediaInvalidException, MathtexpediaNotFoundException;

    CheatSheetDto setVisibility(long id, boolean visible) throws MathtexpediaInvalidException, MathtexpediaNotFoundException;

    void delete(long id) throws MathtexpediaNotFoundException;
}
