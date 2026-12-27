package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.ext.gfm.strikethrough.Strikethrough;

@MagikExemplar(@Name("md_strikethrough"))
public class MDStrikethrough extends MDNode {
    private final Strikethrough _node;

    public MDStrikethrough(Strikethrough node) {
        _node = node;
    }

    @Override
    public final Strikethrough getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDStrikethrough initialiseExemplar() {
        return new MDStrikethrough(new Strikethrough("~~"));
    }

    @MagikMethod("new()")
    public static MDStrikethrough _new(Object self, Object value) {
        return new MDStrikethrough(new Strikethrough(MagikInteropUtils.fromMagikString(value)));
    }

    @MagikMethod("get_opening_delimiter()")
    public final Object getOpeningDelimiter() {
        return MDConversions.toNullableString(_node.getOpeningDelimiter());
    }

    @MagikMethod("get_closing_delimiter()")
    public final Object getClosingDelimiter() {
        return MDConversions.toNullableString(_node.getClosingDelimiter());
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
