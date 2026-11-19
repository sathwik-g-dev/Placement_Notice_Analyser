package com.sathwik.placementanalyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootApplication
public class PlacementNoticeAnalyzerApplication {
    public static void main(String[] args) throws IOException {
        Path fontCache = Path.of(".tools", "pdfbox-font-cache").toAbsolutePath();
        Files.createDirectories(fontCache);
        System.setProperty("pdfbox.fontcache", fontCache.toString());
        SpringApplication.run(PlacementNoticeAnalyzerApplication.class, args);
    }
}
