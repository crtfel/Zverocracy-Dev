package com.example.zverocracy.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

public class StructureStore {

    public static Path dir() {
        Path dir = Paths.get("config", "zverocracy", "structures");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    public static boolean isValidName(String name) {
        return name.matches("[a-z0-9_]+");
    }

    public static void save(Level level, String name, BlockPos min, Vec3i size) throws IOException {
        StructureTemplate template = new StructureTemplate();
        template.fillFromWorld(level, min, size, false, Blocks.STRUCTURE_VOID);
        CompoundTag tag = template.save(new CompoundTag());
        NbtIo.writeCompressed(tag, dir().resolve(name + ".nbt").toFile());
    }

    public static StructureTemplate load(String name, Level level) {
        Path file = dir().resolve(name + ".nbt");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (GZIPInputStream gzip = new GZIPInputStream(Files.newInputStream(file));
             DataInputStream dis = new DataInputStream(gzip)) {
            StructureTemplate template = new StructureTemplate();
            template.load(level.holderLookup(Registries.BLOCK), NbtIo.read(dis));
            return template;
        } catch (IOException e) {
            return null;
        }
    }

    public static List<String> list() {
        List<String> names = new ArrayList<>();
        try (var stream = Files.list(dir())) {
            stream.forEach(p -> {
                String fn = p.getFileName().toString();
                if (fn.endsWith(".nbt")) {
                    names.add(fn.substring(0, fn.length() - 4));
                }
            });
        } catch (IOException ignored) {
        }
        return names;
    }
}