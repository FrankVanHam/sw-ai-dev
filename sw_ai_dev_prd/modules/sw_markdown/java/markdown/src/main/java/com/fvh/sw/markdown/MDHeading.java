package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.node.Heading;

@MagikExemplar(@Name("md_heading"))
public class MDHeading extends MDNode
{
    private final Heading _heading;

    public MDHeading(Heading heading) {
        _heading = heading;
    }

    @Override
    public final Heading getNode() {
        return _heading;
    }

    @ExemplarInstance
    public static MDHeading initialiseExemplar() {
        return new MDHeading(new Heading());
    }

    @MagikMethod("new()")
    public static MDHeading _new(Object self) {
        var heading = new Heading();
        return new MDHeading(heading);
    }

    @MagikMethod("set_level()")
    public final void setLevel(Object oLevel) {
        _heading.setLevel(MagikInteropUtils.fromMagikInteger(oLevel));
    }

    @MagikMethod("get_level()")
    public final Object getLevel() {
        return MagikInteropUtils.toMagikInteger(_heading.getLevel());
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
