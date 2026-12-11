package com.novahire.jobportal.ai;

import com.novahire.jobportal.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class PdfTextExtractorService {

    public record PdfExtractionResult(
            String extractedText,
            int pageCount,
            boolean hasEmbeddedImages,
            boolean ocrRequired,
            String ocrMessage
    ) {}

    public PdfExtractionResult extractFromPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded PDF resume file is empty.");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        boolean looksLikePdf = originalName.endsWith(".pdf") || contentType.contains("pdf");

        if (!looksLikePdf) {
            throw new BadRequestException("Only PDF files are supported for PDF resume upload.");
        }

        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String extracted = stripper.getText(document);
            String cleanText = extracted != null ? extracted.trim() : "";

            int pages = document.getNumberOfPages();
            boolean hasImages = containsImages(document);

            if (cleanText.length() < 40) {
                String msg = hasImages
                        ? "Scanned / image-based PDF detected (" + pages + " page(s), embedded image without selectable text). OCR is required: configure Tesseract OCR (e.g. tesseract-ocr / Tess4J) or upload a text-based PDF."
                        : "This PDF has fewer than 40 readable characters. If it is a scanned document, OCR (such as Tesseract OCR) is required to extract text.";
                return new PdfExtractionResult(cleanText, pages, hasImages, true, msg);
            }

            return new PdfExtractionResult(cleanText, pages, hasImages, false, null);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read PDF file: " + ex.getMessage());
        }
    }

    public String extractTextFromPdf(MultipartFile file) {
        PdfExtractionResult res = extractFromPdf(file);
        if (res.ocrRequired()) {
            throw new BadRequestException(res.ocrMessage());
        }
        return res.extractedText();
    }

    private boolean containsImages(PDDocument document) {
        for (PDPage page : document.getPages()) {
            PDResources resources = page.getResources();
            if (resources == null) continue;
            for (COSName name : resources.getXObjectNames()) {
                try {
                    PDXObject xObj = resources.getXObject(name);
                    if (xObj instanceof PDImageXObject) {
                        return true;
                    }
                } catch (IOException ignored) {
                    // Continue inspecting other resources
                }
            }
        }
        return false;
    }
}
