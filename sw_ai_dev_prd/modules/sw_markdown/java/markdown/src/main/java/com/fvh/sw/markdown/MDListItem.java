package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import org.commonmark.node.ListItem;

@MagikExemplar(@Name("md_list_item"))
public class MDListItem extends MDNode {
    private final ListItem _node;

    public MDListItem(ListItem node) {
        _node = node;
    }

    @Override
    public final ListItem getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDListItem initialiseExemplar() {
        return new MDListItem(new ListItem());
    }

    @MagikMethod("new()")
    public static MDListItem _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("get_marker_indent()")
    public final Object getMarkerIndent() {
        return MDConversions.toNullableInteger(_node.getMarkerIndent());
    }

    @MagikMethod("set_marker_indent()")
    public final void setMarkerIndent(Object value) {
        _node.setMarkerIndent(MDConversions.fromNullableInteger(value));
    }

    @MagikMethod("get_content_indent()")
    public final Object getContentIndent() {
        return MDConversions.toNullableInteger(_node.getContentIndent());
    }

    @MagikMethod("set_content_indent()")
    public final void setContentIndent(Object value) {
        _node.setContentIndent(MDConversions.fromNullableInteger(value));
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
