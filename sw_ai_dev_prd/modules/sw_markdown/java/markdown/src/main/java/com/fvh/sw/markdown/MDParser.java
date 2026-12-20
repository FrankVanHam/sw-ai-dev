package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.util.List;
import org.commonmark.ext.front.matter.YamlFrontMatterExtension;
import org.commonmark.ext.github.GitHubExtensions;
import org.commonmark.node.Document;
import org.commonmark.parser.Parser;

@MagikExemplar(@Name("md_parser"))
public class MDParser {
    private final Parser _parser;

    public MDParser() {
        _parser = Parser.builder()
                .extensions(GitHubExtensions.create())
                .extensions(List.of(YamlFrontMatterExtension.create()))
                .build();
    }

    @ExemplarInstance
    public static MDParser initialiseExemplar() {
        return new MDParser();
    }

    @MagikMethod("new()")
    public static MDParser _new(Object self) {
        return new MDParser();
    }

    @MagikMethod("parse()")
    public final MDDocument parse(Object markdown) {
        String text = MagikInteropUtils.fromMagikString(markdown);
        return new MDDocument((Document) _parser.parse(text));
    }
}
