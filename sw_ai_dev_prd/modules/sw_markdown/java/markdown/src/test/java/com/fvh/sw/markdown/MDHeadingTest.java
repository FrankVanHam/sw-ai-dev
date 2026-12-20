package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.commonmark.node.Heading;
import org.junit.Test;

public class MDHeadingTest {
    @Test
    public void setLevelUpdatesWrappedHeading() {
        Heading heading = new Heading();
        MDHeading mdHeading = new MDHeading(heading);

        mdHeading.setLevel(1);
        assertEquals(1, heading.getLevel());
        mdHeading.setLevel(6);
        assertEquals(6, heading.getLevel());
    }

    @Test
    public void setLevelRejectsInvalidMagikValuesWithoutChangingHeading() {
        Heading heading = new Heading();
        heading.setLevel(2);
        MDHeading mdHeading = new MDHeading(heading);

        for (Object value : new Object[] { null, "3" }) {
            try {
                mdHeading.setLevel(value);
                fail("Expected an invalid Magik integer to be rejected");
            } catch (IllegalArgumentException expected) {
                assertEquals(2, heading.getLevel());
            }
        }
    }
}
