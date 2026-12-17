package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Scoped Chanting Portal hooks. Server hooks use only common classes. */
public final class PortalRespawnScreenTransformer implements IClassTransformer {
    private static final String RESPawn_TARGET = "net.minecraft.client.network.NetHandlerPlayClient";
    private static final String WORLD_TARGET = "net.minecraft.client.Minecraft";
    private static final String RENDER_GLOBAL_TARGET = "net.minecraft.client.renderer.RenderGlobal";
    private static final String RENDER_GLOBAL = "net/minecraft/client/renderer/RenderGlobal";
    private static final String OBF_RENDER_GLOBAL = "buy";
    private static final String MC = "net/minecraft/client/Minecraft";
    private static final String WORLD_CLIENT = "net/minecraft/client/multiplayer/WorldClient";
    private static final String OBF_WORLD_CLIENT = "bsb";
    private static final String LOADING_SCREEN_RENDERER = "net/minecraft/client/LoadingScreenRenderer";
    private static final String OBF_LOADING_SCREEN_RENDERER = "bie";
    private static final String HOOK = "astramusfate/wizardry_tales/client/GuiDimensionTransition";
    private static final String WATCH = "astramusfate/wizardry_tales/chanting/PortalChunkHandoff";
    private static final String FRAME = "astramusfate/wizardry_tales/client/PortalFrameTraversal";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (basicClass == null) return null;
        if ("net.minecraft.client.renderer.EntityRenderer".equals(className) || "buq".equals(name)) {
            return new String(basicClass, java.nio.charset.StandardCharsets.ISO_8859_1).contains(FRAME)
                    ? basicClass : transformFrame(basicClass);
        }
        if ("net.minecraft.server.management.PlayerChunkMap".equals(className) || "ou".equals(name)) {
            return new String(basicClass, java.nio.charset.StandardCharsets.ISO_8859_1).contains(WATCH)
                    ? basicClass : transformWatchRadius(basicClass);
        }
        if (RESPawn_TARGET.equals(className) || RESPawn_TARGET.equals(name) || "brz".equals(name)) {
            return containsHooks(basicClass) ? basicClass : transformRespawnHandler(basicClass);
        }
        if (WORLD_TARGET.equals(className) || "bib".equals(name)) {
            return containsHooks(basicClass) ? basicClass : transformWorldLoading(basicClass);
        }
        if (RENDER_GLOBAL_TARGET.equals(className) || "buy".equals(name)) {
            return containsHooks(basicClass) ? basicClass : transformRenderGlobal(basicClass);
        }
        return basicClass;
    }

    // The main render call consumes the same stack operands as the static bridge.
    // Leave nested renders, menus and other mods' call sites untouched.
    private static byte[] transformFrame(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        int[] matches = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM5, writer) {
            @Override public MethodVisitor visitMethod(int access, String name, String desc,
                                                       String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, name, desc, signature, exceptions);
                boolean raw = "buq".equals(reader.getClassName());
                if (!"(FJ)V".equals(desc) || !(raw ? "a".equals(name)
                        : "updateCameraAndRender".equals(name) || "func_181560_a".equals(name))) return out;
                return new MethodVisitor(Opcodes.ASM5, out) {
                    @Override public void visitMethodInsn(int opcode, String owner, String name,
                                                           String descriptor, boolean itf) {
                        if (opcode == Opcodes.INVOKEVIRTUAL && reader.getClassName().equals(owner)
                                && "(FJ)V".equals(descriptor) && (raw ? "b".equals(name)
                                : "renderWorld".equals(name) || "func_78471_a".equals(name))) {
                            matches[0]++;
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, FRAME, "renderWorldFrame",
                                    "(Ljava/lang/Object;FJ)V", false);
                        } else super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                    }
                };
            }
        }, 0);
        if (matches[0] == 1) return writer.toByteArray();
        System.out.println("[Wizardry Tales] Incompatible main render call. Using server-confirmed portal travel.");
        return bytes;
    }

    // Only alter the four bounds of the starting watch square. The actual field
    // remains unchanged for every other observer, tick, move and unload.
    private static byte[] transformWatchRadius(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] applied = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM5, writer) {
            @Override public MethodVisitor visitMethod(int access, String name, String desc,
                                                       String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, name, desc, signature, exceptions);
                if (!((("addPlayer".equals(name) || "func_72683_a".equals(name))
                        && "(Lnet/minecraft/entity/player/EntityPlayerMP;)V".equals(desc))
                        || ("a".equals(name) && "(Loq;)V".equals(desc)))) return out;
                return new MethodNode(Opcodes.ASM5, access, name, desc, signature, exceptions) {
                    @Override public void visitEnd() {
                        super.visitEnd();
                        java.util.List<FieldInsnNode> bounds = new java.util.ArrayList<>();
                        for (AbstractInsnNode node : instructions.toArray()) {
                            if (node.getOpcode() != Opcodes.GETFIELD) continue;
                            FieldInsnNode field = (FieldInsnNode) node;
                            if ("I".equals(field.desc) && reader.getClassName().equals(field.owner)
                                    && ("playerViewRadius".equals(field.name) || "field_72698_e".equals(field.name)
                                    || "j".equals(field.name))) bounds.add(field);
                        }
                        if (bounds.size() == 4) {
                            for (FieldInsnNode bound : bounds) {
                                InsnList calls = new InsnList();
                                calls.add(new VarInsnNode(Opcodes.ALOAD, 0));
                                calls.add(new VarInsnNode(Opcodes.ALOAD, 1));
                                calls.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WATCH, "initialRadius",
                                        "(ILjava/lang/Object;Ljava/lang/Object;)I", false));
                                instructions.insert(bound, calls);
                            }
                            applied[0] = true;
                        }
                        accept(out);
                    }
                };
            }
        }, 0);
        return applied[0] ? writer.toByteArray() : bytes;
    }

    // Only scan target classes. An earlier pass must not wrap its own calls.
    private static boolean containsHooks(byte[] bytes) {
        return new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1).contains(HOOK);
    }

    private static byte[] transformRespawnHandler(byte[] basicClass) {

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] replacements = {0};
        int[] worldReplacements = {0};
        int[] chunkReplacements = {0};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                boolean unload = isUnloadHandler(methodName, descriptor);
                if (unload || isChunkDataHandler(methodName, descriptor)) {
                    return new MethodVisitor(Opcodes.ASM5, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            Label continueVanilla = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "astramusfate/wizardry_tales/client/PortalViewRenderer",
                                    unload ? "retainDepartingChunk" : "shouldSkipPreparedChunkReload",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", false);
                            super.visitJumpInsn(Opcodes.IFEQ, continueVanilla);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(continueVanilla);
                            // Both the branch and method entry have the same locals and an empty stack.
                            super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            chunkReplacements[0]++;
                        }
                    };
                }
                if (isPositionLookHandler(methodName, descriptor)) {
                    return new MethodVisitor(Opcodes.ASM5, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    "beginPositionSyncTiming", "()V", false);
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                        "endPositionSyncTiming", "()V", false);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (!isRespawnHandler(methodName, descriptor)) return method;
                return new MethodNode(Opcodes.ASM5, access, methodName, descriptor, signature, exceptions) {
                    @Override public void visitEnd() {
                        super.visitEnd();
                        if (patchRespawn(this)) {
                            replacements[0]++;
                            worldReplacements[0]++;
                        }
                        accept(method);
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (replacements[0] > 0 || worldReplacements[0] > 0 || chunkReplacements[0] > 0) {
            System.out.println("[Wizardry Tales] Installed portal-specific Respawn loading-screen hook ("
                    + replacements[0] + " GUI call site(s)); prepared-world promotion hook ("
                    + worldReplacements[0] + " call site(s)); prepared-chunk reuse hook ("
                    + chunkReplacements[0] + " call site(s)).");
            return writer.toByteArray();
        }
        System.out.println("[Wizardry Tales] Portal Respawn loading-screen hook did not match; "
                + "GuiOpenEvent fallback remains available.");
        return basicClass;
    }

    // Replace the four dependent operations as one unit. Do not remove the vanilla
    // scoreboard, network-world assignment, doneLoadingTerrain or game-type updates.
    private static boolean patchRespawn(MethodNode method) {
        TypeInsnNode allocation = null;
        MethodInsnNode ctor = null, load = null, gui = null, spawn = null;
        AbstractInsnNode exit = null;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.NEW && isWorldClient(((TypeInsnNode) insn).desc)) {
                if (allocation != null || insn.getNext() == null
                        || insn.getNext().getOpcode() != Opcodes.DUP) return false;
                allocation = (TypeInsnNode) insn;
            } else if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.getOpcode() == Opcodes.INVOKESPECIAL && isWorldClient(call.owner)
                        && "<init>".equals(call.name) && (("(Lnet/minecraft/client/network/NetHandlerPlayClient;"
                        + "Lnet/minecraft/world/WorldSettings;ILnet/minecraft/world/EnumDifficulty;"
                        + "Lnet/minecraft/profiler/Profiler;)V").equals(call.desc)
                        || "(Lbrz;Lamx;ILtz;Lrl;)V".equals(call.desc))) {
                    if (allocation == null || ctor != null || !allocation.desc.equals(call.owner)) return false;
                    ctor = call;
                } else if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && (MC.equals(call.owner) || "bib".equals(call.owner))) {
                    if (matches(call, "loadWorld", "func_71403_a", "(L" + WORLD_CLIENT + ";)V", "(Lbsb;)V")) {
                        if (load != null || ctor == null) return false;
                        load = call;
                    } else if (matches(call, "displayGuiScreen", "func_147108_a",
                            "(Lnet/minecraft/client/gui/GuiScreen;)V", "(Lblk;)V")) {
                        if (gui != null || load == null) return false;
                        gui = call;
                    } else if (matches(call, "setDimensionAndSpawnPlayer", "func_71354_a", "(I)V", "(I)V")) {
                        if (spawn != null || gui == null) return false;
                        spawn = call;
                    }
                }
            } else if (insn.getOpcode() == Opcodes.RETURN) {
                if (exit != null) return false;
                exit = insn;
            }
        }
        if (spawn == null || exit == null) return false;
        method.instructions.insert(hook("beginRespawnTiming", "()V"));
        method.instructions.remove(allocation.getNext());
        method.instructions.remove(allocation);
        method.instructions.insert(ctor, new TypeInsnNode(Opcodes.CHECKCAST, ctor.owner));
        method.instructions.set(ctor, hook("createRespawnWorld",
                "(Ljava/lang/Object;Ljava/lang/Object;ILjava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"));
        method.instructions.set(load, hook("loadRespawnWorld", "(Ljava/lang/Object;Ljava/lang/Object;)V"));
        method.instructions.set(gui, hook("displayRespawnScreen", "(Ljava/lang/Object;Ljava/lang/Object;)V"));
        method.instructions.set(spawn, hook("respawnPlayer", "(Ljava/lang/Object;I)V"));
        method.instructions.insertBefore(exit, hook("endRespawnTiming", "()V"));
        return true;
    }

    private static boolean matches(MethodInsnNode call, String mcp, String srg, String descriptor, String raw) {
        return ((mcp.equals(call.name) || srg.equals(call.name)) && descriptor.equals(call.desc))
                || ("a".equals(call.name) && raw.equals(call.desc));
    }

    private static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, name, desc, false);
    }

    /**
     * Minecraft.loadWorld renders the dirt background synchronously via
     * LoadingScreenRenderer.displayLoadingString before handleRespawn creates
     * GuiDownloadTerrain. Replacing only the latter is therefore too late.
     */
    private static byte[] transformWorldLoading(byte[] basicClass) {
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] replacements = {0};
        int[] gcReplacements = {0};
        int[] rendererDispatchReplacements = {0};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!isWorldLoadMethod(methodName, descriptor)) return method;
                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                "beginWorldLoadTiming", "(Ljava/lang/Object;)V", false);
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    "endWorldLoadTiming", "()V", false);
                        }
                        super.visitInsn(opcode);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String calledName,
                                                String calledDescriptor, boolean isInterface) {
                        if ((opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKEINTERFACE)
                                && isRenderGlobal(owner)
                                && isRenderGlobalSetterCall(calledName, calledDescriptor)) {
                            // Reuse a portal-prepared RenderGlobal when this Respawn promotes
                            // its WorldClient; ordinary world loads take the original path.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    "setWorldAndLoadRenderersForPortalTransition",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                            rendererDispatchReplacements[0]++;
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && "java/lang/System".equals(owner)
                                && "gc".equals(calledName) && "()V".equals(calledDescriptor)) {
                            // loadWorld calls System.gc synchronously on the client thread. Preserve
                            // that behavior for ordinary loads, but let a validated portal Respawn
                            // defer collection to the JVM's normal scheduling.
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    "collectGarbageUnlessPortalTransition", "(Ljava/lang/Object;)V", false);
                            gcReplacements[0]++;
                            return;
                        }
                        if ((opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKEINTERFACE)
                                && isLoadingScreenRenderer(owner)
                                && "(Ljava/lang/String;)V".equals(calledDescriptor)
                                && (isDisplayLoadingString(calledName) || isResetProgressAndMessage(calledName))) {
                            // Receiver and String remain on the operand stack; Object is a
                            // verifier-safe supertype of both mapped renderer classes.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    isResetProgressAndMessage(calledName)
                                            ? "resetProgressUnlessPortalTransition"
                                            : "displayLoadingStringUnlessPortalTransition",
                                    "(Ljava/lang/Object;Ljava/lang/String;)V", false);
                            replacements[0]++;
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, calledName, calledDescriptor, isInterface);
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        if (replacements[0] > 0 || gcReplacements[0] > 0 || rendererDispatchReplacements[0] > 0) {
            System.out.println("[Wizardry Tales] Installed portal-specific Minecraft.loadWorld background hook ("
                    + replacements[0] + " call site(s)); portal forced-GC hook ("
                    + gcReplacements[0] + " call site(s)); prepared RenderGlobal dispatch ("
                    + rendererDispatchReplacements[0] + " call site(s)).");
            return writer.toByteArray();
        }
        System.out.println("[Wizardry Tales] Minecraft.loadWorld background hook did not match; "
                + "portal Respawn screen hook remains available.");
        return basicClass;
    }

    /** Measures the renderer rebuild made during world replacement without changing its behavior. */
    private static byte[] transformRenderGlobal(byte[] basicClass) {
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] replacements = {0};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!isRenderGlobalWorldSetter(methodName, descriptor)) return method;
                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                "beginRenderGlobalTiming", "(Ljava/lang/Object;)V", false);
                        replacements[0]++;
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    "endRenderGlobalTiming", "()V", false);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        };
        reader.accept(visitor, 0);
        if (replacements[0] > 0) {
            System.out.println("[Wizardry Tales] Installed portal transition timing hook for "
                    + "RenderGlobal.setWorldAndLoadRenderers.");
            return writer.toByteArray();
        }
        System.out.println("[Wizardry Tales] RenderGlobal world-renderer timing hook did not match.");
        return basicClass;
    }

    private static boolean isRespawnHandler(String methodName, String descriptor) {
        boolean respawnName = "handleRespawn".equals(methodName)
                || "func_147280_a".equals(methodName) || "a".equals(methodName);
        boolean respawnDescriptor = "(Lnet/minecraft/network/play/server/SPacketRespawn;)V".equals(descriptor)
                || "(Ljw;)V".equals(descriptor);
        return respawnName && respawnDescriptor;
    }

    private static boolean isUnloadHandler(String name, String descriptor) {
        return ("processChunkUnload".equals(name) || "func_184326_a".equals(name) || "a".equals(name))
                && ("(Lnet/minecraft/network/play/server/SPacketUnloadChunk;)V".equals(descriptor)
                || "(Ljb;)V".equals(descriptor));
    }

    private static boolean isChunkDataHandler(String methodName, String descriptor) {
        boolean nameMatches = "handleChunkData".equals(methodName)
                || "func_147263_a".equals(methodName) || "a".equals(methodName);
        boolean descriptorMatches = "(Lnet/minecraft/network/play/server/SPacketChunkData;)V".equals(descriptor)
                // In the 1.12.2 obfuscated client, SPacketChunkData is je. The
                // previous lg descriptor never matched, so the duplicate-chunk
                // reuse hook was silently absent in production.
                || "(Lje;)V".equals(descriptor);
        return nameMatches && descriptorMatches;
    }

    private static boolean isPositionLookHandler(String methodName, String descriptor) {
        boolean nameMatches = "handlePlayerPosLook".equals(methodName)
                || "func_184330_a".equals(methodName) || "a".equals(methodName);
        boolean descriptorMatches = "(Lnet/minecraft/network/play/server/SPacketPlayerPosLook;)V".equals(descriptor)
                || "(Ljq;)V".equals(descriptor);
        return nameMatches && descriptorMatches;
    }

    private static boolean isWorldClient(String type) {
        return WORLD_CLIENT.equals(type) || OBF_WORLD_CLIENT.equals(type);
    }

    private static boolean isWorldLoadMethod(String methodName, String descriptor) {
        boolean nameMatches = "loadWorld".equals(methodName)
                || "func_71353_a".equals(methodName) || "a".equals(methodName);
        boolean descriptorMatches = "(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V".equals(descriptor)
                || "(Lbsb;Ljava/lang/String;)V".equals(descriptor);
        return nameMatches && descriptorMatches;
    }

    private static boolean isRenderGlobalWorldSetter(String methodName, String descriptor) {
        boolean nameMatches = "setWorldAndLoadRenderers".equals(methodName)
                || "func_72732_a".equals(methodName) || "a".equals(methodName);
        boolean descriptorMatches = "(Lnet/minecraft/client/multiplayer/WorldClient;)V".equals(descriptor)
                || "(Lbsb;)V".equals(descriptor);
        return nameMatches && descriptorMatches;
    }

    private static boolean isLoadingScreenRenderer(String owner) {
        return LOADING_SCREEN_RENDERER.equals(owner) || OBF_LOADING_SCREEN_RENDERER.equals(owner);
    }

    private static boolean isRenderGlobal(String owner) {
        return RENDER_GLOBAL.equals(owner) || OBF_RENDER_GLOBAL.equals(owner);
    }

    private static boolean isRenderGlobalSetterCall(String methodName, String descriptor) {
        boolean nameMatches = "setWorldAndLoadRenderers".equals(methodName)
                || "func_72732_a".equals(methodName) || "a".equals(methodName);
        boolean descriptorMatches = "(Lnet/minecraft/client/multiplayer/WorldClient;)V".equals(descriptor)
                || "(Lbsb;)V".equals(descriptor);
        return nameMatches && descriptorMatches;
    }

    private static boolean isDisplayLoadingString(String name) {
        return "displayLoadingString".equals(name) || "func_73719_c".equals(name) || "c".equals(name);
    }

    private static boolean isResetProgressAndMessage(String name) {
        return "resetProgressAndMessage".equals(name) || "func_73721_b".equals(name) || "b".equals(name);
    }
}
