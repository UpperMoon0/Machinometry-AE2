package com.nstut.machinometry.ae2;

import com.nstut.machinometry.ae2.core.PartTransformer;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

import static org.junit.Assert.*;

public class PartTransformerTest {
    @Test public void pinnedPartPersistsIdentityOnlyInPartNbt() throws Exception {
        String name = "appeng.parts.AEBasePart";
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        try (InputStream stream = getClass().getResourceAsStream("/appeng/parts/AEBasePart.class")) {
            assertNotNull(stream);
            byte[] buf = new byte[4096];
            int n;
            while ((n = stream.read(buf)) >= 0) data.write(buf, 0, n);
        }
        PartTransformer transformer = new PartTransformer();
        byte[] original = data.toByteArray();
        assertSame(original, transformer.transform(name, "unrelated", original));
        byte[] applied = transformer.transform(name, name, original);
        assertSame(applied, transformer.transform(name, name, applied));
        ClassNode node = new ClassNode();
        new ClassReader(applied).accept(node, 0);
        assertTrue(node.interfaces.contains("com/nstut/machinometry/core/MountSelection$Part"));
        Map<String, String> hooks = new HashMap<>();
        for (Object entry : node.methods) {
            MethodNode method = (MethodNode) entry;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals("com/nstut/machinometry/ae2/PartMarker"))
                    assertNull(hooks.put(call.name, method.name));
            }
        }
        assertEquals(3, hooks.size());
        assertEquals("machinometryMarker", hooks.get("marker"));
        assertEquals("readFromNBT", hooks.get("read"));
        assertEquals("writeToNBT", hooks.get("write"));
    }

    @Test public void onlyBindingCreatesIdentity() {
        assertEquals("", PartMarker.marker(null, false));
        String marker = PartMarker.marker("", true);
        assertEquals(marker, UUID.fromString(marker).toString());
        assertEquals(marker, PartMarker.marker(marker, true));
        assertEquals(marker, PartMarker.marker(marker, false));
        assertNotEquals(marker, PartMarker.marker(null, true));
    }
}
