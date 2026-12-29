package com.nstut.machinometry.ae2.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.*;

import static org.objectweb.asm.Opcodes.*;

/** Observe only rv6.stable.7's two private commit points. The marker lets meters
 * distinguish a missing hook from zero activity on an idle network. */
public final class ActivityTransformer implements IClassTransformer {
    private static final String OBSERVER = "com/nstut/machinometry/ae2/LegacyActivity";
    private static final String STACK = "Lappeng/api/storage/data/IAEStack;";
    private static final String GRID = "Lappeng/api/networking/IGrid;";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        boolean monitor = "appeng.me.cache.NetworkMonitor".equals(mapped);
        if (bytes == null || !monitor && !"appeng.me.cluster.implementations.CraftingCPUCluster".equals(mapped))
            return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces.contains(OBSERVER + "$Observed")) return bytes;
        String method = monitor ? "monitorDifference" : "completeJob";
        String signature = monitor ? "(" + STACK + STACK + "ZLappeng/api/networking/security/IActionSource;)" + STACK : "()V";
        MethodNode target = null;
        boolean hasGrid = false;
        for (Object entry : node.methods) {
            MethodNode m = (MethodNode) entry;
            if ((m.access & (ACC_PRIVATE | ACC_STATIC)) != ACC_PRIVATE) continue;
            if (m.name.equals("getGrid") && m.desc.equals("()" + GRID)) hasGrid = true;
            if (m.name.equals(method) && m.desc.equals(signature)) target = m;
        }
        if (target == null || !monitor && !hasGrid) return bytes;
        if (monitor) {
            // Called at depth zero only, after the storage handler returns in MODULATE.
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new VarInsnNode(ILOAD, 3));
            head.add(new MethodInsnNode(INVOKESTATIC, OBSERVER, "committed",
                    "(Ljava/lang/Object;" + STACK + STACK + "Z)V", false));
            target.instructions.insert(head);
        } else {
            // rv6 can still receive surplus output after completing a job.
            // Count the transition once, immediately after committing isComplete.
            FieldInsnNode commit = null;
            for (AbstractInsnNode insn : target.instructions.toArray()) {
                if (insn.getOpcode() != PUTFIELD) continue;
                FieldInsnNode field = (FieldInsnNode) insn;
                if (field.owner.equals(node.name) && field.name.equals("isComplete") && field.desc.equals("Z")) {
                    if (commit != null || field.getPrevious().getOpcode() != ICONST_1) return bytes;
                    commit = field;
                }
            }
            if (commit == null) return bytes;
            int old = target.maxLocals++;
            InsnList before = new InsnList();
            before.add(new VarInsnNode(ALOAD, 0));
            before.add(new FieldInsnNode(GETFIELD, node.name, "isComplete", "Z"));
            before.add(new VarInsnNode(ISTORE, old));
            target.instructions.insertBefore(commit, before);
            InsnList after = new InsnList();
            after.add(new VarInsnNode(ILOAD, old));
            after.add(new VarInsnNode(ALOAD, 0));
            after.add(new MethodInsnNode(INVOKESPECIAL, node.name, "getGrid", "()" + GRID, false));
            after.add(new MethodInsnNode(INVOKESTATIC, OBSERVER, "completed", "(Z" + GRID + ")V", false));
            target.instructions.insert(commit, after);
            node.interfaces.add(OBSERVER + "$CpuState");
            MethodNode getter = new MethodNode(ACC_PUBLIC | ACC_SYNTHETIC, "machinometry$complete", "()Z", null, null);
            getter.instructions.add(new VarInsnNode(ALOAD, 0));
            getter.instructions.add(new FieldInsnNode(GETFIELD, node.name, "isComplete", "Z"));
            getter.instructions.add(new InsnNode(IRETURN));
            node.methods.add(getter);
        }
        node.interfaces.add(OBSERVER + "$Observed");
        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(out);
        return out.toByteArray();
    }
}
