package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.node.FencedCodeBlock;

@MagikExemplar(@Name("md_fenced_code_block"))
public class MDFencedCodeBlock extends MDNode {
    private final FencedCodeBlock _node;

    public MDFencedCodeBlock(FencedCodeBlock node) {
        _node = node;
    }

    @Override
    public final FencedCodeBlock getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDFencedCodeBlock initialiseExemplar() {
        return new MDFencedCodeBlock(new FencedCodeBlock());
    }

    @MagikMethod("new()")
    public static MDFencedCodeBlock _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("get_fence_character()")
    public final Object getFenceCharacter() {
        return MDConversions.toNullableString(_node.getFenceCharacter());
    }

    @MagikMethod("set_fence_character()")
    public final void setFenceCharacter(Object value) {
        _node.setFenceCharacter(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_opening_fence_length()")
    public final Object getOpeningFenceLength() {
        return MDConversions.toNullableInteger(_node.getOpeningFenceLength());
    }

    @MagikMethod("set_opening_fence_length()")
    public final void setOpeningFenceLength(Object value) {
        _node.setOpeningFenceLength(MDConversions.fromNullableInteger(value));
    }

    @MagikMethod("get_closing_fence_length()")
    public final Object getClosingFenceLength() {
        return MDConversions.toNullableInteger(_node.getClosingFenceLength());
    }

    @MagikMethod("set_closing_fence_length()")
    public final void setClosingFenceLength(Object value) {
        _node.setClosingFenceLength(MDConversions.fromNullableInteger(value));
    }

    @MagikMethod("get_fence_indent()")
    public final Object getFenceIndent() {
        return MagikInteropUtils.toMagikInteger(_node.getFenceIndent());
    }

    @MagikMethod("set_fence_indent()")
    public final void setFenceIndent(Object value) {
        _node.setFenceIndent(MagikInteropUtils.fromMagikInteger(value));
    }

    @MagikMethod("get_info()")
    public final Object getInfo() {
        return MDConversions.toNullableString(_node.getInfo());
    }

    @MagikMethod("set_info()")
    public final void setInfo(Object value) {
        _node.setInfo(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_literal()")
    public final Object getLiteral() {
        return MDConversions.toNullableString(_node.getLiteral());
    }

    @MagikMethod("set_literal()")
    public final void setLiteral(Object value) {
        _node.setLiteral(MDConversions.fromNullableString(value));
    }

    @MagikMethod("get_fence_char()")
    @SuppressWarnings("deprecation")
    public final Object getFenceChar() {
        return MDConversions.toCharacterString(_node.getFenceChar());
    }

    @MagikMethod("set_fence_char()")
    @SuppressWarnings("deprecation")
    public final void setFenceChar(Object value) {
        _node.setFenceChar(MDConversions.fromCharacterString(value));
    }

    @MagikMethod("get_fence_length()")
    @SuppressWarnings("deprecation")
    public final Object getFenceLength() {
        return MagikInteropUtils.toMagikInteger(_node.getFenceLength());
    }

    @MagikMethod("set_fence_length()")
    @SuppressWarnings("deprecation")
    public final void setFenceLength(Object value) {
        _node.setFenceLength(MagikInteropUtils.fromMagikInteger(value));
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
