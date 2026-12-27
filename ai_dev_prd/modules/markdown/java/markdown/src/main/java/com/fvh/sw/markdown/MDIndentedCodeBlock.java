package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import org.commonmark.node.IndentedCodeBlock;

@MagikExemplar(@Name("md_indented_code_block"))
public class MDIndentedCodeBlock extends MDNode {
    private final IndentedCodeBlock _node;

    public MDIndentedCodeBlock(IndentedCodeBlock node) {
        _node = node;
    }

    @Override
    public final IndentedCodeBlock getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDIndentedCodeBlock initialiseExemplar() {
        return new MDIndentedCodeBlock(new IndentedCodeBlock());
    }

    @MagikMethod("new()")
    public static MDIndentedCodeBlock _new(Object self) {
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
