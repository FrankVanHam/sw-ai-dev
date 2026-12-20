package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.ext.gfm.alerts.Alert;

@MagikExemplar(@Name("md_alert"))
public class MDAlert extends MDNode {
    private final Alert _node;

    public MDAlert(Alert node) {
        _node = node;
    }

    @Override
    public final Alert getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDAlert initialiseExemplar() {
        return new MDAlert(new Alert("NOTE"));
    }

    @MagikMethod("new()")
    public static MDAlert _new(Object self, Object value) {
        return new MDAlert(new Alert(MagikInteropUtils.fromMagikString(value)));
    }

    @MagikMethod("get_type()")
    public final Object getType() {
        return MDConversions.toNullableString(_node.getType());
    }

    @MagikMethod("has_body()")
    public final Object hasBody() {
        return MagikInteropUtils.toMagikBoolean(_node.hasBody());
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
