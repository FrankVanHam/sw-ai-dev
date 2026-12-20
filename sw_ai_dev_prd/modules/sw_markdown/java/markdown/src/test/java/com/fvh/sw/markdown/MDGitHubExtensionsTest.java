package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import org.commonmark.ext.gfm.tables.TableCell;
import org.junit.Test;

public class MDGitHubExtensionsTest {
    private static final String MARKDOWN =
            "| Name | Score |\n| :--- | ---: |\n| Ada | 42 |\n\n"
            + "A ~~deleted~~ word and https://example.org and note[^id].\n\n"
            + "- [x] Done\n- [ ] Todo\n\n"
            + "> [!NOTE]\n> Alert body\n\n"
            + "[^id]: Footnote text\n";

    @Test
    public void defaultParserAndRendererPreserveAllSixGitHubFeatures() {
        MDParser parser = MDParser._new(null);
        MDDocument parsed = parser.parse(magikString(MARKDOWN));
        assertGitHubTree(parsed);

        String rendered = MagikInteropUtils.fromMagikString(
                MDMarkdownRenderer._new(null).render(parsed));
        assertGitHubTree(parser.parse(magikString(rendered)));
    }

    private static void assertGitHubTree(MDDocument document) {
        MDTableBlock table = first(document, MDTableBlock.class);
        assertNotNull(first(table, MDTableHead.class));
        assertNotNull(first(table, MDTableBody.class));
        assertEquals(2, all(table, MDTableRow.class).size());
        List<MDTableCell> cells = all(table, MDTableCell.class);
        assertEquals(4, cells.size());
        assertTrue(MagikInteropUtils.fromMagikBoolean(cells.get(0).isHeader()));
        assertEquals(MagikInteropUtils.toMagikSymbol("left"), cells.get(0).getAlignment());
        assertEquals(MagikInteropUtils.toMagikSymbol("right"), cells.get(1).getAlignment());
        assertEquals("Ada", MagikInteropUtils.fromMagikString(
                ((MDText) cells.get(2).getFirstChild()).getLiteral()));
        MDStrikethrough strike = first(document, MDStrikethrough.class);
        assertEquals("~~", MagikInteropUtils.fromMagikString(strike.getOpeningDelimiter()));
        assertEquals("~~", MagikInteropUtils.fromMagikString(strike.getClosingDelimiter()));
        MDLink link = first(document, MDLink.class);
        assertEquals("https://example.org", MagikInteropUtils.fromMagikString(link.getDestination()));
        List<MDTaskListItemMarker> tasks = all(document, MDTaskListItemMarker.class);
        assertEquals(2, tasks.size());
        assertTrue(MagikInteropUtils.fromMagikBoolean(tasks.get(0).isChecked()));
        assertEquals(false, MagikInteropUtils.fromMagikBoolean(tasks.get(1).isChecked()));
        MDAlert alert = first(document, MDAlert.class);
        assertEquals("NOTE", MagikInteropUtils.fromMagikString(alert.getType()));
        assertTrue(MagikInteropUtils.fromMagikBoolean(alert.hasBody()));
        assertEquals("id", MagikInteropUtils.fromMagikString(
                first(document, MDFootnoteReference.class).getLabel()));
        assertEquals("id", MagikInteropUtils.fromMagikString(
                first(document, MDFootnoteDefinition.class).getLabel()));
    }

    @Test
    public void tableCellPropertiesUseMagikSymbolsAndValidateInputs() {
        MDTableCell cell = MDTableCell._new(null);
        assertNull(cell.getAlignment());
        for (String name : List.of("left", "center", "right")) {
            Object symbol = MagikInteropUtils.toMagikSymbol(name);
            cell.setAlignment(symbol);
            assertEquals(symbol, cell.getAlignment());
            assertEquals(TableCell.Alignment.valueOf(name.toUpperCase()), cell.getNode().getAlignment());
        }
        try {
            cell.setAlignment(magikString("left"));
            fail("Expected a Magik symbol");
        } catch (IllegalArgumentException expected) {
            assertSame(TableCell.Alignment.RIGHT, cell.getNode().getAlignment());
        }
        try {
            cell.setAlignment(MagikInteropUtils.toMagikSymbol("invalid"));
            fail("Expected a valid alignment");
        } catch (IllegalArgumentException expected) {
            assertSame(TableCell.Alignment.RIGHT, cell.getNode().getAlignment());
        }
        cell.setAlignment(null);
        assertNull(cell.getAlignment());
        cell.setHeader(MagikInteropUtils.toMagikBoolean(true));
        cell.setWidth(MagikInteropUtils.toMagikInteger(4));
        assertTrue(MagikInteropUtils.fromMagikBoolean(cell.isHeader()));
        assertEquals(4, MagikInteropUtils.fromMagikInteger(cell.getWidth()));
    }

    @Test
    public void constructedTablePreservesSpecialCharacters() {
        MDDocument document = MDDocument._new(null);
        MDTableBlock table = MDTableBlock._new(null);
        MDTableHead head = MDTableHead._new(null);
        MDTableRow header = MDTableRow._new(null);
        MDTableCell headerCell = MDTableCell._new(null);
        headerCell.setHeader(MagikInteropUtils.toMagikBoolean(true));
        headerCell.appendChild(MDText._new(null, magikString("Name")));
        header.appendChild(headerCell);
        head.appendChild(header);
        table.appendChild(head);
        MDTableBody body = MDTableBody._new(null);
        MDTableRow row = MDTableRow._new(null);
        MDTableCell cell = MDTableCell._new(null);
        cell.appendChild(MDText._new(null, magikString("A|B\nC")));
        row.appendChild(cell);
        body.appendChild(row);
        table.appendChild(body);
        document.appendChild(table);
        String rendered = MagikInteropUtils.fromMagikString(
                MDMarkdownRenderer._new(null).render(document));
        MDTableBlock parsed = first(MDParser._new(null).parse(magikString(rendered)), MDTableBlock.class);
        List<MDTableCell> cells = all(parsed, MDTableCell.class);
        assertEquals(2, cells.size());
        assertEquals("A|B\nC", MagikInteropUtils.fromMagikString(
                ((MDText) cells.get(1).getFirstChild()).getLiteral()));
        row.unlink();
        rendered = MagikInteropUtils.fromMagikString(MDMarkdownRenderer._new(null).render(document));
        parsed = first(MDParser._new(null).parse(magikString(rendered)), MDTableBlock.class);
        assertEquals(1, all(parsed, MDTableRow.class).size());
    }

    @Test
    public void constructorsExposeExtensionNodesAndRequiredProperties() {
        List<MDNode> wrappers = List.of(
                MDTableBlock._new(null), MDTableBody._new(null), MDTableHead._new(null),
                MDTableRow._new(null), MDTableCell._new(null),
                MDStrikethrough._new(null, magikString("~~")),
                MDTaskListItemMarker._new(null, MagikInteropUtils.toMagikBoolean(true)),
                MDAlert._new(null, magikString("TIP")), MDAlertTitle._new(null),
                MDFootnoteDefinition._new(null, magikString("label")),
                MDFootnoteReference._new(null, magikString("label")), MDInlineFootnote._new(null));
        MDDocument document = MDDocument._new(null);
        for (MDNode wrapper : wrappers) {
            document.appendChild(wrapper);
        }
        MDNode actual = document.getFirstChild();
        for (MDNode expected : wrappers) {
            assertEquals(expected.getClass(), actual.getClass());
            assertSame(expected.getNode(), actual.getNode());
            actual = actual.getNext();
        }
        assertNull(actual);
        assertEquals("TIP", MagikInteropUtils.fromMagikString(((MDAlert) wrappers.get(7)).getType()));
        assertEquals(false, MagikInteropUtils.fromMagikBoolean(((MDAlert) wrappers.get(7)).hasBody()));
        assertEquals("label", MagikInteropUtils.fromMagikString(
                ((MDFootnoteDefinition) wrappers.get(9)).getLabel()));
        assertEquals("label", MagikInteropUtils.fromMagikString(
                ((MDFootnoteReference) wrappers.get(10)).getLabel()));
        assertTrue(MagikInteropUtils.fromMagikBoolean(
                ((MDTaskListItemMarker) wrappers.get(6)).isChecked()));
    }

    @Test
    public void extensionSpecificMethodsAreDeclaredForMagik() throws Exception {
        for (MDNode wrapper : List.of(MDTableBlock._new(null), MDTableBody._new(null),
                MDTableHead._new(null), MDTableRow._new(null), MDTableCell._new(null),
                MDStrikethrough._new(null, magikString("~~")),
                MDTaskListItemMarker._new(null, MagikInteropUtils.toMagikBoolean(true)),
                MDAlert._new(null, magikString("NOTE")), MDAlertTitle._new(null),
                MDFootnoteDefinition._new(null, magikString("a")),
                MDFootnoteReference._new(null, magikString("a")), MDInlineFootnote._new(null))) {
            for (Method method : wrapper.getNode().getClass().getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers()) || method.isSynthetic()) {
                    continue;
                }
                Class<?>[] params = method.getParameterCount() == 0 ? new Class<?>[0]
                        : new Class<?>[] { Object.class };
                Method exposed = wrapper.getClass().getDeclaredMethod(method.getName(), params);
                MagikMethod annotation = exposed.getAnnotation(MagikMethod.class);
                assertNotNull(exposed.toString(), annotation);
                assertTrue(exposed.toString(), Modifier.isFinal(exposed.getModifiers()));
                assertEquals(method.getName().replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                        .toLowerCase() + "()", annotation.value());
            }
        }
    }

    private static Object magikString(String value) {
        return MagikInteropUtils.toMagikString(value);
    }

    private static <T extends MDNode> T first(MDNode root, Class<T> type) {
        List<T> matches = all(root, type);
        assertTrue("Missing node " + type.getSimpleName(), !matches.isEmpty());
        return matches.get(0);
    }

    private static <T extends MDNode> List<T> all(MDNode root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        collect(root, type, matches);
        return matches;
    }

    private static <T extends MDNode> void collect(MDNode node, Class<T> type, List<T> matches) {
        if (type.isInstance(node)) {
            matches.add(type.cast(node));
        }
        for (MDNode child = node.getFirstChild(); child != null; child = child.getNext()) {
            collect(child, type, matches);
        }
    }
}
