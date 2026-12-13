package com.testmanager.analyzer.source;

import java.nio.charset.Charset;
import java.nio.file.Path;

/** A decoded source file. relPath uses '/' and is relative to the source root. */
public record SourceFile(Path path, String relPath, String content, Charset charset) {
}
