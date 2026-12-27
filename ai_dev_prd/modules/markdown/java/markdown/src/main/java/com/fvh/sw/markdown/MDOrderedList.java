package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.node.OrderedList;

@MagikExemplar(@Name("md_ordered_list"))
public class MDOrderedList extends MDNode {
    private final OrderedList _node;

    public MDOrderedList(OrderedList node) {
        _node = node;
    }

    @Override
    public final OrderedList getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDOrderedList initialiseExemplar() {
        return new MDOrderedList(new OrderedList());
    }

    @MagikMethod("new()")
    public static MDOrderedList _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("is_tight()")
    public final Object isTight() {
        return MagikInteropUtils.toMagikBoolean(_node.isTight());
    }

    @MagikMethod("set_tight()")
    public final void setTight(Object value) {
        _node.setTight(MagikInteropUtils.fromMagikBoolean(value));
    }

    @MagikMethod("get_marker_start_number()")
    public final Object getMarkerStartNumber() {
        return MDConversions.toNullableInteger(_node.getMarkerStartNumber());
    }

    @MagikMethod("set_marker_start_number()")
    public final void setMarkerStartNumber(Object value) {
        _node.setMarkerStartNumber(MDConversions.fromNullableInteger(value));
    }

    @MagikMethod("get_marker_delimiter()")
    public final Object getMarkerDelimiter() {
        return MDConversions.toNullableString(_node.getMarkerDelimiter());
    }

    @MagikMethod("set_marker_delimiter()")
    public final void setMarkerDelimiter(Object value) {
        _node.setMarkerDelimiter(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_start_number()")
    @SuppressWarnings("deprecation")
    public final Object getStartNumber() {
        return MagikInteropUtils.toMagikInteger(_node.getStartNumber());
    }

    @MagikMethod("set_start_number()")
    @SuppressWarnings("deprecation")
    public final void setStartNumber(Object value) {
        _node.setStartNumber(MagikInteropUtils.fromMagikInteger(value));
    }

    @MagikMethod("get_delimiter()")
    @SuppressWarnings("deprecation")
    public final Object getDelimiter() {
        return MDConversions.toCharacterString(_node.getDelimiter());
    }

    @MagikMethod("set_delimiter()")
    @SuppressWarnings("deprecation")
    public final void setDelimiter(Object value) {
        _node.setDelimiter(MDConversions.fromCharacterString(value));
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
