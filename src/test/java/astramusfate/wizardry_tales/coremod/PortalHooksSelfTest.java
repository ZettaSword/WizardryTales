package astramusfate.wizardry_tales.coremod;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarFile;

/** Checks the actual transformed game classes and the packaged hook targets without starting a game. */
public final class PortalHooksSelfTest {
    private static final String PREFIX = "astramusfate/wizardry_tales/";
    private static final String[][] TARGETS = {
        {"net.minecraft.client.network.NetHandlerPlayClient", "brz"},
        {"net.minecraft.client.Minecraft", "bib"},
        {"net.minecraft.client.renderer.RenderGlobal", "buy"},
            {"net.minecraft.client.renderer.EntityRenderer", "buq"},
            {"net.minecraft.server.management.PlayerChunkMap", "ou"}
    };

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Expected mod.jar and one or more Minecraft jars");
        try (JarFile mod = new JarFile(args[0])) {
            for (int i = 1; i < args.length; i++) {
                try (JarFile game = new JarFile(args[i])) {
                    verify(mod, game);
                }
            }
        }
    }

    private static byte[] read(JarFile file, String name) throws Exception {
        if (file.getJarEntry(name + ".class") == null) throw new AssertionError("Missing " + name);
        try (InputStream stream = file.getInputStream(file.getJarEntry(name + ".class"))) {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = stream.read(buf)) != -1) bytes.write(buf, 0, n);
            return bytes.toByteArray();
        }
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode result = new ClassNode();
        new ClassReader(bytes).accept(result, 0);
        return result;
    }

    private static void verify(JarFile mod, JarFile game) throws Exception {
        PortalRespawnScreenTransformer transformer = new PortalRespawnScreenTransformer();
        Map<String, Integer> calls = new HashMap<>();
        boolean obf = game.getJarEntry("brz.class") != null;
        for (String[] target : TARGETS) {
            String name = target[obf ? 1 : 0];
            byte[] original = read(game, name.replace('.', '/'));
            byte[] patched = transformer.transform(name, target[0], original);
                if (!Arrays.equals(patched, transformer.transform(name, target[0], patched))) {
                    throw new AssertionError("Duplicate injection in " + name);
                }
            ClassNode type = node(patched);
            for (Object method : type.methods) {
                MethodNode m = (MethodNode) method;
                boolean injected = false;
                for (AbstractInsnNode insn : m.instructions.toArray()) {
                    if (!(insn instanceof MethodInsnNode)) continue;
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (!call.owner.startsWith(PREFIX)) continue;
                    injected = true;
                    boolean linked = false;
                    for (Object candidate : node(read(mod, call.owner)).methods) {
                        MethodNode hook = (MethodNode) candidate;
                        int flags = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
                        if (hook.name.equals(call.name) && hook.desc.equals(call.desc)
                                && (hook.access & flags) == flags) linked = true;
                    }
                    if (!linked) throw new AssertionError("Unresolved " + call.owner + "." + call.name + call.desc);
                    calls.put(call.name, calls.getOrDefault(call.name, 0) + 1);
                }
                if (injected) new Analyzer(new BasicVerifier()).analyze(type.name, m);
            }
        }
        if (!Integer.valueOf(4).equals(calls.get("initialRadius"))) throw new AssertionError(calls);
        for (String name : Arrays.asList("retainDepartingChunk", "shouldSkipPreparedChunkReload", "createRespawnWorld",
                "displayRespawnScreen", "loadRespawnWorld", "respawnPlayer", "beginPositionSyncTiming", "beginWorldLoadTiming",
                "setWorldAndLoadRenderersForPortalTransition", "beginRenderGlobalTiming", "renderWorldFrame")) {
            if (!Integer.valueOf(1).equals(calls.get(name))) throw new AssertionError(name + " " + calls);
        }
        System.out.println("Verified portal hook linkage and stack flow in " + game.getName() + " " + calls);
    }
}
