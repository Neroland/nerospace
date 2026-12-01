package za.co.neroland.nerospace.data;

import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Whether the storage-alias injections landed on {@code MappedRegistry}. A miss is a warning, not a crash:
 * the world still loads, and old {@code nerospace:} storage blocks fall back to being replaced by hand.
 */
public final class StorageAliasAudit {

    private StorageAliasAudit() {
    }

    /**
     * Whether the injector handler written as {@code handler} landed in {@code target}. Mixin renames every
     * injector handler when it merges it ({@code handler$<uid>$nerospace$aliasHolderByKey} on Fabric and
     * NeoForge alike), so the merged name ends with {@code $handler} rather than starting with it. A merged
     * handler only proves the mixin was mixed in; a {@code require = 0} injector that matched nothing still
     * merges its handler. So this also asks that some other method of the target calls it.
     */
    public static boolean landed(ClassNode target, String handler) {
        if (target == null || target.methods == null || handler == null || handler.isEmpty()) {
            return false;
        }
        for (MethodNode candidate : target.methods) {
            if (isHandler(candidate.name, handler) && isCalled(target, candidate)) {
                return true;
            }
        }
        return false;
    }

    static boolean isHandler(String merged, String handler) {
        if (merged == null) {
            return false;
        }
        return merged.equals(handler) || merged.endsWith("$" + handler);
    }

    private static boolean isCalled(ClassNode target, MethodNode handler) {
        for (MethodNode caller : target.methods) {
            if (caller == handler || caller.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn = caller.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && call.owner.equals(target.name)
                        && call.name.equals(handler.name) && call.desc.equals(handler.desc)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean complete(boolean holderByKey, boolean holderById, boolean valueById) {
        return holderByKey && holderById && valueById;
    }

    /** A log line when an injection is missing, or null when all three landed. No world data. */
    public static String warning(boolean holderByKey, boolean holderById, boolean valueById) {
        if (complete(holderByKey, holderById, valueById)) {
            return null;
        }
        return "[Nerospace] Storage-alias remap did not fully apply (holder-by-key=" + holderByKey
                + ", holder-by-id=" + holderById + ", value-by-id=" + valueById
                + "). Old nerospace storage blocks will not load as nerolandcore blocks until they are replaced.";
    }
}
