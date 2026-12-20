package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import org.commonmark.node.Document;
import org.commonmark.node.Heading;
import org.commonmark.node.Text;
import org.commonmark.renderer.html.HtmlRenderer;
import org.junit.Test;

public class MDDocumentTest {
    @Test
    public void appendChildAddsWrappedNodesInOrder() {
        Document document = new Document();
        MDDocument wrapper = new MDDocument(document);
        Heading heading = new Heading();
        heading.setLevel(2);
        heading.appendChild(new Text("Title"));
        Text text = new Text("Content");

        wrapper.appendChild(new MDHeading(heading));
        wrapper.appendChild(new MDText(text));

        assertSame(heading, document.getFirstChild());
        assertSame(text, document.getLastChild());
        assertSame(document, heading.getParent());
        assertEquals("<h2>Title</h2>\nContent", HtmlRenderer.builder().build().render(document));
    }

    @Test
    public void appendChildMovesNodeFromPreviousDocument() {
        MDDocument first = MDDocument._new(null);
        MDDocument second = MDDocument._new(null);
        MDText text = new MDText(new Text("Text"));
        assertNotSame(first.getNode(), second.getNode());

        first.appendChild(text);
        second.appendChild(text);

        assertNull(first.getNode().getFirstChild());
        assertSame(text.getNode(), second.getNode().getFirstChild());
        assertSame(second.getNode(), text.getNode().getParent());
    }

    @Test
    public void appendChildRejectsInvalidValues() {
        for (MDNode parent : new MDNode[] {
                MDDocument._new(null), MDHeading._new(null), MDText.initialiseExemplar() }) {
            for (Object value : new Object[] { null, "not a node" }) {
                try {
                    parent.appendChild(value);
                    fail("Expected an invalid child to be rejected");
                } catch (IllegalArgumentException expected) {
                    assertNull(parent.getNode().getFirstChild());
                }
            }
        }
    }

    @Test
    public void appendChildIsInheritedByAllWrappers() {
        MDDocument previousParent = MDDocument._new(null);
        for (MDNode parent : new MDNode[] {
                MDDocument._new(null), MDHeading._new(null), MDText.initialiseExemplar() }) {
            MDText child = new MDText(new Text("Child"));
            previousParent.appendChild(child);

            parent.appendChild(child);

            assertNull(previousParent.getNode().getFirstChild());
            assertSame(child.getNode(), parent.getNode().getFirstChild());
            assertSame(parent.getNode(), child.getNode().getParent());

            for (MDNode invalid : new MDNode[] { child, parent }) {
                try {
                    child.appendChild(invalid);
                    fail("Expected a cycle to be rejected");
                } catch (IllegalArgumentException expected) {
                    assertSame(child.getNode(), parent.getNode().getFirstChild());
                    assertSame(parent.getNode(), child.getNode().getParent());
                    assertNull(child.getNode().getFirstChild());
                }
            }
        }
    }

    @Test
    public void appendChildRejectsCyclesWithoutChangingTree() {
        MDDocument parent = MDDocument._new(null);
        MDDocument child = MDDocument._new(null);
        parent.appendChild(child);

        for (MDDocument invalid : new MDDocument[] { child, parent }) {
            try {
                child.appendChild(invalid);
                fail("Expected a cycle to be rejected");
            } catch (IllegalArgumentException expected) {
                assertSame(child.getNode(), parent.getNode().getFirstChild());
                assertSame(parent.getNode(), child.getNode().getParent());
                assertNull(child.getNode().getFirstChild());
            }
        }
    }
}
