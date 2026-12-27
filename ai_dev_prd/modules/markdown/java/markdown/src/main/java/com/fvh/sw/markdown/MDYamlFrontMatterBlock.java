package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import com.gesmallworld.magik.interop.MagikVectorUtils;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.commonmark.ext.front.matter.YamlFrontMatterBlock;
import org.commonmark.ext.front.matter.YamlFrontMatterRawContent;

@MagikExemplar(@Name("md_yaml_front_matter_block"))
public class MDYamlFrontMatterBlock extends MDNode {
    private final YamlFrontMatterBlock _node;

    public MDYamlFrontMatterBlock(YamlFrontMatterBlock node) {
        _node = node;
    }

    @Override
    public final YamlFrontMatterBlock getNode() {
        return _node;
    }

    @ExemplarInstance
    public static MDYamlFrontMatterBlock initialiseExemplar() {
        return new MDYamlFrontMatterBlock(new YamlFrontMatterBlock());
    }

    @MagikMethod("new()")
    public static MDYamlFrontMatterBlock _new(Object self) {
        return initialiseExemplar();
    }

    @MagikMethod("append_scalar()")
    public final void appendScalar(Object key, Object value) {
        appendYaml(key(key) + ": " + quote(MagikInteropUtils.fromMagikString(value)));
    }

    @MagikMethod("append_sequence()")
    public final void appendSequence(Object key, Object values) {
        appendSequenceValues(key(key), strings(values));
    }

    void appendSequenceValues(String key, String[] items) {
        StringBuilder text = new StringBuilder(validateKey(key)).append(": [");
        for (int i = 0; i < items.length; i++) {
            if (i != 0) text.append(", ");
            text.append(quote(items[i]));
        }
        appendYaml(text.append(']').toString());
    }

    @MagikMethod("append_mapping()")
    public final void appendMapping(Object key, Object keys, Object values, Object sequence) {
        appendMappingValues(key(key), strings(keys), strings(values),
                MagikInteropUtils.fromMagikBoolean(sequence));
    }

    void appendMappingValues(String key, String[] names, String[] entries, boolean isSequence) {
        if (names.length != entries.length) {
            throw new IllegalArgumentException("Mapping keys and values have different lengths");
        }
        StringBuilder text = new StringBuilder(validateKey(key)).append(": ");
        if (isSequence) text.append('[');
        text.append('{');
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < names.length; i++) {
            String name = validateKey(names[i]);
            if (!seen.add(name)) throw new IllegalArgumentException("Duplicate mapping key: " + name);
            if (i != 0) text.append(", ");
            text.append(name).append(": ").append(quote(entries[i]));
        }
        text.append('}');
        if (isSequence) text.append(']');
        appendYaml(text.toString());
    }

    @MagikMethod("utc_now()")
    public final Object utcNow() {
        return MagikInteropUtils.toMagikString(Instant.now().toString());
    }

    private void appendYaml(String line) {
        _node.appendChild(new YamlFrontMatterRawContent(line));
    }

    private static String key(Object value) {
        return validateKey(MagikInteropUtils.fromMagikString(value));
    }

    private static String validateKey(String name) {
        if (!name.matches("[A-Za-z_][A-Za-z0-9_-]*")) {
            throw new IllegalArgumentException("Invalid YAML key");
        }
        return name;
    }

    private static String[] strings(Object value) {
        Object[] items = MagikVectorUtils.getObjectArray(value);
        String[] result = new String[items.length];
        for (int i = 0; i < items.length; i++) {
            result[i] = MagikInteropUtils.fromMagikString(items[i]);
        }
        return result;
    }

    private static String quote(String value) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\\') {
                result.append('\\').append(c);
            } else if (c < 0x20 || (c >= 0x7f && c <= 0x9f) || c == 0x2028 || c == 0x2029) {
                result.append(String.format("\\u%04x", (int) c));
            } else {
                result.append(c);
            }
        }
        return result.append('"').toString();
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
