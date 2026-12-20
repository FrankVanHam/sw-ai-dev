package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import org.commonmark.ext.front.matter.YamlFrontMatterNode;
import org.junit.Test;

public class MDYamlFrontMatterTest {
    @Test
    public void defaultParserAndRendererRoundTripFrontMatterAndGithubMarkdown() {
        String markdown = "---\ntitle: Example\ntags:\n  - one\n  - two\nempty:\n"
                + "description: |\n  first\n  second\n---\n\n# Title\n\n~~old~~\n";
        MDParser parser = MDParser._new(null);
        MDDocument document = parser.parse(magikString(markdown));
        assertDocument(document);
        String rendered = MagikInteropUtils.fromMagikString(
                MDMarkdownRenderer._new(null).render(document));
        assertDocument(parser.parse(magikString(rendered)));

        assertTrue(parser.parse(magikString("# No metadata\n")).getFirstChild() instanceof MDHeading);
    }

    private static void assertDocument(MDDocument document) {
        assertTrue(document.getFirstChild() instanceof MDYamlFrontMatterBlock);
        MDYamlFrontMatterBlock block = (MDYamlFrontMatterBlock) document.getFirstChild();
        assertTrue(block.getNext() instanceof MDHeading);
        assertTrue(block.getNext().getNext().getFirstChild() instanceof MDStrikethrough);
        MDYamlFrontMatterNode title = (MDYamlFrontMatterNode) block.getFirstChild();
        assertEntry(title, "title", "Example");
        MDYamlFrontMatterNode tags = (MDYamlFrontMatterNode) title.getNext();
        assertEntry(tags, "tags", "one", "two");
        MDYamlFrontMatterNode empty = (MDYamlFrontMatterNode) tags.getNext();
        assertEntry(empty, "empty");
        MDYamlFrontMatterNode description = (MDYamlFrontMatterNode) empty.getNext();
        assertEntry(description, "description", "first\nsecond");
        assertNull(description.getNext());
        assertTrue(title.getParent() instanceof MDYamlFrontMatterBlock);
    }

    @Test
    public void constructedBlockAndEditedNodeRenderAsFrontMatter() {
        MDYamlFrontMatterNode node = new MDYamlFrontMatterNode(
                new YamlFrontMatterNode("key", new ArrayList<>(Arrays.asList("first", "second"))));
        assertEntry(node, "key", "first", "second");
        node.setKey(magikString("renamed"));
        assertEntry(node, "renamed", "first", "second");

        MDYamlFrontMatterBlock block = MDYamlFrontMatterBlock._new(null);
        block.appendChild(node);
        MDDocument document = MDDocument._new(null);
        document.appendChild(block);
        MDParser parser = MDParser._new(null);
        MDDocument reparsed = parser.parse(MDMarkdownRenderer._new(null).render(document));
        MDYamlFrontMatterNode result = (MDYamlFrontMatterNode) reparsed.getFirstChild().getFirstChild();
        assertEntry(result, "renamed", "first", "second");
        try {
            node.setKey(null);
            fail("Expected an invalid key to be rejected");
        } catch (IllegalArgumentException expected) {
            assertEntry(node, "renamed", "first", "second");
        }
    }

    @Test
    public void nodePropertiesAreDeclaredForMagikDiscovery() throws Exception {
        for (String[] operation : new String[][] {
                {"getKey", "get_key()"}, {"setKey", "set_key()"},
                {"getValues", "get_values()"}, {"setValues", "set_values()"}}) {
            Class<?>[] params = operation[0].startsWith("set")
                    ? new Class<?>[] {Object.class} : new Class<?>[0];
            Method method = MDYamlFrontMatterNode.class.getDeclaredMethod(operation[0], params);
            MagikMethod annotation = method.getAnnotation(MagikMethod.class);
            assertNotNull(annotation);
            assertEquals(operation[1], annotation.value());
            assertTrue(Modifier.isPublic(method.getModifiers()));
            assertTrue(Modifier.isFinal(method.getModifiers()));
        }
    }

    private static void assertEntry(MDYamlFrontMatterNode node, String key, String... values) {
        assertEquals(key, MagikInteropUtils.fromMagikString(node.getKey()));
        assertEquals(Arrays.asList(values), node.getNode().getValues());
    }

    private static Object magikString(String value) {
        return MagikInteropUtils.toMagikString(value);
    }
}
