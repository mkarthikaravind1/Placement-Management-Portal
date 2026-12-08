package com.placement.portal.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

// Sends a stored resume PDF to the browser (opened in a new tab, saved with a readable name)
final class ResumeResponses {

    private ResumeResponses() {
    }

    static ResponseEntity<Resource> pdf(Resource file, String downloadName) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(downloadName).build().toString())
                .header("Cache-Control", "private, no-store")
                .body(file);
    }
}
