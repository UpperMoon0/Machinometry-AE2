package com.nstut.machinometry.ae2;

import java.util.UUID;
import net.minecraft.nbt.NBTTagCompound;

/** Keep mapped NBT calls outside the core plugin's transformer exclusions. */
public final class PartMarker {
    private static final String KEY = "machinometry:part_id";

    private PartMarker() {}

    public static String marker(String id, boolean create) {
        if (id != null && !id.isEmpty()) return id;
        return create ? UUID.randomUUID().toString() : "";
    }

    public static String read(NBTTagCompound data) {
        return data.getString(KEY);
    }

    public static void write(NBTTagCompound data, String id) {
        if (id != null && !id.isEmpty()) data.setString(KEY, id);
    }
}
