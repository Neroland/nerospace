package za.co.neroland.nerospace.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class StorageAliasAuditTest {

    private static final String TARGET = "net/minecraft/core/MappedRegistry";
    private static final String HANDLER_DESC = "(Ljava/lang/Object;Ljava/lang/Object;)V";
    private static final String[] HANDLERS = {
        "nerospace$aliasHolderByKey", "nerospace$aliasHolderById", "nerospace$aliasValueById"
    };

    @Test
    void warningOnlyWhenAnInjectionIsMissing() {
        assertNull(StorageAliasAudit.warning(true, true, true));
        String miss = StorageAliasAudit.warning(true, false, true);
        assertTrue(miss.contains("holder-by-id=false"));
        assertTrue(miss.contains("nerolandcore"));
    }

    /** A target class as Mixin leaves it: handlers merged under {@code mergedNames}, each called by a lookup. */
    private static ClassNode merged(boolean called, String... mergedNames) {
        ClassNode target = new ClassNode();
        target.name = TARGET;
        for (String name : mergedNames) {
            MethodNode handler = new MethodNode(Opcodes.ACC_PRIVATE, name, HANDLER_DESC, null, null);
            handler.instructions.add(new InsnNode(Opcodes.RETURN));
            target.methods.add(handler);
            if (called) {
                MethodNode lookup = new MethodNode(Opcodes.ACC_PUBLIC, "lookup" + target.methods.size(), "()V", null, null);
                lookup.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TARGET, name, HANDLER_DESC, false));
                lookup.instructions.add(new InsnNode(Opcodes.RETURN));
                target.methods.add(lookup);
            }
        }
        return target;
    }

    @Test
    @DisplayName("handlers renamed by Mixin on merge still count as landed (Fabric and NeoForge/Forge names)")
    void renamedHandlersLand() {
        // Fabric's Mixin moves the mod id into the name; upstream Mixin (NeoForge/Forge) keeps the method name.
        ClassNode fabric = merged(true, "handler$zza000$nerospace$aliasHolderByKey",
                "handler$zza001$nerospace$aliasHolderById", "handler$zza002$nerospace$aliasValueById");
        ClassNode upstream = merged(true, "handler$zzb000$nerospace$aliasHolderByKey",
                "handler$zzb001$nerospace$aliasHolderById", "handler$zzb002$nerospace$aliasValueById");
        for (ClassNode target : new ClassNode[] {fabric, upstream}) {
            boolean key = StorageAliasAudit.landed(target, HANDLERS[0]);
            boolean id = StorageAliasAudit.landed(target, HANDLERS[1]);
            boolean value = StorageAliasAudit.landed(target, HANDLERS[2]);
            assertTrue(key && id && value, "renamed handlers were not recognised");
            assertNull(StorageAliasAudit.warning(key, id, value));
        }
    }

    @Test
    @DisplayName("a merged handler that nothing calls (require = 0 matched no target) is a miss")
    void uncalledHandlerIsAMiss() {
        ClassNode target = merged(false, "handler$zza000$nerospace$aliasHolderByKey");
        assertFalse(StorageAliasAudit.landed(target, HANDLERS[0]));
    }

    @Test
    void unrelatedOrMissingHandlersAreMisses() {
        ClassNode target = merged(true, "handler$zza000$other$aliasHolderByKeyExtra", "aliasHolderById");
        assertFalse(StorageAliasAudit.landed(target, HANDLERS[0]));
        assertFalse(StorageAliasAudit.landed(target, HANDLERS[1]));
        assertFalse(StorageAliasAudit.landed(target, HANDLERS[2]));
        assertFalse(StorageAliasAudit.landed(null, HANDLERS[0]));
    }

    private static ClassNode read(String internalName) throws IOException {
        try (InputStream in = StorageAliasAuditTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            assertNotNull(in, internalName + " is not on the test classpath");
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            return node;
        }
    }

    @Test
    @DisplayName("every storage-alias @Inject target exists on this Minecraft version's MappedRegistry")
    void injectTargetsExist() throws IOException {
        ClassNode mixin = read("za/co/neroland/nerospace/mixin/MappedRegistryStorageAliasMixin");
        ClassNode registry = read(TARGET);
        List<String> declared = new ArrayList<>();
        for (MethodNode m : registry.methods) {
            declared.add(m.name + m.desc);
        }
        List<String> targets = new ArrayList<>();
        for (MethodNode m : mixin.methods) {
            List<AnnotationNode> annotations = new ArrayList<>();
            if (m.invisibleAnnotations != null) {
                annotations.addAll(m.invisibleAnnotations);
            }
            if (m.visibleAnnotations != null) {
                annotations.addAll(m.visibleAnnotations);
            }
            for (AnnotationNode a : annotations) {
                if (!"Lorg/spongepowered/asm/mixin/injection/Inject;".equals(a.desc) || a.values == null) {
                    continue;
                }
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if ("method".equals(a.values.get(i)) && a.values.get(i + 1) instanceof List<?> methods) {
                        for (Object target : methods) {
                            targets.add((String) target);
                        }
                    }
                }
            }
        }
        // Before 1.20.5 MappedRegistry has no holder lookup by id, so the mixin declares no injector for it.
        //? if >=1.20.5 {
        int expected = HANDLERS.length;
        //?} else {
        /*int expected = HANDLERS.length - 1;
        *///?}
        assertEquals(expected, targets.size(), "expected one @Inject target per alias handler: " + targets);
        for (String target : targets) {
            assertTrue(declared.contains(target), "MappedRegistry has no " + target);
        }
    }
}
