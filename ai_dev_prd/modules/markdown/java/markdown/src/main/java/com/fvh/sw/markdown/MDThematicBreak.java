package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import org.commonmark.node.ThematicBreak;

@MagikExemplar(@Name("md_thematic_break"))
public class MDThematicBreak extends MDNode {
    private final ThematicBreak _node;

    public MDThematicBreak(ThematicBreak node) {
        _node = node;
    }

    @Override
    public final ThematicBreak getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDThematicBreak initialiseExemplar() {
        return new MDThematicBreak(new ThematicBreak());
    }

    @MagikMethod("new()")
    public static MDThematicBreak _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("get_literal()")
    public final Object getLiteral() {
        return MDConversions.toNullableString(_node.getLiteral());
    }

    @MagikMethod("set_literal()")
    public final void setLiteral(Object value) {
        _node.setLiteral(MDConversions.fromNullableString(value));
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
