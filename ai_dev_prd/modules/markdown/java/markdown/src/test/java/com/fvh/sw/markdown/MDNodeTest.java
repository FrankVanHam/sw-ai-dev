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
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import org.commonmark.node.Text;
import org.junit.Test;

public class MDNodeTest {
    @Test
    public void nodeOperationsAreDeclaredOnEachMagikExemplar() throws NoSuchMethodException {
        Map<String, String> selectors = Map.ofEntries(
                Map.entry("getNext", "get_next()"),
                Map.entry("getPrevious", "get_previous()"),
                Map.entry("getFirstChild", "get_first_child()"),
                Map.entry("getLastChild", "get_last_child()"),
                Map.entry("getParent", "get_parent()"),
                Map.entry("toNodeString", "to_string()"),
                Map.entry("appendChild", "append_child()"),
                Map.entry("prependChild", "prepend_child()"),
                Map.entry("unlink", "unlink()"),
                Map.entry("insertAfter", "insert_after()"),
                Map.entry("insertBefore", "insert_before()"));
        List<Class<? extends MDNode>> wrappers = List.of(
                MDDocument.class, MDHeading.class, MDText.class, MDGenericNode.class,
                MDBlockQuote.class, MDBulletList.class, MDCode.class, MDEmphasis.class,
                MDFencedCodeBlock.class, MDHardLineBreak.class, MDHtmlBlock.class,
                MDHtmlInline.class, MDImage.class, MDIndentedCodeBlock.class, MDLink.class,
                MDLinkReferenceDefinition.class, MDListItem.class, MDOrderedList.class,
                MDParagraph.class, MDSoftLineBreak.class, MDStrongEmphasis.class,
                MDThematicBreak.class, MDTableBlock.class, MDTableBody.class,
                MDTableHead.class, MDTableRow.class, MDTableCell.class,
                MDStrikethrough.class, MDTaskListItemMarker.class, MDAlert.class,
                MDAlertTitle.class, MDFootnoteDefinition.class, MDFootnoteReference.class,
                MDInlineFootnote.class, MDYamlFrontMatterBlock.class, MDYamlFrontMatterNode.class);

        for (Class<? extends MDNode> wrapper : wrappers) {
            for (Method operation : MDNode.class.getDeclaredMethods()) {
                if (!Modifier.isPublic(operation.getModifiers()) || operation.getName().equals("getNode")) {
                    continue;
                }
                Method declared = wrapper.getDeclaredMethod(operation.getName(), operation.getParameterTypes());
                MagikMethod annotation = declared.getAnnotation(MagikMethod.class);
                assertNotNull(declared + " must be exposed to Magik", annotation);
                assertEquals(selectors.get(operation.getName()), annotation.value());
                assertTrue(declared + " must be final for Magik interop",
                        Modifier.isFinal(declared.getModifiers()));
            }
        }
    }

    @Test
    public void navigationWrapsParsedNodesAndPreservesUnderlyingTree() {
        MDDocument document = MDParser._new(null).parse(
                MagikInteropUtils.toMagikString("# Title\n\nA *word*.\n"));

        MDNode heading = document.getFirstChild();
        MDNode paragraph = heading.getNext();
        assertTrue(heading instanceof MDHeading);
        assertTrue(paragraph instanceof MDParagraph);
        assertSame(document.getNode().getLastChild(), document.getLastChild().getNode());
        assertSame(heading.getNode(), paragraph.getPrevious().getNode());
        assertTrue(heading.getParent() instanceof MDDocument);
        assertSame(document.getNode(), paragraph.getParent().getNode());
        assertTrue(heading.getFirstChild() instanceof MDText);
        assertEquals("Title", MagikInteropUtils.fromMagikString(
                ((MDText) heading.getFirstChild()).getLiteral()));
        assertTrue(paragraph.getFirstChild().getNext() instanceof MDEmphasis);
        assertEquals("word", MagikInteropUtils.fromMagikString(
                ((MDText) paragraph.getFirstChild().getNext().getFirstChild()).getLiteral()));

        assertNull(document.getParent());
        assertNull(document.getNext());
        assertNull(document.getPrevious());
        assertNull(heading.getPrevious());
        assertNull(paragraph.getNext());
        assertNull(heading.getFirstChild().getFirstChild());
        assertNull(heading.getFirstChild().getLastChild());
    }

    @Test
    public void editingMovesNodesAndMaintainsSiblingLinks() {
        MDDocument source = MDDocument._new(null);
        MDDocument destination = MDDocument._new(null);
        MDText first = new MDText(new Text("first"));
        MDText middle = new MDText(new Text("middle"));
        MDText last = new MDText(new Text("last"));
        source.appendChild(first);
        source.appendChild(last);
        destination.appendChild(middle);

        destination.prependChild(first);
        middle.insertAfter(last);

        assertNull(source.getFirstChild());
        assertSame(first.getNode(), destination.getFirstChild().getNode());
        assertSame(middle.getNode(), first.getNext().getNode());
        assertSame(last.getNode(), middle.getNext().getNode());
        assertSame(middle.getNode(), last.getPrevious().getNode());
        assertSame(last.getNode(), destination.getLastChild().getNode());

        first.insertBefore(last);

        assertSame(last.getNode(), destination.getFirstChild().getNode());
        assertNull(last.getPrevious());
        assertSame(first.getNode(), last.getNext().getNode());
        assertSame(last.getNode(), first.getPrevious().getNode());
        assertSame(middle.getNode(), destination.getLastChild().getNode());
        assertNull(middle.getNext());
        assertSame(destination.getNode(), last.getParent().getNode());
    }

    @Test
    public void unlinkUpdatesParentAndNeighborsAndCanBeRepeated() {
        MDDocument document = MDDocument._new(null);
        MDText first = new MDText(new Text("first"));
        MDText middle = new MDText(new Text("middle"));
        MDText last = new MDText(new Text("last"));
        document.appendChild(first);
        document.appendChild(middle);
        document.appendChild(last);

        middle.unlink();

        assertSame(last.getNode(), first.getNext().getNode());
        assertSame(first.getNode(), last.getPrevious().getNode());
        assertNull(middle.getParent());
        assertNull(middle.getNext());
        assertNull(middle.getPrevious());

        first.unlink();
        last.unlink();
        last.unlink();

        assertNull(document.getFirstChild());
        assertNull(document.getLastChild());
    }

    @Test
    public void editingRejectsInvalidValuesAndCyclesWithoutChangingTree() {
        List<BiConsumer<MDNode, Object>> edits = List.of(
                MDNode::appendChild, MDNode::prependChild,
                MDNode::insertAfter, MDNode::insertBefore);
        MDDocument document = MDDocument._new(null);
        MDHeading heading = MDHeading._new(null);
        MDText text = new MDText(new Text("text"));
        document.appendChild(heading);
        heading.appendChild(text);

        for (BiConsumer<MDNode, Object> edit : edits) {
            for (Object invalid : new Object[] {
                    null, "not a node", document, new MDHeading(heading.getNode()) }) {
                try {
                    edit.accept(heading, invalid);
                    fail("Expected an invalid tree edit to be rejected");
                } catch (IllegalArgumentException expected) {
                    assertSame(heading.getNode(), document.getFirstChild().getNode());
                    assertSame(heading.getNode(), document.getLastChild().getNode());
                    assertSame(document.getNode(), heading.getParent().getNode());
                    assertSame(text.getNode(), heading.getFirstChild().getNode());
                    assertSame(heading.getNode(), text.getParent().getNode());
                    assertNull(heading.getNext());
                    assertNull(heading.getPrevious());
                }
            }
        }
    }

    @Test
    public void insertingBesideDetachedNodeDoesNotUnlinkSibling() {
        MDText detached = new MDText(new Text("detached"));
        MDDocument document = MDDocument._new(null);
        MDText sibling = new MDText(new Text("sibling"));
        document.appendChild(sibling);
        List<BiConsumer<MDNode, Object>> edits = List.of(
                MDNode::insertAfter, MDNode::insertBefore);

        for (BiConsumer<MDNode, Object> edit : edits) {
            try {
                edit.accept(detached, sibling);
                fail("Expected insertion beside a detached node to be rejected");
            } catch (IllegalStateException expected) {
                assertSame(sibling.getNode(), document.getFirstChild().getNode());
                assertSame(sibling.getNode(), document.getLastChild().getNode());
                assertSame(document.getNode(), sibling.getParent().getNode());
                assertNull(detached.getParent());
            }
        }
    }
}
