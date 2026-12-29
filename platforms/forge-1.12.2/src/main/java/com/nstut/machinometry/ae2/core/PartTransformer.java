package com.nstut.machinometry.ae2.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.*;

import static org.objectweb.asm.Opcodes.*;

/** rv6 serializes each side independently via AEBasePart. Never mark the enclosing cable. */
public final class PartTransformer implements IClassTransformer {
    private static final String PART = "com/nstut/machinometry/core/MountSelection$Part";
    private static final String HELPER = "com/nstut/machinometry/ae2/PartMarker";
    private static final String TAG = "Lnet/minecraft/nbt/NBTTagCompound;";
    private static final String STRING = "Ljava/lang/String;";
    private static final String FIELD = "machinometry$marker";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !"appeng.parts.AEBasePart".equals(mapped)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (!"appeng/parts/AEBasePart".equals(node.name) || node.interfaces.contains(PART)) return bytes;
        MethodNode read = null, write = null;
        for (Object entry : node.methods) {
            MethodNode m = (MethodNode) entry;
            if ((m.access & (ACC_PUBLIC | ACC_STATIC | ACC_ABSTRACT)) != ACC_PUBLIC
                    || !m.desc.equals("(" + TAG + ")V")) continue;
            if (m.name.equals("readFromNBT")) read = m;
            if (m.name.equals("writeToNBT")) write = m;
        }
        if (read == null || write == null) return bytes;

        node.interfaces.add(PART);
        node.fields.add(new FieldNode(ACC_PRIVATE | ACC_SYNTHETIC, FIELD, STRING, null, null));
        MethodNode marker = new MethodNode(ACC_PUBLIC | ACC_SYNTHETIC, "machinometryMarker", "(Z)" + STRING, null, null);
        marker.instructions.add(new VarInsnNode(ALOAD, 0));
        marker.instructions.add(new InsnNode(DUP));
        marker.instructions.add(new FieldInsnNode(GETFIELD, node.name, FIELD, STRING));
        marker.instructions.add(new VarInsnNode(ILOAD, 1));
        marker.instructions.add(new MethodInsnNode(INVOKESTATIC, HELPER, "marker", "(" + STRING + "Z)" + STRING, false));
        marker.instructions.add(new InsnNode(DUP_X1));
        marker.instructions.add(new FieldInsnNode(PUTFIELD, node.name, FIELD, STRING));
        marker.instructions.add(new InsnNode(ARETURN));
        node.methods.add(marker);

        InsnList load = new InsnList();
        load.add(new VarInsnNode(ALOAD, 0));
        load.add(new VarInsnNode(ALOAD, 1));
        load.add(new MethodInsnNode(INVOKESTATIC, HELPER, "read", "(" + TAG + ")" + STRING, false));
        load.add(new FieldInsnNode(PUTFIELD, node.name, FIELD, STRING));
        read.instructions.insert(load);
        InsnList save = new InsnList();
        save.add(new VarInsnNode(ALOAD, 1));
        save.add(new VarInsnNode(ALOAD, 0));
        save.add(new FieldInsnNode(GETFIELD, node.name, FIELD, STRING));
        save.add(new MethodInsnNode(INVOKESTATIC, HELPER, "write", "(" + TAG + STRING + ")V", false));
        write.instructions.insert(save);

        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(out);
        return out.toByteArray();
    }
}
