package mathtexpedia.es.api.service.access;

import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.access.AccessLevel;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.domain.security.UserRole;
import org.springframework.stereotype.Component;

/** Decide quién puede ver un recurso completo según su {@link AccessLevel}. */
@Component
public class AccessPolicy {

    /**
     * @param user  usuario autenticado o {@code null} si la petición es anónima
     * @param owner si el usuario es autor del recurso
     */
    public void checkFullAccess(AccessLevel level, UserProfile user, boolean owner)
            throws MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException {
        if (level == AccessLevel.PUBLIC)
            return;

        if (user == null)
            throw new MathtexpediaUnauthorizedException("Authentication required");

        // Todavía no hay planes (#74/#75): de PREMIUM solo pasan los administradores y los autores
        if (level == AccessLevel.PREMIUM && user.getRole() != UserRole.ADMIN && !owner)
            throw new MathtexpediaPlanRequiredException("A plan is required to access this resource");
    }
}
