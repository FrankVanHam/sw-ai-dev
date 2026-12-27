package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import com.gesmallworld.magik.interop.MagikVectorUtils;
import java.util.ArrayList;
import java.util.List;
import org.commonmark.ext.front.matter.YamlFrontMatterNode;

@MagikExemplar(@Name("md_yaml_front_matter_node"))
public class MDYamlFrontMatterNode extends MDNode {
    private final YamlFrontMatterNode _node;

    public MDYamlFrontMatterNode(YamlFrontMatterNode node) {
        _node = node;
    }

    @Override
    public final YamlFrontMatterNode getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDYamlFrontMatterNode initialiseExemplar() {
        return new MDYamlFrontMatterNode(new YamlFrontMatterNode("", new ArrayList<>()));
    }

    @MagikMethod("new()")
    public static MDYamlFrontMatterNode _new(Object self, Object key, Object values) {
        return new MDYamlFrontMatterNode(new YamlFrontMatterNode(
                MagikInteropUtils.fromMagikString(key), fromValues(values)));
    }

    @MagikMethod("get_key()")
    public final Object getKey() {
        return MagikInteropUtils.toMagikString(_node.getKey());
    }

    @MagikMethod("set_key()")
    public final void setKey(Object key) {
        _node.setKey(MagikInteropUtils.fromMagikString(key));
    }

    @MagikMethod("get_values()")
    public final Object getValues() {
        return MagikVectorUtils.createMagikVector(_node.getValues().toArray(new String[0]));
    }

    @MagikMethod("set_values()")
    public final void setValues(Object values) {
        _node.setValues(fromValues(values));
    }

    private static List<String> fromValues(Object values) {
        Object[] entries = MagikVectorUtils.getObjectArray(values);
        List<String> result = new ArrayList<>(entries.length);
        for (Object entry : entries) {
            result.add(MagikInteropUtils.fromMagikString(entry));
        }
        return result;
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
