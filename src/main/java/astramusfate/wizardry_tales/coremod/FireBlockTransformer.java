package astramusfate.wizardry_tales.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Captures flammable block states before vanilla's fire-spread roll can remove them. */
public final class FireBlockTransformer implements IClassTransformer {
    private static final String TARGET_CLASS = "net.minecraft.block.BlockFire";
    private static final String BURN_METHOD_DESCRIPTOR =
            "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;ILjava/util/Random;ILnet/minecraft/util/EnumFacing;)V";
    private static final String FIRE_HOOK = "astramusfate/wizardry_tales/events/ExplosionRepairManager";
    private static final String FIRE_HOOK_DESCRIPTOR = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V";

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
                if (!isBurnMethod(access, methodName, descriptor)) return method;

                return new MethodVisitor(Opcodes.ASM5, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        // tryCatchFire arguments: this, world, position, chance, random, age, facing.
                        // The hook records only flammable states. Restore checks for air/fire later,
                        // so positions that survive the random burn roll are discarded safely.
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitVarInsn(Opcodes.ALOAD, 2);
                        super.visitVarInsn(Opcodes.ALOAD, 6);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, FIRE_HOOK,
                                "recordFireBurnAttempt", FIRE_HOOK_DESCRIPTOR, false);
                        changed[0] = true;
                    }
                };
            }
        };

        reader.accept(visitor, 0);
        if (changed[0]) {
            System.out.println("[WizardryTales] Installed fire-damage capture in BlockFire.tryCatchFire.");
        } else if (TARGET_CLASS.equals(className)) {
            System.out.println("[WizardryTales] Could not find BlockFire.tryCatchFire to install fire-damage capture.");
        }
        return changed[0] ? writer.toByteArray() : basicClass;
    }

    private static boolean isBurnMethod(int access, String methodName, String descriptor) {
        if ((access & Opcodes.ACC_STATIC) != 0) return false;
        if (BURN_METHOD_DESCRIPTOR.equals(descriptor)
                || "tryCatchFire".equals(methodName)
                || "func_176536_a".equals(methodName)) return true;

        // In a packaged 1.12.2 client, BlockPos, World and EnumFacing are
        // obfuscated in the descriptor, while java.util.Random stays named.
        // Match the stable argument layout instead of relying on MCP names.
        Type[] arguments = Type.getArgumentTypes(descriptor);
        return arguments.length == 6
                && arguments[0].getSort() == Type.OBJECT
                && arguments[1].getSort() == Type.OBJECT
                && arguments[2].getSort() == Type.INT
                && arguments[3].getSort() == Type.OBJECT
                && "java/util/Random".equals(arguments[3].getInternalName())
                && arguments[4].getSort() == Type.INT
                && arguments[5].getSort() == Type.OBJECT;
    }
}
