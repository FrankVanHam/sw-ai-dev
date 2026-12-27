package com.fvh.sw.markdown;

import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.ext.footnotes.FootnoteDefinition;
import org.commonmark.ext.footnotes.FootnoteReference;
import org.commonmark.ext.footnotes.InlineFootnote;
import org.commonmark.ext.front.matter.YamlFrontMatterBlock;
import org.commonmark.ext.front.matter.YamlFrontMatterNode;
import org.commonmark.ext.gfm.alerts.Alert;
import org.commonmark.ext.gfm.alerts.AlertTitle;
import org.commonmark.ext.gfm.strikethrough.Strikethrough;
import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.ext.gfm.tables.TableBody;
import org.commonmark.ext.gfm.tables.TableCell;
import org.commonmark.ext.gfm.tables.TableHead;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.ext.task.list.items.TaskListItemMarker;
import org.commonmark.node.*;

public class MDNode {
    public Node getNode() {
        throw new UnsupportedOperationException("getNode() must be implemented by subclasses");
    }

    public MDNode getNext() {
        return wrap(getNode().getNext());
    }

    public MDNode getPrevious() {
        return wrap(getNode().getPrevious());
    }

    public MDNode getFirstChild() {
        return wrap(getNode().getFirstChild());
    }

    public MDNode getLastChild() {
        return wrap(getNode().getLastChild());
    }

    public MDNode getParent() {
        return wrap(getNode().getParent());
    }

    public Object toNodeString() {
        return MagikInteropUtils.toMagikString(getNode().toString());
    }

    public void appendChild(Object child) {
        Node node = requireNode(child);
        Node parent = getNode();
        checkForCycle(parent, node);
        parent.appendChild(node);
    }

    public void prependChild(Object child) {
        Node node = requireNode(child);
        Node parent = getNode();
        checkForCycle(parent, node);
        parent.prependChild(node);
    }

    public void unlink() {
        getNode().unlink();
    }

    public void insertAfter(Object sibling) {
        Node node = checkedSibling(sibling);
        getNode().insertAfter(node);
    }

    public void insertBefore(Object sibling) {
        Node node = checkedSibling(sibling);
        getNode().insertBefore(node);
    }

    private Node checkedSibling(Object sibling) {
        Node node = requireNode(sibling);
        Node receiver = getNode();
        if (receiver.getParent() == null) {
            throw new IllegalStateException("Cannot insert a sibling beside a node without a parent");
        }
        if (node == receiver) {
            throw new IllegalArgumentException("Cannot insert a node beside itself");
        }
        checkForCycle(receiver.getParent(), node);
        return node;
    }

    private static Node requireNode(Object value) {
        if (!(value instanceof MDNode)) {
            throw new IllegalArgumentException("Expected a Markdown node");
        }
        return ((MDNode) value).getNode();
    }

    private static void checkForCycle(Node parent, Node node) {
        for (Node ancestor = parent; ancestor != null; ancestor = ancestor.getParent()) {
            if (ancestor == node) {
                throw new IllegalArgumentException("Cannot append a node to itself or its descendant");
            }
        }
    }

    private static MDNode wrap(Node node) {
        if (node == null) {
            return null;
        }
        if (node instanceof Document) {
            return new MDDocument((Document) node);
        }
        if (node instanceof Heading) {
            return new MDHeading((Heading) node);
        }
        if (node instanceof Text) {
            return new MDText((Text) node);
        }
        if (node instanceof BlockQuote) return new MDBlockQuote((BlockQuote) node);
        if (node instanceof BulletList) return new MDBulletList((BulletList) node);
        if (node instanceof Code) return new MDCode((Code) node);
        if (node instanceof Emphasis) return new MDEmphasis((Emphasis) node);
        if (node instanceof FencedCodeBlock) return new MDFencedCodeBlock((FencedCodeBlock) node);
        if (node instanceof HardLineBreak) return new MDHardLineBreak((HardLineBreak) node);
        if (node instanceof HtmlBlock) return new MDHtmlBlock((HtmlBlock) node);
        if (node instanceof HtmlInline) return new MDHtmlInline((HtmlInline) node);
        if (node instanceof Image) return new MDImage((Image) node);
        if (node instanceof IndentedCodeBlock) return new MDIndentedCodeBlock((IndentedCodeBlock) node);
        if (node instanceof Link) return new MDLink((Link) node);
        if (node instanceof LinkReferenceDefinition) return new MDLinkReferenceDefinition((LinkReferenceDefinition) node);
        if (node instanceof ListItem) return new MDListItem((ListItem) node);
        if (node instanceof OrderedList) return new MDOrderedList((OrderedList) node);
        if (node instanceof Paragraph) return new MDParagraph((Paragraph) node);
        if (node instanceof SoftLineBreak) return new MDSoftLineBreak((SoftLineBreak) node);
        if (node instanceof StrongEmphasis) return new MDStrongEmphasis((StrongEmphasis) node);
        if (node instanceof ThematicBreak) return new MDThematicBreak((ThematicBreak) node);
        if (node instanceof TableBlock) return new MDTableBlock((TableBlock) node);
        if (node instanceof TableBody) return new MDTableBody((TableBody) node);
        if (node instanceof TableCell) return new MDTableCell((TableCell) node);
        if (node instanceof TableHead) return new MDTableHead((TableHead) node);
        if (node instanceof TableRow) return new MDTableRow((TableRow) node);
        if (node instanceof Strikethrough) return new MDStrikethrough((Strikethrough) node);
        if (node instanceof TaskListItemMarker) return new MDTaskListItemMarker((TaskListItemMarker) node);
        if (node instanceof Alert) return new MDAlert((Alert) node);
        if (node instanceof AlertTitle) return new MDAlertTitle((AlertTitle) node);
        if (node instanceof FootnoteDefinition) return new MDFootnoteDefinition((FootnoteDefinition) node);
        if (node instanceof FootnoteReference) return new MDFootnoteReference((FootnoteReference) node);
        if (node instanceof InlineFootnote) return new MDInlineFootnote((InlineFootnote) node);
        if (node instanceof YamlFrontMatterBlock) return new MDYamlFrontMatterBlock((YamlFrontMatterBlock) node);
        if (node instanceof YamlFrontMatterNode) return new MDYamlFrontMatterNode((YamlFrontMatterNode) node);
        return new MDGenericNode(node);
    }
}
