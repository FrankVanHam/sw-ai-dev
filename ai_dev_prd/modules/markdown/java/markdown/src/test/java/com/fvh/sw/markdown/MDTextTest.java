package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;

import com.gesmallworld.magik.interop.MagikInteropUtils;
import org.commonmark.node.Text;
import org.junit.Test;

public class MDTextTest {
    @Test
    public void getLiteralReturnsCurrentTextAsMagikString() {
        Text text = new Text("");
        MDText wrapper = new MDText(text);

        assertEquals("", MagikInteropUtils.fromMagikString(wrapper.getLiteral()));

        text.setLiteral("Caf\u00e9\nMarkdown *text*");

        assertEquals("Caf\u00e9\nMarkdown *text*",
                MagikInteropUtils.fromMagikString(wrapper.getLiteral()));
    }
}
