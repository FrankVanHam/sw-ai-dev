package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;

import org.commonmark.node.Text;

@MagikExemplar(@Name("md_text"))
public class MDText extends MDNode
{
    private final Text _text;
	
	public MDText(Text text) {
		_text = text;
	}

	@Override
	public final Text getNode() {
		return _text;
	}

    @ExemplarInstance
	public static MDText initialiseExemplar() {
		return new MDText(new Text(""));
	}

	@MagikMethod("new()")
	public static MDText _new(Object self, Object oText) {
		String text = MagikInteropUtils.fromMagikString(oText);
		return new MDText(new Text(text));
	}

	@MagikMethod("get_literal()")
	public final Object getLiteral() {
		return MagikInteropUtils.toMagikString(_text.getLiteral());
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
