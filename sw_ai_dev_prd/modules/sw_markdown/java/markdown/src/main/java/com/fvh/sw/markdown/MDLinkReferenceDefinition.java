package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import org.commonmark.node.LinkReferenceDefinition;

@MagikExemplar(@Name("md_link_reference_definition"))
public class MDLinkReferenceDefinition extends MDNode {
    private final LinkReferenceDefinition _node;

    public MDLinkReferenceDefinition(LinkReferenceDefinition node) {
        _node = node;
    }

    @Override
    public final LinkReferenceDefinition getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDLinkReferenceDefinition initialiseExemplar() {
        return new MDLinkReferenceDefinition(new LinkReferenceDefinition());
    }

    @MagikMethod("new()")
    public static MDLinkReferenceDefinition _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("get_label()")
    public final Object getLabel() {
        return MDConversions.toNullableString(_node.getLabel());
    }

    @MagikMethod("set_label()")
    public final void setLabel(Object value) {
        _node.setLabel(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_destination()")
    public final Object getDestination() {
        return MDConversions.toNullableString(_node.getDestination());
    }

    @MagikMethod("set_destination()")
    public final void setDestination(Object value) {
        _node.setDestination(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_title()")
    public final Object getTitle() {
        return MDConversions.toNullableString(_node.getTitle());
    }

    @MagikMethod("set_title()")
    public final void setTitle(Object value) {
        _node.setTitle(MDConversions.fromNullableString(value));
    }

    @Override
    @MagikMethod("get_next()")
    public final MDNode getNext() {
        return super.getNext();
    }

    @Override
    @MagikMethod("get_previous()")
    public final MDNode getPrevious() {
        return super.getPrevious();
    }

    @Override
    @MagikMethod("get_first_child()")
    public final MDNode getFirstChild() {
        return super.getFirstChild();
    }

    @Override
    @MagikMethod("get_last_child()")
    public final MDNode getLastChild() {
        return super.getLastChild();
    }

    @Override
    @MagikMethod("get_parent()")
    public final MDNode getParent() {
        return super.getParent();
    }

    @Override
    @MagikMethod("to_string()")
    public final Object toNodeString() {
        return super.toNodeString();
    }

    @Override
    @MagikMethod("append_child()")
    public final void appendChild(Object child) {
        super.appendChild(child);
    }

    @Override
    @MagikMethod("prepend_child()")
    public final void prependChild(Object child) {
        super.prependChild(child);
    }

    @Override
    @MagikMethod("unlink()")
    public final void unlink() {
        super.unlink();
    }

    @Override
    @MagikMethod("insert_after()")
    public final void insertAfter(Object sibling) {
        super.insertAfter(sibling);
    }

    @Override
    @MagikMethod("insert_before()")
    public final void insertBefore(Object sibling) {
        super.insertBefore(sibling);
    }
}
