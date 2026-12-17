package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Stops the local client from playing sounds attributed to a muted player. */
public final class MuteSoundTransformer implements IClassTransformer {
    private static final String WORLD_CLIENT = "net.minecraft.client.multiplayer.WorldClient";
    private static final String SOUND_MANAGER = "net.minecraft.client.audio.SoundManager";
    private static final String SOUND_HANDLER = "net.minecraft.client.audio.SoundHandler";
    private static final String MUTE_CHECK = "astramusfate/wizardry_tales/client/MuteVisualHandler";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        boolean worldClient = WORLD_CLIENT.equals(className);
        boolean soundManager = SOUND_MANAGER.equals(className);
        boolean soundHandler = SOUND_HANDLER.equals(className);
        if ((!worldClient && !soundManager && !soundHandler) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};

        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                boolean playerSound = worldClient && isPlayerSoundMethod(descriptor);
                boolean playerBlockSound = worldClient && isPlayerBlockSoundMethod(descriptor);
                boolean positionalSound = worldClient && isPositionalSoundMethod(descriptor);
                boolean managedSound = soundManager && isSoundManagerMethod(methodName, descriptor);
                boolean handledSound = soundHandler && isSoundHandlerMethod(methodName, descriptor);
                if (!playerSound && !playerBlockSound && !positionalSound && !managedSound && !handledSound) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        Label playNormally = new Label();
                        if (playerSound || playerBlockSound) {
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, MUTE_CHECK, "isMuted",
                                    "(Lnet/minecraft/entity/Entity;)Z", false);
                        } else if (positionalSound) {
                            // Block-break effects can play a positional sound without
                            // attaching the player as its source entity.
                            super.visitVarInsn(Opcodes.DLOAD, 1);
                            super.visitVarInsn(Opcodes.DLOAD, 3);
                            super.visitVarInsn(Opcodes.DLOAD, 5);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, MUTE_CHECK, "isMutedAt",
                                    "(DDD)Z", false);
                        } else {
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, MUTE_CHECK, "shouldMuteSound",
                                    "(Ljava/lang/Object;)Z", false);
                        }
                        super.visitJumpInsn(Opcodes.IFEQ, playNormally);
                        super.visitInsn(Opcodes.RETURN);
                        super.visitLabel(playNormally);
                        super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                        changed[0] = true;
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        return changed[0] ? writer.toByteArray() : basicClass;
    }

    private static boolean isPlayerSoundMethod(String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        return Type.VOID_TYPE.equals(Type.getReturnType(descriptor))
                && arguments.length == 8
                && arguments[0].getSort() == Type.OBJECT
                && arguments[1].equals(Type.DOUBLE_TYPE)
                && arguments[2].equals(Type.DOUBLE_TYPE)
                && arguments[3].equals(Type.DOUBLE_TYPE);
    }

    private static boolean isPositionalSoundMethod(String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        return Type.VOID_TYPE.equals(Type.getReturnType(descriptor))
                && arguments.length == 8
                && arguments[0].equals(Type.DOUBLE_TYPE)
                && arguments[1].equals(Type.DOUBLE_TYPE)
                && arguments[2].equals(Type.DOUBLE_TYPE)
                && arguments[3].getSort() == Type.OBJECT
                && arguments[4].getSort() == Type.OBJECT
                && arguments[5].equals(Type.FLOAT_TYPE)
                && arguments[6].equals(Type.FLOAT_TYPE)
                && arguments[7].equals(Type.BOOLEAN_TYPE);
    }

    /** WorldClient's block-coordinate overload used by the local block-hit sound path. */
    private static boolean isPlayerBlockSoundMethod(String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        if (!Type.VOID_TYPE.equals(Type.getReturnType(descriptor)) || arguments.length != 6
                || arguments[0].getSort() != Type.OBJECT || arguments[1].getSort() != Type.OBJECT
                || arguments[2].getSort() != Type.OBJECT || arguments[3].getSort() != Type.OBJECT
                || !arguments[4].equals(Type.FLOAT_TYPE) || !arguments[5].equals(Type.FLOAT_TYPE)) return false;
        String playerType = arguments[0].getInternalName();
        // The runtime transformer sees obfuscated descriptors in production, and
        // BlockPos's obfuscated name varies between mappings. The first parameter
        // still identifies the EntityPlayer overload unambiguously.
        return playerType.endsWith("/EntityPlayer") || "aed".equals(playerType);
    }

    private static boolean isSoundManagerMethod(String methodName, String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        boolean playMethod = "playSound".equals(methodName) || "func_148602_b".equals(methodName)
                || "b".equals(methodName);
        return playMethod && Type.VOID_TYPE.equals(Type.getReturnType(descriptor))
                && arguments.length == 1 && arguments[0].getSort() == Type.OBJECT;
    }

    private static boolean isSoundHandlerMethod(String methodName, String descriptor) {
        Type[] arguments = Type.getArgumentTypes(descriptor);
        boolean playMethod = "playSound".equals(methodName) || "func_147682_a".equals(methodName)
                || "a".equals(methodName);
        if (!playMethod || !Type.VOID_TYPE.equals(Type.getReturnType(descriptor))
                || arguments.length != 1 || arguments[0].getSort() != Type.OBJECT) return false;
        String argument = arguments[0].getInternalName();
        return "net/minecraft/client/audio/ISound".equals(argument) || "cgt".equals(argument);
    }
}
