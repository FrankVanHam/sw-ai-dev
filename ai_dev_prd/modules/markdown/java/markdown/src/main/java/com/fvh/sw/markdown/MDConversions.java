package com.fvh.sw.markdown;

import com.gesmallworld.magik.interop.MagikInteropUtils;

final class MDConversions {
    private MDConversions() {
    }

    static String fromNullableString(Object value) {
        return value == null ? null : MagikInteropUtils.fromMagikString(value);
    }

    static Object toNullableString(String value) {
        return value == null ? null : MagikInteropUtils.toMagikString(value);
    }

    static Integer fromNullableInteger(Object value) {
        return value == null ? null : MagikInteropUtils.fromMagikInteger(value);
    }

    static Object toNullableInteger(Integer value) {
        return value == null ? null : MagikInteropUtils.toMagikInteger(value);
    }

    static char fromCharacterString(Object value) {
        String text = MagikInteropUtils.fromMagikString(value);
        if (text.length() != 1) {
            throw new IllegalArgumentException("Expected a single UTF-16 character");
        }
        return text.charAt(0);
    }

    static Object toCharacterString(char value) {
        return MagikInteropUtils.toMagikString(String.valueOf(value));
    }
}
