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
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.commonmark.ext.front.matter.YamlFrontMatterNode;
import org.junit.Test;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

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
    public void typedEntriesPreserveYamlTypesAndEscapedText() {
        MDYamlFrontMatterBlock block = MDYamlFrontMatterBlock._new(null);
        block.appendScalar(magikString("title"), magikString("true: \"quoted\"\nnext"));
        block.appendSequenceValues("tags", new String[] {"one"});
        block.appendSequenceValues("empty", new String[] {});
        block.appendMappingValues("generated", new String[] {"by", "at"},
                new String[] {"tool/1", "2026-01-01T00:00:00Z"}, false);
        block.appendMappingValues("sources", new String[] {"resource"},
                new String[] {"dataset: X"}, true);
        MDDocument document = MDDocument._new(null);
        document.appendChild(block);
        String rendered = MagikInteropUtils.fromMagikString(
                MDMarkdownRenderer._new(null).render(document));
        assertTrue(rendered.contains("title: \"true: \\\"quoted\\\"\\u000anext\""));
        assertTrue(rendered.contains("tags: [\"one\"]"));
        assertTrue(rendered.contains("empty: []"));
        assertTrue(rendered.contains("generated: {by: \"tool/1\", at: \"2026-01-01T00:00:00Z\"}"));
        assertTrue(rendered.contains("sources: [{resource: \"dataset: X\"}]"));
        int end = rendered.indexOf("\n---", 4);
        assertTrue(end > 4);
        Object parsed = new Load(LoadSettings.builder().build()).loadFromString(rendered.substring(4, end));
        assertTrue(parsed instanceof Map);
        Map<?, ?> metadata = (Map<?, ?>) parsed;
        assertEquals("true: \"quoted\"\nnext", metadata.get("title"));
        assertEquals(List.of("one"), metadata.get("tags"));
        assertEquals(List.of(), metadata.get("empty"));
        assertEquals(Map.of("by", "tool/1", "at", "2026-01-01T00:00:00Z"), metadata.get("generated"));
        assertEquals(List.of(Map.of("resource", "dataset: X")), metadata.get("sources"));
        Instant.parse(MagikInteropUtils.fromMagikString(block.utcNow()));
    }

    @Test
    public void ordinaryStringsAndMultipleTagsUseTypedYaml() {
        MDYamlFrontMatterBlock block = MDYamlFrontMatterBlock._new(null);
        block.appendScalar(magikString("type"), magikString("datamodel"));
        block.appendSequenceValues("tags", new String[] {"first", "second"});
        MDDocument document = MDDocument._new(null);
        document.appendChild(block);
        String rendered = MagikInteropUtils.fromMagikString(
                MDMarkdownRenderer._new(null).render(document));
        assertTrue(rendered.startsWith("---\ntype: \"datamodel\"\ntags: [\"first\", \"second\"]\n---\n"));
        int end = rendered.indexOf("\n---", 4);
        Object parsed = new Load(LoadSettings.builder().build()).loadFromString(rendered.substring(4, end));
        assertEquals(Map.of("type", "datamodel", "tags", List.of("first", "second")), parsed);
    }

    @Test
    public void typedMappingRejectsDuplicateKeys() {
        MDYamlFrontMatterBlock block = MDYamlFrontMatterBlock._new(null);
        try {
            block.appendMappingValues("source", new String[] {"id", "id"},
                    new String[] {"one", "two"}, false);
            fail("Expected duplicate keys to be rejected");
        } catch (IllegalArgumentException expected) {
            assertNull(block.getFirstChild());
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
        for (String[] operation : new String[][] {
                {"appendScalar", "append_scalar()", "2"},
                {"appendSequence", "append_sequence()", "2"},
                {"appendMapping", "append_mapping()", "4"},
                {"utcNow", "utc_now()", "0"}}) {
            Class<?>[] params = new Class<?>[Integer.parseInt(operation[2])];
            Arrays.fill(params, Object.class);
            Method method = MDYamlFrontMatterBlock.class.getDeclaredMethod(operation[0], params);
            assertNotNull(method.getAnnotation(MagikMethod.class));
            assertEquals(operation[1], method.getAnnotation(MagikMethod.class).value());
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
