package com.fvh.sw.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import org.commonmark.node.*;
import org.junit.Test;

public class MDConcreteNodeTest {
    private static final List<MDNode> WRAPPERS = List.of(
            MDBlockQuote._new(null), MDBulletList._new(null), MDCode._new(null),
            MDEmphasis._new(null), MDFencedCodeBlock._new(null), MDHardLineBreak._new(null),
            MDHtmlBlock._new(null), MDHtmlInline._new(null), MDImage._new(null),
            MDIndentedCodeBlock._new(null), MDLink._new(null), MDLinkReferenceDefinition._new(null),
            MDListItem._new(null), MDOrderedList._new(null), MDParagraph._new(null),
            MDSoftLineBreak._new(null), MDStrongEmphasis._new(null), MDThematicBreak._new(null));

    @Test
    public void wrappersCoverEveryConcreteNodeInTheDependency() throws Exception {
        Set<Class<?>> wrappedTypes = new HashSet<>();
        wrappedTypes.add(Document.class);
        wrappedTypes.add(Heading.class);
        wrappedTypes.add(Text.class);
        for (MDNode wrapper : WRAPPERS) {
            assertTrue("Duplicate wrapper: " + wrapper.getClass(),
                    wrappedTypes.add(wrapper.getNode().getClass()));
        }

        Set<Class<?>> nodeTypes = new HashSet<>();
        Path dependency = Path.of(Node.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (JarFile jar = new JarFile(dependency.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (!name.startsWith("org/commonmark/node/") || !name.endsWith(".class")
                        || name.indexOf('$') >= 0 || name.endsWith("package-info.class")) {
                    continue;
                }
                Class<?> type = Class.forName(name.substring(0, name.length() - 6).replace('/', '.'));
                if (Node.class.isAssignableFrom(type) && !Modifier.isAbstract(type.getModifiers())) {
                    nodeTypes.add(type);
                }
            }
        }
        assertEquals(nodeTypes, wrappedTypes);
    }

    @Test
    public void allConcreteNodeMethodsAreDeclaredAndAnnotated() throws Exception {
        for (MDNode wrapper : WRAPPERS) {
            for (Method method : wrapper.getNode().getClass().getMethods()) {
                if (method.getDeclaringClass() == Object.class
                        || method.getDeclaringClass() == Node.class
                        || method.getDeclaringClass() == Block.class
                        || method.getName().equals("accept")
                        || method.getName().equals("appendChild")) {
                    continue;
                }
                Class<?>[] params = method.getParameterCount() == 0 ? new Class<?>[0]
                        : new Class<?>[] { Object.class };
                Method exposed = wrapper.getClass().getDeclaredMethod(method.getName(), params);
                MagikMethod annotation = exposed.getAnnotation(MagikMethod.class);
                assertTrue(exposed.toString(), Modifier.isFinal(exposed.getModifiers()));
                assertNotNull(exposed.toString(), annotation);
                assertEquals(selector(method.getName()), annotation.value());
            }
        }
    }

    @Test
    public void navigationPreservesAllKnownNodeTypesAndFallback() {
        MDDocument document = MDDocument._new(null);
        for (MDNode wrapper : WRAPPERS) {
            document.appendChild(wrapper);
        }
        MDNode result = document.getFirstChild();
        for (MDNode original : WRAPPERS) {
            assertEquals(original.getClass(), result.getClass());
            assertSame(original.getNode(), result.getNode());
            assertEquals(original.getNode().toString(),
                    MagikInteropUtils.fromMagikString(result.toNodeString()));
            result = result.getNext();
        }
        assertNull(result);

        Node extension = new CustomNode() {};
        document.getNode().appendChild(extension);
        assertTrue(document.getLastChild() instanceof MDGenericNode);
        assertSame(extension, document.getLastChild().getNode());
    }

    @Test
    public void literalDestinationAndMarkerMethodsPreserveStringsAndNulls() throws Exception {
        for (MDNode wrapper : List.of(MDCode._new(null), MDHtmlBlock._new(null),
                MDHtmlInline._new(null), MDIndentedCodeBlock._new(null),
                MDThematicBreak._new(null), MDFencedCodeBlock._new(null))) {
            checkNullableProperty(wrapper, "Literal", "Caf\u00e9");
        }
        for (MDNode wrapper : List.of(MDLink._new(null), MDImage._new(null),
                MDLinkReferenceDefinition._new(null))) {
            checkNullableProperty(wrapper, "Destination", "target.md");
            checkNullableProperty(wrapper, "Title", "A title");
        }
        checkNullableProperty(MDLinkReferenceDefinition._new(null), "Label", "label");
        checkNullableProperty(MDBulletList._new(null), "Marker", "-");
        checkNullableProperty(MDOrderedList._new(null), "MarkerDelimiter", ")");
        checkNullableProperty(MDFencedCodeBlock._new(null), "FenceCharacter", "~");
        checkNullableProperty(MDFencedCodeBlock._new(null), "Info", "java");
    }

    @Test
    public void emphasisDelimitersAndListPropertiesDelegate() throws Exception {
        for (MDNode wrapper : List.of(MDEmphasis._new(null), MDStrongEmphasis._new(null))) {
            invokeSetter(wrapper, "setDelimiter", MagikInteropUtils.toMagikString("_"));
            assertEquals("_", MagikInteropUtils.fromMagikString(invokeGetter(wrapper, "getOpeningDelimiter")));
            assertEquals("_", MagikInteropUtils.fromMagikString(invokeGetter(wrapper, "getClosingDelimiter")));
            invokeSetter(wrapper, "setDelimiter", null);
            assertNull(invokeGetter(wrapper, "getOpeningDelimiter"));
            assertNull(invokeGetter(wrapper, "getClosingDelimiter"));
        }
        for (MDNode wrapper : List.of(MDBulletList._new(null), MDOrderedList._new(null))) {
            invokeSetter(wrapper, "setTight", MagikInteropUtils.toMagikBoolean(true));
            assertTrue(MagikInteropUtils.fromMagikBoolean(invokeGetter(wrapper, "isTight")));
            invokeSetter(wrapper, "setTight", MagikInteropUtils.toMagikBoolean(false));
            assertEquals(false, MagikInteropUtils.fromMagikBoolean(invokeGetter(wrapper, "isTight")));
        }
    }

    @Test
    public void numericPropertiesPreserveNullableAndPrimitiveValues() throws Exception {
        MDListItem item = MDListItem._new(null);
        checkNullableProperty(item, "MarkerIndent", 2);
        checkNullableProperty(item, "ContentIndent", 4);
        MDOrderedList ordered = MDOrderedList._new(null);
        checkNullableProperty(ordered, "MarkerStartNumber", 7);
        ordered.setStartNumber(9);
        assertEquals(9, MagikInteropUtils.fromMagikInteger(ordered.getStartNumber()));
        MDFencedCodeBlock fenced = MDFencedCodeBlock._new(null);
        checkNullableProperty(fenced, "OpeningFenceLength", 3);
        checkNullableProperty(fenced, "ClosingFenceLength", 4);
        fenced.setFenceIndent(2);
        assertEquals(2, MagikInteropUtils.fromMagikInteger(fenced.getFenceIndent()));
        fenced.setFenceLength(5);
        assertEquals(5, MagikInteropUtils.fromMagikInteger(fenced.getFenceLength()));
        try {
            fenced.setOpeningFenceLength(2);
            fail("Expected CommonMark fence validation");
        } catch (IllegalArgumentException expected) {
            assertEquals(5, MagikInteropUtils.fromMagikInteger(fenced.getOpeningFenceLength()));
        }
    }

    @Test
    public void deprecatedCharacterMethodsUseSingleCharacterStrings() {
        MDBulletList bullet = MDBulletList._new(null);
        bullet.setBulletMarker(MagikInteropUtils.toMagikString("-"));
        assertEquals("-", MagikInteropUtils.fromMagikString(bullet.getBulletMarker()));
        MDOrderedList ordered = MDOrderedList._new(null);
        ordered.setDelimiter(MagikInteropUtils.toMagikString(")"));
        assertEquals(")", MagikInteropUtils.fromMagikString(ordered.getDelimiter()));
        MDFencedCodeBlock fenced = MDFencedCodeBlock._new(null);
        fenced.setFenceChar(MagikInteropUtils.toMagikString("~"));
        assertEquals("~", MagikInteropUtils.fromMagikString(fenced.getFenceChar()));
        for (String invalid : List.of("", "ab", "\ud83d\ude00")) {
            try {
                bullet.setBulletMarker(MagikInteropUtils.toMagikString(invalid));
                fail("Expected invalid character string to be rejected");
            } catch (IllegalArgumentException expected) {
                assertEquals("-", MagikInteropUtils.fromMagikString(bullet.getBulletMarker()));
            }
        }
    }

    @Test
    public void invalidMagikArgumentsDoNotChangeNodeProperties() {
        MDLink link = MDLink._new(null);
        link.setTitle(MagikInteropUtils.toMagikString("title"));
        try {
            link.setTitle(42);
            fail("Expected an invalid string to be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("title", MagikInteropUtils.fromMagikString(link.getTitle()));
        }
        MDListItem item = MDListItem._new(null);
        item.setMarkerIndent(2);
        try {
            item.setMarkerIndent(MagikInteropUtils.toMagikString("2"));
            fail("Expected an invalid integer to be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals(2, MagikInteropUtils.fromMagikInteger(item.getMarkerIndent()));
        }
        MDBulletList bullet = MDBulletList._new(null);
        bullet.setTight(MagikInteropUtils.toMagikBoolean(true));
        try {
            bullet.setTight(null);
            fail("Expected an invalid boolean to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(MagikInteropUtils.fromMagikBoolean(bullet.isTight()));
        }
    }

    private static void checkNullableProperty(MDNode wrapper, String property, Object value)
            throws Exception {
        Object magikValue = value instanceof String
                ? MagikInteropUtils.toMagikString((String) value) : value;
        invokeSetter(wrapper, "set" + property, magikValue);
        Object actual = invokeGetter(wrapper, "get" + property);
        if (value instanceof String) {
            assertEquals(value, MagikInteropUtils.fromMagikString(actual));
        } else {
            assertEquals(value, MagikInteropUtils.fromMagikInteger(actual));
        }
        invokeSetter(wrapper, "set" + property, null);
        assertNull(invokeGetter(wrapper, "get" + property));
    }

    private static Object invokeGetter(MDNode node, String name) throws Exception {
        return node.getClass().getDeclaredMethod(name).invoke(node);
    }

    private static void invokeSetter(MDNode node, String name, Object value) throws Exception {
        try {
            node.getClass().getDeclaredMethod(name, Object.class).invoke(node, value);
        } catch (InvocationTargetException e) {
            throw new AssertionError("Setter failed: " + name, e.getCause());
        }
    }

    private static String selector(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase() + "()";
    }
}
