package com.craftbound;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

// Tests run as a server, where Mixin skips client mixins, and the configs for JEI and Create stay
// silent in the game too when a target is gone. So the compiled classes are compared instead.
class MixinTargetsTest
{
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
    private static final String INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";

    // What only another release of JEI draws, as Mixin.handler.
    //? if >=26.1 {
    /*private static final Set<String> NOT_IN_THIS_JEI = Set.of("JeiOverlayMixin.craftbound$hideContainerOverlays");
    *///?} else {
    private static final Set<String> NOT_IN_THIS_JEI = Set.of(
            "CandidatesBadgeMixin.craftbound$hide", "JeiOverlayMixin.craftbound$hideBackgrounds");
    //?}

    @Test
    void everyMixinFitsItsTarget() throws IOException
    {
        List<String> problems = new ArrayList<>();
        int mixins = 0;
        try (URLClassLoader targets = new URLClassLoader(targetJars(), getClass().getClassLoader()))
        {
            for (ClassNode node : compiledClasses())
            {
                AnnotationNode mixin = find(node.invisibleAnnotations, MIXIN);
                if (mixin == null)
                    continue;
                mixins++;
                for (Object target : Stream.concat(list(mixin, "value"), list(mixin, "targets")).toList())
                {
                    String name = target instanceof Type type ? type.getClassName() : (String) target;
                    problemsIn(node, name, targets).forEach(problem -> problems.add(simpleName(node) + problem));
                }
            }
        }

        assertTrue(mixins > 0, "no compiled mixins to check");
        if (!problems.isEmpty())
            fail("mixins that do not fit their target:\n" + String.join("\n", problems));
    }

    private static List<String> problemsIn(ClassNode mixin, String targetName, ClassLoader targets) throws IOException
    {
        ClassNode target;
        try (InputStream in = targets.getResourceAsStream(targetName.replace('.', '/') + ".class"))
        {
            if (in == null)
                return List.of(": no class " + targetName);
            target = parse(in.readAllBytes());
        }

        List<String> problems = new ArrayList<>();
        mixin.fields.stream()
                .filter(field -> find(field.visibleAnnotations, SHADOW) != null && !hasField(target, field.name))
                .forEach(field -> problems.add("." + field.name + ": " + targetName + " has no field " + field.name));

        // Handlers that share a name are alternatives for different releases of the target.
        Map<String, List<String>> missing = new TreeMap<>();
        for (MethodNode handler : mixin.methods)
            missing.computeIfAbsent(handler.name, name -> new ArrayList<>()).add(missingFor(handler, target));
        missing.forEach((handler, all) ->
        {
            if (all.stream().allMatch(Objects::nonNull)
                    && !NOT_IN_THIS_JEI.contains(simpleName(mixin) + "." + handler))
                problems.add("." + handler + ": " + targetName + " has no " + String.join(", or ", all));
        });
        return problems;
    }

    // What the target would have to have for this handler to apply, or null when it does.
    private static String missingFor(MethodNode handler, ClassNode target)
    {
        List<AnnotationNode> annotations = Stream.of(handler.visibleAnnotations, handler.invisibleAnnotations)
                .filter(Objects::nonNull).flatMap(List::stream).toList();
        for (AnnotationNode annotation : annotations)
        {
            if (annotation.desc.equals(ACCESSOR))
            {
                String field = (String) list(annotation, "value").findFirst().orElseThrow();
                return hasField(target, field) ? null : "field " + field;
            }

            List<?> names = annotation.desc.equals(SHADOW) ? List.of(handler.name + handler.desc)
                    : list(annotation, annotation.desc.equals(INVOKER) ? "value" : "method").toList();
            if (names.isEmpty())
                continue;
            List<MethodNode> methods = target.methods.stream()
                    .filter(method -> names.contains(method.name) || names.contains(method.name + method.desc))
                    .toList();
            if (methods.isEmpty())
                return "method " + names;

            List<?> calls = list(annotation, "at").map(AnnotationNode.class::cast)
                    .filter(at -> list(at, "value").toList().contains("INVOKE"))
                    .flatMap(at -> list(at, "target")).toList();
            boolean called = methods.stream().flatMap(method -> Arrays.stream(method.instructions.toArray()))
                    .anyMatch(instruction -> instruction instanceof MethodInsnNode call
                            && calls.contains("L" + call.owner + ";" + call.name + call.desc));
            if (!calls.isEmpty() && !called)
                return "call in " + names + " to " + calls;
        }
        return null;
    }

    private static String simpleName(ClassNode node)
    {
        return node.name.substring(node.name.lastIndexOf('/') + 1);
    }

    private static boolean hasField(ClassNode target, String name)
    {
        return target.fields.stream().anyMatch(field -> field.name.equals(name));
    }

    private static AnnotationNode find(List<AnnotationNode> annotations, String desc)
    {
        return annotations == null ? null
                : annotations.stream().filter(annotation -> annotation.desc.equals(desc)).findFirst().orElse(null);
    }

    // An annotation holds its values as name, value, name, value.
    private static Stream<?> list(AnnotationNode annotation, String key)
    {
        int index = annotation.values == null ? -1 : annotation.values.indexOf(key);
        if (index < 0)
            return Stream.empty();
        Object value = annotation.values.get(index + 1);
        return value instanceof List<?> values ? values.stream() : Stream.of(value);
    }

    private static List<ClassNode> compiledClasses() throws IOException
    {
        List<ClassNode> classes = new ArrayList<>();
        for (Path root : paths("craftbound.mixinClasses").filter(Files::isDirectory).toList())
            try (Stream<Path> files = Files.walk(root))
            {
                for (Path file : files.filter(path -> path.toString().endsWith(".class")).toList())
                    classes.add(parse(Files.readAllBytes(file)));
            }
        return classes;
    }

    private static URL[] targetJars() throws IOException
    {
        List<URL> jars = new ArrayList<>();
        for (Path jar : paths("craftbound.mixinTargets").toList())
            jars.add(jar.toUri().toURL());
        return jars.toArray(URL[]::new);
    }

    private static Stream<Path> paths(String property)
    {
        return Arrays.stream(System.getProperty(property).split(File.pathSeparator)).map(Path::of);
    }

    private static ClassNode parse(byte[] bytes)
    {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }
}
