package com.fvh.sw.markdown;

import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.util.List;
import org.commonmark.ext.front.matter.YamlFrontMatterExtension;
import org.commonmark.ext.github.GitHubExtensions;
import org.commonmark.renderer.markdown.MarkdownRenderer;

@MagikExemplar(@Name("md_markdown_renderer"))
public class MDMarkdownRenderer {
    private final MarkdownRenderer _renderer;

    public MDMarkdownRenderer() {
        _renderer = MarkdownRenderer.builder()
                .extensions(GitHubExtensions.create())
                .extensions(List.of(YamlFrontMatterExtension.create()))
                .build();
    }

    @ExemplarInstance
    public static MDMarkdownRenderer initialiseExemplar() {
        return new MDMarkdownRenderer();
    }

    @MagikMethod("new()")
    public static MDMarkdownRenderer _new(Object self) {
        return new MDMarkdownRenderer();
    }

    @MagikMethod("render()")
    public final Object render(Object document) {
        if (!(document instanceof MDDocument)) {
            throw new IllegalArgumentException("Expected a Markdown document");
        }
        String markdown = _renderer.render(((MDDocument) document).getNode());
        return MagikInteropUtils.toMagikString(markdown);
    }
}
