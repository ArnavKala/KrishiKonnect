package com.krishikonnect.service;

import com.krishikonnect.parser.OcrWord;
import java.util.List;

/**
 * Output of OCR.
 *
 * @param text       readable text (stored with the report; also used by the line-based parser)
 * @param wordPasses words with bounding boxes, one list per OCR pass (empty for PDFs with an embedded text layer)
 */
public record OcrResult(String text, List<List<OcrWord>> wordPasses) {
}
