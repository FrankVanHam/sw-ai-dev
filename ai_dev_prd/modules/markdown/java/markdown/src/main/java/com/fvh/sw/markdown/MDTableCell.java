package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.ext.gfm.tables.TableCell;

@MagikExemplar(@Name("md_table_cell"))
public class MDTableCell extends MDNode {
    private final TableCell _node;

    public MDTableCell(TableCell node) {
        _node = node;
    }

    @Override
    public final TableCell getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDTableCell initialiseExemplar() {
        return new MDTableCell(new TableCell());
    }

    @MagikMethod("new()")
    public static MDTableCell _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("is_header()")
    public final Object isHeader() {
        return MagikInteropUtils.toMagikBoolean(_node.isHeader());
    }

    @MagikMethod("set_header()")
    public final void setHeader(Object value) {
        _node.setHeader(MagikInteropUtils.fromMagikBoolean(value));
    }

    @MagikMethod("get_width()")
    public final Object getWidth() {
        return MagikInteropUtils.toMagikInteger(_node.getWidth());
    }

    @MagikMethod("set_width()")
    public final void setWidth(Object value) {
        _node.setWidth(MagikInteropUtils.fromMagikInteger(value));
    }

    @MagikMethod("get_alignment()")
    public final Object getAlignment() {
        TableCell.Alignment alignment = _node.getAlignment();
        if (alignment == null) {
            return null;
        }
        switch (alignment) {
            case LEFT:
                return MagikInteropUtils.toMagikSymbol("left");
            case CENTER:
                return MagikInteropUtils.toMagikSymbol("center");
            case RIGHT:
                return MagikInteropUtils.toMagikSymbol("right");
            default:
                throw new IllegalStateException("Unsupported table alignment: " + alignment);
        }
    }

    @MagikMethod("set_alignment()")
    public final void setAlignment(Object value) {
        TableCell.Alignment alignment;
        if (value == null) {
            alignment = null;
        } else if (MagikInteropUtils.toMagikSymbol("left").equals(value)) {
            alignment = TableCell.Alignment.LEFT;
        } else if (MagikInteropUtils.toMagikSymbol("center").equals(value)) {
            alignment = TableCell.Alignment.CENTER;
        } else if (MagikInteropUtils.toMagikSymbol("right").equals(value)) {
            alignment = TableCell.Alignment.RIGHT;
        } else {
            throw new IllegalArgumentException("Expected :left, :center, :right, or _unset");
        }
        _node.setAlignment(alignment);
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
