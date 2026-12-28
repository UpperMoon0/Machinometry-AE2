package com.nstut.machinometry.ae2;

import com.nstut.machinometry.ae2.core.ActivityTransformer;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

import static org.junit.Assert.*;

public class ActivityTransformerTest {
    @Test public void pinnedAe2ClassesReceiveExactlyOneHook() throws Exception {
        verify("appeng.me.cache.NetworkMonitor", "monitorDifference", "committed");
        verify("appeng.me.cluster.implementations.CraftingCPUCluster", "completeJob", "completed");
    }

    private static void verify(String name, String method, String callback) throws Exception {
        ActivityTransformer hook = new ActivityTransformer();
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        try (InputStream stream = ActivityTransformerTest.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            assertNotNull(stream);
            byte[] buf = new byte[4096];
            int n;
            while ((n = stream.read(buf)) >= 0) data.write(buf, 0, n);
        }
        byte[] original = data.toByteArray();
        assertSame(original, hook.transform(name, "unrelated", original));
        String wrong = name.endsWith("NetworkMonitor") ? "appeng.me.cluster.implementations.CraftingCPUCluster" : "appeng.me.cache.NetworkMonitor";
        assertSame(original, hook.transform(name, wrong, original));
        byte[] result = hook.transform(name, name, original);
        assertSame(result, hook.transform(name, name, result));
        ClassNode node = new ClassNode();
        new ClassReader(result).accept(node, 0);
        boolean cluster = name.endsWith("CraftingCPUCluster");
        assertEquals(cluster, node.interfaces.contains("com/nstut/machinometry/ae2/LegacyActivity$CpuState"));
        int getters = 0;
        int calls = 0;
        for (Object entry : node.methods) {
            MethodNode m = (MethodNode) entry;
            if ("machinometry$complete".equals(m.name)) {
                assertEquals("()Z", m.desc);
                assertEquals(3, m.instructions.size());
                FieldInsnNode flag = (FieldInsnNode) m.instructions.get(1);
                assertEquals(org.objectweb.asm.Opcodes.GETFIELD, flag.getOpcode());
                assertEquals("isComplete", flag.name);
                getters++;
            }
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals("com/nstut/machinometry/ae2/LegacyActivity")) {
                    assertEquals(callback, call.name);
                    assertEquals(method, m.name);
                    calls++;
                }
            }
        }
        assertEquals(cluster ? 1 : 0, getters);
        assertEquals(1, calls);
    }
}
