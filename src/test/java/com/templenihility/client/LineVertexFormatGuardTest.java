package com.templenihility.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Guards against MC 26.1.2's mandatory LineWidth vertex element on RenderTypes.lines() /
 * RenderTypes.linesTranslucent() (POSITION_COLOR_NORMAL_LINE_WIDTH). Missing setLineWidth()
 * causes an immediate IllegalStateException crash on the render thread.
 */
class LineVertexFormatGuardTest {

    private static final Pattern LINE_VERTEX_WITH_NORMAL =
        Pattern.compile("\\.addVertex\\([^;]+\\.setNormal\\([^;]+;", Pattern.DOTALL);

    @Test
    void everyLineRendererVertexDeclaresLineWidth() throws Exception {
        Path rendererDir = Path.of("src/main/java/com/templenihility/client/renderer");
        List<Path> files;
        try (Stream<Path> walk = Files.walk(rendererDir)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).toList();
        }
        int checkedLineVertices = 0;
        for (Path file : files) {
            String src = Files.readString(file, StandardCharsets.UTF_8);
            if (!src.contains("RenderTypes.lines")) {
                continue;
            }
            Matcher m = LINE_VERTEX_WITH_NORMAL.matcher(src);
            while (m.find()) {
                String stmt = m.group();
                checkedLineVertices++;
                assertTrue(stmt.contains(".setLineWidth("),
                    "MC 26.1.2 RenderTypes.lines*() vertex missing .setLineWidth(...) in "
                        + file.getFileName() + ":\n" + stmt);
            }
        }
        assertTrue(checkedLineVertices >= 4,
            "Expected to verify at least 4 line-vertex emitters across line renderers, checked " + checkedLineVertices);
    }
}
