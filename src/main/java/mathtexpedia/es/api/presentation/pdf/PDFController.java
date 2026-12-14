package mathtexpedia.es.api.presentation.pdf;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.pdf.CreatePDFDto;
import mathtexpedia.es.api.domain.model.pdf.PDFDto;
import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.domain.model.pdf.UpdatePDFDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.pdf.PDFService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "PDFs", description = "Gestión de PDFs (el contenido se obtiene en GET /public/pdf/{pdfId}/content; crear/borrar/actualizar requiere rol ADMIN)")
@RestController
@RequestMapping("/pdf")
public class PDFController extends GenericController {

    private final PDFService pdfService;

    public PDFController(PDFService pdfService) {
        this.pdfService = pdfService;
    }

    @Operation(summary = "PDFs nuevos o actualizados de las asignaturas a las que estoy suscrito",
            description = "Como GET /public/pdf/recent pero solo de las asignaturas suscritas, del más reciente al más antiguo. "
                    + "Lista vacía si el usuario no tiene suscripciones")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de PDFs (puede estar vacía)"),
            @ApiResponse(responseCode = "401", description = "Sin token válido o cuenta de usuario inactiva")
    })
    @GetMapping("/recent/subscribed")
    public ResponseEntity<List<PDFDto>> getRecentSubscribedPDFs(
            @Parameter(description = "Máximo de PDFs a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.debug("Called receive to get recent PDFs of subscribed subjects for user {}", user.getId());

        return ResponseEntity.ok(pdfService.getRecentPDFsForSubscriber(user, limit, kind));
    }

    @Operation(summary = "PDFs más vistos por el usuario autenticado",
            description = "Ordenados de más a menos aperturas hechas por el usuario del token. Si aún no ha visto ningún PDF "
                    + "devuelve una lista vacía (el front puede ocultar la hilera). 'viewCount' de cada PDF sigue siendo el total general")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de PDFs (puede estar vacía)"),
            @ApiResponse(responseCode = "401", description = "Sin token válido o cuenta de usuario inactiva")
    })
    @GetMapping("/top/me")
    public ResponseEntity<List<PDFDto>> getMyTopViewedPDFs(
            @Parameter(description = "Máximo de PDFs a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.debug("Called receive to get top viewed PDFs of user {}", user.getId());

        return ResponseEntity.ok(pdfService.getTopViewedPDFsForUser(user, limit, kind));
    }

    @Operation(summary = "PDFs abiertos más recientemente por el usuario autenticado",
            description = "Ordenados por la última apertura del usuario del token, del más reciente al más antiguo, sin repetir PDFs. "
                    + "Cada PDF lleva 'lastViewedAt' (ISO-8601, UTC) con esa fecha. Si aún no ha abierto ningún PDF devuelve una lista "
                    + "vacía (el front puede ocultar la sección). Los PDFs borrados no aparecen")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de PDFs (puede estar vacía)"),
            @ApiResponse(responseCode = "401", description = "Sin token válido o cuenta de usuario inactiva")
    })
    @GetMapping("/recent/me")
    public ResponseEntity<List<PDFDto>> getMyRecentlyViewedPDFs(
            @Parameter(description = "Máximo de PDFs a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.debug("Called receive to get recently viewed PDFs of user {}", user.getId());

        return ResponseEntity.ok(pdfService.getRecentlyViewedPDFsForUser(user, limit, kind));
    }

    @Operation(summary = "Crea un nuevo PDF en el catálogo",
            description = "multipart/form-data con la parte 'data' (JSON) y la parte 'file' (PDF). "
                    + "En 'data.authorEmails' se indican los emails de los autores: el primero es el autor principal "
                    + "(obligatorio) y el resto, coautores (opcionales). Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "PDF creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos, fichero no válido, lista de autores vacía, "
                    + "emails de autores repetidos o email asociado a más de un usuario"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe la asignatura, el tema o algún usuario con los emails de autor indicados"),
            @ApiResponse(responseCode = "409", description = "Ya existe un PDF con ese nombre")
    })
    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PDFDto> createPDF(
            @Parameter(description = "Datos del PDF a crear", required = true)
            @RequestPart("data") @Valid CreatePDFDto pdf,
            @Parameter(description = "Fichero PDF", required = true)
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaConflictException,
            MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.debug("Called receive to create PDF {}", pdf);

        checkIfAdmin(user);

        PDFDto created = pdfService.createPDF(pdf, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Actualiza un PDF existente",
            description = "multipart/form-data con la parte 'data' (JSON) y, opcionalmente, la parte 'file' "
                    + "si se quiere reemplazar el contenido. 'data.authorEmails' sustituye por completo a los autores actuales: "
                    + "el primero es el autor principal (obligatorio) y el resto, coautores (opcionales). Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "PDF actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos, fichero no válido, lista de autores vacía, "
                    + "emails de autores repetidos o email asociado a más de un usuario"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe el PDF, la asignatura, el tema o algún usuario con los emails de autor indicados"),
            @ApiResponse(responseCode = "409", description = "Ya existe un PDF con ese nombre")
    })
    @PutMapping(value = "/update/{pdfId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PDFDto> updatePDF(
            @Parameter(description = "Id del PDF a actualizar", required = true)
            @PathVariable long pdfId,
            @Parameter(description = "Datos del PDF a actualizar", required = true)
            @RequestPart("data") @Valid UpdatePDFDto pdf,
            @Parameter(description = "Nuevo fichero PDF (opcional)")
            @RequestPart(value = "file", required = false) MultipartFile file,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaConflictException,
            MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.debug("Called receive to update PDF {} with {} (new file: {})", pdfId, pdf, file != null && !file.isEmpty());

        checkIfAdmin(user);

        PDFDto updated = pdfService.updatePDF(pdfId, pdf, file);
        return ResponseEntity.ok(updated);
    }

    @Operation(summary = "Borra un PDF (metadatos y fichero en S3)", description = "Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "PDF borrado"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe ningún PDF con ese id")
    })
    @DeleteMapping("/delete/{pdfId}")
    public ResponseEntity<Void> deletePDF(
            @Parameter(description = "Id del PDF a borrar", required = true)
            @PathVariable long pdfId,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called receive to delete PDF {}", pdfId);

        checkIfAdmin(user);

        pdfService.deletePDF(pdfId);
        return ResponseEntity.noContent().build();
    }
}