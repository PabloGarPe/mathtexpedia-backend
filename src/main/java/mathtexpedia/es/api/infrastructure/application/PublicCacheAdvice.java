package mathtexpedia.es.api.infrastructure.application;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Deja que la caché de Cloudflare guarde las lecturas anónimas de los endpoints públicos.
 *
 * Cloudflare solo cachea una respuesta si el origen lo permite con {@code Cache-Control}, y casi ningún
 * endpoint público lo manda. Aquí se añade a toda respuesta 200 de un {@code GET} de un
 * {@link PublicEndpoint}, salvo:
 * <ul>
 *   <li>peticiones con {@code Authorization}: son de un usuario con sesión y siempre deben ver el dato
 *       fresco (la regla de Cloudflare tampoco las cachea);</li>
 *   <li>{@code /content}, que depende del usuario y se sirve con {@code no-store};</li>
 *   <li>{@code /comments}, que se escriben y se esperan ver al momento.</li>
 * </ul>
 * Las respuestas que ya traen su propio {@code Cache-Control} (PDF y cuestionario por id, vista previa) lo
 * conservan. El navegador no guarda la nuestra ({@code max-age=0}): la copia vive solo en el borde, 2 minutos, más 5 sirviendo
 * la vieja mientras se renueva. Los errores no pasan por aquí: sus {@code @ExceptionHandler} están en
 * {@code GenericController}, que no es un {@link PublicEndpoint}.
 *
 * Una copia cacheada se sirve a cualquier origen, y Cloudflare no distingue por {@code Origin}: sin esto
 * quedaría guardada con la cabecera CORS de quien la pidió primero (o sin ella, si venía de un
 * {@code curl}). Por eso la respuesta lleva {@code Access-Control-Allow-Origin: *}, válido porque las
 * peticiones anónimas no llevan credenciales (el cliente no usa {@code credentials: 'include'}).
 */
@RestControllerAdvice
public class PublicCacheAdvice implements ResponseBodyAdvice<Object> {

    static final String CACHE_CONTROL_VALUE = "public, max-age=0, s-maxage=120, stale-while-revalidate=300";

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return PublicEndpoint.class.isAssignableFrom(returnType.getContainingClass());
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)
                || !(response instanceof ServletServerHttpResponse servletResponse)) {
            return body;
        }
        HttpServletRequest req = servletRequest.getServletRequest();
        HttpServletResponse res = servletResponse.getServletResponse();

        if (isAnonymousRead(req, res)) {
            // Sobre la respuesta del servlet y no sobre `response.getHeaders()`: Spring CORS ya puso aquí el
            // origen concreto y `addHeader` lo duplicaría (dos Access-Control-Allow-Origin los rechaza el navegador).
            res.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*");
            // Los que ya traen su propio Cache-Control (PDF y cuestionario por id, vista previa) lo conservan.
            if (!res.containsHeader(HttpHeaders.CACHE_CONTROL) && response.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL) == null) {
                res.setHeader(HttpHeaders.CACHE_CONTROL, CACHE_CONTROL_VALUE);
            }
        }
        return body;
    }

    private static boolean isAnonymousRead(HttpServletRequest req, HttpServletResponse res) {
        if (!HttpMethod.GET.matches(req.getMethod())) return false;
        if (req.getHeader(HttpHeaders.AUTHORIZATION) != null) return false;
        if (res.getStatus() != HttpServletResponse.SC_OK) return false;
        String path = req.getRequestURI();
        return !(path.endsWith("/content") || path.contains("/comments"));
    }
}
