package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.node.BulletList;

@MagikExemplar(@Name("md_bullet_list"))
public class MDBulletList extends MDNode {
    private final BulletList _node;

    public MDBulletList(BulletList node) {
        _node = node;
    }

    @Override
    public final BulletList getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDBulletList initialiseExemplar() {
        return new MDBulletList(new BulletList());
    }

    @MagikMethod("new()")
    public static MDBulletList _new(Object self) {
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

    @MagikMethod("get_marker()")
    public final Object getMarker() {
        return MDConversions.toNullableString(_node.getMarker());
    }

    @MagikMethod("set_marker()")
    public final void setMarker(Object value) {
        _node.setMarker(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_bullet_marker()")
    @SuppressWarnings("deprecation")
    public final Object getBulletMarker() {
        return MDConversions.toCharacterString(_node.getBulletMarker());
    }

    @MagikMethod("set_bullet_marker()")
    @SuppressWarnings("deprecation")
    public final void setBulletMarker(Object value) {
        _node.setBulletMarker(MDConversions.fromCharacterString(value));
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
