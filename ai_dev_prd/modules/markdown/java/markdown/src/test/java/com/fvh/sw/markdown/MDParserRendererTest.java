package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.node.Heading;
import org.commonmark.node.Text;
import org.junit.Test;

public class MDParserRendererTest {
    @Test
    public void parseAndRenderMarkdown() {
        MDParser parser = MDParser._new(null);
        MDMarkdownRenderer renderer = MDMarkdownRenderer._new(null);
        String markdown = "# Caf\u00e9\n\nA **bold** paragraph.\n";

        MDDocument document = parser.parse(MagikInteropUtils.toMagikString(markdown));

        assertTrue(document.getNode().getFirstChild() instanceof Heading);
        assertEquals(markdown, MagikInteropUtils.fromMagikString(renderer.render(document)));
        assertEquals("\n", MagikInteropUtils.fromMagikString(
                renderer.render(parser.parse(MagikInteropUtils.toMagikString("")))));
    }

    @Test
    public void renderCreatedDocument() {
        MDDocument document = MDDocument._new(null);
        Heading heading = new Heading();
        heading.setLevel(2);
        heading.appendChild(new Text("Title"));
        document.appendChild(new MDHeading(heading));

        Object result = MDMarkdownRenderer._new(null).render(document);

        assertEquals("## Title\n", MagikInteropUtils.fromMagikString(result));
    }

    @Test
    public void invalidArgumentsAreRejected() {
        MDParser parser = MDParser._new(null);
        MDMarkdownRenderer renderer = MDMarkdownRenderer._new(null);
        for (Object value : new Object[] { null, 42 }) {
            try {
                parser.parse(value);
                fail("Expected an invalid Magik string to be rejected");
            } catch (IllegalArgumentException expected) {
                assertNotNull(expected.getMessage());
            }
            try {
                renderer.render(value);
                fail("Expected an invalid document to be rejected");
            } catch (IllegalArgumentException expected) {
                assertNotNull(expected.getMessage());
            }
        }
    }
}
