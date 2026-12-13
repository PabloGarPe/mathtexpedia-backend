package mathtexpedia.es.api.infrastructure.adapter.pdf;

import mathtexpedia.es.api.domain.model.pdf.OutlineEntry;
import mathtexpedia.es.api.domain.model.pdf.ProcessedPdf;
import mathtexpedia.es.api.domain.port.pdf.PDFProcessingPort;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdfparser.PDFStreamParser;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class PDFBoxProcessingAdapter implements PDFProcessingPort {

    private static final int MAX_OUTLINE_ENTRIES = 500;
    private static final int MAX_OUTLINE_DEPTH = 6;

    /**
     * Entradas de página que pueden apuntar a otras páginas (enlaces, hilos, acciones, estructura). Si se copiaran,
     * arrastrarían a la vista previa el contenido de las páginas apuntadas.
     */
    private static final List<COSName> LINKING_PAGE_ENTRIES = List.of(
            COSName.ANNOTS, COSName.B, COSName.AA, COSName.STRUCT_PARENTS, COSName.METADATA,
            COSName.getPDFName("PieceInfo"));

    @Override
    public ProcessedPdf process(byte[] pdf, int previewPages) {
        try (PDDocument source = Loader.loadPDF(pdf)) {
            int pageCount = source.getNumberOfPages();
            List<OutlineEntry> outline = readOutline(source);

            // Se lee el índice antes: extraer la vista previa modifica el documento cargado
            int pages = Math.min(previewPages, pageCount - 1);
            byte[] preview = pages > 0 ? firstPages(source, pages) : null;

            return new ProcessedPdf(pageCount, outline, preview);
        } catch (IOException e) {
            throw new UncheckedIOException("Error processing PDF", e);
        }
    }

    private byte[] firstPages(PDDocument source, int pages) throws IOException {
        try (PDDocument target = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (int i = 0; i < pages; i++) {
                PDPage page = source.getPage(i);
                LINKING_PAGE_ENTRIES.forEach(page.getCOSObject()::removeItem);
                PDResources resources = usedResources(page);

                PDPage copy = target.importPage(page);
                // Estos atributos pueden venir heredados del árbol de páginas del original
                copy.setResources(resources);
                copy.setMediaBox(page.getMediaBox());
                copy.setCropBox(page.getCropBox());
                copy.setRotation(page.getRotation());
            }
            target.save(out);
            return out.toByteArray();
        }
    }

    /**
     * Recursos de la página sin las imágenes y formularios que no dibuja. Algunos generadores (LibreOffice, p. ej.)
     * comparten un mismo diccionario entre todas las páginas, con las imágenes de todo el documento.
     */
    private PDResources usedResources(PDPage page) throws IOException {
        PDResources original = page.getResources();
        if (original == null)
            return new PDResources();

        COSDictionary resources = new COSDictionary(original.getCOSObject());
        COSDictionary xObjects = resources.getCOSDictionary(COSName.XOBJECT);
        if (xObjects != null) {
            COSDictionary used = new COSDictionary();
            List<Object> tokens = new PDFStreamParser(page).parse();
            for (int i = 1; i < tokens.size(); i++) {
                if (tokens.get(i) instanceof Operator operator && "Do".equals(operator.getName())
                        && tokens.get(i - 1) instanceof COSName name && xObjects.containsKey(name))
                    used.setItem(name, xObjects.getItem(name));
            }
            resources.setItem(COSName.XOBJECT, used);
        }
        return new PDResources(resources);
    }

    private List<OutlineEntry> readOutline(PDDocument document) {
        PDDocumentOutline root = document.getDocumentCatalog().getDocumentOutline();
        List<OutlineEntry> entries = new ArrayList<>();
        if (root != null)
            collect(root.getFirstChild(), 1, new HashSet<>(), entries);
        return entries;
    }

    /** {@code visited} protege de índices mal formados con ciclos. */
    private void collect(PDOutlineItem item, int level, Set<COSDictionary> visited, List<OutlineEntry> entries) {
        while (item != null && entries.size() < MAX_OUTLINE_ENTRIES && visited.add(item.getCOSObject())) {
            String title = item.getTitle();
            if (title != null && !title.isBlank())
                entries.add(new OutlineEntry(title.strip(), level));

            if (level < MAX_OUTLINE_DEPTH)
                collect(item.getFirstChild(), level + 1, visited, entries);

            item = item.getNextSibling();
        }
    }
}
