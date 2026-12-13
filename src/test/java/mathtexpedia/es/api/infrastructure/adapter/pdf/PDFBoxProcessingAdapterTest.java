package mathtexpedia.es.api.infrastructure.adapter.pdf;

import mathtexpedia.es.api.domain.model.pdf.OutlineEntry;
import mathtexpedia.es.api.domain.model.pdf.ProcessedPdf;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSObjectKey;
import org.apache.pdfbox.cos.COSStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PDFBoxProcessingAdapterTest {

    private final PDFBoxProcessingAdapter adapter = new PDFBoxProcessingAdapter();

    @Test
    void previewContainsOnlyTheFirstPagesEvenWithLinksToHiddenOnes() throws IOException {
        byte[] original = pdf(5);

        ProcessedPdf processed = adapter.process(original, 3);

        assertEquals(5, processed.pageCount());
        try (PDDocument preview = Loader.loadPDF(processed.preview())) {
            assertEquals(3, preview.getNumberOfPages());
        }
        assertTrue(contains(processed.preview(), "CONTENT-OF-PAGE-3"));
        assertFalse(contains(processed.preview(), "CONTENT-OF-PAGE-4"));
        assertFalse(contains(processed.preview(), "CONTENT-OF-PAGE-5"));
    }

    @Test
    void previewNeverIncludesTheWholeDocument() throws IOException {
        ProcessedPdf processed = adapter.process(pdf(3), 10);

        try (PDDocument preview = Loader.loadPDF(processed.preview())) {
            assertEquals(2, preview.getNumberOfPages());
        }
        assertNull(adapter.process(pdf(1), 3).preview());
        assertNull(adapter.process(pdf(5), 0).preview());
    }

    @Test
    void previewDropsSharedImagesOfHiddenPages() throws IOException {
        byte[] original;
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDResources shared = new PDResources();
            PDFormXObject visible = form(document, "DRAWING-OF-PAGE-1");
            PDFormXObject hidden = form(document, "DRAWING-OF-PAGE-2");
            shared.add(visible);
            shared.add(hidden);
            for (PDFormXObject form : List.of(visible, hidden)) {
                PDPage page = new PDPage();
                page.setResources(shared);
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(
                        document, page, PDPageContentStream.AppendMode.APPEND, false)) {
                    content.drawForm(form);
                }
            }
            document.save(out);
            original = out.toByteArray();
        }

        byte[] preview = adapter.process(original, 1).preview();

        assertTrue(contains(preview, "DRAWING-OF-PAGE-1"));
        assertFalse(contains(preview, "DRAWING-OF-PAGE-2"));
    }

    private static PDFormXObject form(PDDocument document, String marker) throws IOException {
        PDFormXObject form = new PDFormXObject(document);
        form.setBBox(new PDRectangle(100, 100));
        try (OutputStream out = form.getContentStream().createOutputStream()) {
            out.write(("% " + marker + "\n").getBytes(StandardCharsets.US_ASCII));
        }
        return form;
    }

    @Test
    void readsOutlineWithLevels() throws IOException {
        ProcessedPdf processed = adapter.process(pdf(5), 3);

        assertEquals(List.of(new OutlineEntry("Tema", 1), new OutlineEntry("Sección final", 2)), processed.outline());
    }

    /** Cada página lleva un texto propio; la primera enlaza a la última, como el índice de un documento con hyperref. */
    private static byte[] pdf(int pages) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (int i = 1; i <= pages; i++) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(
                        document, page, PDPageContentStream.AppendMode.OVERWRITE, false)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText("CONTENT-OF-PAGE-" + i);
                    content.endText();
                }
            }

            PDAnnotationLink link = new PDAnnotationLink();
            link.setDestination(destination(document.getPage(pages - 1)));
            document.getPage(0).setAnnotations(List.of(link));

            PDDocumentOutline outline = new PDDocumentOutline();
            document.getDocumentCatalog().setDocumentOutline(outline);
            PDOutlineItem chapter = item("Tema", document.getPage(0));
            outline.addLast(chapter);
            chapter.addLast(item("Sección final", document.getPage(pages - 1)));

            document.save(out);
            return out.toByteArray();
        }
    }

    private static PDOutlineItem item(String title, PDPage page) {
        PDOutlineItem item = new PDOutlineItem();
        item.setTitle(title);
        item.setDestination(destination(page));
        return item;
    }

    private static PDPageFitDestination destination(PDPage page) {
        PDPageFitDestination destination = new PDPageFitDestination();
        destination.setPage(page);
        return destination;
    }

    /** Busca en todos los streams del fichero, ya descomprimidos, estén o no enlazados desde alguna página. */
    private static boolean contains(byte[] bytes, String text) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            for (COSObjectKey key : document.getDocument().getXrefTable().keySet()) {
                if (document.getDocument().getObjectFromPool(key).getObject() instanceof COSStream stream) {
                    try (InputStream in = stream.createInputStream()) {
                        if (new String(in.readAllBytes(), StandardCharsets.ISO_8859_1).contains(text))
                            return true;
                    }
                }
            }
            return false;
        }
    }
}
