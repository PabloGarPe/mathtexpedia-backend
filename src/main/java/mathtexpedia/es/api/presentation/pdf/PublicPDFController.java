package mathtexpedia.es.api.presentation.pdf;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.domain.model.pdf.PDFContent;
import mathtexpedia.es.api.domain.model.pdf.PDFPreview;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.model.pdf.PDFDto;
import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.domain.model.pdf.PdfSort;
import mathtexpedia.es.api.infrastructure.application.PublicEndpoint;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.pdf.PDFService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

@Tag(name = "PDFs públicos", description = "Consulta del catálogo de PDFs sin necesidad de autenticación")
@RestController
@RequestMapping("pdf")
public class PublicPDFController extends GenericController implements PublicEndpoint {

    private final PDFService pdfService;

    public PublicPDFController(PDFService pdfService) {
        this.pdfService = pdfService;
    }

    @Operation(summary = "Lista el catálogo de PDFs",
            description = "Solo metadatos (incluidos el nombre del autor, los de los coautores y el número de vistas); "
                    + "el contenido se obtiene en GET /public/pdf/{pdfId}/content. Cada PDF incluye el resumen público de "
                    + "valoraciones ('rating'). Sin 'sort' se devuelve en el orden por defecto",
            security = { @SecurityRequirement })
    @GetMapping("no-link")
    public List<PDFDto> getPDFs(
            @Parameter(description = "Orden del listado: RATING (mejor valorados primero), VIEWS (más vistos), "
                    + "RECENT (editados más recientemente) o NAME (alfabético sin distinguir mayúsculas ni acentos). "
                    + "Si se omite, orden por defecto")
            @RequestParam(required = false) PdfSort sort,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind) {
        return pdfService.getPDFs(sort, kind);
    }

    @Operation(summary = "PDFs nuevos o actualizados recientemente",
            description = "Del más reciente al más antiguo según la fecha de última edición. Pensado para la hilera 'Novedades' del feed",
            security = { @SecurityRequirement })
    @GetMapping("recent")
    public List<PDFDto> getRecentPDFs(
            @Parameter(description = "Máximo de PDFs a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind) {
        return pdfService.getRecentPDFs(limit, kind);
    }

    @Operation(summary = "PDFs más vistos en general",
            description = "Ordenados de más a menos vistas contando todas las aperturas de todos los usuarios. "
                    + "Solo incluye PDFs con al menos una vista. Pensado para la hilera 'Lo más visto' del feed",
            security = { @SecurityRequirement })
    @GetMapping("top")
    public List<PDFDto> getTopViewedPDFs(
            @Parameter(description = "Máximo de PDFs a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind) {
        return pdfService.getTopViewedPDFs(limit, kind);
    }

    @Operation(summary = "PDFs mejor valorados",
            description = "Solo PDFs con al menos 3 votos y más 👍 que 👎, ordenados por puntuación ('rating.score', límite inferior de Wilson) "
                    + "de mayor a menor. Pensado para la hilera 'Mejor valorados' del feed; lista vacía si ninguno cumple",
            security = { @SecurityRequirement })
    @GetMapping("top-rated")
    public List<PDFDto> getTopRatedPDFs(
            @Parameter(description = "Máximo de PDFs a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (exámenes). "
                    + "Si se omite, NOTES, para que los exámenes no aparezcan en las vistas que no los piden")
            @RequestParam(required = false) PdfKind kind) {
        return pdfService.getTopRatedPDFs(limit, kind);
    }

    @Operation(summary = "Ficha pública de un PDF",
            description = "Metadatos, resumen, índice, número de páginas y nivel de acceso. Sin el contenido",
            security = { @SecurityRequirement })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha del PDF"),
            @ApiResponse(responseCode = "404", description = "No existe ningún PDF con ese id")
    })
    @GetMapping("{pdfId}")
    public ResponseEntity<PDFDto> getPDF(@Parameter(description = "Id del PDF", required = true) @PathVariable long pdfId)
            throws MathtexpediaNotFoundException {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(pdfService.getPDF(pdfId));
    }

    @Operation(summary = "Vista previa de un PDF",
            description = "PDF con las primeras 'previewPages' páginas (nunca el documento entero), sin autenticación. "
                    + "Cacheable un día; el ETag cambia al regenerarse",
            security = { @SecurityRequirement })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contenido de la vista previa"),
            @ApiResponse(responseCode = "304", description = "No ha cambiado respecto al ETag de 'If-None-Match'"),
            @ApiResponse(responseCode = "404", description = "No existe el PDF o no tiene vista previa")
    })
    @GetMapping("{pdfId}/preview")
    public ResponseEntity<InputStreamResource> getPreview(
            @Parameter(description = "Id del PDF", required = true) @PathVariable long pdfId,
            @Parameter(hidden = true) @RequestHeader HttpHeaders headers) throws MathtexpediaNotFoundException {
        PDFPreview preview = pdfService.getPreview(pdfId);
        CacheControl cache = CacheControl.maxAge(Duration.ofDays(1)).cachePublic();
        String etag = "\"" + preview.version() + "\"";

        if (headers.getIfNoneMatch().stream().anyMatch(candidate -> candidate.replaceFirst("^W/", "").equals(etag)))
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).cacheControl(cache).build();

        PDFContent content = preview.content().get()
                .orElseThrow(() -> new MathtexpediaNotFoundException("Preview not available for PDF id: " + pdfId));

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(content.length())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().build().toString())
                .cacheControl(cache)
                .eTag(etag)
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(content.stream()));
    }

    @Operation(summary = "Obtiene el contenido del PDF para visualizarlo",
            description = "Devuelve el binario (application/pdf) servido desde el back, pensado para renderizarlo con pdf.js. "
                    + "Nunca se expone la URL de S3. El JWT es opcional y se exige según el 'accessLevel' del PDF: PUBLIC no lo "
                    + "requiere, REGISTERED sí, y PREMIUM requiere además un plan (todavía no existen: solo pasan administradores "
                    + "y autores). Las aperturas sin JWT no cuentan como vistas",
            security = { @SecurityRequirement })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contenido del PDF"),
            @ApiResponse(responseCode = "401", description = "El PDF no es PUBLIC y no hay token, o el token no es válido"),
            @ApiResponse(responseCode = "403", description = "El PDF es PREMIUM y el usuario no tiene plan (cuerpo con 'code': PLAN_REQUIRED)"),
            @ApiResponse(responseCode = "404", description = "No existe ningún PDF con ese id")
    })
    @GetMapping("{pdfId}/content")
    public ResponseEntity<InputStreamResource> getContent(
            @Parameter(description = "Id del PDF", required = true) @PathVariable long pdfId,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException {
        logger.debug("Called receive to get content of PDF {} by user {}", pdfId, user == null ? "anonymous" : user.getId());

        PDFContent content = pdfService.getPDFContent(pdfId, user);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(content.length())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().build().toString())
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(content.stream()));
    }
}
