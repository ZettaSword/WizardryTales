package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Covers modded explosions that edit chunk states directly instead of going through World. */
public final class ChunkBlockRemovalTransformer implements IClassTransformer {
    private static final String TARGET_CLASS = "net.minecraft.world.chunk.Chunk";
    private static final String SET_BLOCK_STATE_DESCRIPTOR =
            "(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)Lnet/minecraft/block/state/IBlockState;";
    private static final String RESTORE_MANAGER = "astramusfate/wizardry_tales/events/ExplosionRepairManager";
    private static final String HOOK_DESCRIPTOR = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        String className = transformedName == null ? name : transformedName;
        if (!TARGET_CLASS.equals(className) || basicClass == null) return basicClass;

        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!isSetBlockStateMethod(access, methodName, descriptor)) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        // Instance method locals: chunk, position, replacement state.
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitVarInsn(Opcodes.ALOAD, 2);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, RESTORE_MANAGER,
                                "recordModdedBlockRemoval", HOOK_DESCRIPTOR, false);
                        changed[0] = true;
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (changed[0]) {
            System.out.println("[WizardryTales] Installed modded block-removal capture in Chunk.setBlockState.");
        } else if (TARGET_CLASS.equals(className)) {
            System.out.println("[WizardryTales] Could not find Chunk.setBlockState to install modded destruction capture.");
        }
        return changed[0] ? writer.toByteArray() : basicClass;
    }

    private static boolean isSetBlockStateMethod(int access, String methodName, String descriptor) {
        if ((access & Opcodes.ACC_STATIC) != 0) return false;
        if (SET_BLOCK_STATE_DESCRIPTOR.equals(descriptor)
                || "setBlockState".equals(methodName)
                || "func_177436_a".equals(methodName)) return true;

        // The production descriptor uses obfuscated Minecraft types.
        Type[] arguments = Type.getArgumentTypes(descriptor);
        return arguments.length == 2
                && arguments[0].getSort() == Type.OBJECT
                && arguments[1].getSort() == Type.OBJECT
                && Type.getReturnType(descriptor).getSort() == Type.OBJECT;
    }
}
